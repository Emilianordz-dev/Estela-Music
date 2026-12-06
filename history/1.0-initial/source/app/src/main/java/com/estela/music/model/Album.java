package com.estela.music.model;

public class Album {
    public final String id;
    public final String titulo;
    public final String artista;
    public final int anio;
    public final String tipo;
    public final String tinte;

    public Album(String id, String titulo, String artista, int anio, String tipo, String tinte) {
        this.id = id;
        this.titulo = titulo;
        this.artista = artista;
        this.anio = anio;
        this.tipo = tipo;
        this.tinte = tinte;
    }
}
