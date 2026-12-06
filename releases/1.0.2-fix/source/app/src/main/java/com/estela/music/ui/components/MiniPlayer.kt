package com.estela.music.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estela.music.data.EstelaData
import com.estela.music.model.Pista
import com.estela.music.ui.theme.Linea
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.Sup
import com.estela.music.ui.theme.ThemeState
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
    val entrada = remember { Animatable(0f) }
    LaunchedEffect(Unit) { entrada.animateTo(1f, tween(500)) }
    var arrastreY by remember { mutableFloatStateOf(0f) }
    var arrastreX by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .graphicsLayer {
                alpha = entrada.value
                translationY = (1f - entrada.value) * 26.dp.toPx()
            }
            .clip(RoundedCornerShape(22.dp))
            .background(if (ThemeState.isLight.value) Brush.verticalGradient(listOf(Sup, Sup)) else Brush.verticalGradient(listOf(Sup, Color(0xFF251733))))
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dy -> arrastreY += dy },
                    onDragEnd = {
                        if (arrastreY < -60f) onOpen()
                        arrastreY = 0f
                    },
                    onDragCancel = { arrastreY = 0f }
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { arrastreX = 0f },
                    onHorizontalDrag = { _, dx -> arrastreX += dx },
                    onDragEnd = {
                        if (arrastreX < -70f) onNext()
                        else if (arrastreX > 70f) onPrevious()
                        arrastreX = 0f
                    },
                    onDragCancel = { arrastreX = 0f }
                )
            }
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.padding(start = 9.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedContent(
                targetState = pista.id,
                transitionSpec = {
                    (slideInHorizontally { it / 3 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally { -it / 3 } + fadeOut(tween(160)))
                },
                modifier = Modifier.weight(1f),
                label = "mini-pista"
            ) { id ->
                val p = EstelaData.pistas.firstOrNull { it.id == id } ?: pista
                val al = EstelaData.albumes.firstOrNull { it.id == p.album } ?: album
                val ar = EstelaData.artistas.firstOrNull { it.id == p.artista } ?: artista
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AlbumArt(al?.id, Modifier.size(48.dp), corner = 14.dp, trackId = p.id, trackUri = p.uri)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            p.titulo,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            ar?.nombre ?: "",
                            color = Texto2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            LikeHeart(liked = liked, onToggle = onLike)
            IconButton(onClick = onPlayPause) {
                PlayPauseIcon(playing = playing, tint = Luz)
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Siguiente", tint = Texto2)
            }
        }
        // Barra de progreso pegada al borde inferior: antes flotaba separada
        // del borde y parecía una línea duplicada (punto 6 del informe).
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(3.dp)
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
