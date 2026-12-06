package com.estela.music.model;

import java.util.ArrayList;
import java.util.List;

public class Lista {
    public final String id;
    public String titulo;
    public String desc;
    public final String tinte;
    public final List<String> pistas = new ArrayList<>();

    public Lista(String id, String titulo, String desc, String tinte, List<String> pistas) {
        this.id = id;
        this.titulo = titulo;
        this.desc = desc;
        this.tinte = tinte;
        if (pistas != null) this.pistas.addAll(pistas);
    }

    public Lista copiar() {
        return new Lista(id, titulo, desc, tinte, pistas);
    }
}
