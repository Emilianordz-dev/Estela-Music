package com.estela.music.model;

public class Pista {
    public final String id;
    public String titulo;
    public final int dur;
    public final String album;
    public final String artista;
    public final String formato;
    public final int kbps;
    public final String carpeta;
    public final float mb;
    public final String archivo;
    public final String uri;
    public final String ruta;

    public Pista(String id, String titulo, int dur, String album, String artista,
                 String formato, int kbps, String carpeta, float mb, String archivo,
                 String uri, String ruta) {
        this.id = id;
        this.titulo = titulo;
        this.dur = dur;
        this.album = album;
        this.artista = artista;
        this.formato = formato;
        this.kbps = kbps;
        this.carpeta = carpeta;
        this.mb = mb;
        this.archivo = archivo;
        this.uri = uri;
        this.ruta = ruta;
    }
}