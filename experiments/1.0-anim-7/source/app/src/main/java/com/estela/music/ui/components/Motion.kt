package com.estela.music.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.SobreLuz
import com.estela.music.ui.theme.Sup2
import com.estela.music.ui.theme.Texto2
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Corazón con "pop" y chispas al marcar me gusta.
 * Replica el gesto .gusta + las 8 chispas .chispa del HTML: al activar,
 * el icono late (1 → 1.45 → .9 → 1) y salen 8 partículas en abanico.
 */
@Composable
fun LikeHeart(
    liked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tintOn: Color = Luz,
    tintOff: Color = Texto2,
    haptics: Boolean = true,
    contentDescription: String = "Me gusta"
) {
    val haptic = LocalHapticFeedback.current
    val escala = remember { Animatable(1f) }
    var estallido by remember { mutableIntStateOf(0) }
    var primera by remember { mutableStateOf(true) }

    LaunchedEffect(liked) {
        if (primera) {
            primera = false
            return@LaunchedEffect
        }
        if (liked) {
            escala.snapTo(1f)
            escala.animateTo(1.45f, tween(140))
            escala.animateTo(.9f, tween(110))
            escala.animateTo(1f, tween(150))
            estallido++
        }
    }

    Box(
        modifier = modifier.size(size + 20.dp),
        contentAlignment = Alignment.Center
    ) {
        if (estallido != 0) SparkBurst(key = estallido, color = tintOn)
        Box(
            modifier = Modifier
                .size(size + 20.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (haptics) {
                        runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                    }
                    onToggle()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = contentDescription,
                tint = if (liked) tintOn else tintOff,
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        scaleX = escala.value
                        scaleY = escala.value
                    }
            )
        }
    }
}

@Composable
private fun SparkBurst(key: Int, color: Color) {
    val avance = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        avance.snapTo(0f)
        avance.animateTo(1f, tween(520))
    }
    val p = avance.value
    if (p <= 0f || p >= 1f) return
    Canvas(Modifier.size(96.dp)) {
        val centro = center
        val radio = 30.dp.toPx() * p
        val alpha = (1f - p).coerceIn(0f, 1f)
        for (i in 0 until 8) {
            val ang = i * (PI / 4f).toFloat()
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = 3.dp.toPx() * (1f - p * .7f),
                center = Offset(centro.x + cos(ang) * radio, centro.y + sin(ang) * radio)
            )
        }
    }
}

/**
 * Interruptor con muelle: el pulgar se desliza con resorte y el carril
 * funde de color, en vez de saltar de golpe.
 */
@Composable
fun AnimatedSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    onColor: Color = Luz,
    offColor: Color = Sup2,
    thumbOn: Color = SobreLuz,
    thumbOff: Color = Texto2
) {
    val desplazamiento by animateDpAsState(
        targetValue = if (checked) 21.dp else 3.dp,
        animationSpec = spring(dampingRatio = .5f, stiffness = 600f),
        label = "switch-pulgar"
    )
    val carril by animateColorAsState(if (checked) onColor else offColor, tween(220), label = "switch-carril")
    val pulgar by animateColorAsState(if (checked) thumbOn else thumbOff, tween(220), label = "switch-pulgar-color")
    Box(
        modifier = modifier
            .size(width = 46.dp, height = 28.dp)
            .clip(CircleShape)
            .background(carril)
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
            }
            .toggleable(
                value = checked,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = desplazamiento)
                .size(22.dp)
                .clip(CircleShape)
                .background(pulgar)
        )
    }
}

/**
 * Icono play/pausa que gira y late al cambiar de estado
 * (replica el refrescar() del HTML: escala .4 → 1 y rotación -70° → 0°).
 */
@Composable
fun PlayPauseIcon(
    playing: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    AnimatedContent(
        targetState = playing,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
        label = "play-pausa"
    ) { sonando ->
        val escala = remember { Animatable(.4f) }
        val giro = remember { Animatable(-70f) }
        LaunchedEffect(Unit) {
            escala.animateTo(1.16f, tween(170))
            escala.animateTo(1f, tween(130))
            giro.animateTo(0f, tween(320))
        }
        Icon(
            imageVector = if (sonando) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (sonando) "Pausar" else "Reproducir",
            tint = tint,
            modifier = modifier
                .size(size)
                .graphicsLayer {
                    scaleX = escala.value
                    scaleY = escala.value
                    rotationZ = giro.value
                }
        )
    }
}
