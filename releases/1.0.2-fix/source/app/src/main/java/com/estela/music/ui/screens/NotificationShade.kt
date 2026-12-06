package com.estela.music.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.takeOrElse
import com.estela.music.data.EstelaData
import com.estela.music.model.Pista
import com.estela.music.ui.components.AlbumArt
import com.estela.music.ui.components.colorDe
import com.estela.music.ui.components.nCanciones
import com.estela.music.ui.theme.Linea
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.SobreLuz
import com.estela.music.ui.theme.Sup
import com.estela.music.ui.theme.Sup2
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationShade(
    pista: Pista,
    playing: Boolean,
    progress: Float,
    liked: Boolean,
    shuffle: Boolean,
    totalCanciones: Int,
    rapidos: Map<String, Boolean>,
    onQuick: (String) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onLike: () -> Unit,
    onShuffle: () -> Unit,
    onSeek: (Float) -> Unit,
    onOpenLibrary: () -> Unit,
    onClose: () -> Unit
) {
    val album = EstelaData.albumes.firstOrNull { it.id == pista.album }
    val artista = EstelaData.artistas.firstOrNull { it.id == pista.artista }
    val tinte = colorDe(album?.tinte)
    val hora = remember {
        runCatching {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        }.getOrDefault("--:--")
    }
    val avance by animateFloatAsState(progress.coerceIn(0f, 1f), tween(420), label = "sombra-seek")
    var arrastreY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0714))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { _, drag -> arrastreY += drag.y },
                    onDragEnd = {
                        if (arrastreY < -70f) onClose()
                        arrastreY = 0f
                    },
                    onDragCancel = { arrastreY = 0f }
                )
            }
            .padding(horizontal = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(18.dp))
            Text(
                hora,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = MaterialTheme.typography.headlineLarge.fontSize.takeOrElse { 34.sp } * 1.6f),
                fontWeight = FontWeight.Light,
                color = Texto,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RapidToggle(
                    "Wi-Fi",
                    Icons.Filled.Wifi,
                    rapidos["wifi"] == true,
                    Modifier.weight(1f)
                ) { onQuick("wifi") }
                RapidToggle(
                    "Bluetooth",
                    Icons.Filled.Bluetooth,
                    rapidos["bluetooth"] == true,
                    Modifier.weight(1f)
                ) { onQuick("bluetooth") }
            }
            Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RapidToggle(
                    "No molestar",
                    Icons.Filled.DoNotDisturbOn,
                    rapidos["do_not_disturb_on"] == true,
                    Modifier.weight(1f)
                ) { onQuick("do_not_disturb_on") }
                RapidToggle(
                    "Linterna",
                    Icons.Filled.FlashlightOn,
                    rapidos["flashlight_on"] == true,
                    Modifier.weight(1f)
                ) { onQuick("flashlight_on") }
            }

            Column(
                modifier = Modifier
                    .padding(top = 14.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(tinte.copy(alpha = .5f), Sup)
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AlbumArt(album?.id, Modifier.size(54.dp), corner = 15.dp, trackId = pista.id, trackUri = pista.uri)
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(pista.titulo, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            artista?.nombre ?: "",
                            color = Texto2,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Luz)
                            .clickable(onClick = onPlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playing) "Pausar" else "Reproducir",
                            tint = SobreLuz,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Slider(
                    value = avance,
                    onValueChange = onSeek,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = Luz,
                        activeTrackColor = Luz,
                        inactiveTrackColor = Color.White.copy(alpha = .18f)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onShuffle) {
                        Icon(
                            Icons.Filled.Shuffle,
                            contentDescription = "Aleatorio",
                            tint = if (shuffle) Luz else Texto2
                        )
                    }
                    IconButton(onClick = onPrevious) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Anterior", tint = Texto)
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Siguiente", tint = Texto)
                    }
                    IconButton(onClick = onLike) {
                        Icon(
                            if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Me gusta",
                            tint = if (liked) Luz else Texto2
                        )
                    }
                    Icon(Icons.Filled.Repeat, contentDescription = null, tint = Texto2)
                }
            }

            Row(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Sup)
                    .clickable(onClick = onOpenLibrary)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(Sup2),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Folder, contentDescription = null, tint = Luz)
                }
                Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                    Text("Biblioteca actualizada", fontWeight = FontWeight.Bold)
                    Text(
                        "${nCanciones(totalCanciones)} en tu teléfono",
                        color = Texto2,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Sup2)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Text("Cerrar panel", fontWeight = FontWeight.Bold, color = Texto)
            }
            Spacer(Modifier.height(16.dp))
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .size(width = 44.dp, height = 4.dp)
                .clip(CircleShape)
                .background(Linea)
        )
    }
}

@Composable
private fun RapidToggle(
    label: String,
    icon: ImageVector,
    on: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(if (on) 20.dp else 30.dp))
            .background(if (on) Luz else Sup)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (on) SobreLuz else Texto, modifier = Modifier.size(22.dp))
        Text(
            label,
            color = if (on) SobreLuz else Texto,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1
        )
    }
}
