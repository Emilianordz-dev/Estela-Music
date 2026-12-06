package com.estela.music.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToQueue
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estela.music.data.EstelaData
import com.estela.music.model.Pista
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.LuzViva
import com.estela.music.ui.theme.SobreLuz
import com.estela.music.ui.theme.Sup2
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2
import com.estela.music.ui.theme.ThemeState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    pista: Pista,
    isCurrent: Boolean = false,
    playing: Boolean = false,
    liked: Boolean = false,
    selected: Boolean = false,
    number: Int? = null,
    subtitle: String? = null,
    showArtwork: Boolean = true,
    onLike: () -> Unit = {},
    onMenu: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    onSwipeAdd: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val album = EstelaData.albumes.firstOrNull { it.id == pista.album }
    val artista = EstelaData.artistas.firstOrNull { it.id == pista.artista }
    val fondo by animateColorAsState(
        targetValue = when {
            // Con gesto: colores OPACOS. Así la fila tapa por completo el
            // aviso de "A la fila" y este solo se ve al deslizar.
            selected -> if (onSwipeAdd != null) lerp(Sup2, if (ThemeState.isLight.value) Color(0xFFC0B5D2) else Luz, .26f) else (if (ThemeState.isLight.value) Color(0xFFC0B5D2) else Luz).copy(alpha = .18f)
            isCurrent -> if (onSwipeAdd != null) lerp(Sup2, Luz, .16f) else Luz.copy(alpha = .10f)
            onSwipeAdd != null -> Sup2
            else -> Color.Transparent
        },
        animationSpec = tween(320),
        label = "fila-fondo"
    )
    val escala by animateFloatAsState(if (isCurrent || selected) 1f else .985f, tween(280), label = "fila-escala")

    val limite = with(LocalDensity.current) { 96.dp.toPx() }
    var desliz by remember { mutableFloatStateOf(0f) }
    var arrastrando by remember { mutableStateOf(false) }
    // Seguimiento directo del dedo y animación solo al soltar: evita lanzar
    // una corrutina por cada evento (eso hacía temblar la fila).
    val desplazamiento by animateFloatAsState(
        targetValue = desliz,
        animationSpec = if (arrastrando) snap() else tween(260),
        label = "fila-desliz"
    )

    Box(modifier = modifier.fillMaxWidth()) {
        if (onSwipeAdd != null) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Luz.copy(alpha = .22f))
                    .padding(start = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.AddToQueue, contentDescription = null, tint = LuzViva)
                Text("A la fila", color = LuzViva, fontWeight = FontWeight.SemiBold)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = desplazamiento }
                .then(
                    if (onSwipeAdd != null) {
                        Modifier.pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { arrastrando = true },
                                onHorizontalDrag = { _, dx ->
                                    desliz = (desliz + dx).coerceIn(0f, limite * 1.7f)
                                },
                                onDragEnd = {
                                    arrastrando = false
                                    if (desliz > limite) onSwipeAdd()
                                    desliz = 0f
                                },
                                onDragCancel = {
                                    arrastrando = false
                                    desliz = 0f
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(fondo)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (number != null && !selected) {
                Box(modifier = Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = number.toString(),
                        color = if (isCurrent) Luz else Texto2,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else if (showArtwork) {
                Box(modifier = Modifier.graphicsLayer { scaleX = escala; scaleY = escala }) {
                    AlbumArt(album?.id, Modifier.size(52.dp), corner = 14.dp, trackId = pista.id, trackUri = pista.uri)
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background((if (ThemeState.isLight.value) Color(0xFFC0B5D2) else Luz).copy(alpha = .35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp).clip(CircleShape).background(Luz),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = SobreLuz, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pista.titulo,
                    color = if (isCurrent) Luz else Texto,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle ?: artista?.nombre ?: "",
                    color = Texto2,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isCurrent && !selected) Equalizer(playing = playing)
            if (!selected) {
                LikeHeart(liked = liked, onToggle = onLike)
                IconButton(onClick = onMenu) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Más opciones", tint = Texto2)
                }
            }
        }
    }
}
