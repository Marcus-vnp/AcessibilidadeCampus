package com.unir.maps;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Classe responsável pela persistência local (SQLite) dos pontos de acessibilidade
 * cadastrados pelo usuário. Armazena título, categoria, descrição, latitude e longitude,
 * conforme exigido pela atividade prática ("Persistência local").
 */
public class DBHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "acessibilidade.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_PONTOS = "pontos";
    private static final String COL_ID = "id";
    private static final String COL_TITULO = "titulo";
    private static final String COL_CATEGORIA = "categoria";
    private static final String COL_DESCRICAO = "descricao";
    private static final String COL_LATITUDE = "latitude";
    private static final String COL_LONGITUDE = "longitude";

    public DBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABLE_PONTOS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_TITULO + " TEXT, " +
                COL_CATEGORIA + " TEXT, " +
                COL_DESCRICAO + " TEXT, " +
                COL_LATITUDE + " REAL, " +
                COL_LONGITUDE + " REAL)";
        db.execSQL(sql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PONTOS);
        onCreate(db);
    }

    /**
     * Insere um novo ponto de acessibilidade e devolve o id gerado.
     */
    public long inserirPonto(PontoAcessibilidade ponto) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues valores = new ContentValues();
        valores.put(COL_TITULO, ponto.getTitulo());
        valores.put(COL_CATEGORIA, ponto.getCategoria());
        valores.put(COL_DESCRICAO, ponto.getDescricao());
        valores.put(COL_LATITUDE, ponto.getLatitude());
        valores.put(COL_LONGITUDE, ponto.getLongitude());
        long id = db.insert(TABLE_PONTOS, null, valores);
        db.close();
        return id;
    }

    /**
     * Lista os pontos cadastrados. Se categoriaFiltro for null ou "Todos",
     * retorna todos os pontos; caso contrário filtra pela categoria informada.
     */
    public List<PontoAcessibilidade> listarPontos(String categoriaFiltro) {
        List<PontoAcessibilidade> lista = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor;

        if (categoriaFiltro == null || categoriaFiltro.equals("Todos")) {
            cursor = db.query(TABLE_PONTOS, null, null, null, null, null, null);
        } else {
            cursor = db.query(TABLE_PONTOS, null, COL_CATEGORIA + "=?",
                    new String[]{categoriaFiltro}, null, null, null);
        }

        if (cursor.moveToFirst()) {
            do {
                PontoAcessibilidade ponto = new PontoAcessibilidade(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_TITULO)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORIA)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRICAO)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LATITUDE)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LONGITUDE))
                );
                lista.add(ponto);
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return lista;
    }
}
