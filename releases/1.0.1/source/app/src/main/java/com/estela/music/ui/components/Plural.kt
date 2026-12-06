package com.estela.music.ui.components

/**
 * Plurales honestos para las etiquetas de la interfaz.
 *
 * El informe detectó textos como "1 canciones", "1 álbumes" o "1 discos".
 * En vez de repartir condicionales por todas las pantallas, se centraliza
 * aquí: `textoPlural(1, "canción", "canciones")` devuelve "1 canción".
 *
 * Los atajos llevan prefijo `n` (nCanciones, nAlbumes...) para no chocar con
 * variables locales que se llaman igual en las pantallas.
 */
fun textoPlural(cantidad: Int, singular: String, plural: String): String =
    if (cantidad == 1) "1 $singular" else "$cantidad $plural"

fun nCanciones(cantidad: Int): String = textoPlural(cantidad, "canción", "canciones")

fun nAlbumes(cantidad: Int): String = textoPlural(cantidad, "álbum", "álbumes")

fun nArtistas(cantidad: Int): String = textoPlural(cantidad, "artista", "artistas")

fun nListas(cantidad: Int): String = textoPlural(cantidad, "lista", "listas")

fun nCarpetas(cantidad: Int): String = textoPlural(cantidad, "carpeta", "carpetas")

fun nDiscos(cantidad: Int): String = textoPlural(cantidad, "disco", "discos")

fun nResultados(cantidad: Int): String = textoPlural(cantidad, "resultado", "resultados")
