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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estela.music.data.EstelaData
import com.estela.music.model.Lista
import com.estela.music.model.Pista
import com.estela.music.ui.components.AlbumArt
import com.estela.music.ui.components.ArtistArt
import com.estela.music.ui.components.OrbitBorder
import com.estela.music.ui.components.TrackRow
import com.estela.music.ui.components.nAlbumes
import com.estela.music.ui.components.nCanciones
import com.estela.music.ui.components.tapScale
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.SobreLuz
import com.estela.music.ui.theme.Sup2
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    modifier: Modifier = Modifier,
    pistas: List<Pista>,
    listas: List<Lista>,
    filter: String,
    onFilter: (String) -> Unit,
    grid: Boolean,
    onToggleGrid: () -> Unit,
    criterio: String,
    onOpenSort: () -> Unit,
    current: Pista,
    playing: Boolean,
    liked: Set<String>,
    onLike: (String) -> Unit,
    onTrackClick: (Pista) -> Unit,
    onTrackMenu: (Pista) -> Unit,
    seleccion: Set<String> = emptySet(),
    onTrackLong: (Pista) -> Unit = {},
    onAddToQueue: (Pista) -> Unit = {},
    onSelectAll: () -> Unit = {},
    onAlbumClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    onListClick: (String) -> Unit,
    onNewList: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onShuffle: (List<Pista>) -> Unit = {},
    onPlayAll: (List<Pista>) -> Unit = {}
) {
    val filters = listOf("canciones" to "Canciones", "albumes" to "Álbumes", "artistas" to "Artistas", "listas" to "Listas")
    val pistasOrdenadas = when (criterio) {
        "Título" -> pistas.sortedBy { it.titulo }
        "Artista" -> pistas.sortedBy { p -> EstelaData.artistas.firstOrNull { it.id == p.artista }?.nombre ?: "" }
        else -> pistas
    }
    val albumes = when (criterio) {
        "Recientes" -> EstelaData.albumes
        else -> EstelaData.albumes.sortedBy { it.titulo }
    }
    val artistas = when (criterio) {
        "Recientes" -> EstelaData.artistas
        else -> EstelaData.artistas.sortedBy { it.nombre }
    }
    val listasOrdenadas = when (criterio) {
        "Recientes" -> listas
        else -> listas.sortedBy { it.titulo }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 116.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Biblioteca", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        Text("${nCanciones(pistas.size)} · ${nAlbumes(EstelaData.albumes.size)}", color = Texto2, style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = onOpenSearch) { Icon(Icons.Filled.Search, contentDescription = "Buscar", tint = Texto2) }
                    IconButton(onClick = onOpenSettings) { Icon(Icons.Filled.Settings, contentDescription = "Ajustes", tint = Texto2) }
                }
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filters) { (key, label) ->
                        val on = filter == key
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(if (on) 18.dp else 12.dp))
                                .background(if (on) Luz else Sup2)
                                .clickable { onFilter(key) }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = if (on) SobreLuz else Texto,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenSort)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.SwapVert, contentDescription = null, tint = Texto2)
                        Text(criterio, color = Texto, modifier = Modifier.padding(start = 6.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    if (filter != "canciones") {
                        IconButton(onClick = onToggleGrid) {
                            Icon(
                                if (grid) Icons.Filled.ViewList else Icons.Filled.GridView,
                                contentDescription = if (grid) "Ver como lista" else "Ver como cuadrícula",
                                tint = Texto2
                            )
                        }
                    }
                }
            }

            if (filter == "canciones") {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(nCanciones(pistasOrdenadas.size), color = Texto2, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onShuffle(pistasOrdenadas) }) { Icon(Icons.Filled.Shuffle, contentDescription = "Aleatorio", tint = Texto2) }
                        Box(contentAlignment = Alignment.Center) {
                            OrbitBorder(modifier = Modifier.size(54.dp), cornerRadius = 27.dp, durationMillis = 5000, kind = "button")
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(25.dp))
                                    .background(Luz)
                                    .tapScale { onPlayAll(pistasOrdenadas) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Reproducir todo", tint = SobreLuz, modifier = Modifier.size(30.dp))
                            }
                        }
                    }
                }
                items(pistasOrdenadas, key = { it.id }) { p ->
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
                        modifier = Modifier.animateItem(),
                        onClick = { onTrackClick(p) }
                    )
                }
            } else {
                item {
                    AnimatedContent(
                        targetState = filter + grid + criterio,
                        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(140)) },
                        label = "biblioteca"
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            when (filter) {
                                "albumes" -> if (grid) {
                                    albumes.chunked(2).forEach { fila ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                            fila.forEach { album ->
                                                val artista = EstelaData.artistas.firstOrNull { it.id == album.artista }
                                                CollectionCard(
                                                    title = album.titulo,
                                                    subtitle = artista?.nombre ?: "",
                                                    modifier = Modifier.weight(1f),
                                                    onClick = { onAlbumClick(album.id) }
                                                ) {
                                                    AlbumArt(album.id, Modifier.fillMaxWidth().height(150.dp), corner = 20.dp)
                                                }
                                            }
                                            if (fila.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                } else {
                                    albumes.forEach { album ->
                                        val artista = EstelaData.artistas.firstOrNull { it.id == album.artista }
                                        CollectionRow(
                                            title = album.titulo,
                                            subtitle = buildString {
                                                if (artista == null) append("Álbum sin metadatos")
                                                else append("Álbum de ${artista.nombre}")
                                                if (album.anio > 0) append(", ${album.anio}")
                                            },
                                            circular = false,
                                            onClick = { onAlbumClick(album.id) }
                                        ) { AlbumArt(album.id, Modifier.size(52.dp), corner = 14.dp) }
                                    }
                                }
                                "artistas" -> if (grid) {
                                    artistas.chunked(2).forEach { fila ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                            fila.forEach { artista ->
                                                CollectionCard(
                                                    title = artista.nombre,
                                                    subtitle = nCanciones(pistas.count { it.artista == artista.id }),
                                                    modifier = Modifier.weight(1f),
                                                    onClick = { onArtistClick(artista.id) }
                                                ) {
                                                    ArtistArt(artista.id, Modifier.fillMaxWidth().height(150.dp), corner = 26.dp)
                                                }
                                            }
                                            if (fila.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                } else {
                                    artistas.forEach { artista ->
                                        CollectionRow(
                                            title = artista.nombre,
                                            subtitle = nCanciones(pistas.count { it.artista == artista.id }),
                                            circular = true,
                                            onClick = { onArtistClick(artista.id) }
                                        ) { ArtistArt(artista.id, Modifier.size(52.dp)) }
                                    }
                                }
                                else -> if (grid) {
                                    listasOrdenadas.chunked(2).forEach { fila ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                            fila.forEach { lista ->
                                                CollectionCard(
                                                    title = lista.titulo,
                                                    subtitle = nCanciones(lista.pistas.size),
                                                    modifier = Modifier.weight(1f),
                                                    onClick = { onListClick(lista.id) }
                                                ) {
                                                    AlbumArt(
                                                        pistas.firstOrNull { it.id in lista.pistas }?.album,
                                                        Modifier.fillMaxWidth().height(150.dp),
                                                        corner = 20.dp
                                                    )
                                                }
                                            }
                                            if (fila.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                } else {
                                    listasOrdenadas.forEach { lista ->
                                        CollectionRow(
                                            title = lista.titulo,
                                            subtitle = lista.desc,
                                            circular = false,
                                            onClick = { onListClick(lista.id) }
                                        ) {
                                            AlbumArt(
                                                pistas.firstOrNull { it.id in lista.pistas }?.album,
                                                Modifier.size(52.dp),
                                                corner = 14.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (filter == "listas") {
            ExtendedFloatingActionButton(
                onClick = onNewList,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp),
                containerColor = Luz,
                contentColor = SobreLuz,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nueva lista", fontWeight = FontWeight.Bold) }
            )
        }
    }
}

@Composable
private fun CollectionCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    art: @Composable () -> Unit
) {
    Column(modifier = modifier.tapScale(onClick = onClick)) {
        art()
        Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, color = Texto2, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CollectionRow(
    title: String,
    subtitle: String,
    circular: Boolean,
    onClick: () -> Unit,
    art: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        art()
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Texto2, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Filled.MoreVert, contentDescription = "Más opciones", tint = Texto2)
    }
}
