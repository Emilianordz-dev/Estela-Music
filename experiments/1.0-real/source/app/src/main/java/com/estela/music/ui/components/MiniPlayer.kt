package com.estela.music.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estela.music.data.EstelaData
import com.estela.music.model.Pista
import com.estela.music.ui.theme.Linea
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.Sup
import com.estela.music.ui.theme.Texto2

@Composable
fun MiniPlayer(
    pista: Pista,
    playing: Boolean,
    progress: Float,
    liked: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onLike: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val album = EstelaData.albumes.firstOrNull { it.id == pista.album }
    val artista = EstelaData.artistas.firstOrNull { it.id == pista.artista }
    val barra by animateFloatAsState(progress.coerceIn(0f, 1f), tween(500), label = "mini-progreso")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Sup, Color(0xFF251733))))
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dy ->
                    if (dy < -30) onOpen()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dx ->
                    if (dx < -60) onNext()
                    if (dx > 60) onPrevious()
                }
            }
            .clickable(onClick = onOpen)
    ) {
        OrbitBorder(modifier = Modifier.matchParentSize(), cornerRadius = 22.dp, durationMillis = 9000)
        Row(
            modifier = Modifier.padding(start = 9.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AlbumArt(album?.id, Modifier.size(48.dp), corner = 14.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    pista.titulo,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    artista?.nombre ?: "",
                    color = Texto2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onLike) {
                Icon(
                    imageVector = if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Me gusta",
                    tint = if (liked) Luz else Texto2
                )
            }
            IconButton(onClick = onPlayPause) {
                Icon(
                    imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (playing) "Pausar" else "Reproducir",
                    tint = Luz
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Siguiente", tint = Texto2)
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 3.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Linea)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(barra)
                    .height(2.5.dp)
                    .background(Brush.horizontalGradient(listOf(Luz, Color(0xFFEFE5FF))))
            )
        }
    }
}
