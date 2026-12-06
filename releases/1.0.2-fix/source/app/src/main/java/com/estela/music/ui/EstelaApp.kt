package com.estela.music.ui

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToQueue
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.estela.music.data.EstelaData
import com.estela.music.data.EstelaPrefs
import com.estela.music.data.MetaOverride
import com.estela.music.data.LyricsParser
import com.estela.music.data.LyricsScanner
import com.estela.music.data.MediaScanner
import com.estela.music.data.SystemState
import com.estela.music.data.Track
import com.estela.music.model.Lista
import com.estela.music.model.Pista
import com.estela.music.playback.PlaybackFx
import com.estela.music.playback.PlayerHolder
import com.estela.music.ui.components.MiniPlayer
import com.estela.music.ui.components.nCanciones
import com.estela.music.ui.screens.CollectionScreen
import com.estela.music.ui.screens.FolderSheet
import com.estela.music.ui.screens.FoldersScreen
import com.estela.music.ui.screens.HomeScreen
import com.estela.music.ui.screens.LibraryScreen
import com.estela.music.ui.screens.NotificationShade
import com.estela.music.ui.screens.PlayerScreen
import com.estela.music.ui.screens.SearchScreen
import com.estela.music.ui.screens.SettingsScreen
import com.estela.music.ui.screens.StatsScreen
import com.estela.music.ui.screens.WelcomeScreen
import com.estela.music.ui.sheets.AboutDialog
import com.estela.music.ui.sheets.AddToListSheet
import com.estela.music.ui.sheets.CollectionMenuSheet
import com.estela.music.ui.sheets.DevicesSheet
import com.estela.music.ui.sheets.EQ_PRESETS
import com.estela.music.ui.sheets.EqualizerSheet
import com.estela.music.ui.sheets.FoldersSheet
import com.estela.music.ui.sheets.InfoSheet
import com.estela.music.ui.sheets.NameSheet
import com.estela.music.ui.sheets.NewListSheet
import com.estela.music.ui.sheets.ScanSheet
import com.estela.music.ui.sheets.ShareSheet
import com.estela.music.ui.sheets.SortSheet
import com.estela.music.ui.sheets.SpeedSheet
import com.estela.music.ui.sheets.TimerSheet
import com.estela.music.ui.sheets.TrackMenuSheet
import com.estela.music.ui.sheets.VoiceSheet
import com.estela.music.ui.theme.Fondo
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.Nav
import com.estela.music.ui.theme.SelectedColor
import com.estela.music.ui.theme.ThemeState
import com.estela.music.ui.theme.SobreLuz
import com.estela.music.ui.theme.Sup
import com.estela.music.ui.theme.Sup2
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class ConfirmData(
    val titulo: String,
    val texto: String,
    val ok: String,
    val peligro: Boolean = false,
    val alAceptar: () -> Unit
)

private data class WriteMeta(
    val uri: Uri,
    val values: android.content.ContentValues
)

@Composable
fun EstelaApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sistemaOscuro = isSystemInDarkTheme()
    LaunchedEffect(sistemaOscuro) {
        val tema = EstelaPrefs.str(context, "aj_theme", "Noche")
        ThemeState.isLight.value = when (tema) {
            "Día" -> true
            "Sistema" -> !sistemaOscuro
            else -> false
        }
    }
    var pistas by remember {
        // MainActivity ya lo aplica al escanear; se repite aquí por si la
        // actividad se recrea sin volver a poblar los datos globales.
        EstelaData.aplicarOverrides(EstelaPrefs.metaOverrides(context))
        mutableStateOf(EstelaData.pistas)
    }
    val liked = remember {
        val guardados = EstelaPrefs.liked(context)
        mutableStateMapOf<String, Boolean>().apply {
            EstelaData.pistas.forEach { if (it.id in guardados) put(it.id, true) }
        }
    }
    var listas by remember {
        val base = EstelaData.listas.map { it.copiar() }
        val usuario = EstelaPrefs.userLists(context)
        mutableStateOf(
            (base + usuario).map { original ->
                original.copiar().also { copia ->
                    if (copia.id == "fav") {
                        copia.pistas.clear()
                        copia.pistas.addAll(EstelaData.pistas.filter { liked[it.id] == true }.map { it.id })
                    }
                }
            }
        )
    }
    var carpetas by remember {
        val ocultas = EstelaPrefs.disabledFolders(context)
        mutableStateOf(
            linkedMapOf<String, Boolean>().apply {
                EstelaData.pistas.map { it.carpeta }.distinct().forEach { put(it, it !in ocultas) }
            }
        )
    }
    // Se recalcula solo cuando cambian las pistas o las carpetas, no en cada
// recomposición (antes se filtraba la biblioteca entera varias veces/seg.).
    val visibles by remember { derivedStateOf { pistas.filter { carpetas[it.carpeta] != false } } }

    var tab by remember { mutableStateOf("inicio") }
    var filter by remember { mutableStateOf("canciones") }
    var criterio by remember { mutableStateOf("Recientes") }
    var grid by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var recientes by remember { mutableStateOf(EstelaPrefs.recientes(context)) }
    var collectionId by remember { mutableStateOf<String?>(null) }
    var showPlayer by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    var showShade by remember { mutableStateOf(false) }
    var showWelcome by remember { mutableStateOf(EstelaPrefs.bool(context, "ver_bienvenida", true)) }
    var showAbout by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf<String?>(null) }

    var cola by remember {
        // Si la actividad se recrea mientras el servicio sigue sonando, la
        // cola real vive en ExoPlayer. Recuperarla evita que la UI muestre
        // otra canción distinta a la que suena.
        val delReproductor = PlayerHolder.queueIds().filter { id -> EstelaData.pistas.any { it.id == id } }
        mutableStateOf(
            if (delReproductor.isNotEmpty()) delReproductor
            else EstelaData.pistas.take(7).map { it.id }
        )
    }
    var queueIndex by remember {
        val delReproductor = PlayerHolder.queueIds().filter { id -> EstelaData.pistas.any { it.id == id } }
        mutableIntStateOf(
            if (delReproductor.isNotEmpty()) PlayerHolder.currentIndex().coerceIn(0, delReproductor.lastIndex)
            else 0
        )
    }
    var currentId by remember {
        val idReproductor = PlayerHolder.currentMediaId()?.takeIf { id -> EstelaData.pistas.any { it.id == id } }
        mutableStateOf(
            idReproductor
                ?: EstelaData.pistas.firstOrNull()?.id
                ?: ""
        )
    }
    var pos by remember { mutableFloatStateOf(PlayerHolder.positionMs() / 1000f) }
    var playing by remember { mutableStateOf(PlayerHolder.isPlaying()) }
    var shuffle by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(PlayerHolder.repeatMode()) }
    var autoSeguir by remember { mutableStateOf(EstelaPrefs.bool(context, "auto_seguir", true)) }
    var ordenPrevio by remember { mutableStateOf<List<String>?>(null) }
    var finAtendido by remember { mutableStateOf(false) }
    var origen by remember { mutableStateOf("Tu biblioteca") }
    var output by remember { mutableStateOf(EstelaPrefs.str(context, "aj_output_name", "Este teléfono")) }
    var volume by remember { mutableIntStateOf(70) }
    var lastSystemLevel by remember { mutableIntStateOf(-1) }
    var timer by remember { mutableStateOf<Int?>(null) }
    var timerRestante by remember { mutableIntStateOf(0) }
    fun bandsGuardadas(): List<Int> {
        val crudo = EstelaPrefs.str(context, "aj_eq_bands", "")
        val valores = crudo.split(',').mapNotNull { it.trim().toIntOrNull() }
        return if (valores.size == 5) valores.map { it.coerceIn(0, 100) }
        else listOf(50, 50, 50, 50, 50)
    }
    var speed by remember { mutableFloatStateOf(EstelaPrefs.float(context, "aj_speed", 1f).coerceIn(.25f, 3f)) }
    var eqPreset by remember { mutableStateOf(EstelaPrefs.str(context, "aj_eq_preset", "Plano")) }
    var bands by remember { mutableStateOf(bandsGuardadas()) }
    var bass by remember { mutableStateOf(EstelaPrefs.bool(context, "aj_bass", false)) }
    var fundido by remember { mutableFloatStateOf(EstelaPrefs.float(context, "aj_fundido", 0f).coerceIn(0f, 12f)) }
    var nivelar by remember { mutableStateOf(EstelaPrefs.bool(context, "aj_nivelar", false)) }
    var rapidos by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var ignorarCortos by remember { mutableStateOf(EstelaPrefs.bool(context, "ignorar_cortos", true)) }
    var desconectar by remember { mutableStateOf(EstelaPrefs.bool(context, "desconectar", true)) }
    var vibrar by remember { mutableStateOf(EstelaPrefs.bool(context, "vibrar", true)) }
    var continuo by remember { mutableStateOf(EstelaPrefs.bool(context, "continuo", true)) }

    var sheet by remember { mutableStateOf<String?>(null) }
    var menuTrack by remember { mutableStateOf<Pista?>(null) }
    var addIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var shareAlbum by remember { mutableStateOf<String?>(null) }
    var shareTitle by remember { mutableStateOf("") }
    var shareSubtitle by remember { mutableStateOf("") }
    var shareTarget by remember { mutableStateOf<List<String>>(emptyList()) }
    var infoTrack by remember { mutableStateOf<Pista?>(null) }
    var folderMenu by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<ConfirmData?>(null) }
    var editTrack by remember { mutableStateOf<Pista?>(null) }
    var scanTracks by remember { mutableStateOf<List<Pista>>(emptyList()) }
    var seleccion by remember { mutableStateOf<Set<String>>(emptySet()) }

    var snack by remember { mutableStateOf<String?>(null) }
    var snackAccion by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var snackId by remember { mutableIntStateOf(0) }

    val current = pistas.firstOrNull { it.id == currentId } ?: pistas.firstOrNull() ?: EstelaData.pistaVacia
    val progreso = if (current.dur > 0) (pos / current.dur).coerceIn(0f, 1f) else 0f

    fun avisar(texto: String, accionTexto: String? = null, accion: (() -> Unit)? = null) {
        snack = texto
        snackAccion = if (accionTexto != null && accion != null) accionTexto to accion else null
        snackId++
    }

    fun actualizarLista(id: String, bloque: (Lista) -> Unit) {
        val i = listas.indexOfFirst { it.id == id }
        if (i < 0) return
        val copia = listas[i].copiar()
        bloque(copia)
        listas = listas.toMutableList().also { it[i] = copia }
        EstelaPrefs.saveUserLists(context, listas.filter { it.id.startsWith("pl") })
    }

    fun sincronizarFavoritas() {
        actualizarLista("fav") { fav ->
            fav.pistas.clear()
            fav.pistas.addAll(pistas.filter { liked[it.id] == true }.map { it.id })
        }
    }

    fun alternarLike(id: String) {
        if (id == EstelaData.pistaVacia.id) return
        if (liked[id] == true) liked.remove(id) else liked[id] = true
        sincronizarFavoritas()
        EstelaPrefs.saveLiked(context, liked.keys.toSet())
    }

    val vibrador = remember {
        if (Build.VERSION.SDK_INT >= 31) {
            runCatching {
                (context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager).defaultVibrator
            }.getOrNull()
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun vibrarSuave() {
        if (!vibrar) return
        runCatching {
            val v = vibrador ?: return@runCatching
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(VibrationEffect.createOneShot(16, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION") v.vibrate(16)
            }
        }
    }

    fun guardarStats() {
        EstelaPrefs.savePlays(context, EstelaData.reproducciones)
        EstelaPrefs.saveDaily(context, EstelaData.escuchaDiaria)
    }

    var letraPick by remember { mutableStateOf<Pista?>(null) }
    val letraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val p = letraPick
        letraPick = null
        if (uri != null && p != null) {
            scope.launch {
                val leida = withContext(Dispatchers.IO) {
                    LyricsParser.leerUri(context, uri)
                }
                if (leida == null || leida.letra.vacia) {
                    avisar("No se encontró letra en ese archivo")
                } else {
                    EstelaData.letras[p.id] = leida.letra
                    EstelaPrefs.saveLyrics(context, p.id, leida.letra)
                    avisar("Letra añadida a «${p.titulo}»")
                }
            }
        }
    }

    fun elegirLetra(p: Pista) {
        letraPick = p
        runCatching { letraLauncher.launch(arrayOf("text/plain", "application/octet-stream", "*/*")) }
            .onFailure { avisar("No hay app para elegir archivos") }
    }

    fun tracksDe(id: String): List<Pista> = when {
        id.startsWith("folder:") -> visibles.filter { it.carpeta == id.removePrefix("folder:") }
        EstelaData.albumes.any { it.id == id } -> visibles.filter { it.album == id }
        EstelaData.artistas.any { it.id == id } -> visibles.filter { it.artista == id }
        else -> listas.firstOrNull { it.id == id }?.pistas
            ?.mapNotNull { pid -> visibles.firstOrNull { it.id == pid } }
            ?: emptyList()
    }

    /** Pistas del contexto visible: colección abierta, búsqueda, orden de la
     *  biblioteca o toda la música. Evita que "seleccionar todo" elija la
     *  biblioteca entera cuando estás dentro de un álbum o una búsqueda. */
    fun pistasDeContexto(): List<Pista> = when {
        collectionId != null -> tracksDe(collectionId!!)
        tab == "biblioteca" && filter == "canciones" -> when (criterio) {
            "Título" -> visibles.sortedBy { it.titulo }
            "Artista" -> visibles.sortedBy { p ->
                EstelaData.artistas.firstOrNull { it.id == p.artista }?.nombre ?: ""
            }
            else -> visibles
        }
        tab == "buscar" && searchQuery.isNotBlank() -> {
            val q = searchQuery.trim()
            visibles.filter { s ->
                s.titulo.contains(q, true) ||
                    s.archivo.contains(q, true) ||
                    s.carpeta.contains(q, true) ||
                    (EstelaData.artistas.firstOrNull { it.id == s.artista }?.nombre ?: "")
                        .contains(q, true) ||
                    (EstelaData.albumes.firstOrNull { it.id == s.album }?.titulo ?: "")
                        .contains(q, true)
            }
        }
        else -> visibles
    }

    fun nombreDe(id: String): String = when {
        id.startsWith("folder:") -> id.removePrefix("folder:")
        EstelaData.albumes.any { it.id == id } -> EstelaData.albumes.first { it.id == id }.titulo
        EstelaData.artistas.any { it.id == id } -> EstelaData.artistas.first { it.id == id }.nombre
        else -> listas.firstOrNull { it.id == id }?.titulo ?: "Colección"
    }

    fun coverDe(id: String): String? = when {
        EstelaData.albumes.any { it.id == id } -> id
        else -> tracksDe(id).firstOrNull()?.album
    }

    /** Convierte ids de la cola en pistas del reproductor, conservando el
     *  orden. Descarta entradas sin archivo real (por ejemplo el aviso de
     *  "sin canciones") para que ExoPlayer no intente abrir una URI vacía. */
    fun tracksDesde(ids: List<String>): List<com.estela.music.data.Track> =
        ids.mapNotNull { id -> pistas.firstOrNull { it.id == id } }
            .filter { it.uri.isNotBlank() }
            .map { p ->
                com.estela.music.data.Track(
                    p.id, p.titulo,
                    EstelaData.artistas.firstOrNull { it.id == p.artista }?.nombre ?: "Desconocido",
                    EstelaData.albumes.firstOrNull { it.id == p.album }?.titulo ?: "Desconocido",
                    p.dur * 1000L, android.net.Uri.parse(p.uri), p.album, p.carpeta,
                    (p.mb * 1024 * 1024).toLong()
                )
            }

    /**
     * Entrega la cola elegida al reproductor y sincroniza el estado de la UI.
     * [abrirPlayer] distingue "tocar una canción" (abre el reproductor) de
     * "dar play en el mini reproductor" (solo empieza a sonar).
     */
    fun cargarCola(
        ids: List<String>,
        desde: Int,
        aleatorio: Boolean,
        nuevoOrigen: String,
        abrirPlayer: Boolean
    ) {
        val elegida = ids.getOrNull(desde)
        val orden = ids.filter { id -> pistas.any { it.id == id && it.uri.isNotBlank() } }.distinct()
        if (orden.isEmpty()) {
            avisar("No hay canciones para reproducir")
            return
        }
        var base = orden
        var inicio = orden.indexOf(elegida).coerceAtLeast(0)
        if (aleatorio) {
            val mezcla = orden.shuffled().toMutableList()
            if (elegida != null && mezcla.remove(elegida)) mezcla.add(0, elegida)
            base = mezcla
            inicio = 0
            // Recordar el orden original permite desactivar "aleatorio"
            // devolviendo la fila a como estaba, no solo apagando el icono.
            ordenPrevio = orden
        } else {
            ordenPrevio = null
        }
        val tracks = tracksDesde(base)
        if (tracks.isEmpty()) {
            avisar("No hay canciones para reproducir")
            return
        }
        cola = base
        queueIndex = inicio.coerceIn(0, base.lastIndex)
        currentId = base[queueIndex]
        pos = 0f
        com.estela.music.playback.PlayerHolder.playList(tracks, queueIndex)
        com.estela.music.playback.MusicService.start(context)
        playing = true
        if (abrirPlayer) showPlayer = true
        origen = nuevoOrigen
        shuffle = aleatorio
        finAtendido = false
    }

    fun reproducirLista(ids: List<String>, desde: Int, aleatorio: Boolean, nuevoOrigen: String) {
        cargarCola(ids, desde, aleatorio, nuevoOrigen, abrirPlayer = true)
    }

    fun reproducirPista(p: Pista) {
        val contexto = pistasDeContexto()
        val ids = (contexto.map { it.id }.takeIf { p.id in it } ?: listOf(p.id))
        val desde = ids.indexOf(p.id).coerceAtLeast(0)
        val nuevoOrigen = collectionId?.let { nombreDe(it) } ?: "Tu biblioteca"
        reproducirLista(ids, desde, false, nuevoOrigen)
    }

    /** Play/pausa del mini reproductor, del reproductor y del panel. */
    fun alternarReproduccion() {
        if (com.estela.music.playback.PlayerHolder.hasMedia()) {
            if (com.estela.music.playback.PlayerHolder.isEnded()) {
                com.estela.music.playback.PlayerHolder.seekToIndex(0)
                com.estela.music.playback.PlayerHolder.resume()
                queueIndex = 0
                currentId = cola.firstOrNull() ?: currentId
                pos = 0f
                finAtendido = false
            } else {
                com.estela.music.playback.PlayerHolder.toggle()
            }
            playing = com.estela.music.playback.PlayerHolder.isPlaying()
            return
        }
        // Antes de entregar una cola a ExoPlayer, el play/pausa no hacía nada.
        // Si la fila existe, se usa; si no, al menos la canción mostrada.
        val ids = cola.ifEmpty { listOf(current.id) }
        val i = ids.indexOf(current.id).coerceAtLeast(0)
        cargarCola(ids, i, false, origen, abrirPlayer = false)
    }

    fun saltar(dir: Int, auto: Boolean = false) {
        if (!com.estela.music.playback.PlayerHolder.hasMedia()) {
            val ids = cola.ifEmpty { listOf(current.id) }
            val actual = ids.indexOf(current.id).coerceAtLeast(0)
            val destino = (actual + dir).coerceIn(0, ids.lastIndex.coerceAtLeast(0))
            cargarCola(ids, destino, false, origen, abrirPlayer = false)
            return
        }
        if (dir < 0 && pos > 3f) {
            pos = 0f
            com.estela.music.playback.PlayerHolder.seekTo(0)
            return
        }
        var i = com.estela.music.playback.PlayerHolder.currentIndex() + dir
        if (i >= cola.size) {
            when {
                // Repetir todo / repetir una: al final de la fila se vuelve al
                // principio (la repetición automática la gestiona ExoPlayer).
                repeatMode > 0 -> i = 0
                auto && autoSeguir -> {
                    val nuevas = visibles.filter { it.id !in cola }.shuffled().take(4).map { it.id }
                    if (nuevas.isNotEmpty()) {
                        // Añadir solo a la UI dejaba a ExoPlayer sin esas
                        // pistas: sonaba otra cosa o se paraba. Hay que
                        // insertarlas también en la cola real.
                        com.estela.music.playback.PlayerHolder.appendQueue(tracksDesde(nuevas))
                        cola = cola + nuevas
                        finAtendido = false
                    }
                    if (i >= cola.size) {
                        playing = false
                        pos = 0f
                        com.estela.music.playback.PlayerHolder.pause()
                        return
                    }
                }
                else -> {
                    playing = false
                    pos = 0f
                    com.estela.music.playback.PlayerHolder.pause()
                    return
                }
            }
        }
        if (i < 0) i = cola.size - 1
        if (cola.isEmpty()) return
        i = i.coerceIn(0, cola.lastIndex)
        com.estela.music.playback.PlayerHolder.seekToIndex(i)
        queueIndex = i
        currentId = cola.getOrElse(i) { currentId }
        pos = 0f
        playing = com.estela.music.playback.PlayerHolder.isPlaying()
        finAtendido = false
    }

    fun alternarAleatorio() {
        if (!shuffle) {
            ordenPrevio = cola
            val antes = cola.take(queueIndex + 1)
            val nueva = antes + cola.drop(queueIndex + 1).shuffled()
            cola = nueva
            queueIndex = antes.lastIndex.coerceAtLeast(0)
            shuffle = true
            if (com.estela.music.playback.PlayerHolder.hasMedia()) {
                com.estela.music.playback.PlayerHolder.replaceQueue(
                    tracksDesde(nueva),
                    queueIndex
                )
            }
        } else {
            shuffle = false
            val orden = ordenPrevio
            if (!orden.isNullOrEmpty()) {
                val actual = currentId
                cola = orden
                queueIndex = orden.indexOf(actual).coerceAtLeast(0)
                if (com.estela.music.playback.PlayerHolder.hasMedia()) {
                    com.estela.music.playback.PlayerHolder.replaceQueue(
                        tracksDesde(orden),
                        queueIndex
                    )
                }
            }
            ordenPrevio = null
        }
    }

    fun aLaFila(ids: List<String>) {
        val nuevas = ids.filter { id ->
            id !in cola && pistas.any { it.id == id && it.uri.isNotBlank() }
        }
        if (nuevas.isEmpty()) {
            avisar("Ya está en la fila")
            return
        }
        cola = cola + nuevas
        if (com.estela.music.playback.PlayerHolder.hasMedia()) {
            com.estela.music.playback.PlayerHolder.appendQueue(tracksDesde(nuevas))
        }
        // La fila cambió: el orden guardado para deshacer "aleatorio" ya no
        // representa lo que hay en pantalla.
        if (shuffle) ordenPrevio = null
        avisar(if (nuevas.size == 1) "Añadida al final de la fila" else "${nuevas.size} añadidas a la fila")
    }

    fun insertarSiguiente(id: String) {
        if (id == currentId) return
        if (pistas.none { it.id == id && it.uri.isNotBlank() }) return
        val nueva = cola.toMutableList()
        val anterior = nueva.indexOf(id)
        if (anterior >= 0) {
            nueva.removeAt(anterior)
            // Si quitamos una pista anterior a la actual, el índice de la
            // actual se desplaza una posición.
            if (anterior < queueIndex) queueIndex--
        }
        val destino = (queueIndex + 1).coerceAtMost(nueva.size)
        nueva.add(destino, id)
        cola = nueva
        if (queueIndex > nueva.lastIndex) queueIndex = nueva.lastIndex
        if (com.estela.music.playback.PlayerHolder.hasMedia()) {
            val track = tracksDesde(listOf(id)).firstOrNull()
            if (track != null) com.estela.music.playback.PlayerHolder.playNext(track)
        }
        if (shuffle) ordenPrevio = null
    }

    fun quitarDeCola(i: Int) {
        if (i < 0 || i >= cola.size || i == queueIndex) return
        val quitada = cola[i]
        val nueva = cola.toMutableList()
        nueva.removeAt(i)
        cola = nueva
        if (i < queueIndex) queueIndex--
        if (com.estela.music.playback.PlayerHolder.hasMedia()) {
            com.estela.music.playback.PlayerHolder.removeAt(i)
        }
        if (shuffle) ordenPrevio = null
        avisar("Quitada de la fila", "Deshacer") {
            if (quitada in cola) return@avisar
            val restaurada = cola.toMutableList()
            val destino = i.coerceIn(queueIndex + 1, restaurada.size)
            restaurada.add(destino, quitada)
            cola = restaurada
            if (com.estela.music.playback.PlayerHolder.hasMedia()) {
                val track = tracksDesde(listOf(quitada)).firstOrNull()
                if (track != null) {
                    com.estela.music.playback.PlayerHolder.insertAt(destino, track)
                }
            }
            if (shuffle) ordenPrevio = null
        }
    }

    fun moverEnCola(de: Int, a: Int) {
        if (de == a) return
        if (de !in cola.indices || a !in cola.indices) return
        if (de <= queueIndex || a <= queueIndex) return
        val nueva = cola.toMutableList()
        val movida = nueva.removeAt(de)
        nueva.add(a.coerceIn(queueIndex + 1, nueva.size), movida)
        cola = nueva
        if (com.estela.music.playback.PlayerHolder.hasMedia()) {
            com.estela.music.playback.PlayerHolder.move(de, a)
        }
        if (shuffle) ordenPrevio = null
    }

    fun limpiarCola() {
        // Vaciar la fila quita también la canción que está sonando: la fila
        // queda vacía de verdad, la reproducción se detiene y ExoPlayer deja
        // de tener una cola fantasma que pudiera seguir sonando.
        cola = emptyList()
        queueIndex = 0
        playing = false
        pos = 0f
        com.estela.music.playback.PlayerHolder.clearQueue()
        ordenPrevio = null
        finAtendido = true
        avisar("Fila vaciada")
    }

    fun quitarDeLista(listId: String, trackId: String) {
        val anterior = listas.firstOrNull { it.id == listId }?.pistas?.toList() ?: return
        actualizarLista(listId) { it.pistas.remove(trackId) }
        avisar("Quitada de la lista", "Deshacer") {
            actualizarLista(listId) { lista ->
                lista.pistas.clear()
                lista.pistas.addAll(anterior)
            }
        }
    }

    /**
     * Quita pistas de la biblioteca de la app una vez que el archivo ya no
     * existe (o se ha borrado desde el sistema). Mantiene sincronizados el
     * estado global, las listas, los favoritos y la cola real de ExoPlayer.
     */
    fun quitarDeBiblioteca(ids: List<String>) {
        if (ids.isEmpty()) return
        val idsSet = ids.toSet()
        val eraActual = currentId in idsSet
        val estabaSonando = playing

        pistas = pistas.filterNot { it.id in idsSet }.toMutableList()
        EstelaData.pistas.removeAll { it.id in idsSet }
        idsSet.forEach { id ->
            liked.remove(id)
            EstelaData.reproducciones.remove(id)
            EstelaData.trackSource.remove(id)
            EstelaData.fechaAgregada.remove(id)
            EstelaData.rutaReal.remove(id)
            EstelaPrefs.removeMetaOverride(context, id)
        }
        // Un álbum o artista sin pistas ya no debe aparecer en la biblioteca.
        EstelaData.albumes.removeAll { album -> pistas.none { it.album == album.id } }
        EstelaData.artistas.removeAll { artista -> pistas.none { it.artista == artista.id } }
        EstelaData.listas.forEach { it.pistas.removeAll(idsSet) }
        listas = listas.map { lista ->
            lista.copiar().also { copia -> copia.pistas.removeAll(idsSet) }
        }
        val carpetasPrevias = carpetas
        carpetas = LinkedHashMap<String, Boolean>().apply {
            carpetasPrevias.forEach { (nombre, activa) ->
                if (pistas.any { it.carpeta == nombre }) put(nombre, activa)
            }
        }
        EstelaPrefs.saveUserLists(context, listas.filter { it.id.startsWith("pl") })
        EstelaPrefs.saveLiked(context, liked.keys.toSet())
        guardarStats()

        val restante = cola.filterNot { it in idsSet }
        if (com.estela.music.playback.PlayerHolder.hasMedia()) {
            if (restante.isEmpty()) {
                com.estela.music.playback.PlayerHolder.clearQueue()
                playing = false
                pos = 0f
            } else {
                val sigueActual = !eraActual && currentId in restante
                val indiceActual = if (sigueActual) {
                    restante.indexOf(currentId)
                } else {
                    queueIndex.coerceIn(0, restante.lastIndex)
                }
                com.estela.music.playback.PlayerHolder.replaceQueue(
                    tracksDesde(restante),
                    indiceActual,
                    keepPosition = sigueActual
                )
                if (eraActual && estabaSonando) {
                    com.estela.music.playback.PlayerHolder.resume()
                }
                cola = restante
                queueIndex = indiceActual
                currentId = restante[indiceActual]
                pos = if (sigueActual) pos else 0f
                playing = com.estela.music.playback.PlayerHolder.isPlaying()
            }
        } else {
            cola = restante
        }
        if (cola.isEmpty()) {
            queueIndex = 0
            currentId = pistas.firstOrNull()?.id ?: ""
        } else if (currentId !in cola) {
            queueIndex = queueIndex.coerceIn(0, cola.lastIndex)
            currentId = cola[queueIndex]
        }
        ordenPrevio = null
        seleccion = emptySet()
        com.estela.music.data.CoverStore.clear()
        com.estela.music.data.ReplayGainStore.clear()
        avisar(if (ids.size == 1) "Archivo eliminado" else "${ids.size} archivos eliminados")
    }

    var pendingDelete by remember { mutableStateOf<List<String>>(emptyList()) }
    val borrarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val ids = pendingDelete
        pendingDelete = emptyList()
        if (result.resultCode == Activity.RESULT_OK && ids.isNotEmpty()) {
            quitarDeBiblioteca(ids)
        } else if (ids.isNotEmpty()) {
            avisar("No se borró ningún archivo")
        }
    }

    var pendingWrite by remember { mutableStateOf<List<WriteMeta>>(emptyList()) }
    val escribirLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val pendientes = pendingWrite
        pendingWrite = emptyList()
        if (result.resultCode == Activity.RESULT_OK && pendientes.isNotEmpty()) {
            var guardados = 0
            pendientes.forEach { w ->
                val ok = runCatching {
                    context.contentResolver.update(w.uri, w.values, null, null) > 0
                }.getOrDefault(false)
                if (ok) guardados++
            }
            avisar(
                if (guardados > 0) "Etiquetas guardadas también en el teléfono"
                else "No se pudieron escribir las etiquetas en el teléfono"
            )
        } else if (pendientes.isNotEmpty()) {
            avisar("Etiquetas guardadas solo en Estela")
        }
    }

    /**
     * Intenta escribir título/artista/álbum en la base de datos multimedia del
     * teléfono. En Android 11+ el sistema pide permiso una vez; en versiones
     * anteriores se actualiza directamente. Si el usuario rechaza, los cambios
     * siguen guardados dentro de Estela.
     */
    fun guardarEtiquetasEnTelefono(p: Pista, titulo: String, artista: String, album: String) {
        if (p.uri.isBlank()) return
        val uri = Uri.parse(p.uri)
        val values = android.content.ContentValues().apply {
            put(MediaStore.Audio.Media.TITLE, titulo)
            put(MediaStore.Audio.Media.ARTIST, artista)
            put(MediaStore.Audio.Media.ALBUM, album)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val solicitud = runCatching {
                MediaStore.createWriteRequest(context.contentResolver, listOf(uri))
            }.getOrNull()
            if (solicitud == null) {
                avisar("Se guardaron solo en Estela")
                return
            }
            pendingWrite = listOf(WriteMeta(uri, values))
            runCatching {
                escribirLauncher.launch(
                    IntentSenderRequest.Builder(solicitud.intentSender).build()
                )
            }.onFailure {
                pendingWrite = emptyList()
                avisar("Se guardaron solo en Estela")
            }
        } else {
            val ok = runCatching {
                context.contentResolver.update(uri, values, null, null) > 0
            }.getOrDefault(false)
            avisar(
                if (ok) "Etiquetas guardadas también en el teléfono"
                else "Etiquetas guardadas solo en Estela"
            )
        }
    }

    /**
     * Pide al sistema borrar los archivos reales. En Android 11+ se usa el
     * diálogo oficial de MediaStore (el usuario confirma y el sistema borra);
     * antes se intenta el borrado directo con el permiso de almacenamiento.
     */
    fun borrarDelTelefono(ids: List<String>) {
        val objetivos = pistas.filter { it.id in ids && it.uri.isNotBlank() }
        if (objetivos.isEmpty()) {
            avisar("No hay archivos para eliminar")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val uris = objetivos.map { Uri.parse(it.uri) }
            val solicitud = runCatching {
                MediaStore.createDeleteRequest(context.contentResolver, uris)
            }.getOrNull()
            if (solicitud == null) {
                avisar("El teléfono no permite borrar estos archivos")
                return
            }
            pendingDelete = objetivos.map { it.id }
            runCatching {
                borrarLauncher.launch(
                    IntentSenderRequest.Builder(solicitud.intentSender).build()
                )
            }.onFailure {
                pendingDelete = emptyList()
                avisar("No se pudo abrir el diálogo de borrado")
            }
        } else {
            val borrados = mutableListOf<String>()
            val fallidos = mutableListOf<String>()
            objetivos.forEach { p ->
                val ok = runCatching {
                    context.contentResolver.delete(Uri.parse(p.uri), null, null) > 0
                }.getOrDefault(false)
                if (ok) borrados.add(p.id) else fallidos.add(p.id)
            }
            if (borrados.isNotEmpty()) quitarDeBiblioteca(borrados)
            if (fallidos.isNotEmpty()) {
                avisar("No se pudieron borrar ${fallidos.size} archivo(s)")
            }
        }
    }

    fun confirmarEliminar(ids: List<String>) {
        confirm = ConfirmData(
            titulo = if (ids.size == 1) "¿Eliminar este archivo?" else "¿Eliminar ${ids.size} archivos?",
            texto = "Se borrará del teléfono.",
            ok = "Eliminar",
            peligro = true,
            alAceptar = { borrarDelTelefono(ids) }
        )
    }

    fun crearLista(nombre: String, portada: String?) {
        val id = "pl${System.currentTimeMillis()}"
        val tinte = EstelaData.albumes.firstOrNull { it.id == portada }?.tinte ?: "#7a4d9c"
        val nueva = Lista(id, nombre, "Lista creada por ti", tinte, addIds)
        listas = listas + nueva
        // Una lista vacía también debe sobrevivir al cierre de la app.
        EstelaPrefs.saveUserLists(context, listas.filter { it.id.startsWith("pl") })
        sheet = null
        if (addIds.isNotEmpty()) {
            avisar("Añadidas a «$nombre»")
            addIds = emptyList()
        } else {
            collectionId = id
        }
    }

    fun alternarSeleccion(id: String) {
        seleccion = if (id in seleccion) seleccion - id else seleccion + id
    }

    fun alTocar(p: Pista) {
        if (seleccion.isNotEmpty()) {
            alternarSeleccion(p.id)
        } else {
            vibrarSuave()
            reproducirPista(p)
        }
    }

    fun abrirColeccion(id: String) {
        collectionId = id
        showSettings = false
        showStats = false
        showPlayer = false
    }

    fun abrirMenuPista(p: Pista) {
        menuTrack = p
        sheet = "trackMenu"
    }

    fun abrirMenuColeccion() {
        if (collectionId != null) sheet = "collectionMenu"
    }

    fun compartirColeccion(id: String) {
        shareAlbum = coverDe(id)
        shareTitle = nombreDe(id)
        shareSubtitle = nCanciones(tracksDe(id).size)
        shareTarget = tracksDe(id).map { it.id }
        sheet = "share"
    }

    fun compartirPista(p: Pista) {
        shareAlbum = p.album
        shareTitle = p.titulo
        shareSubtitle = "${p.archivo}, ${p.mb} MB"
        shareTarget = listOf(p.id)
        sheet = "share"
    }

    fun compartirReal(destino: String? = null) {
        val uris = shareTarget.mapNotNull { tid ->
            pistas.firstOrNull { it.id == tid }
                ?.uri?.takeIf { it.isNotBlank() }
                ?.let { Uri.parse(it) }
        }
        if (uris.isEmpty()) {
            avisar("No hay archivo para compartir")
            return
        }
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "audio/*"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        // Algunos receptores modernos exigen ClipData para conceder el acceso
        // a los archivos compartidos.
        val clip = ClipData.newRawUri("audio", uris.first())
        uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        intent.clipData = clip

        val paquetes = when (destino) {
            "Quick Share" -> listOf(
                "com.samsung.android.quickshare",
                "com.samsung.android.aware.service",
                "com.google.android.gms"
            )
            "Bluetooth" -> listOf("com.android.bluetooth", "com.samsung.android.bluetooth")
            "Mensajes" -> listOf(
                "com.google.android.apps.messaging",
                "com.samsung.android.messaging",
                "com.android.mms"
            )
            "Correo" -> listOf(
                "com.google.android.gm",
                "com.samsung.android.email.provider",
                "com.android.email"
            )
            else -> emptyList()
        }
        var abierto = false
        for (pkg in paquetes) {
            // No se consulta resolveActivity: Android 11+ oculta paquetes no
            // declarados. Se intenta abrir y se pasa al siguiente si falla.
            val especifico = Intent(intent).setPackage(pkg)
            if (runCatching { context.startActivity(especifico) }.isSuccess) {
                abierto = true
                break
            }
        }
        if (!abierto) {
            runCatching { context.startActivity(Intent.createChooser(intent, "Compartir con")) }
                .onFailure { avisar("No se pudo compartir") }
        }
    }

    fun ponerTono(p: Pista) {
        if (!Settings.System.canWrite(context)) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            avisar("Permite modificar los ajustes y reintenta")
            return
        }
        runCatching {
            RingtoneManager.setActualDefaultRingtoneUri(
                context, RingtoneManager.TYPE_RINGTONE, Uri.parse(p.uri)
            )
            avisar("«${p.titulo}» será tu tono de llamada")
        }.onFailure { avisar("No se pudo asignar el tono") }
    }

    fun accionRapida(clave: String) {
        when (clave) {
            "flashlight_on" -> {
                val nuevo = !(rapidos["flashlight_on"] ?: false)
                if (SystemState.toggleLinterna(context, nuevo)) {
                    rapidos = rapidos + (clave to nuevo)
                } else {
                    avisar("Este teléfono no tiene linterna")
                }
            }
            else -> SystemState.abrirAjuste(context, clave)
        }
    }

    fun aplicarVolumen(v: Int) {
        volume = v
        val am = context.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        runCatching {
            val sys = (max * v / 100f).toInt().coerceIn(0, max)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, sys, 0)
            lastSystemLevel = sys
        }
    }

    fun elegirSalidaAudio(salida: SystemState.SalidaAudio?) {
        output = salida?.nombre ?: "Este teléfono"
        EstelaPrefs.setStr(context, "aj_output_key", salida?.key ?: "")
        EstelaPrefs.setStr(context, "aj_output_name", output)
        com.estela.music.playback.PlayerHolder.setPreferredAudioDevice(salida?.device)
    }
    fun rescanear() {
        scanTracks = visibles
        sheet = "scan"
        scope.launch {
            val nuevos = withContext(Dispatchers.IO) { MediaScanner.scan(context, ignorarCortos) }
            EstelaData.poblar(nuevos)
            // Las etiquetas editadas a mano viven en prefs, no en MediaStore:
            // hay que reaplicarlas también después de cada barrido.
            if (nuevos.isNotEmpty()) {
                EstelaPrefs.pruneMetaOverrides(context, nuevos.map { it.id }.toSet())
            }
            EstelaData.aplicarOverrides(EstelaPrefs.metaOverrides(context))
            com.estela.music.data.ReplayGainStore.clear()
            // Letras: primero las automáticas detectadas en disco, y encima las
            // que el usuario eligió a mano (tienen prioridad).
            val manual = EstelaPrefs.lyrics(context)
            val auto = withContext(Dispatchers.IO) { LyricsScanner.escanear(context, nuevos, forzar = true) }
            EstelaData.letras.clear()
            EstelaData.letras.putAll(auto)
            EstelaData.letras.putAll(manual)
            val base = EstelaData.listas.map { it.copiar() }
            val usuario = listas.filter { it.id.startsWith("pl") }
            listas = (base + usuario).map { original ->
                original.copiar().also { copia ->
                    if (copia.id == "fav") {
                        copia.pistas.clear()
                        copia.pistas.addAll(nuevos.filter { liked[it.id] == true }.map { it.id })
                    }
                }
            }
            pistas = EstelaData.pistas.toMutableList()
            val idsNuevos = nuevos.map { it.id }.toSet()
            val likesObsoletos = liked.keys.filter { it !in idsNuevos }
            if (likesObsoletos.isNotEmpty()) {
                likesObsoletos.forEach { liked.remove(it) }
                EstelaPrefs.saveLiked(context, liked.keys.toSet())
            }
            carpetas = linkedMapOf<String, Boolean>().apply {
                EstelaData.pistas.map { it.carpeta }.distinct().forEach { put(it, carpetas[it] != false) }
            }
            com.estela.music.data.CoverStore.clear()

            // La cola no debe quedar apuntando a pistas que ya no existen ni
            // seguir sonando con metadatos viejos. Se reconstruye solo la parte
            // válida, conservando el orden elegido por el usuario.
            val nuevasIds = pistas.map { it.id }.toSet()
            val colaValida = cola.filter { it in nuevasIds }
            if (com.estela.music.playback.PlayerHolder.hasMedia()) {
                if (colaValida.isEmpty()) {
                    val primera = pistas.firstOrNull()?.id
                    com.estela.music.playback.PlayerHolder.clearQueue()
                    playing = false
                    cola = listOfNotNull(primera)
                    queueIndex = 0
                    currentId = primera ?: ""
                } else {
                    val sigueActual = currentId in colaValida
                    val indice = if (sigueActual) colaValida.indexOf(currentId) else 0
                    com.estela.music.playback.PlayerHolder.replaceQueue(
                        tracksDesde(colaValida),
                        indice,
                        keepPosition = sigueActual
                    )
                    cola = colaValida
                    queueIndex = indice
                    currentId = colaValida[indice]
                    playing = com.estela.music.playback.PlayerHolder.isPlaying()
                }
            } else {
                if (colaValida.isEmpty()) {
                    currentId = pistas.firstOrNull()?.id ?: ""
                    cola = listOfNotNull(currentId)
                    queueIndex = 0
                } else {
                    cola = colaValida
                    if (currentId !in colaValida) currentId = colaValida.first()
                    queueIndex = colaValida.indexOf(currentId).coerceAtLeast(0)
                }
            }
            finAtendido = false
            avisar("Biblioteca actualizada: ${nCanciones(nuevos.size)}")
        }
    }

    // Acceso a todos los archivos: imprescindible para leer .lrc/.str en
    // Android 11+ (no son multimedia). Si falta, la app avisa y ofrece abrirlo.
    var accesoTodoLetras by remember { mutableStateOf(LyricsScanner.accesoTotal(context)) }
    val letrasPermisoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val ok = LyricsScanner.accesoTotal(context)
        accesoTodoLetras = ok
        if (ok) {
            rescanear()
            avisar("Letras automáticas activadas")
        } else {
            avisar("Sin acceso a todos los archivos no se pueden leer las letras")
        }
    }

    fun abrirAccesoLetras() {
        accesoTodoLetras = LyricsScanner.accesoTotal(context)
        if (accesoTodoLetras) {
            rescanear()
            return
        }
        if (Build.VERSION.SDK_INT < 30) {
            rescanear()
            return
        }
        val intentApp = Intent(
            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        val lanzado = runCatching { letrasPermisoLauncher.launch(intentApp) }.isSuccess
        if (!lanzado) {
            runCatching {
                letrasPermisoLauncher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }.onFailure { avisar("Abre Ajustes y permite el acceso a todos los archivos") }
        }
    }

    fun abrirAjustesNotificaciones() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val abierto = runCatching { context.startActivity(intent) }.isSuccess
        if (!abierto) {
            val detalles = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(detalles) }
                .onFailure { avisar("Abre los ajustes de Estela para controlar las notificaciones") }
        }
    }

    var ultimoContado by remember { mutableStateOf("") }
    var ticksGuardado by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        EstelaData.reproducciones.putAll(EstelaPrefs.plays(context))
        EstelaData.escuchaDiaria.putAll(EstelaPrefs.daily(context))
        EstelaData.letras.putAll(EstelaPrefs.lyrics(context))
        accesoTodoLetras = LyricsScanner.accesoTotal(context)
        if (!accesoTodoLetras && Build.VERSION.SDK_INT >= 30 && EstelaData.pistas.isNotEmpty()) {
            avisar(
                "Activa el acceso a todos los archivos para detectar las letras .lrc/.str",
                "Activar"
            ) { abrirAccesoLetras() }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(200)
            pos = (com.estela.music.playback.PlayerHolder.positionMs() / 1000f)
            var sonando = com.estela.music.playback.PlayerHolder.isPlaying()
            // "Seguir con el resto de tu música": ExoPlayer se detiene al
            // terminar la última pista. Antes la app se quedaba muda aunque
            // el interruptor estuviera activo; ahora se añaden pistas de la
            // biblioteca a la cola real y continúa.
            if (com.estela.music.playback.PlayerHolder.isEnded()) {
                if (!finAtendido) {
                    finAtendido = true
                    if (autoSeguir) {
                        val nuevas = visibles
                            .filter { it.id !in cola }
                            .shuffled()
                            .take(4)
                            .map { it.id }
                        if (nuevas.isNotEmpty()) {
                            val desde = cola.size
                            com.estela.music.playback.PlayerHolder.appendQueue(tracksDesde(nuevas))
                            cola = cola + nuevas
                            queueIndex = desde.coerceIn(0, cola.lastIndex)
                            currentId = nuevas.first()
                            com.estela.music.playback.PlayerHolder.seekToIndex(queueIndex)
                            com.estela.music.playback.PlayerHolder.resume()
                            sonando = true
                            pos = 0f
                        }
                    }
                }
            } else {
                finAtendido = false
            }
            playing = sonando
            // Sincronizar el volumen digital con el boton fisico: si el nivel del
            // sistema cambio por fuera (teclas de volumen), actualizar la UI.
            val amVol = context.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager
            val maxVol = amVol.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (maxVol > 0) {
                val sysVol = amVol.getStreamVolume(AudioManager.STREAM_MUSIC)
                if (sysVol != lastSystemLevel) {
                    volume = sysVol * 100 / maxVol
                    lastSystemLevel = sysVol
                }
            }
            val idx = com.estela.music.playback.PlayerHolder.currentIndex()
            if (idx in cola.indices) {
                if (idx != queueIndex) queueIndex = idx
                val id = cola.getOrElse(idx) { currentId }
                if (id != currentId) currentId = id
                if (sonando && id != ultimoContado) {
                    ultimoContado = id
                    EstelaData.reproducciones[id] = (EstelaData.reproducciones[id] ?: 0) + 1
                }
            }
            if (sonando) {
                val hoy = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                EstelaData.escuchaDiaria[hoy] = (EstelaData.escuchaDiaria[hoy] ?: 0L) + 200L
                ticksGuardado++
                if (ticksGuardado >= 50) {
                    ticksGuardado = 0
                    guardarStats()
                }
            }
        }
    }

    LaunchedEffect(speed) {
        com.estela.music.playback.PlayerHolder.setSpeed(speed)
        EstelaPrefs.setFloat(context, "aj_speed", speed)
    }
    LaunchedEffect(repeatMode) { com.estela.music.playback.PlayerHolder.setRepeatMode(repeatMode) }
    LaunchedEffect(autoSeguir) { EstelaPrefs.setBool(context, "auto_seguir", autoSeguir) }
    LaunchedEffect(continuo) { com.estela.music.playback.PlayerHolder.setGapless(continuo) }
    LaunchedEffect(nivelar) {
        EstelaPrefs.setBool(context, "aj_nivelar", nivelar)
        com.estela.music.playback.PlayerHolder.setNormalize(nivelar)
    }
    LaunchedEffect(fundido) {
        EstelaPrefs.setFloat(context, "aj_fundido", fundido)
        com.estela.music.playback.PlayerHolder.setFadeSeconds(fundido)
    }
    LaunchedEffect(Unit) {
        // Recupera la salida de audio elegida si el dispositivo sigue conectado.
        val key = EstelaPrefs.str(context, "aj_output_key", "")
        val salida = if (key.isBlank()) null else SystemState.buscarSalida(context, key)
        if (salida != null) {
            output = salida.nombre
            com.estela.music.playback.PlayerHolder.setPreferredAudioDevice(salida.device)
        } else {
            output = "Este teléfono"
            com.estela.music.playback.PlayerHolder.setPreferredAudioDevice(null)
        }
    }
    LaunchedEffect(bands, bass, eqPreset, playing) {
        EstelaPrefs.setStr(context, "aj_eq_preset", eqPreset)
        EstelaPrefs.setStr(context, "aj_eq_bands", bands.joinToString(","))
        EstelaPrefs.setBool(context, "aj_bass", bass)
        val session = com.estela.music.playback.PlayerHolder.audioSessionId()
        if (session > 0) PlaybackFx.apply(session, bands, bass)
    }
    LaunchedEffect(recientes) { EstelaPrefs.saveRecientes(context, recientes) }
    LaunchedEffect(carpetas) {
        EstelaPrefs.saveDisabledFolders(context, carpetas.filter { it.value == false }.keys.toSet())
    }
    LaunchedEffect(Unit) {
        val am = context.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max > 0) {
            val sys = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            volume = sys * 100 / max
            lastSystemLevel = sys
        }
    }
    LaunchedEffect(showShade) {
        if (showShade) {
            rapidos = mapOf(
                "wifi" to SystemState.wifiOn(context),
                "bluetooth" to SystemState.bluetoothOn(context),
                "do_not_disturb_on" to SystemState.dndOn(context),
                "flashlight_on" to (rapidos["flashlight_on"] == true)
            )
        }
    }
    if (desconectar) {
        DisposableEffect(Unit) {
            val receptor = object : android.content.BroadcastReceiver() {
                override fun onReceive(c: android.content.Context?, i: Intent?) {
                    com.estela.music.playback.PlayerHolder.pause()
                    playing = false
                }
            }
            context.registerReceiver(
                receptor,
                android.content.IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            )
            onDispose { runCatching { context.unregisterReceiver(receptor) } }
        }
    }

    LaunchedEffect(playing, timer) {
        val minutos = timer ?: return@LaunchedEffect
        if (!playing || minutos < 0) return@LaunchedEffect
        if (timerRestante <= 0 || timerRestante > minutos * 60) timerRestante = minutos * 60
        while (timerRestante > 0) {
            delay(1000)
            timerRestante--
        }
        timer = null
        com.estela.music.playback.PlayerHolder.pause()
        playing = false
        guardarStats()
        avisar("Temporizador terminado. Música en pausa.")
    }

    // Temporizador "Al terminar la canción" (timer = -1): pausa cuando la pista
    // actual termina de verdad. Antes solo comparaba el índice: si el usuario
    // saltaba de canción se pausaba (mal) y si la reproducción terminaba sola
    // en la última pista no pasaba nada.
    LaunchedEffect(timer) {
        if (timer != -1) return@LaunchedEffect
        var ultimoConteo = com.estela.music.playback.PlayerHolder.transitionCount()
        while (true) {
            delay(200)
            if (com.estela.music.playback.PlayerHolder.isEnded()) {
                timer = null
                playing = false
                guardarStats()
                avisar("Temporizador terminado. Música en pausa.")
                return@LaunchedEffect
            }
            val conteo = com.estela.music.playback.PlayerHolder.transitionCount()
            if (conteo != ultimoConteo) {
                ultimoConteo = conteo
                val motivo = com.estela.music.playback.PlayerHolder.lastTransitionReason()
                val terminoSola = motivo == androidx.media3.common.Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    motivo == androidx.media3.common.Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
                if (terminoSola) {
                    timer = null
                    com.estela.music.playback.PlayerHolder.pause()
                    playing = false
                    guardarStats()
                    avisar("Temporizador terminado. Música en pausa.")
                    return@LaunchedEffect
                }
            }
        }
    }

    LaunchedEffect(snackId) {
        if (snackId > 0) {
            delay(3400)
            snack = null
            snackAccion = null
        }
    }

    BackHandler(
        enabled = showShade || sheet != null || showWelcome || showPlayer ||
            collectionId != null || showSettings || showStats || seleccion.isNotEmpty()
    ) {
        when {
            showShade -> showShade = false
            sheet != null -> sheet = null
            showWelcome -> showWelcome = false
            showPlayer -> showPlayer = false
            collectionId != null -> collectionId = null
            showSettings -> showSettings = false
            showStats -> showStats = false
            seleccion.isNotEmpty() -> seleccion = emptySet()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Fondo)) {
        Scaffold(
            containerColor = Fondo,
            bottomBar = {
                if (seleccion.isNotEmpty()) {
                    SelectionBar(
                        count = seleccion.size,
                        onClose = { seleccion = emptySet() },
                        onSelectAll = { seleccion = pistasDeContexto().map { it.id }.toSet() },
                        onQueue = {
                            aLaFila(seleccion.toList())
                            seleccion = emptySet()
                        },
                        onList = {
                            addIds = seleccion.toList()
                            sheet = "addToList"
                        },
                        onLike = {
                            seleccion.forEach { liked[it] = true }
                            sincronizarFavoritas()
                            EstelaPrefs.saveLiked(context, liked.keys.toSet())
                            vibrarSuave()
                            avisar("Añadidas a tus favoritas")
                            seleccion = emptySet()
                        },
                        onDelete = { confirmarEliminar(seleccion.toList()) }
                    )
                } else {
                    Column {
                        MiniPlayer(
                            pista = current,
                            playing = playing,
                            progress = progreso,
                            liked = liked[current.id] == true,
                            onPlayPause = { alternarReproduccion() },
                            onNext = { saltar(1) },
                            onPrevious = { saltar(-1) },
                            onLike = { alternarLike(current.id) },
                            onOpen = {
                                if (pistas.isEmpty()) avisar("No hay canciones en el teléfono")
                                else showPlayer = true
                            }
                        )
                        NavigationBar(containerColor = Nav) {
                            NavItem("inicio", "Inicio", Icons.Filled.Home, tab) { tab = it }
                            NavItem("biblioteca", "Biblioteca", Icons.Filled.LibraryMusic, tab) { tab = it }
                            NavItem("carpetas", "Carpetas", Icons.Filled.Folder, tab) { tab = it }
                            NavItem("buscar", "Buscar", Icons.Filled.Search, tab) { tab = it }
                        }
                    }
                }
            }
        ) { padding ->
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    val orden = listOf("inicio", "biblioteca", "carpetas", "buscar")
                    val desde = orden.indexOf(initialState).let { if (it < 0) 0 else it }
                    val hasta = orden.indexOf(targetState).let { if (it < 0) 3 else it }
                    val dir = if (hasta >= desde) 1 else -1
                    (slideInHorizontally(tween(280)) { dir * it / 4 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(240)) { -dir * it / 4 } + fadeOut(tween(180)))
                },
                label = "tab"
            ) { destino ->
                when (destino) {
                    "inicio" -> HomeScreen(
                        modifier = Modifier.padding(padding),
                        pistas = visibles,
                        listas = listas,
                        current = current,
                        playing = playing,
                        liked = liked.keys.toSet(),
                        onLike = { alternarLike(it) },
                        onTrackClick = { alTocar(it) },
                        onTrackMenu = { abrirMenuPista(it) },
                        onOpenAlbum = { abrirColeccion(it) },
                        onOpenArtist = { abrirColeccion(it) },
                        onOpenList = { abrirColeccion(it) },
                        onOpenSettings = { showSettings = true },
                        onOpenStats = { showStats = true },
                        onOpenFilter = { f ->
                            filter = f
                            tab = "biblioteca"
                        },
                        onMixAll = {
                            reproducirLista(
                                visibles.map { it.id },
                                0,
                                true,
                                "Mezcla de tu música"
                            )
                        },
                        onScan = { rescanear() },
                        seleccion = seleccion,
                        onTrackLong = { alternarSeleccion(it.id) },
                        onAddToQueue = { aLaFila(listOf(it.id)) }
                    )
                    "biblioteca" -> LibraryScreen(
                        modifier = Modifier.padding(padding),
                        pistas = visibles,
                        listas = listas,
                        filter = filter,
                        onFilter = { filter = it },
                        grid = grid,
                        onToggleGrid = { grid = !grid },
                        criterio = criterio,
                        onOpenSort = { sheet = "sort" },
                        current = current,
                        playing = playing,
                        liked = liked.keys.toSet(),
                        onLike = { alternarLike(it) },
                        onTrackClick = { alTocar(it) },
                        onTrackMenu = { abrirMenuPista(it) },
                        onAlbumClick = { abrirColeccion(it) },
                        onArtistClick = { abrirColeccion(it) },
                        onListClick = { abrirColeccion(it) },
                        onNewList = {
                            addIds = emptyList()
                            sheet = "newList"
                        },
                        onOpenSearch = { tab = "buscar" },
                        onOpenSettings = { showSettings = true },
                        onShuffle = { lista ->
                            reproducirLista(lista.map { it.id }, 0, true, "Biblioteca")
                        },
                        onPlayAll = { lista ->
                            reproducirLista(lista.map { it.id }, 0, false, "Biblioteca")
                        },
                        seleccion = seleccion,
                        onTrackLong = { alternarSeleccion(it.id) },
                        onAddToQueue = { aLaFila(listOf(it.id)) }
                    )
                    "carpetas" -> FoldersScreen(
                        modifier = Modifier.padding(padding),
                        pistas = pistas,
                        carpetasActivas = carpetas,
                        onOpenFolder = { abrirColeccion("folder:$it") },
                        onRescan = { rescanear() },
                        onPickFolders = { sheet = "folders" },
                        onFolderMenu = { folderMenu = it },
                        onToggleFolder = { nombre ->
                            carpetas = LinkedHashMap(carpetas).also {
                                it[nombre] = !(carpetas[nombre] ?: true)
                            }
                        }
                    )
                    else -> SearchScreen(
                        modifier = Modifier.padding(padding),
                        pistas = visibles,
                        listas = listas,
                        current = current,
                        playing = playing,
                        liked = liked.keys.toSet(),
                        recientes = recientes,
                        query = searchQuery,
                        onQuery = { searchQuery = it },
                        onSearchSubmit = { q ->
                            val t = q.trim()
                            if (t.isNotBlank() && t !in recientes) {
                                recientes = (listOf(t) + recientes).distinct().take(6)
                            }
                        },
                        onLike = { alternarLike(it) },
                        onTrackClick = { alTocar(it) },
                        onTrackMenu = { abrirMenuPista(it) },
                        onOpenArtist = { abrirColeccion(it) },
                        onOpenAlbum = { abrirColeccion(it) },
                        onOpenList = { abrirColeccion(it) },
                        onOpenFolder = { abrirColeccion("folder:$it") },
                        onVoice = { sheet = "voice" },
                        seleccion = seleccion,
                        onTrackLong = { alternarSeleccion(it.id) },
                        onAddToQueue = { aLaFila(listOf(it.id)) }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = collectionId != null,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(340)) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(280)) + fadeOut(tween(140))
        ) {
            val cid = collectionId
            if (cid != null) {
                CollectionScreen(
                    id = cid,
                    onBack = { collectionId = null },
                    pistas = visibles,
                    listas = listas,
                    current = current,
                    playing = playing,
                    liked = liked.keys.toSet(),
                    onLike = { alternarLike(it) },
                    onTrackClick = { alTocar(it) },
                    onTrackMenu = { abrirMenuPista(it) },
                    onOpenArtist = { collectionId = it },
                    onOpenAlbum = { collectionId = it },
                    onPlayAll = { aleatorio ->
                        reproducirLista(
                            tracksDe(cid).map { it.id },
                            0,
                            aleatorio,
                            nombreDe(cid)
                        )
                    },
                    onAddQueue = { aLaFila(tracksDe(cid).map { it.id }) },
                    onShare = { compartirColeccion(cid) },
                    onMenu = { abrirMenuColeccion() },
                    onAddSongs = {
                        tab = "buscar"
                        collectionId = null
                    },
                    seleccion = seleccion,
                    onTrackLong = { alternarSeleccion(it.id) },
                    onAddToQueue = { aLaFila(listOf(it.id)) }
                )
            }
        }

        AnimatedVisibility(
            visible = showSettings,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(340)) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(280)) + fadeOut(tween(140))
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Fondo)) {
                SettingsScreen(
                    modifier = Modifier.fillMaxSize(),
                    onBack = { showSettings = false },
                    eqPreset = eqPreset,
                    speed = speed,
                    timer = timer,
                    carpetasActivas = carpetas,
                    cortos = ignorarCortos,
                    onCortos = { ignorarCortos = it; EstelaPrefs.setBool(context, "ignorar_cortos", it) },
                    desconectar = desconectar,
                    onDesconectar = { desconectar = it; EstelaPrefs.setBool(context, "desconectar", it) },
                    vibrar = vibrar,
                    onVibrar = { vibrar = it; EstelaPrefs.setBool(context, "vibrar", it) },
                    continuo = continuo,
                    onContinuo = { continuo = it; EstelaPrefs.setBool(context, "continuo", it) },
                    fundido = fundido,
                    onFundido = { fundido = it },
                    nivelar = nivelar,
                    onNivelar = { nivelar = it },
                    onOpenEqualizer = { sheet = "eq" },
                    onOpenSpeed = { sheet = "speed" },
                    onOpenTimer = { sheet = "timer" },
                    onOpenFolders = { sheet = "folders" },
                    onRescan = { rescanear() },
                    accesoTodoLetras = accesoTodoLetras,
                    onOpenLyricsAccess = { abrirAccesoLetras() },
                    onOpenWelcome = { showWelcome = true },
                    onOpenAbout = { showAbout = true },
                    onOpenNotificationSettings = { abrirAjustesNotificaciones() },
                    onOpenShade = { showShade = true },
                    onToggleFolder = { nombre ->
                        carpetas = LinkedHashMap(carpetas).also { it[nombre] = !(carpetas[nombre] ?: true) }
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = showStats,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(340)) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(280)) + fadeOut(tween(140))
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Fondo)) {
                StatsScreen(
                    onBack = { showStats = false },
                    pistas = visibles,
                    current = current,
                    playing = playing,
                    liked = liked.keys.toSet(),
                    onLike = { alternarLike(it) },
                    onTrackClick = { alTocar(it) },
                    onTrackMenu = { abrirMenuPista(it) },
                    seleccion = seleccion,
                    onTrackLong = { alternarSeleccion(it.id) }
                )
            }
        }

        AnimatedVisibility(
            visible = showPlayer,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(420)) + fadeIn(tween(200)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(320)) + fadeOut(tween(160))
        ) {
            PlayerScreen(
                pista = current,
                playing = playing,
                progress = progreso,
                liked = liked[current.id] == true,
                shuffle = shuffle,
                repeatMode = repeatMode,
                output = output,
                volumePct = volume,
                timer = timer,
                speed = speed,
                origin = origen,
                panel = panel,
                queue = cola.mapNotNull { id -> pistas.firstOrNull { it.id == id } },
                queueIndex = queueIndex,
                auto = autoSeguir,
                onClose = { showPlayer = false },
                onPlayPause = { alternarReproduccion() },
                onNext = { saltar(1) },
                onPrevious = { saltar(-1) },
                onLike = { alternarLike(current.id) },
                onToggleShuffle = { alternarAleatorio() },
                onCycleRepeat = { repeatMode = (repeatMode + 1) % 3 },
                onSeek = { val p = it.coerceIn(0f, 1f); pos = p * current.dur; com.estela.music.playback.PlayerHolder.seekTo((p * current.dur * 1000).toLong()) },
                onOpenPanel = { clave ->
                    when (clave) {
                        "menu" -> abrirMenuPista(current)
                        "temporizador" -> sheet = "timer"
                        "ecualizador" -> sheet = "eq"
                        "volume" -> sheet = "volume"
                        else -> panel = clave
                    }
                },
                onJumpQueue = { i ->
                    if (i in cola.indices) {
                        queueIndex = i
                        currentId = cola[i]
                        pos = 0f
                        // La fila y ExoPlayer ya están sincronizados: basta con
                        // saltar al índice elegido (antes se reconstruía toda la
                        // cola y se perdía la posición/estado).
                        if (com.estela.music.playback.PlayerHolder.hasMedia()) {
                            com.estela.music.playback.PlayerHolder.seekToIndex(i)
                        } else {
                            com.estela.music.playback.PlayerHolder.playList(tracksDesde(cola), i)
                        }
                        com.estela.music.playback.MusicService.start(context)
                        playing = true
                        finAtendido = false
                    }
                },
                onRemoveQueue = { quitarDeCola(it) },
                onClearQueue = { limpiarCola() },
                onToggleAuto = { autoSeguir = !autoSeguir },
                onMoveQueue = { de, a -> moverEnCola(de, a) },
                onPickLyrics = { elegirLetra(current) }
            )
        }

        val hoja = sheet
        if (hoja != null) {
            when (hoja) {
                "trackMenu" -> menuTrack?.let { p ->
                    val enLista = collectionId?.let { cid ->
                        listas.firstOrNull { it.id == cid && it.id != "fav" && p.id in it.pistas }
                    }
                    TrackMenuSheet(
                        pista = p,
                        liked = liked[p.id] == true,
                        onLike = { alternarLike(p.id) },
                        onPlayNext = {
                            insertarSiguiente(p.id)
                            sheet = null
                            avisar("A continuación: ${p.titulo}")
                        },
                        onAddQueue = {
                            aLaFila(listOf(p.id))
                            sheet = null
                        },
                        onAddToList = {
                            addIds = listOf(p.id)
                            sheet = "addToList"
                        },
                        onArtist = {
                            sheet = null
                            abrirColeccion(p.artista)
                        },
                        onAlbum = {
                            sheet = null
                            abrirColeccion(p.album)
                        },
                        onEdit = {
                            editTrack = p
                            sheet = null
                        },
                        onRingtone = {
                            sheet = null
                            ponerTono(p)
                        },
                        onShare = {
                            compartirPista(p)
                        },
                        onInfo = {
                            infoTrack = p
                            sheet = "info"
                        },
                        onRemoveFromList = if (enLista != null) {
                            {
                                quitarDeLista(enLista.id, p.id)
                                sheet = null
                            }
                        } else null,
                        onDelete = {
                            sheet = null
                            confirmarEliminar(listOf(p.id))
                        },
                        onDismiss = { sheet = null }
                    )
                }
                "collectionMenu" -> collectionId?.let { cid ->
                    val esAlbum = EstelaData.albumes.any { it.id == cid }
                    val esFija = cid == "fav" || cid.startsWith("folder:")
                    val listaCtx = listas.firstOrNull { it.id == cid }
                    CollectionMenuSheet(
                        albumId = coverDe(cid),
                        title = nombreDe(cid),
                        subtitle = if (cid.startsWith("folder:")) "Carpeta" else nCanciones(tracksDe(cid).size),
                        isAlbum = esAlbum,
                        isFija = esFija,
                        onPlay = {
                            reproducirLista(tracksDe(cid).map { it.id }, 0, false, nombreDe(cid))
                            sheet = null
                        },
                        onAddQueue = {
                            aLaFila(tracksDe(cid).map { it.id })
                            sheet = null
                        },
                        onShare = { compartirColeccion(cid) },
                        onArtist = if (esAlbum) {
                            {
                                sheet = null
                                abrirColeccion(EstelaData.albumes.first { it.id == cid }.artista)
                            }
                        } else null,
                        onRename = if (!esAlbum && !esFija && listaCtx != null) {
                            { sheet = "renameList" }
                        } else null,
                        onDelete = if (!esAlbum && !esFija && listaCtx != null) {
                            {
                                sheet = null
                                confirm = ConfirmData(
                                    titulo = "¿Eliminar «${listaCtx.titulo}»?",
                                    texto = "La lista se borra, las canciones se quedan.",
                                    ok = "Eliminar",
                                    peligro = true,
                                    alAceptar = {
                                        listas = listas.filterNot { it.id == cid }
                                        EstelaPrefs.saveUserLists(
                                            context,
                                            listas.filter { it.id.startsWith("pl") }
                                        )
                                        collectionId = null
                                        avisar("Lista eliminada")
                                    }
                                )
                            }
                        } else null,
                        onDismiss = { sheet = null }
                    )
                }
                "addToList" -> AddToListSheet(
                    lists = listas,
                    ids = addIds,
                    onNewList = {
                        sheet = "newList"
                    },
                    onAdd = { listId ->
                        actualizarLista(listId) { lista ->
                            addIds.forEach { if (it !in lista.pistas) lista.pistas.add(it) }
                        }
                        avisar("Añadidas a la lista")
                        addIds = emptyList()
                        sheet = null
                    },
                    onDismiss = {
                        sheet = null
                        addIds = emptyList()
                    }
                )
                "newList" -> NewListSheet(
                    onCreate = { nombre, portada -> crearLista(nombre, portada) },
                    onDismiss = {
                        sheet = null
                        addIds = emptyList()
                    }
                )
                "renameList" -> collectionId?.let { cid ->
                    val listaCtx = listas.firstOrNull { it.id == cid }
                    if (listaCtx != null) {
                        NameSheet(
                            title = "Cambiar nombre",
                            initial = listaCtx.titulo,
                            action = "Guardar",
                            onConfirm = { nuevo ->
                                actualizarLista(cid) { it.titulo = nuevo }
                                sheet = null
                                avisar("Lista renombrada")
                            },
                            onDismiss = { sheet = null }
                        )
                    }
                }
                "eq" -> EqualizerSheet(
                    bands = bands,
                    preset = eqPreset,
                    bass = bass,
                    onBand = { i, valor ->
                        bands = bands.toMutableList().also { it[i] = valor }
                        eqPreset = "Personalizado"
                    },
                    onPreset = { nombre ->
                        eqPreset = nombre
                        EQ_PRESETS[nombre]?.let { bands = it }
                    },
                    onBass = { bass = !bass },
                    onDismiss = { sheet = null }
                )
                "devices" -> DevicesSheet(
                    output = output,
                    volume = volume,
                    onOutput = { elegirSalidaAudio(it) },
                    onVolume = { aplicarVolumen(it) },
                    onDismiss = { sheet = null }
                )
                "volume" -> DevicesSheet(
                    output = output,
                    volume = volume,
                    onOutput = { elegirSalidaAudio(it) },
                    onVolume = { aplicarVolumen(it) },
                    onDismiss = { sheet = null }
                )
                "timer" -> TimerSheet(
                    current = timer,
                    onSet = { valor ->
                        timer = valor
                        if (valor != null && valor > 0) timerRestante = valor * 60
                        sheet = null
                        avisar(
                            when (valor) {
                                null -> "Temporizador desactivado"
                                -1 -> "Se pausará al terminar la canción"
                                else -> "Temporizador: $valor minutos"
                            }
                        )
                    },
                    onDismiss = { sheet = null }
                )
                "sort" -> SortSheet(
                    current = criterio,
                    onPick = {
                        criterio = it
                        sheet = null
                    },
                    onDismiss = { sheet = null }
                )
                "speed" -> SpeedSheet(
                    current = speed,
                    onPick = {
                        speed = it
                        sheet = null
                    },
                    onDismiss = { sheet = null }
                )
                "share" -> ShareSheet(
                    albumId = shareAlbum,
                    title = shareTitle,
                    subtitle = shareSubtitle,
                    onSend = { destino ->
                        sheet = null
                        compartirReal(destino)
                    },
                    onDismiss = { sheet = null }
                )
                "info" -> infoTrack?.let { p ->
                    InfoSheet(pista = p, onDismiss = { sheet = null })
                }
                "scan" -> ScanSheet(
                    tracks = scanTracks.ifEmpty { visibles },
                    onDone = { sheet = null }
                )
                "voice" -> VoiceSheet(
                    onResult = { texto ->
                        sheet = null
                        searchQuery = texto
                        recientes = (listOf(texto) + recientes).distinct().take(6)
                        tab = "buscar"
                        avisar("Buscando «$texto»")
                    },
                    onDismiss = { sheet = null }
                )
                "folders" -> FoldersSheet(
                    carpetas = carpetas,
                    onToggle = { nombre ->
                        carpetas = LinkedHashMap(carpetas).also { it[nombre] = !(carpetas[nombre] ?: true) }
                    },
                    onDismiss = { sheet = null }
                )
            }
        }

        folderMenu?.let { carpeta ->
            FolderSheet(
                carpeta = carpeta,
                activa = carpetas[carpeta] != false,
                onToggle = {
                    carpetas = LinkedHashMap(carpetas).also {
                        it[carpeta] = !(carpetas[carpeta] ?: true)
                    }
                },
                onOpen = {
                    folderMenu = null
                    abrirColeccion("folder:$carpeta")
                },
                onDismiss = { folderMenu = null }
            )
        }

        editTrack?.let { p ->
            val artistaActual = EstelaData.artistas.firstOrNull { it.id == p.artista }?.nombre ?: ""
            val albumActual = EstelaData.albumes.firstOrNull { it.id == p.album }?.titulo ?: ""
            EditTagDialog(
                pista = p,
                artistaInicial = artistaActual,
                albumInicial = albumActual,
                onSave = { titulo, artista, album ->
                    val cambio = MetaOverride(
                        titulo = titulo,
                        artista = artista,
                        album = album
                    )
                    EstelaPrefs.saveMetaOverride(context, p.id, cambio)
                    EstelaData.aplicarOverrides(mapOf(p.id to cambio))
                    pistas = EstelaData.pistas.toMutableList()
                    // Actualiza la notificación y los metadatos de la cola real
                    // sin cortar la reproducción.
                    if (com.estela.music.playback.PlayerHolder.hasMedia()) {
                        com.estela.music.playback.PlayerHolder.replaceQueue(
                            tracksDesde(cola),
                            queueIndex,
                            keepPosition = true
                        )
                    }
                    if (collectionId != null) {
                        val cid = collectionId!!
                        val sigue = cid.startsWith("folder:") ||
                            EstelaData.albumes.any { it.id == cid } ||
                            EstelaData.artistas.any { it.id == cid } ||
                            listas.any { it.id == cid }
                        if (!sigue) collectionId = null
                    }
                    guardarEtiquetasEnTelefono(p, titulo, artista, album)
                    editTrack = null
                    avisar("Etiquetas guardadas en Estela")
                },
                onDismiss = { editTrack = null }
            )
        }

        confirm?.let { datos ->
            ConfirmDialog(
                datos = datos,
                onDismiss = { confirm = null }
            )
        }

        if (showAbout) {
            AboutDialog(onDismiss = { showAbout = false })
        }

        AnimatedVisibility(
            visible = showWelcome,
            enter = fadeIn(tween(320)),
            exit = fadeOut(tween(220))
        ) {
            WelcomeScreen(
                pistas = visibles,
                carpetas = carpetas,
                onToggleFolder = { nombre ->
                    carpetas = LinkedHashMap(carpetas).also { it[nombre] = !(carpetas[nombre] ?: true) }
                },
                onFinish = {
                    showWelcome = false
                    EstelaPrefs.setBool(context, "ver_bienvenida", false)
                }
            )
        }

        AnimatedVisibility(
            visible = showShade,
            enter = slideInVertically(initialOffsetY = { -it }, animationSpec = tween(320)) + fadeIn(tween(160)),
            exit = slideOutVertically(targetOffsetY = { -it }, animationSpec = tween(280)) + fadeOut(tween(140))
        ) {
            NotificationShade(
                pista = current,
                playing = playing,
                progress = progreso,
                liked = liked[current.id] == true,
                shuffle = shuffle,
                totalCanciones = visibles.size,
                rapidos = rapidos,
                onQuick = { clave -> accionRapida(clave) },
                onPlayPause = { alternarReproduccion() },
                onNext = { saltar(1) },
                onPrevious = { saltar(-1) },
                onLike = { alternarLike(current.id) },
                onShuffle = { alternarAleatorio() },
                onSeek = { val p = it.coerceIn(0f, 1f); pos = p * current.dur; com.estela.music.playback.PlayerHolder.seekTo((p * current.dur * 1000).toLong()) },
                onOpenLibrary = {
                    showShade = false
                    showPlayer = false
                    tab = "carpetas"
                },
                onClose = { showShade = false }
            )
        }

        AnimatedVisibility(
            visible = snack != null,
            enter = fadeIn(tween(200)) + slideInVertically(initialOffsetY = { it / 2 }, animationSpec = tween(240)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = if (showPlayer || sheet != null || showWelcome || showShade) 30.dp
                    else if (seleccion.isNotEmpty()) 150.dp
                    else 166.dp,
                    start = 14.dp,
                    end = 14.dp
                )
        ) {
            SnackRow(
                texto = snack ?: "",
                accion = snackAccion,
                onDismiss = {
                    snack = null
                    snackAccion = null
                }
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NavItem(
    key: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    actual: String,
    onPick: (String) -> Unit
) {
    NavigationBarItem(
        selected = actual == key,
        onClick = { onPick(key) },
        icon = { Icon(icon, contentDescription = label) },
        label = { Text(label) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = if (ThemeState.isLight.value) Color(0xFF1D1228) else SobreLuz,
            selectedTextColor = SelectedColor,
            indicatorColor = SelectedColor,
            unselectedIconColor = Texto2,
            unselectedTextColor = Texto2
        )
    )
}

@Composable
private fun SelectionBar(
    count: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onQueue: () -> Unit,
    onList: () -> Unit,
    onLike: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(Sup2)
            .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Cancelar selección", tint = Texto)
            }
            Text(
                if (count == 1) "1 seleccionada" else "$count seleccionadas",
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.Bold,
                color = Texto
            )
            IconButton(onClick = onSelectAll) {
                Icon(Icons.Filled.SelectAll, contentDescription = "Seleccionar todo", tint = Texto2)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            SelectionAction("A la fila", Icons.Filled.AddToQueue, onQueue)
            SelectionAction("A una lista", Icons.Filled.PlaylistAdd, onList)
            SelectionAction("Me gusta", Icons.Filled.Favorite, onLike)
            SelectionAction("Eliminar", Icons.Filled.Delete, onDelete)
        }
    }
}

@Composable
private fun SelectionAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = Luz, modifier = Modifier.size(23.dp))
        Text(
            label,
            modifier = Modifier.padding(top = 3.dp),
            color = Texto,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SnackRow(texto: String, accion: Pair<String, () -> Unit>?, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Texto)
            .padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            texto,
            modifier = Modifier.weight(1f),
            color = Fondo,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (accion != null) {
            Text(
                accion.first,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        accion.second()
                        onDismiss()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                color = Fondo,
                fontWeight = FontWeight.ExtraBold
            )
        } else {
            Spacer(Modifier.width(6.dp))
        }
    }
}

@Composable
private fun ConfirmDialog(datos: ConfirmData, onDismiss: () -> Unit) {
    val entrada = remember { Animatable(0f) }
    LaunchedEffect(Unit) { entrada.animateTo(1f, tween(240)) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = .68f * entrada.value))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(28.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val e = .88f + .12f * entrada.value
                    scaleX = e
                    scaleY = e
                    alpha = entrada.value
                }
                .clip(RoundedCornerShape(30.dp))
                .background(Sup2)
                .clickable { }
                .padding(24.dp)
        ) {
            Text(
                datos.titulo,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Texto
            )
            Text(
                datos.texto,
                modifier = Modifier.padding(top = 10.dp),
                color = Texto2
            )
            Row(
                modifier = Modifier.padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 18.dp, vertical = 11.dp)
                ) {
                    Text("Cancelar", color = Luz, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (datos.peligro) Color(0xFFFF96A4) else Luz)
                        .clickable {
                            datos.alAceptar()
                            onDismiss()
                        }
                        .padding(horizontal = 20.dp, vertical = 11.dp)
                ) {
                    Text(
                        datos.ok,
                        color = if (datos.peligro) Color(0xFF3A1420) else SobreLuz,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun EditTagDialog(
    pista: Pista,
    artistaInicial: String,
    albumInicial: String,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var titulo by remember(pista.id) { mutableStateOf(pista.titulo) }
    var artista by remember(pista.id) { mutableStateOf(artistaInicial) }
    var album by remember(pista.id) { mutableStateOf(albumInicial) }
    val entrada = remember { Animatable(0f) }
    LaunchedEffect(Unit) { entrada.animateTo(1f, tween(240)) }
    val valido = titulo.isNotBlank() && artista.isNotBlank() && album.isNotBlank()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = .68f * entrada.value))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val e = .88f + .12f * entrada.value
                    scaleX = e
                    scaleY = e
                    alpha = entrada.value
                }
                .clip(RoundedCornerShape(30.dp))
                .background(Sup2)
                .clickable { }
                .padding(22.dp)
        ) {
            Text(
                "Editar etiquetas",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Texto
            )
            Text(
                "Se guardan en Estela y se intenta escribir en la biblioteca del teléfono.",
                color = Texto2,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 4.dp)
            )
            CampoEtiqueta("Título", titulo) { if (it.length <= 60) titulo = it }
            CampoEtiqueta("Artista", artista) { if (it.length <= 60) artista = it }
            CampoEtiqueta("Álbum", album) { if (it.length <= 60) album = it }
            Row(
                modifier = Modifier.padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 18.dp, vertical = 11.dp)
                ) {
                    Text("Cancelar", color = Luz, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (valido) Luz else Sup)
                        .clickable(enabled = valido) {
                            onSave(titulo.trim(), artista.trim(), album.trim())
                        }
                        .padding(horizontal = 20.dp, vertical = 11.dp)
                ) {
                    Text(
                        "Guardar",
                        color = if (valido) SobreLuz else Texto2,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CampoEtiqueta(
    etiqueta: String,
    valor: String,
    onChange: (String) -> Unit
) {
    Column(modifier = Modifier.padding(top = 12.dp)) {
        Text(etiqueta, color = Texto2, style = MaterialTheme.typography.labelSmall)
        Row(
            modifier = Modifier
                .padding(top = 5.dp)
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Fondo)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = valor,
                onValueChange = onChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = TextStyle(color = Texto, fontSize = MaterialTheme.typography.bodyMedium.fontSize),
                cursorBrush = SolidColor(Luz)
            )
        }
    }
}
