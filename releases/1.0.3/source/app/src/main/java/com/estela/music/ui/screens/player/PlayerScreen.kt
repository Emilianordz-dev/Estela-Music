package com.estela.music.ui.screens.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estela.music.data.EstelaData
import com.estela.music.model.Pista
import com.estela.music.ui.components.AlbumArt
import com.estela.music.ui.components.Halo
import com.estela.music.ui.components.LikeHeart
import com.estela.music.ui.components.OrbitBorder
import com.estela.music.ui.components.PlayPauseIcon
import com.estela.music.ui.components.colorDe
import com.estela.music.ui.theme.Linea
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.LuzViva
import com.estela.music.ui.theme.SobreLuz
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun PlayerScreen(
    pista: Pista,
    playing: Boolean,
    progress: Float,
    liked: Boolean,
    shuffle: Boolean,
    repeatMode: Int,
    output: String,
    volumePct: Int = 70,
    timer: Int?,
    speed: Float,
    origin: String,
    panel: String?,
    queue: List<Pista>,
    queueIndex: Int,
    auto: Boolean,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSeek: (Float) -> Unit,
    onOpenPanel: (String?) -> Unit,
    onJumpQueue: (Int) -> Unit,
    onRemoveQueue: (Int) -> Unit,
    onClearQueue: () -> Unit,
    onToggleAuto: () -> Unit,
    onMoveQueue: (Int, Int) -> Unit = { _, _ -> },
    onPickLyrics: () -> Unit = {}
) {
    val album = EstelaData.albumes.firstOrNull { it.id == pista.album }
    val artista = EstelaData.artistas.firstOrNull { it.id == pista.artista }
    val tinte = colorDe(album?.tinte)
    val artScale by animateFloatAsState(if (playing) 1f else .9f, tween(600), label = "art-scale")
    val corner by animateFloatAsState(if (playing) 34f else 54f, tween(600), label = "art-corner")
    val desliz = remember { Animatable(0f) }
    var arrastreY by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val aparicion = remember { Animatable(1f) }
    var indicePrevio by remember { mutableIntStateOf(queueIndex) }
    var primeraPista by remember { mutableStateOf(true) }
    val direccion = if (queueIndex >= indicePrevio) 1 else -1
    LaunchedEffect(pista.id) {
        val dir = direccion
        indicePrevio = queueIndex
        if (primeraPista) {
            primeraPista = false
            return@LaunchedEffect
        }
        desliz.snapTo(dir * 90f)
        aparicion.snapTo(0f)
        scope.launch { desliz.animateTo(0f, tween(420)) }
        scope.launch { aparicion.animateTo(1f, tween(300)) }
    }
    val transition = rememberInfiniteTransition(label = "fondo")
    val respira by transition.animateFloat(
        .85f, 1.1f,
        infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
        label = "respira"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to tinte,
                    .38f to Color(0xFF2A1838),
                    .7f to Color(0xFF1D1228),
                    1f to Color(0xFF1D1228)
                )
            )
            .graphicsLayer { translationY = arrastreY }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = tinte.copy(alpha = .22f * respira),
                radius = size.width * .55f,
                center = Offset(size.width * .18f, size.height * .14f)
            )
            drawCircle(
                color = Luz.copy(alpha = .08f * respira),
                radius = size.width * .4f,
                center = Offset(size.width * .9f, size.height * .48f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dy -> arrastreY = (arrastreY + dy).coerceAtLeast(0f) },
                        onDragEnd = {
                            if (arrastreY > 140f) onClose() else arrastreY = 0f
                        },
                        onDragCancel = { arrastreY = 0f }
                    )
                }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Minimizar", tint = Texto)
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Sonando desde", color = Texto2, style = MaterialTheme.typography.labelSmall)
                    Text(origin, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { onOpenPanel("menu") }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Más opciones", tint = Texto)
                }
            }

            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Halo(
                    modifier = Modifier.fillMaxWidth(.92f).height(320.dp),
                    color = tinte,
                    pulso = playing
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(.86f)
                        .height(340.dp)
                        .graphicsLayer {
                            translationX = desliz.value
                            scaleX = artScale
                            scaleY = artScale
                            rotationZ = desliz.value / 80f
                            alpha = aparicion.value
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { _, dx ->
                                    scope.launch { desliz.snapTo(desliz.value + dx) }
                                },
                                onDragEnd = {
                                    if (desliz.value < -95f) onNext()
                                    else if (desliz.value > 95f) onPrevious()
                                    scope.launch { desliz.animateTo(0f, tween(260)) }
                                },
                                onDragCancel = { scope.launch { desliz.animateTo(0f, tween(260)) } }
                            )
                        }
                ) {
                    AlbumArt(
                        album?.id,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(corner.dp)),
                        corner = corner.dp,
                        vivo = playing,
                        trackId = pista.id,
                        trackUri = pista.uri
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(corner.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = .10f), Color.Transparent, Color.Black.copy(alpha = .16f))
                                )
                            )
                    )
                    OrbitBorder(
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = corner.dp,
                        durationMillis = 7000
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = pista.id,
                    transitionSpec = {
                        (slideInHorizontally { direccion * it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally { -direccion * it / 3 } + fadeOut(tween(160)))
                    },
                    modifier = Modifier.weight(1f),
                    label = "titulo-pista"
                ) { id ->
                    val p = queue.firstOrNull { it.id == id } ?: pista
                    val ar = EstelaData.artistas.firstOrNull { it.id == p.artista } ?: artista
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            p.titulo,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            ar?.nombre ?: "",
                            color = Texto2,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                LikeHeart(liked = liked, onToggle = onLike)
            }

            Spacer(Modifier.height(4.dp))
            WaveSeek(progress = progress, playing = playing, onSeek = onSeek)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatTime((pista.dur * progress).toInt()), color = Texto2, style = MaterialTheme.typography.labelSmall)
                Text(formatTime(pista.dur), color = Texto2, style = MaterialTheme.typography.labelSmall)
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        Icons.Filled.Shuffle,
                        contentDescription = "Aleatorio",
                        tint = if (shuffle) Luz else Texto2
                    )
                }
                IconButton(onClick = onPrevious, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Anterior", tint = Texto, modifier = Modifier.size(32.dp))
                }
                Box(contentAlignment = Alignment.Center) {
                    OrbitBorder(
                        modifier = Modifier.size(88.dp),
                        cornerRadius = if (playing) 29.dp else 44.dp,
                        durationMillis = 3800
                    )
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(if (playing) 29.dp else 44.dp))
                            .background(
                                Brush.linearGradient(listOf(LuzViva, Luz))
                            )
                            .clickable(onClick = onPlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        PlayPauseIcon(playing = playing, tint = SobreLuz, size = 44.dp)
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Siguiente", tint = Texto, modifier = Modifier.size(32.dp))
                }
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        if (repeatMode == 2) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        contentDescription = "Repetir",
                        tint = if (repeatMode > 0) Luz else Texto2
                    )
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = listOfNotNull(
                        output.takeIf { it != "Este teléfono" },
                        timer?.let {
                            if (it == -1) "Al terminar la canción" else "$it min"
                        },
                        speed.takeIf { it != 1f }?.let { "${it}×" }
                    ).joinToString(", ").ifEmpty {
                        if (volumePct == 0) "Sin sonido · 0 %" else "Este teléfono · $volumePct %"
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = .06f))
                        .clickable { onOpenPanel("volume") }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    textAlign = TextAlign.Center,
                    color = if (output != "Este teléfono" || timer != null || speed != 1f || volumePct == 0) Luz else Texto2,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = .06f))
                    .padding(5.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf(
                    Triple("letra", Icons.Filled.Lyrics, "Letra"),
                    Triple("fila", Icons.Filled.QueueMusic, "Fila"),
                    Triple("temporizador", Icons.Filled.Bedtime, "Temporizador"),
                    Triple("ecualizador", Icons.Filled.Equalizer, "Ecualizador")
                ).forEach { (clave, icono, etiqueta) ->
                    val on = panel == clave || (clave == "temporizador" && timer != null)
                    IconButton(onClick = { onOpenPanel(clave) }) {
                        Icon(icono, contentDescription = etiqueta, tint = if (on) Luz else Texto2)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        AnimatedVisibility(
            visible = panel == "letra",
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(320)) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(260)) + fadeOut(tween(140))
        ) {
            LyricsPanel(
                pista = pista,
                progress = progress,
                playing = playing,
                onClose = { onOpenPanel(null) },
                onPlayPause = onPlayPause,
                onNext = onNext,
                onSeek = onSeek,
                onPickLyrics = onPickLyrics
            )
        }
        AnimatedVisibility(
            visible = panel == "fila",
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(320)) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(260)) + fadeOut(tween(140))
        ) {
            QueuePanel(
                queue = queue,
                currentIndex = queueIndex,
                auto = auto,
                playing = playing,
                onClose = { onOpenPanel(null) },
                onJump = onJumpQueue,
                onRemove = onRemoveQueue,
                onClear = onClearQueue,
                onToggleAuto = onToggleAuto,
                onPlayPause = onPlayPause,
                onMove = onMoveQueue
            )
        }
    }
}

@Composable
private fun WaveSeek(progress: Float, playing: Boolean, onSeek: (Float) -> Unit) {
    val transition = rememberInfiniteTransition(label = "onda")
    val fase by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "fase"
    )
    var ancho by remember { mutableFloatStateOf(1f) }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onSeek((offset.x / size.width).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset -> onSeek((offset.x / size.width).coerceIn(0f, 1f)) },
                    onDrag = { change, _ -> onSeek((change.position.x / size.width).coerceIn(0f, 1f)) }
                )
            }
    ) {
        ancho = size.width
        val w = size.width
        val h = size.height
        val mid = h / 2f
        val done = (w * progress.coerceIn(0f, 1f))
        val amplitud = if (playing) 5.5f else 1.5f
        val path = Path()
        path.moveTo(0f, mid)
        var x = 0f
        while (x <= done) {
            val envolvente = (x / 18f).coerceAtMost(1f) * ((done - x) / 14f).coerceAtMost(1f)
            val y = mid + sin((x / 9f) + fase * 2f * PI.toFloat()) * amplitud * envolvente
            path.lineTo(x, y)
            x += 2f
        }
        drawPath(path, color = Luz, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
        if (done < w) {
            drawLine(
                color = Texto.copy(alpha = .18f),
                start = Offset(done + 9f, mid),
                end = Offset(w, mid),
                strokeWidth = 4.5f,
                cap = StrokeCap.Round
            )
        }
        drawCircle(color = LuzViva, radius = 7f, center = Offset(done, mid))
        drawCircle(color = Luz.copy(alpha = .25f), radius = 12f, center = Offset(done, mid))
        drawLine(
            color = Linea,
            start = Offset(0f, h - 1f),
            end = Offset(w, h - 1f),
            strokeWidth = 1f
        )
    }
}

private fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(m, s)
}
