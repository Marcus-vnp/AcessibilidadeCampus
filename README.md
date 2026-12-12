# Acessibilidade Campus — Atividade Prática 06 (PDM)

Mapa de acessibilidade do campus da UNIR com bússola, seguindo os exemplos da Aula 11
(mapas, consulta de endereços e bússola).

## Como abrir no Android Studio

1. Abra o Android Studio → **Open** → selecione a pasta `AcessibilidadeCampus`.
2. Aguarde o Gradle sincronizar. O projeto já vem com `gradle/wrapper/gradle-wrapper.properties`
   apontando para o Gradle 8.4 (compatível com o Android Gradle Plugin 8.2.2 usado no
   `build.gradle` raiz). Em **File → Settings → Build, Execution, Deployment → Gradle**,
   confira se a opção "Gradle JDK/Distribution" está como **Use Gradle from: 'gradle-wrapper.properties' file**
   (é o padrão). Se o Android Studio pedir para atualizar o AGP automaticamente, aceite —
   ele vai manter a compatibilidade.

> **Se aparecer o erro** `Cannot mutate the dependencies of configuration
> ':app:debugCompileClasspath' after the configuration was resolved`: isso é um bug
> conhecido do AGP 8.2.0 ao lidar com as dependências do AndroidX/Material. Já está
> corrigido nesta versão do projeto (AGP 8.2.2 + Gradle 8.4). Se persistir, vá em
> **File → Invalidate Caches / Restart** e depois **Sync Project with Gradle Files**.

## Antes de executar

### 1. Chave da API do Google Maps

Igual ao passo a passo da Aula 11 (slides "Google Maps API"):

1. Acesse: https://developers.google.com/maps/documentation/android-sdk/get-api-key
2. Crie um projeto no Google Cloud, gere uma **Chave de API**.
3. Abra `app/src/main/AndroidManifest.xml` e troque `SUA_CHAVE_AQUI` pela chave gerada:

```xml
<meta-data
    android:name="com.google.android.geo.API_KEY"
    android:value="AIza...sua_chave..." />
```

### 2. Imagem da bússola (rosa dos ventos)

Conforme o slide 14 da Aula 11, baixe a imagem `rosa_dos_ventos.jpeg` (ou `.png`) do
material da disciplina e copie para:

```
app/src/main/res/drawable/rosa_dos_ventos.png
```

(renomeie o arquivo de imagem para `rosa_dos_ventos.png` ou `.jpg` — nomes de
`drawable` no Android não podem ter maiúsculas nem o caractere `_vendos`/`.jpeg` com
ponto extra; apenas `rosa_dos_ventos.png` funciona sem problemas.)

Se preferir, qualquer imagem de bússola/rosa-dos-ventos serve, só mantenha o nome do
arquivo `rosa_dos_ventos` (sem acentos, maiúsculas ou espaços) referenciado no
`activity_main.xml` (`android:src="@drawable/rosa_dos_ventos"`).

## Funcionalidades implementadas

- **Mapa do campus** centralizado nas coordenadas da UNIR, com zoom livre (`MainActivity.onMapReady`).
- **Cadastro por toque**: toque no mapa abre `dialog_cadastro.xml` (título, categoria,
  descrição); salva em SQLite e adiciona o marcador na posição tocada.
- **Categorias e filtros**: Spinner com Rampa / Elevador / Obstáculo / Todos
  (`configurarSpinnerFiltro`); cada categoria tem uma cor de marcador diferente.
- **Consulta de um ponto**: toque no marcador abre `dialog_detalhes.xml` com título,
  categoria, descrição, coordenadas e botão para consultar o endereço via `Geocoder`
  (geocodificação reversa). Se a consulta falhar, descrição e coordenadas continuam
  disponíveis (tratamento de `IOException`).
- **Minha localização**: botão que solicita permissão (classe `Permissoes.java`, igual
  ao material) e usa `LocationManager` para centralizar o mapa na posição do
  dispositivo. Se a permissão for negada, a navegação e o cadastro por toque continuam
  funcionando normalmente.
- **Bússola**: usa `SensorManager` com `TYPE_ACCELEROMETER` e `TYPE_MAGNETIC_FIELD`,
  exatamente como no exemplo "MinhaBússola" da Aula 11 — `getRotationMatrix` +
  `getOrientation` para calcular o ângulo, com `RotateAnimation` girando a imagem da
  rosa dos ventos e um `TextView` mostrando "ângulo° · Direção" (ex.: `90° · Leste`).
  Se os sensores não estiverem disponíveis, o app avisa e mantém o mapa utilizável.
- **Persistência local**: `DBHelper.java` (SQLite) guarda título, categoria,
  descrição, latitude e longitude de cada ponto; ao reabrir o app, os marcadores
  reaparecem (`carregarPontos()` é chamado em `onMapReady`).

## Estrutura de arquivos

```
app/src/main/java/com/unir/maps/
├── MainActivity.java          (mapa + bússola + fluxo principal)
├── PontoAcessibilidade.java   (model)
├── DBHelper.java              (SQLite)
├── Permissoes.java            (fornecida no material)
└── Utils.java                 (fornecida no material — redimensionar ícones, opcional)

app/src/main/res/layout/
├── activity_main.xml
├── dialog_cadastro.xml
└── dialog_detalhes.xml

app/src/main/AndroidManifest.xml
```

## Roteiro sugerido para o vídeo de demonstração (até 10 min)

1. Cadastrar 3 pontos de categorias diferentes e abrir os detalhes de um deles.
2. Aplicar um filtro (ex.: Rampa) e depois selecionar "Todos".
3. Acionar "Minha localização".
4. Selecionar um marcador e girar o celular, mostrando a bússola atualizar o ângulo e
   a direção, com o ponto permanecendo na mesma posição.
5. Fechar e reabrir o app, mostrando que os pontos continuam salvos.
# AcessibilidadeCampus
