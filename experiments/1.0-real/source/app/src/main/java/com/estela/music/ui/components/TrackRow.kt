package com.estela.music.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estela.music.data.EstelaData
import com.estela.music.model.Pista
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.SobreLuz
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2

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
    onClick: () -> Unit = {}
) {
    val album = EstelaData.albumes.firstOrNull { it.id == pista.album }
    val artista = EstelaData.artistas.firstOrNull { it.id == pista.artista }
    val fondo by animateColorAsState(
        targetValue = when {
            selected -> Luz.copy(alpha = .18f)
            isCurrent -> Luz.copy(alpha = .10f)
            else -> Color.Transparent
        },
        animationSpec = tween(320),
        label = "fila-fondo"
    )
    val escala by animateFloatAsState(if (isCurrent || selected) 1f else .985f, tween(280), label = "fila-escala")

    Row(
        modifier = Modifier
            .fillMaxWidth()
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
                AlbumArt(album?.id, Modifier.size(52.dp), corner = 14.dp)
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Luz.copy(alpha = .35f)),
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
            IconButton(onClick = onLike) {
                Icon(
                    imageVector = if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Me gusta",
                    tint = if (liked) Luz else Texto2
                )
            }
            IconButton(onClick = onMenu) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Más opciones", tint = Texto2)
            }
        }
    }
}
