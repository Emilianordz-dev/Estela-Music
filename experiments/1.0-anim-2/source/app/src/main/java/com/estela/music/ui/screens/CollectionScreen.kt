package com.estela.music.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToQueue
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estela.music.data.EstelaData
import com.estela.music.model.Lista
import com.estela.music.model.Pista
import com.estela.music.ui.components.AlbumArt
import com.estela.music.ui.components.ArtistArt
import com.estela.music.ui.components.Halo
import com.estela.music.ui.components.OrbitBorder
import com.estela.music.ui.components.TrackRow
import com.estela.music.ui.components.colorDe
import com.estela.music.ui.components.tapScale
import com.estela.music.ui.theme.Fondo
import com.estela.music.ui.theme.Linea
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.SobreLuz
import com.estela.music.ui.theme.Sup2
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun CollectionScreen(
    id: String,
    onBack: () -> Unit,
    pistas: List<Pista>,
    listas: List<Lista>,
    current: Pista,
    playing: Boolean,
    liked: Set<String>,
    onLike: (String) -> Unit,
    onTrackClick: (Pista) -> Unit,
    onTrackMenu: (Pista) -> Unit,
    seleccion: Set<String> = emptySet(),
    onTrackLong: (Pista) -> Unit = {},
    onAddToQueue: (Pista) -> Unit = {},
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onAddQueue: () -> Unit,
    onShare: () -> Unit,
    onMenu: () -> Unit,
    onAddSongs: (() -> Unit)? = null,
    onRemoveFromList: ((Pista) -> Unit)? = null
) {
    val album = EstelaData.albumes.firstOrNull { it.id == id }
    val artista = EstelaData.artistas.firstOrNull { it.id == id }
    val lista = listas.firstOrNull { it.id == id }
    val carpeta = if (id.startsWith("folder:")) id.removePrefix("folder:") else null
    val titulo = album?.titulo ?: artista?.nombre ?: lista?.titulo ?: carpeta ?: "Colección"
    val tinte = when {
        album != null -> album.tinte
        lista != null -> lista.tinte
        artista != null -> artista.pal.firstOrNull() ?: "#7a4d9c"
        else -> "#7a4d9c"
    }
    val color = colorDe(tinte)
    val tracks = when {
        carpeta != null -> pistas.filter { it.carpeta == carpeta }
        album != null -> pistas.filter { it.album == album.id }
        artista != null -> pistas.filter { it.artista == artista.id }
        lista != null -> lista.pistas.mapNotNull { pid -> pistas.firstOrNull { it.id == pid } }
        else -> emptyList()
    }
    val discos = if (artista != null) EstelaData.albumes.filter { it.artista == artista.id } else emptyList()
    val mins = tracks.sumOf { it.dur } / 60
    val subtitulo = when {
        carpeta != null -> "Carpeta del teléfono"
        album != null -> buildString {
            append("Álbum de ${EstelaData.artistas.firstOrNull { it.id == album.artista }?.nombre ?: "Artista desconocido"}")
            if (album.anio > 0) append(", ${album.anio}")
        }
        artista != null -> "${tracks.size} canciones, ${discos.size} álbumes, $mins min"
        else -> lista?.desc ?: ""
    }
    val primera = tracks.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Fondo),
        contentPadding = PaddingValues(bottom = 34.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to color.copy(alpha = .5f),
                            .55f to color.copy(alpha = .18f),
                            1f to Fondo
                        )
                    )
                    .padding(bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Volver", tint = Texto)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onMenu) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Más opciones", tint = Texto)
                    }
                }
                Box(
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (artista != null) {
                        Halo(modifier = Modifier.size(212.dp), color = color, pulso = playing)
                        Box(contentAlignment = Alignment.Center) {
                            OrbitBorder(
                                modifier = Modifier.size(178.dp),
                                cornerRadius = 89.dp,
                                durationMillis = 8000
                            )
                            ArtistArt(artista.id, Modifier.size(166.dp), corner = 999.dp)
                        }
                    } else {
                        Halo(modifier = Modifier.size(230.dp), color = color, pulso = playing)
                        Box(contentAlignment = Alignment.Center) {
                            OrbitBorder(
                                modifier = Modifier.size(206.dp),
                                cornerRadius = 34.dp,
                                durationMillis = 8000
                            )
                            AlbumArt(
                                album?.id ?: primera?.album,
                                Modifier.size(194.dp),
                                corner = 32.dp,
                                vivo = playing
                            )
                        }
                    }
                }
                Text(
                    titulo,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Texto,
                    textAlign = if (artista != null) TextAlign.Center else TextAlign.Start
                )
                if (artista != null) {
                    Text(
                        subtitulo,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                        color = Texto2,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        subtitulo,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        color = Texto2
                    )
                    Text(
                        "${tracks.size} canciones, $mins min",
                        modifier = Modifier.padding(horizontal = 20.dp),
                        color = Texto2,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        if (discos.isNotEmpty()) {
            item {
                Text(
                    "Álbumes",
                    modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(discos, key = { it.id }) { disco ->
                        Column(
                            modifier = Modifier.width(126.dp).tapScale { onOpenAlbum(disco.id) }
                        ) {
                            AlbumArt(disco.id, Modifier.size(126.dp), corner = 20.dp)
                            Text(
                                disco.titulo,
                                modifier = Modifier.padding(top = 7.dp),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${disco.anio}",
                                color = Texto2,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onShare) {
                    Icon(Icons.Filled.Share, contentDescription = "Compartir", tint = Texto2)
                }
                IconButton(onClick = onAddQueue) {
                    Icon(Icons.Filled.AddToQueue, contentDescription = "Añadir a la fila", tint = Texto2)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { onPlayAll(true) }) {
                    Icon(Icons.Filled.Shuffle, contentDescription = "Aleatorio", tint = Texto2)
                }
                Box(contentAlignment = Alignment.Center) {
                    OrbitBorder(modifier = Modifier.size(64.dp), cornerRadius = 32.dp, durationMillis = 5000)
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(30.dp))
                            .background(Luz)
                            .tapScale { onPlayAll(false) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = "Reproducir",
                            tint = SobreLuz,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }

        if (tracks.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp, bottomEnd = 34.dp, bottomStart = 10.dp))
                            .background(Sup2),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (lista?.id == "fav") Icons.Filled.PlaylistAdd else Icons.Filled.Search,
                            contentDescription = null,
                            tint = Luz,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                    Text(
                        if (lista?.id == "fav") "Aún no tienes favoritas" else "Tu lista está lista para llenarse",
                        modifier = Modifier.padding(top = 14.dp),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        if (lista?.id == "fav") "Toca el corazón en cualquier canción." else "Agrega las primeras canciones.",
                        modifier = Modifier.padding(top = 4.dp),
                        color = Texto2,
                        textAlign = TextAlign.Center
                    )
                    if (onAddSongs != null) {
                        Row(
                            modifier = Modifier
                                .padding(top = 18.dp)
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Luz)
                                .clickable(onClick = onAddSongs)
                                .padding(horizontal = 22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = SobreLuz, modifier = Modifier.size(20.dp))
                            Text(
                                if (lista?.id == "fav") "Buscar música" else "Agregar canciones",
                                modifier = Modifier.padding(start = 8.dp),
                                color = SobreLuz,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        } else {
            items(tracks, key = { it.id }) { p ->
                TrackRow(
                    pista = p,
                    isCurrent = p.id == current.id,
                    playing = playing,
                    liked = liked.contains(p.id),
                    onLike = { onLike(p.id) },
                    onSwipeAdd = { onAddToQueue(p) },
                    selected = seleccion.contains(p.id),
                    onLongClick = { onTrackLong(p) },
                    modifier = Modifier.animateItem(),
                    onMenu = {
                        if (onRemoveFromList != null && lista != null) {
                            onRemoveFromList(p)
                        } else {
                            onTrackMenu(p)
                        }
                    },
                    onClick = { onTrackClick(p) }
                )
            }
        }

        if (lista != null && lista.pistas.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Sup2.copy(alpha = .6f))
                        .clickable { onMenu() }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.PlaylistAdd, contentDescription = null, tint = Luz)
                    Text(
                        "Administrar esta lista",
                        modifier = Modifier.padding(start = 12.dp).weight(1f),
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(Icons.Filled.MoreVert, contentDescription = null, tint = Texto2)
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Linea)
            )
        }
        item {
            Text(
                when {
                    artista != null -> "Carátulas de tus archivos · ${EstelaData.albumes.count { it.artista == artista.id }} discos"
                    album != null -> "${EstelaData.artistas.firstOrNull { it.id == album.artista }?.nombre ?: ""} · ${album.anio}"
                    carpeta != null -> "Carpeta $carpeta · ${tracks.size} canciones"
                    else -> "Lista creada por ti"
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                color = Texto2,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
fun ArtistCircle(nombre: String, id: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier = modifier.tapScale(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            OrbitBorder(modifier = Modifier.size(104.dp), cornerRadius = 52.dp, durationMillis = 7000)
            ArtistArt(id, Modifier.size(96.dp), corner = 999.dp)
        }
        Text(
            nombre,
            modifier = Modifier.padding(top = 8.dp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ListCover(lista: Lista, pistas: List<Pista>, modifier: Modifier = Modifier, corner: Int = 20) {
    AlbumArt(
        pistas.firstOrNull { it.id in lista.pistas }?.album,
        modifier,
        corner = corner.dp
    )
}

@Composable
fun CirclePlay(onClick: () -> Unit, modifier: Modifier = Modifier, size: Int = 60) {
    Box(modifier = modifier.size(size.dp), contentAlignment = Alignment.Center) {
        OrbitBorder(modifier = Modifier.size(size.dp), cornerRadius = (size / 2).dp, durationMillis = 5000)
        Box(
            modifier = Modifier
                .size((size - 4).dp)
                .clip(CircleShape)
                .background(Luz)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = "Reproducir",
                tint = SobreLuz,
                modifier = Modifier.size((size * .56f).dp)
            )
        }
    }
}
