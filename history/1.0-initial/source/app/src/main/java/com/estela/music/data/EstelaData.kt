package com.estela.music.data

import com.estela.music.model.*

object EstelaData {
    val artistas = listOf(
        Artista("ar1", "Marea Quieta", arrayOf("#1f6f8b", "#ffd27a", "#99e1d9", "#f4a58a")),
        Artista("ar2", "Los Faroles", arrayOf("#d94f45", "#ffd166", "#2b2d6e", "#ffe9d6")),
        Artista("ar3", "Nube Pardo", arrayOf("#a9c8ff", "#f25f5c", "#fff1d0", "#4b5fa6")),
        Artista("ar4", "Vera Solís", arrayOf("#e84a8a", "#ffc15e", "#1f7a5c", "#ffe3ec")),
        Artista("ar5", "Cobre y Sal", arrayOf("#c9733a", "#22333b", "#f2d0a4", "#6a994e")),
        Artista("ar6", "Hotel Jacaranda", arrayOf("#6d4bc3", "#ffb4a2", "#ffd670", "#2d1e5f")),
        Artista("ar7", "Tomás Ibarra", arrayOf("#f1e3c6", "#2f6690", "#d1495b", "#3a3042")),
        Artista("ar8", "Luz de Gas", arrayOf("#24304f", "#ff8f5e", "#7bd3b8", "#fff0c9")),
    )
    val albumes = listOf(
        Album("al1", "Pleamar", "ar1", 2026, "sol", "#1f6f8b"),
        Album("al2", "Azoteas", "ar2", 2025, "ventanas", "#d94f45"),
        Album("al3", "Cielo de enero", "ar3", 2024, "ondas", "#a9c8ff"),
        Album("al4", "Jardín interior", "ar4", 2026, "flor", "#e84a8a"),
        Album("al5", "Oficios", "ar5", 2023, "azulejo", "#c9733a"),
        Album("al6", "Habitación 12", "ar6", 2025, "arcos", "#6d4bc3"),
        Album("al7", "Cartas sin sello", "ar7", 2022, "carta", "#f1e3c6"),
        Album("al8", "Media luz", "ar8", 2026, "media", "#24304f"),
    )
    val pistas = listOf(
        Pista("t1", "Sal en los labios", 214, "al1", "ar1", "MP3", 320, "Música", 8.4f, "01 Sal en los labios.mp3"),
        Pista("t2", "Faro apagado", 187, "al1", "ar1", "MP3", 320, "Música", 7.3f, "02 Faro apagado.mp3"),
        Pista("t3", "Resaca lenta", 248, "al1", "ar1", "MP3", 320, "Música", 9.7f, "03 Resaca lenta.mp3"),
        Pista("t4", "Ropa tendida", 176, "al2", "ar2", "FLAC", 905, "Música", 19.4f, "01 Ropa tendida.flac"),
        Pista("t5", "Último camión", 203, "al2", "ar2", "FLAC", 905, "Música", 22.4f, "02 Último camión.flac"),
        Pista("t6", "Vecinos", 158, "al2", "ar2", "FLAC", 905, "Música", 17.5f, "03 Vecinos.flac"),
        Pista("t7", "Escarcha", 232, "al3", "ar3", "M4A", 256, "Música", 7.2f, "01 Escarcha.m4a"),
        Pista("t8", "Globo rojo", 199, "al3", "ar3", "M4A", 256, "Música", 6.2f, "02 Globo rojo.m4a"),
        Pista("t9", "Siesta larga", 301, "al3", "ar3", "M4A", 256, "Música", 9.4f, "03 Siesta larga.m4a"),
        Pista("t10", "Bugambilia", 195, "al4", "ar4", "OGG", 192, "Música", 4.6f, "01 Bugambilia.ogg"),
        Pista("t11", "Agua de jamaica", 182, "al4", "ar4", "OGG", 192, "Música", 4.3f, "02 Agua de jamaica.ogg"),
        Pista("t12", "Cuarto propio", 221, "al4", "ar4", "OGG", 192, "Música", 5.2f, "03 Cuarto propio.ogg"),
        Pista("t13", "El afilador", 167, "al5", "ar5", "MP3", 320, "Descargas", 6.5f, "01 El afilador.mp3"),
        Pista("t14", "Trenzas", 244, "al5", "ar5", "MP3", 320, "Descargas", 9.5f, "02 Trenzas.mp3"),
        Pista("t15", "Mercado de abril", 209, "al5", "ar5", "MP3", 320, "Descargas", 8.2f, "03 Mercado de abril.mp3"),
        Pista("t16", "Llave maestra", 226, "al6", "ar6", "FLAC", 905, "Descargas", 25.0f, "01 Llave maestra.flac"),
        Pista("t17", "Servicio nocturno", 263, "al6", "ar6", "FLAC", 905, "Descargas", 29.1f, "02 Servicio nocturno.flac"),
        Pista("t18", "Lobby", 141, "al6", "ar6", "FLAC", 905, "Descargas", 15.6f, "03 Lobby.flac"),
        Pista("t19", "Posdata", 188, "al7", "ar7", "M4A", 256, "Bluetooth", 5.9f, "01 Posdata.m4a"),
        Pista("t20", "Código postal", 172, "al7", "ar7", "M4A", 256, "Bluetooth", 5.4f, "02 Código postal.m4a"),
        Pista("t21", "Tinta azul", 237, "al7", "ar7", "M4A", 256, "Bluetooth", 7.4f, "03 Tinta azul.m4a"),
        Pista("t22", "Penumbra", 279, "al8", "ar8", "OGG", 192, "Grabaciones", 6.5f, "01 Penumbra.ogg"),
        Pista("t23", "Cerillo", 193, "al8", "ar8", "OGG", 192, "Grabaciones", 4.5f, "02 Cerillo.ogg"),
        Pista("t24", "Madrugada en la Roma", 318, "al8", "ar8", "OGG", 192, "Grabaciones", 7.5f, "03 Madrugada en la Roma.ogg"),
    )
    val listas = mutableListOf(
        Lista("fav", "Tus favoritas", "Todo lo que marcaste con corazón", "#8f5fe8", listOf()),
        Lista("pl1", "Tarde de lluvia", "Para ver caer el agua", "#35507a", listOf("t7", "t3", "t19", "t22", "t9", "t12")),
        Lista("pl2", "Para cocinar", "Ritmo mientras hierve", "#e0953a", listOf("t11", "t15", "t4", "t13", "t16", "t6")),
        Lista("pl3", "Carretera abierta", "Ventanas abajo", "#d96b55", listOf("t5", "t1", "t10", "t17", "t4", "t8", "t14")),
        Lista("pl4", "Concentración", "Sin sobresaltos", "#2f8f7a", listOf("t22", "t18", "t24", "t9", "t3")),
        Lista("pl5", "Domingo en casa", "Café y calma", "#b4607f", listOf("t12", "t21", "t10", "t14", "t19")),
    )
    val letras: Map<String, List<String>> = mapOf(
        "t10" to listOf("Subió por la pared sin pedir permiso", "morada de tanto mirar el sol", "yo la dejé hacer lo que quiso", "y la casa cambió de color", "Bugambilia, quédate", "que abril se va y tú no", "bugambilia, enséñame", "a florecer sin reloj", "Barro las hojas por la mañana", "vuelven a caer al rato", "hay cosas que nunca se acaban", "y no me molesta tanto"),
        "t1" to listOf("Volviste con sal en los labios", "y arena pegada en la voz", "contaste las olas despacio", "perdimos la cuenta los dos", "No cierres todavía la tarde", "que queda una orilla por ver", "si el agua nos alcanza, que alcance", "mañana no hay nada que hacer", "El faro parpadea de lejos", "como si quisiera dormir"),
        "t4" to listOf("Camisas bailando en la azotea", "el viento les presta los pies", "tu falda saluda a cualquiera", "mis calcetines no sé", "Todo se seca, todo se va", "menos las ganas de subir", "ropa tendida al final", "de un día que no quiso salir"),
        "t8" to listOf("Escarcha en el vidrio de enero", "dibujo tu nombre al revés", "se borra con el primer fuego", "lo vuelvo a escribir después", "Despacio, despacio, el invierno", "no sabe quedarse a vivir"),
        "t19" to listOf("Posdata: se me olvidaba", "decirte que sigo aquí", "que el perro ya no te ladra", "y el limonero dio al fin", "No compro el sello, no mando", "la carta que escribo por ti", "la guardo doblada en la mano", "por si algún día de abril"),
        "t13" to listOf("Afila la tarde el cuchillo", "su flauta se escucha pasar", "salimos con todo el filo", "que el tiempo nos quiso gastar"),
    )
}