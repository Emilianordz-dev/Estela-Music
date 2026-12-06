package com.estela.music.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.takeOrElse
import com.estela.music.data.EstelaData
import com.estela.music.model.Lista
import com.estela.music.model.Pista
import com.estela.music.ui.components.AlbumArt
import com.estela.music.ui.components.ArtistArt
import com.estela.music.ui.components.Halo
import com.estela.music.ui.components.OrbitBorder
import com.estela.music.ui.components.TrackRow
import com.estela.music.ui.components.nCanciones
import com.estela.music.ui.components.nListas
import com.estela.music.ui.components.tapScale
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.SobreLuz
import com.estela.music.ui.theme.Sup
import com.estela.music.ui.theme.Sup2
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2
import com.estela.music.ui.theme.ThemeState
import kotlin.math.roundToInt

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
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
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenList: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenFilter: (String) -> Unit,
    onMixAll: () -> Unit,
    onScan: () -> Unit
) {
    val todas = pistas
    val mins = todas.sumOf { it.dur } / 60
    val recientes = todas
        .sortedByDescending { EstelaData.fechaAgregada[it.id] ?: 0L }
        .take(5)
    val ordenadas = todas
        .map { it to (EstelaData.reproducciones[it.id] ?: 0) }
        .filter { it.second > 0 }
        .sortedByDescending { it.second }
        .map { it.first }
    val top = if (ordenadas.isNotEmpty()) ordenadas.take(5) else recientes
    var visible by remember { mutableStateOf(false) }
    val cuenta = remember { Animatable(0f) }
    LaunchedEffect(todas.size) {
        visible = true
        cuenta.animateTo(todas.size.toFloat(), tween(900))
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 28.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Estela",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Tu música deja estela", color = Texto2, style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = onOpenStats) {
                    Icon(Icons.Filled.BarChart, contentDescription = "Estadísticas", tint = Texto2)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = "Ajustes", tint = Texto2)
                }
            }
        }

        item {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(420)) + slideInVertically(initialOffsetY = { it / 3 }, animationSpec = tween(520))
            ) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomEnd = 30.dp, bottomStart = 10.dp))
                        .background(
                            if (ThemeState.isLight.value) Brush.verticalGradient(listOf(Sup, Sup))
                            else Brush.verticalGradient(listOf(Sup, Color(0xFF251733)))
                        )
                        .padding(20.dp)
                ) {
                    Halo(
                        modifier = Modifier.align(Alignment.TopEnd).size(190.dp),
                        color = Luz,
                        pulso = true
                    )
                    OrbitBorder(
                        modifier = Modifier.matchParentSize(),
                        cornerRadius = 30.dp,
                        durationMillis = 9000
                    )
                    Column {
                        Text(
                            "${cuenta.value.roundToInt()}",
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = MaterialTheme.typography.headlineLarge.fontSize.takeOrElse { 34.sp } * 1.7f),
                            fontWeight = FontWeight.Bold
                        )
                        Text("canciones en tu teléfono, $mins min de música", color = Texto2)
                        Row(modifier = Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(if (ThemeState.isLight.value) Color(0xFFC6B4DF) else Luz)
                                    .tapScale(onClick = onMixAll),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Filled.Shuffle, contentDescription = null, tint = if (ThemeState.isLight.value) Texto else SobreLuz)
                                Text("Mezclar todo", color = if (ThemeState.isLight.value) Texto else SobreLuz, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(if (ThemeState.isLight.value) Color(0xFFC6B4DF) else Sup2)
                                    .tapScale(onClick = onScan),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = if (ThemeState.isLight.value) Texto else Texto)
                                Text("Escanear", color = if (ThemeState.isLight.value) Texto else Texto, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAccess("Favoritas", nCanciones(liked.size), Icons.Filled.Favorite, Modifier.weight(1f)) { onOpenList("fav") }
                    QuickAccess("Listas", nListas(listas.size), Icons.Filled.PlaylistPlay, Modifier.weight(1f)) { onOpenFilter("listas") }
                }
                Row(modifier = Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAccess("Álbumes", "${EstelaData.albumes.size} en total", Icons.Filled.Album, Modifier.weight(1f)) { onOpenFilter("albumes") }
                    QuickAccess("Artistas", "${EstelaData.artistas.size} en total", Icons.Filled.Person, Modifier.weight(1f)) { onOpenFilter("artistas") }
                }
            }
        }

        item {
            SectionTitle("Añadidas hace poco") {
                Text(
                    "Ver todo",
                    color = Luz,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenFilter("canciones") }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        items(recientes) { p ->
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

        item {
            SectionTitle("Las que más suenan") {
                Text(
                    "Estadísticas",
                    color = Luz,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenStats)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        itemsIndexed(top) { index, p ->
            TrackRow(
                pista = p,
                isCurrent = p.id == current.id,
                playing = playing,
                liked = liked.contains(p.id),
                number = index + 1,
                onLike = { onLike(p.id) },
                onMenu = { onTrackMenu(p) },
                onSwipeAdd = { onAddToQueue(p) },
                selected = seleccion.contains(p.id),
                onLongClick = { onTrackLong(p) },
                modifier = Modifier.animateItem(),
                onClick = { onTrackClick(p) }
            )
        }

        item { SectionTitle("Álbumes") }
        item {
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(EstelaData.albumes) { album ->
                    val artista = EstelaData.artistas.firstOrNull { it.id == album.artista }
                    Column(
                        modifier = Modifier
                            .width(142.dp)
                            .tapScale(onClick = { onOpenAlbum(album.id) })
                    ) {
                        AlbumArt(album.id, Modifier.size(142.dp), corner = 20.dp)
                        Text(
                            album.titulo,
                            modifier = Modifier.padding(top = 8.dp),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            artista?.nombre ?: "",
                            color = Texto2,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item { SectionTitle("Listas") }
        item {
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(listas) { lista ->
                    Column(
                        modifier = Modifier
                            .width(142.dp)
                            .tapScale(onClick = { onOpenList(lista.id) })
                    ) {
                        AlbumArt(
                            pistas.firstOrNull { it.id in lista.pistas }?.album,
                            Modifier.size(142.dp),
                            corner = 20.dp
                        )
                        Text(
                            lista.titulo,
                            modifier = Modifier.padding(top = 8.dp),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            lista.desc,
                            color = Texto2,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item { SectionTitle("Artistas") }
        item {
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(EstelaData.artistas) { artista ->
                    Column(
                        modifier = Modifier
                            .width(104.dp)
                            .tapScale(onClick = { onOpenArtist(artista.id) }),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ArtistArt(artista.id, Modifier.size(104.dp))
                        Text(
                            artista.nombre,
                            modifier = Modifier.padding(top = 8.dp),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            nCanciones(pistas.count { it.artista == artista.id }),
                            color = Texto2,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Portadas y datos leídos de tus archivos de audio",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                color = Texto2,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Texto
        )
        action?.invoke()
    }
}

@Composable
private fun QuickAccess(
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
        val acento = if (title == "Favoritas" && ThemeState.isLight.value) Color(0xFFC0B5D2) else Luz
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(acento.copy(alpha = .14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = acento, modifier = Modifier.size(21.dp))
        }
        Column(modifier = Modifier.padding(start = 10.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(subtitle, color = Texto2, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}
