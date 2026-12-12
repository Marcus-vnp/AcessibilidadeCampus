package com.unir.maps;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.RotateAnimation;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Atividade prática 06 - Mapa de acessibilidade do campus com bússola.
 *
 * Integra os exemplos de mapas, consulta de endereços e bússola apresentados na Aula 11:
 * - Mapa do campus com cadastro de pontos por toque (Rampa, Elevador, Obstáculo);
 * - Filtros por categoria;
 * - Consulta de um ponto (título, categoria, descrição, coordenadas e endereço via Geocoder);
 * - Minha localização (LocationManager);
 * - Bússola em tempo real (acelerômetro + sensor de campo magnético);
 * - Persistência local em SQLite (DBHelper).
 */
public class MainActivity extends AppCompatActivity implements OnMapReadyCallback {

    // Coordenadas aproximadas do campus da UNIR em Porto Velho
    private static final LatLng CAMPUS_UNIR = new LatLng(-8.835498175452223, -63.93890480824243);

    private static final int REQUEST_CODE_LOCALIZACAO = 1;

    // ---------- Mapa ----------
    private GoogleMap mMap;
    private DBHelper dbHelper;
    private String filtroAtual = "Todos";
    private final Map<Marker, PontoAcessibilidade> markerPontoMap = new HashMap<>();

    // ---------- Localização ----------
    private LocationManager locationManager;
    private LocationListener locationListener;
    private final String[] permissoesLocalizacao = new String[]{Manifest.permission.ACCESS_FINE_LOCATION};
    private boolean aguardandoMinhaLocalizacao = false;

    // ---------- Bússola (Sensores) ----------
    private SensorManager sensorManager;
    private Sensor acelerometro;
    private Sensor bussola;
    private SensorEventListener sensorEventListener;

    private float ultimoGrau = 0f;
    private float[] valoresBussola = new float[3];
    private float[] valoresGravidade = new float[3];
    private float[] angulosDeOrientacao = new float[3];
    private float[] matrizRotacao = new float[9];

    private ImageView imageViewBussola;
    private TextView textViewGrauDirecao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Valida permissões de localização logo na abertura do app
        Permissoes.validarPermissoes(permissoesLocalizacao, this, REQUEST_CODE_LOCALIZACAO);

        dbHelper = new DBHelper(this);

        imageViewBussola = findViewById(R.id.imageViewBussola);
        textViewGrauDirecao = findViewById(R.id.textViewGrauDirecao);

        configurarSpinnerFiltro();
        configurarBotaoMinhaLocalizacao();
        configurarSensores();
        configurarLocationListener();

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    // ================== MAPA ==================

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(CAMPUS_UNIR, 17));

        carregarPontos();

        // Cadastro por toque: ao tocar em um local do mapa, abre o diálogo de cadastro
        mMap.setOnMapClickListener(latLng -> abrirDialogoCadastro(latLng));

        // Consulta de um ponto: ao tocar em um marcador, mostra os detalhes
        mMap.setOnMarkerClickListener(marker -> {
            abrirDialogoDetalhes(marker);
            return true; // não move a câmera nem mostra a info window padrão
        });
    }

    private void carregarPontos() {
        if (mMap == null) return;
        mMap.clear();
        markerPontoMap.clear();

        List<PontoAcessibilidade> pontos = dbHelper.listarPontos(filtroAtual);
        for (PontoAcessibilidade ponto : pontos) {
            adicionarMarcador(ponto);
        }
    }

    private void adicionarMarcador(PontoAcessibilidade ponto) {
        LatLng posicao = new LatLng(ponto.getLatitude(), ponto.getLongitude());
        float cor = corPorCategoria(ponto.getCategoria());

        Marker marker = mMap.addMarker(new MarkerOptions()
                .position(posicao)
                .title(ponto.getTitulo())
                .snippet(ponto.getCategoria())
                .icon(BitmapDescriptorFactory.defaultMarker(cor)));

        if (marker != null) {
            markerPontoMap.put(marker, ponto);
        }
    }

    private float corPorCategoria(String categoria) {
        if ("Rampa".equals(categoria)) {
            return BitmapDescriptorFactory.HUE_GREEN;
        } else if ("Elevador".equals(categoria)) {
            return BitmapDescriptorFactory.HUE_AZURE;
        } else if ("Obstáculo".equals(categoria)) {
            return BitmapDescriptorFactory.HUE_RED;
        }
        return BitmapDescriptorFactory.HUE_VIOLET;
    }

    // ================== FILTRO POR CATEGORIA ==================

    private void configurarSpinnerFiltro() {
        Spinner spinnerFiltro = findViewById(R.id.spinnerFiltro);
        String[] categorias = new String[]{"Todos", "Rampa", "Elevador", "Obstáculo"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, categorias);
        spinnerFiltro.setAdapter(adapter);

        spinnerFiltro.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                filtroAtual = categorias[position];
                carregarPontos();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
                // nada a fazer
            }
        });
    }

    // ================== CADASTRO POR TOQUE ==================

    private void abrirDialogoCadastro(LatLng latLng) {
        LayoutInflater inflater = LayoutInflater.from(this);
        View viewDialog = inflater.inflate(R.layout.dialog_cadastro, null);

        EditText editTextTitulo = viewDialog.findViewById(R.id.editTextTitulo);
        Spinner spinnerCategoria = viewDialog.findViewById(R.id.spinnerCategoriaCadastro);
        EditText editTextDescricao = viewDialog.findViewById(R.id.editTextDescricao);

        String[] categorias = new String[]{"Rampa", "Elevador", "Obstáculo"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, categorias);
        spinnerCategoria.setAdapter(adapter);

        new AlertDialog.Builder(this)
                .setTitle("Novo ponto de acessibilidade")
                .setView(viewDialog)
                .setPositiveButton("Salvar", (dialog, which) -> {
                    String titulo = editTextTitulo.getText().toString().trim();
                    String categoria = (String) spinnerCategoria.getSelectedItem();
                    String descricao = editTextDescricao.getText().toString().trim();

                    if (titulo.isEmpty()) {
                        Toast.makeText(MainActivity.this, "Informe um título!", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    PontoAcessibilidade ponto = new PontoAcessibilidade(0, titulo, categoria, descricao,
                            latLng.latitude, latLng.longitude);
                    dbHelper.inserirPonto(ponto);

                    // Recarrega respeitando o filtro atual (o novo ponto só aparece
                    // se o filtro for "Todos" ou a mesma categoria cadastrada)
                    carregarPontos();
                })
                .setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss())
                .show();
    }

    // ================== CONSULTA DE UM PONTO ==================

    private void abrirDialogoDetalhes(Marker marker) {
        PontoAcessibilidade ponto = markerPontoMap.get(marker);
        if (ponto == null) return;

        LayoutInflater inflater = LayoutInflater.from(this);
        View viewDialog = inflater.inflate(R.layout.dialog_detalhes, null);

        TextView textTitulo = viewDialog.findViewById(R.id.textViewDetalheTitulo);
        TextView textCategoria = viewDialog.findViewById(R.id.textViewDetalheCategoria);
        TextView textDescricao = viewDialog.findViewById(R.id.textViewDetalheDescricao);
        TextView textCoordenadas = viewDialog.findViewById(R.id.textViewDetalheCoordenadas);
        TextView textEndereco = viewDialog.findViewById(R.id.textViewDetalheEndereco);
        Button btnConsultarEndereco = viewDialog.findViewById(R.id.btnConsultarEndereco);

        textTitulo.setText(ponto.getTitulo());
        textCategoria.setText("Categoria: " + ponto.getCategoria());
        textDescricao.setText(ponto.getDescricao());
        textCoordenadas.setText(String.format(Locale.getDefault(), "Lat: %.6f  Lon: %.6f",
                ponto.getLatitude(), ponto.getLongitude()));
        textEndereco.setText("Endereço: toque em \"Consultar Endereço\"");

        btnConsultarEndereco.setOnClickListener(v -> {
            // Geocodificação reversa: transforma coordenada (lat, lon) em endereço.
            // Se a consulta falhar, a descrição e as coordenadas continuam disponíveis.
            try {
                Geocoder geocoder = new Geocoder(getApplicationContext(), Locale.getDefault());
                List<Address> listaEndereco = geocoder.getFromLocation(
                        ponto.getLatitude(), ponto.getLongitude(), 1);
                if (listaEndereco != null && !listaEndereco.isEmpty()) {
                    Address endereco = listaEndereco.get(0);
                    textEndereco.setText("Endereço: " + endereco.getAddressLine(0));
                } else {
                    textEndereco.setText("Endereço: não encontrado para essas coordenadas.");
                }
            } catch (IOException e) {
                Log.e("Geocoder", "Falha ao consultar endereço", e);
                textEndereco.setText("Endereço indisponível no momento (falha na consulta).");
            }
        });

        new AlertDialog.Builder(this)
                .setView(viewDialog)
                .setPositiveButton("Fechar", (dialog, which) -> dialog.dismiss())
                .show();
    }

    // ================== MINHA LOCALIZAÇÃO ==================

    private void configurarBotaoMinhaLocalizacao() {
        Button btnMinhaLocalizacao = findViewById(R.id.btnMinhaLocalizacao);
        btnMinhaLocalizacao.setOnClickListener(v -> acionarMinhaLocalizacao());
    }

    private void configurarLocationListener() {
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        locationListener = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                Log.d("Localizacao", "onLocationChanged: " + location);
                if (mMap != null) {
                    LatLng localUsuario = new LatLng(location.getLatitude(), location.getLongitude());
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(localUsuario, 17));
                }
            }
        };
    }

    private void acionarMinhaLocalizacao() {
        boolean temPermissao = temPermissaoDeLocalizacao();
        if (!temPermissao) {
            // Navegação pelo mapa e cadastro por toque continuam disponíveis mesmo sem a permissão
            aguardandoMinhaLocalizacao = true;
            Permissoes.validarPermissoes(permissoesLocalizacao, this, REQUEST_CODE_LOCALIZACAO);
            Toast.makeText(this, "Conceda a permissão de localização para continuar.", Toast.LENGTH_SHORT).show();
            return;
        }
        solicitarAtualizacoesDeLocalizacao();
    }

    @androidx.annotation.RequiresPermission(anyOf = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION})
    private void solicitarAtualizacoesDeLocalizacao() {
        try {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, locationListener);
        } catch (SecurityException e) {
            Toast.makeText(this, "Permissão de localização negada.", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean temPermissaoDeLocalizacao() {
        return androidx.core.content.ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @androidx.annotation.NonNull String[] permissions,
                                            @androidx.annotation.NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_LOCALIZACAO && aguardandoMinhaLocalizacao) {
            aguardandoMinhaLocalizacao = false;
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                solicitarAtualizacoesDeLocalizacao();
            } else {
                Toast.makeText(this, "Sem a permissão não é possível centralizar no dispositivo.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    // ================== BÚSSOLA (ACELERÔMETRO + CAMPO MAGNÉTICO) ==================

    private void configurarSensores() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);

        acelerometro = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        bussola = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);

        if (acelerometro == null || bussola == null) {
            textViewGrauDirecao.setText("Bússola indisponível neste dispositivo");
            Log.i("SENSORES", "Dispositivo NÃO possui acelerômetro e/ou sensor de campo magnético");
        } else {
            Log.i("SENSORES", "Dispositivo possui bússola");
        }

        // Criar o SensorEventListener: captura os dados dos sensores
        sensorEventListener = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent sensorEvent) {
                switch (sensorEvent.sensor.getType()) {
                    case Sensor.TYPE_ACCELEROMETER:
                        valoresGravidade = sensorEvent.values.clone();
                        break;
                    case Sensor.TYPE_MAGNETIC_FIELD:
                        valoresBussola = sensorEvent.values.clone();
                        break;
                }

                SensorManager.getRotationMatrix(matrizRotacao, null, valoresGravidade, valoresBussola);
                SensorManager.getOrientation(matrizRotacao, angulosDeOrientacao);

                double radiano = angulosDeOrientacao[0];
                float grauAtual = (float) (Math.toDegrees(radiano) + 360) % 360;

                RotateAnimation rotateAnimation = new RotateAnimation(ultimoGrau, -grauAtual,
                        Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
                rotateAnimation.setDuration(250);
                rotateAnimation.setFillAfter(true);
                imageViewBussola.startAnimation(rotateAnimation);
                ultimoGrau = -grauAtual;

                textViewGrauDirecao.setText(String.format(Locale.getDefault(), "%.0f° · %s",
                        grauAtual, direcaoCardeal(grauAtual)));
            }

            @Override
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
                // não utilizado
            }
        };
    }

    private String direcaoCardeal(float grau) {
        String[] direcoes = {"Norte", "Nordeste", "Leste", "Sudeste",
                "Sul", "Sudoeste", "Oeste", "Noroeste"};
        int indice = Math.round(grau / 45f) % 8;
        if (indice < 0) indice += 8;
        return direcoes[indice];
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Registra os listeners dos dois sensores da bússola, se disponíveis
        if (sensorManager != null && acelerometro != null && bussola != null) {
            sensorManager.registerListener(sensorEventListener, acelerometro, SensorManager.SENSOR_DELAY_NORMAL);
            sensorManager.registerListener(sensorEventListener, bussola, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Evita que o dispositivo continue processando sensores com o app em segundo plano
        if (sensorManager != null) {
            sensorManager.unregisterListener(sensorEventListener);
        }
        if (locationManager != null && locationListener != null) {
            try {
                locationManager.removeUpdates(locationListener);
            } catch (SecurityException ignored) {
            }
        }
    }
}
