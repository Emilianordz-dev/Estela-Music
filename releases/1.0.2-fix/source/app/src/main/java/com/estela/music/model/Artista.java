package com.estela.music.model;

public class Artista {
    public final String id;
    public final String nombre;
    public final String[] pal;

    public Artista(String id, String nombre, String[] pal) {
        this.id = id;
        this.nombre = nombre;
        this.pal = pal;
    }
}
