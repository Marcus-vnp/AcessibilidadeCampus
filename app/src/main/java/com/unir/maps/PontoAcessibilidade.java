package com.unir.maps;

/**
 * Representa um ponto de acessibilidade (ou obstáculo) cadastrado no mapa do campus.
 * Guarda título, categoria, descrição e as coordenadas (latitude/longitude) do local.
 */
public class PontoAcessibilidade {

    private long id;
    private String titulo;
    private String categoria;
    private String descricao;
    private double latitude;
    private double longitude;

    public PontoAcessibilidade() {
    }

    public PontoAcessibilidade(long id, String titulo, String categoria, String descricao,
                                double latitude, double longitude) {
        this.id = id;
        this.titulo = titulo;
        this.categoria = categoria;
        this.descricao = descricao;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }
}
