package com.estela.music.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.takeOrElse
import androidx.compose.ui.zIndex
import com.estela.music.data.EstelaData
import com.estela.music.model.Pista
import com.estela.music.ui.components.AlbumArt
import com.estela.music.ui.components.AnimatedSwitch
import com.estela.music.ui.components.Equalizer
import com.estela.music.ui.components.PlayPauseIcon
import com.estela.music.ui.theme.Fondo
import com.estela.music.ui.theme.Linea
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.SobreLuz
import com.estela.music.ui.theme.Sup
import com.estela.music.ui.theme.Sup2
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2
import kotlinx.coroutines.delay
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun LyricsPanel(
    pista: Pista,
    progress: Float,
    playing: Boolean,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit,
    onPickLyrics: () -> Unit = {}
) {
    val album = EstelaData.albumes.firstOrNull { it.id == pista.album }
    val letra = EstelaData.letras[pista.id]
    val estado = rememberLazyListState()
    val segundos = progress * pista.dur
    val indice = if (letra == null || letra.isEmpty()) 0 else {
        val paso = if (letra.size > 1) (pista.dur - 14f) / letra.size else 1f
        ((segundos - 6f) / paso).toInt().coerceIn(0, letra.lastIndex)
    }

    LaunchedEffect(indice) {
        if (letra != null && letra.isNotEmpty()) {
            runCatching { estado.animateScrollToItem(indice) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to (album?.let { com.estela.music.ui.components.colorDe(it.tinte) } ?: Sup).copy(alpha = .55f),
                    0.55f to Fondo,
                    1f to Fondo
                )
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Cerrar letra", tint = Texto)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Letra", color = Texto2, style = MaterialTheme.typography.labelSmall)
                Text(pista.titulo, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Siguiente", tint = Texto2)
            }
        }

        if (letra == null || letra.isEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp, bottomEnd = 34.dp, bottomStart = 10.dp))
                        .background(Sup2),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Lyrics, contentDescription = null, tint = Luz, modifier = Modifier.size(42.dp)) }
                Text(
                    "Sin archivo de letra",
                    modifier = Modifier.padding(top = 14.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Pon un archivo .lrc junto a la canción o elígelo a mano.",
                    modifier = Modifier.padding(top = 6.dp),
                    color = Texto2,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier
                        .padding(top = 18.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Luz)
                        .clickable { onPickLyrics() }
                        .padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Elegir archivo .lrc", color = SobreLuz, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            LazyColumn(
                state = estado,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 30.dp, bottom = 40.dp)
            ) {
                itemsIndexed(letra) { i, verso ->
                    val activo = i == indice
                    val color by animateColorAsState(if (activo) Texto else Texto2, tween(320), label = "verso-color")
                    val escala by animateFloatAsState(if (activo) 1.02f else .98f, tween(320), label = "verso-escala")
                    val alpha by animateFloatAsState(if (activo) 1f else .55f, tween(320), label = "verso-alpha")
                    Text(
                        text = verso,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSeek((6f + i * ((pista.dur - 14f) / letra.size)) / pista.dur) }
                            .padding(horizontal = 26.dp, vertical = 11.dp),
                        color = color.copy(alpha = alpha),
                        fontWeight = if (activo) FontWeight.Bold else FontWeight.Medium,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize.takeOrElse { 22.sp } * escala)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Luz)
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center
            ) {
                PlayPauseIcon(playing = playing, tint = SobreLuz, size = 28.dp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(pista.titulo, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Toca un verso para saltar ahí", color = Texto2, style = MaterialTheme.typography.labelSmall)
            }
            Box(
                modifier = Modifier
                    .size(width = 54.dp, height = 6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Linea)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(6.dp)
                        .background(Luz)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun QueuePanel(
    current: Pista,
    queue: List<Pista>,
    currentIndex: Int,
    auto: Boolean,
    playing: Boolean,
    onClose: () -> Unit,
    onJump: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit,
    onToggleAuto: () -> Unit,
    onPlayPause: () -> Unit,
    onMove: (Int, Int) -> Unit = { _, _ -> }
) {
    val proximas = queue.drop(currentIndex + 1)
    val album = EstelaData.albumes.firstOrNull { it.id == current.album }
    val artista = EstelaData.artistas.firstOrNull { it.id == current.artista }
    val estadoFila = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    // Los tres primeros elementos de la lista (rótulo "Sonando ahora", fila actual
    // y rótulo "A continuación") no son reordenables; la librería solo devuelve
    // índices de elementos con ReorderableItem, así que descontamos ese margen.
    val margen = 3
    val reordenable = rememberReorderableLazyListState(estadoFila) { from, to ->
        val desde = from.index - margen
        val hasta = to.index - margen
        if (desde in proximas.indices && hasta in proximas.indices && desde != hasta) {
            onMove(currentIndex + 1 + desde, currentIndex + 1 + hasta)
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Sup, Fondo)))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Cerrar fila", tint = Texto)
            }
            Text("Fila", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (queue.isNotEmpty()) {
                Text(
                    "Vaciar",
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onClear)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    color = Luz,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        LazyColumn(
            state = estadoFila,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)
        ) {
            if (queue.isEmpty()) {
                // Vaciar la fila también quita la canción que estaba sonando:
                // aquí ya no queda nada, así que mostramos el estado vacío.
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.QueueMusic, contentDescription = null, tint = Texto2, modifier = Modifier.size(38.dp))
                        Text("La fila está vacía", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                        Text(
                            "Toca una canción para volver a llenarla.",
                            color = Texto2,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                item {
                    Text(
                        "Sonando ahora",
                        modifier = Modifier.padding(start = 22.dp, top = 14.dp, bottom = 8.dp),
                        color = Texto2,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Luz.copy(alpha = .10f))
                            .clickable(onClick = onPlayPause)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AlbumArt(album?.id, Modifier.size(52.dp), corner = 14.dp, trackId = current.id, trackUri = current.uri)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(current.titulo, color = Luz, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(artista?.nombre ?: "", color = Texto2, style = MaterialTheme.typography.labelSmall)
                        }
                        Equalizer(playing = playing)
                        PlayPauseIcon(playing = playing, tint = Luz)
                    }
                }
                item {
                    Text(
                        "A continuación",
                        modifier = Modifier.padding(start = 22.dp, top = 20.dp, bottom = 8.dp),
                        color = Texto2,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (proximas.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.QueueMusic, contentDescription = null, tint = Texto2, modifier = Modifier.size(38.dp))
                            Text("No hay más en la fila", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                            Text(
                                "Desliza una canción a la derecha para añadirla.",
                                color = Texto2,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(proximas, key = { _, p -> p.id }) { i, pista ->
                        ReorderableItem(reordenable, key = pista.id) { arrastrando ->
                            QueueRow(
                                pista = pista,
                                arrastrando = arrastrando,
                                gestoArrastre = Modifier.draggableHandle(
                                    onDragStarted = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDragStopped = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                ),
                                onClick = { onJump(currentIndex + 1 + i) },
                                onRemove = { onRemove(currentIndex + 1 + i) }
                            )
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Sup2)
                        .clickable(onClick = onToggleAuto)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Seguir con el resto de tu música", fontWeight = FontWeight.SemiBold)
                        Text("Cuando la fila termine", color = Texto2, style = MaterialTheme.typography.labelSmall)
                    }
                    AnimatedSwitch(checked = auto, onCheckedChange = { onToggleAuto() })
                }
            }
        }
    }
}

/**
 * Fila de la cola. El arrastre vertical lo gestiona ReorderableItem a través
 * del asa (`gestoArrastre`): la fila sigue al dedo, las demás se apartan con
 * animación y la lista se auto-desplaza al llegar al borde. El gesto horizontal
 * se mantiene para quitar con deslizamiento y colapso + deshacer.
 */
@Composable
private fun QueueRow(
    pista: Pista,
    arrastrando: Boolean,
    gestoArrastre: Modifier,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val album = EstelaData.albumes.firstOrNull { it.id == pista.album }
    val artista = EstelaData.artistas.firstOrNull { it.id == pista.artista }
    val limite = with(LocalDensity.current) { 100.dp.toPx() }
    var saliendo by remember { mutableStateOf(false) }
    var desliz by remember { mutableFloatStateOf(0f) }
    var arrastrandoH by remember { mutableStateOf(false) }
    // Mientras el dedo está apoyado la fila sigue el gesto al instante; al
    // soltar, vuelve a su sitio (o termina de salir) con animación. Usar un
    // Float y no un Animatable evita lanzar una corrutina por cada evento,
    // que era lo que hacía que la fila temblara.
    val desplazamiento by animateFloatAsState(
        targetValue = desliz,
        animationSpec = if (arrastrandoH) snap() else tween(220),
        label = "cola-desliz"
    )
    val escala by animateFloatAsState(if (arrastrando) 1.025f else 1f, tween(140), label = "cola-escala")
    val elevacion by animateDpAsState(if (arrastrando) 10.dp else 0.dp, tween(140), label = "cola-elevacion")

    LaunchedEffect(saliendo) {
        if (saliendo) {
            delay(220)
            onRemove()
        }
    }

    AnimatedVisibility(
        visible = !saliendo,
        enter = fadeIn(tween(180)),
        exit = shrinkVertically(tween(220)) + fadeOut(tween(160)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 10.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Luz.copy(alpha = .16f))
                    .padding(start = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Quitar de la fila", tint = Luz)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(if (arrastrando) 1f else 0f)
                    .graphicsLayer {
                        translationX = desplazamiento
                        scaleX = escala
                        scaleY = escala
                    }
                    .shadow(elevacion, RoundedCornerShape(16.dp))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { arrastrandoH = true },
                            onHorizontalDrag = { _, dx ->
                                desliz = (desliz + dx).coerceIn(-limite * .3f, limite * 1.6f)
                            },
                            onDragEnd = {
                                arrastrandoH = false
                                if (desliz > limite) {
                                    saliendo = true
                                    desliz = 400f
                                } else {
                                    desliz = 0f
                                }
                            },
                            onDragCancel = {
                                arrastrandoH = false
                                desliz = 0f
                            }
                        )
                    }
                    .padding(horizontal = 10.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (arrastrando) Sup2 else Color.Transparent)
                    .clickable(onClick = onClick)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AlbumArt(album?.id, Modifier.size(48.dp), corner = 13.dp, trackId = pista.id, trackUri = pista.uri)
                Column(modifier = Modifier.weight(1f)) {
                    Text(pista.titulo, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artista?.nombre ?: "", color = Texto2, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                IconButton(onClick = { saliendo = true }) {
                    Icon(Icons.Filled.Close, contentDescription = "Quitar de la fila", tint = Texto2)
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .then(gestoArrastre),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.DragHandle,
                        contentDescription = "Mantén y arrastra para reordenar",
                        tint = if (arrastrando) Luz else Texto2.copy(alpha = .8f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}