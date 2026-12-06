package com.estela.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estela.music.data.EstelaData
import com.estela.music.model.Lista
import com.estela.music.model.Pista
import com.estela.music.ui.components.AlbumArt
import com.estela.music.ui.components.ArtistArt
import com.estela.music.ui.components.TrackRow
import com.estela.music.ui.components.nCanciones
import com.estela.music.ui.components.nResultados
import com.estela.music.ui.components.tapScale
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.SobreLuz
import com.estela.music.ui.theme.Sup
import com.estela.music.ui.theme.Sup2
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2
import java.text.Normalizer

// Compilada una sola vez: normalizar() se llama muchísimo al buscar.
private val RE_ACENTOS = Regex("\\p{M}+")

private fun normalizar(texto: String): String =
    Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD)
        .replace(RE_ACENTOS, "")

@Composable
fun SearchScreen(
    modifier: Modifier = Modifier,
    pistas: List<Pista>,
    listas: List<Lista>,
    current: Pista,
    playing: Boolean,
    liked: Set<String>,
    recientes: List<String>,
    query: String,
    onQuery: (String) -> Unit,
    onSearchSubmit: (String) -> Unit = {},
    onLike: (String) -> Unit,
    onTrackClick: (Pista) -> Unit,
    onTrackMenu: (Pista) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenList: (String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onVoice: () -> Unit,
    seleccion: Set<String> = emptySet(),
    onTrackLong: (Pista) -> Unit = {},
    onAddToQueue: (Pista) -> Unit = {}
) {
    var tipo by remember { mutableStateOf("Todo") }
    val q = normalizar(query.trim())
    val tipos = listOf("Todo", "Canciones", "Artistas", "Álbumes", "Listas", "Carpetas")

    // "Explorar" es el estado inicial. En cuanto eliges una categoría (aunque
    // no hayas escrito nada) o escribes una búsqueda, se muestran resultados.
    val explorando = q.isEmpty() && tipo == "Todo"

    val filtrarPistas: (Pista) -> Boolean = { p ->
        normalizar(p.titulo).contains(q) || normalizar(p.archivo).contains(q) ||
            normalizar(p.carpeta).contains(q) ||
            normalizar(EstelaData.artistas.firstOrNull { a -> a.id == p.artista }?.nombre ?: "").contains(q) ||
            normalizar(EstelaData.albumes.firstOrNull { a -> a.id == p.album }?.titulo ?: "").contains(q)
    }
    // Con la búsqueda vacía y una categoría elegida se listan TODOS los
    // elementos de esa categoría (así las tarjetas "Explorar" funcionan).
    val pistasHit = when {
        q.isNotEmpty() -> pistas.filter(filtrarPistas)
        tipo == "Canciones" -> pistas
        else -> emptyList()
    }
    val artistasHit = when {
        q.isNotEmpty() -> EstelaData.artistas.filter { normalizar(it.nombre).contains(q) }
        tipo == "Artistas" -> EstelaData.artistas
        else -> emptyList()
    }
    val albumesHit = when {
        q.isNotEmpty() -> EstelaData.albumes.filter {
            normalizar(it.titulo).contains(q) ||
                normalizar(EstelaData.artistas.firstOrNull { a -> a.id == it.artista }?.nombre ?: "").contains(q)
        }
        tipo == "Álbumes" -> EstelaData.albumes
        else -> emptyList()
    }
    val listasHit = when {
        q.isNotEmpty() -> listas.filter { normalizar(it.titulo).contains(q) || normalizar(it.desc).contains(q) }
        tipo == "Listas" -> listas
        else -> emptyList()
    }
    val carpetasTodas = pistas.map { it.carpeta }.distinct()
    val carpetasHit = when {
        q.isNotEmpty() -> carpetasTodas.filter { normalizar(it).contains(q) }
        tipo == "Carpetas" -> carpetasTodas
        else -> emptyList()
    }
    val total = pistasHit.size + artistasHit.size + albumesHit.size + listasHit.size + carpetasHit.size

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(bottom = 30.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Buscar", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("Título, artista, álbum, lista o carpeta", color = Texto2, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Sup)
                    .padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = Texto2)
                Box(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    if (query.isEmpty()) {
                        Text("¿Qué quieres escuchar?", color = Texto2)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQuery,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchSubmit(query) }),
                        textStyle = TextStyle(color = Texto, fontSize = MaterialTheme.typography.bodyMedium.fontSize),
                        cursorBrush = SolidColor(Luz)
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQuery("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Borrar búsqueda", tint = Texto2)
                    }
                }
                IconButton(onClick = onVoice) {
                    Icon(Icons.Filled.Mic, contentDescription = "Buscar con la voz", tint = if (query.isEmpty()) Texto2 else Luz)
                }
            }
        }

        if (explorando) {
            item {
                Text(
                    "Búsquedas recientes",
                    modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            if (recientes.isEmpty()) {
                // Antes quedaba un hueco vacío bajo el título (punto 11).
                item {
                    Text(
                        "Aún no hay búsquedas. Escribe algo arriba para empezar.",
                        modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 4.dp),
                        color = Texto2,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(recientes, key = { it }) { texto ->
                            Box(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Sup2)
                                    .clickable { onQuery(texto) }
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(texto, color = Texto, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    "Explorar",
                    modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BrowseCard("Canciones", "${pistas.size}", Icons.Filled.Search, Modifier.weight(1f)) { tipo = "Canciones" }
                        BrowseCard("Álbumes", "${EstelaData.albumes.size}", Icons.Filled.Album, Modifier.weight(1f)) { tipo = "Álbumes" }
                    }
                    Row(modifier = Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BrowseCard("Artistas", "${EstelaData.artistas.size}", Icons.Filled.Person, Modifier.weight(1f)) { tipo = "Artistas" }
                        BrowseCard("Listas", "${listas.size}", Icons.Filled.PlaylistPlay, Modifier.weight(1f)) { tipo = "Listas" }
                    }
                    Row(modifier = Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BrowseCard("Carpetas", "${pistas.map { it.carpeta }.distinct().size}", Icons.Filled.Folder, Modifier.weight(1f)) { tipo = "Carpetas" }
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomEnd = 28.dp, bottomStart = 8.dp))
                            .background(Sup2),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = Luz, modifier = Modifier.size(34.dp))
                    }
                    Text(
                        "Busca en tu teléfono",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    Text(
                        "Encuentra por título, artista, álbum, carpeta o nombre de archivo.",
                        color = Texto2,
                        modifier = Modifier.padding(top = 4.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tipos, key = { it }) { t ->
                        val on = tipo == t
                        Box(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(if (on) 19.dp else 12.dp))
                                .background(if (on) Luz else Sup2)
                                .clickable { tipo = t }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(t, color = if (on) SobreLuz else Texto, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            item {
                Text(
                    when {
                        q.isEmpty() -> "$total en tu biblioteca"
                        total == 0 -> "Nada para «$query»"
                        else -> "${nResultados(total)} para «$query»"
                    },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    color = Texto2,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            if (total == 0) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (q.isEmpty()) "No hay nada en esta categoría" else "Prueba con otra palabra", color = Texto2)
                    }
                }
            }
            item {
                AnimatedContent(
                    targetState = tipo + q,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
                    label = "busqueda"
                ) {
                    Column {
                        if (tipo == "Todo" || tipo == "Canciones") {
                            if (pistasHit.isNotEmpty()) {
                                SectionLabel("Canciones", pistasHit.size)
                                pistasHit.forEach { p ->
                                    TrackRow(
                                        pista = p,
                                        isCurrent = p.id == current.id,
                                        playing = playing,
                                        liked = liked.contains(p.id),
                                        onLike = { onLike(p.id) },
                                        onMenu = { onTrackMenu(p) },
                                        onSwipeAdd = { onAddToQueue(p) },
                                        selected = seleccion.contains(p.id),
                                        onLongClick = { onTrackLong(p) },
                                        onClick = { onTrackClick(p) }
                                    )
                                }
                            }
                        }
                        if (tipo == "Todo" || tipo == "Artistas") {
                            if (artistasHit.isNotEmpty()) {
                                SectionLabel("Artistas", artistasHit.size)
                                artistasHit.forEach { a ->
                                    ResultRow(
                                        title = a.nombre,
                                        subtitle = nCanciones(pistas.count { it.artista == a.id }),
                                        onClick = { onOpenArtist(a.id) }
                                    ) { ArtistArt(a.id, Modifier.size(50.dp)) }
                                }
                            }
                        }
                        if (tipo == "Todo" || tipo == "Álbumes") {
                            if (albumesHit.isNotEmpty()) {
                                SectionLabel("Álbumes", albumesHit.size)
                                albumesHit.forEach { a ->
                                    ResultRow(
                                        title = a.titulo,
                                        subtitle = buildString {
                                            val nombreArtista = EstelaData.artistas.firstOrNull { it.id == a.artista }?.nombre
                                            if (nombreArtista.isNullOrBlank()) append("Álbum sin metadatos")
                                            else append(nombreArtista)
                                            if (a.anio > 0) append(", ${a.anio}")
                                        },
                                        onClick = { onOpenAlbum(a.id) }
                                    ) { AlbumArt(a.id, Modifier.size(50.dp), corner = 13.dp) }
                                }
                            }
                        }
                        if (tipo == "Todo" || tipo == "Listas") {
                            if (listasHit.isNotEmpty()) {
                                SectionLabel("Listas", listasHit.size)
                                listasHit.forEach { l ->
                                    ResultRow(
                                        title = l.titulo,
                                        subtitle = nCanciones(l.pistas.size),
                                        onClick = { onOpenList(l.id) }
                                    ) {
                                        AlbumArt(
                                            pistas.firstOrNull { it.id in l.pistas }?.album,
                                            Modifier.size(50.dp),
                                            corner = 13.dp
                                        )
                                    }
                                }
                            }
                        }
                        if (tipo == "Todo" || tipo == "Carpetas") {
                            if (carpetasHit.isNotEmpty()) {
                                SectionLabel("Carpetas", carpetasHit.size)
                                carpetasHit.forEach { c ->
                                    ResultRow(
                                        title = c,
                                        subtitle = "${pistas.count { it.carpeta == c }} canciones",
                                        onClick = { onOpenFolder(c) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(Sup2),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Folder, contentDescription = null, tint = Luz)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text("$count", color = Texto2, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ResultRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    art: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        art()
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Texto2, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun BrowseCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Sup)
            .tapScale(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Luz.copy(alpha = .14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Luz, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.padding(start = 10.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(subtitle, color = Texto2, style = MaterialTheme.typography.labelSmall)
        }
    }
}


