package com.estela.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.estela.music.data.EstelaPrefs
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.LuzViva

@Composable
fun OrbitBorder(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    durationMillis: Int = 6000,
    color: Color = Luz,
    visible: Boolean = true,
    kind: String = "frame"
) {
    val ctx = LocalContext.current
    val marcoOn = EstelaPrefs.bool(ctx, "aj_marco", true)
    val botonesOn = EstelaPrefs.bool(ctx, "aj_botones", true)
    val gate = if (kind == "button") botonesOn else marcoOn
    if (!visible || !gate) return
    val rapidez = EstelaPrefs.float(ctx, "aj_rapidez", 50f)
    val brillo = EstelaPrefs.str(ctx, "aj_brillo", "Media")
    val intensidad = when (brillo) { "Suave" -> .5f; "Viva" -> 1f; else -> .75f }
    val dur = (durationMillis * (2f - rapidez / 100f * 1.5f)).toInt().coerceIn(800, 30000)
    val transition = rememberInfiniteTransition(label = "orbita")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(dur, easing = LinearEasing), RepeatMode.Restart),
        label = "fase"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val perimetro = 2f * (w + h)
        val radio = CornerRadius(cornerRadius.toPx())
        fun trazo(pct: Float, alpha: Float, ancho: Float, desfase: Float, c: Color = color) {
            val dash = perimetro * pct / 100f
            val gap = (perimetro - dash).coerceAtLeast(1f)
            val effect = PathEffect.dashPathEffect(floatArrayOf(dash, gap), phase * perimetro + perimetro * desfase)
            drawRoundRect(
                color = c.copy(alpha = (c.alpha * alpha * intensidad).coerceIn(0f, 1f)),
                cornerRadius = radio,
                style = Stroke(width = ancho, pathEffect = effect)
            )
        }
        trazo(34f, .10f, 1.6.dp.toPx(), 0f)
        trazo(22f, .18f, 1.6.dp.toPx(), .17f)
        trazo(12f, .42f, 1.8.dp.toPx(), .34f)
        trazo(5f, .55f, 5.dp.toPx(), .51f, LuzViva)
        trazo(3f, .95f, 1.9.dp.toPx(), .51f, LuzViva)
    }
}

@Composable
fun Halo(
    modifier: Modifier = Modifier,
    color: Color = Luz,
    pulso: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "halo")
    val scale by transition.animateFloat(
        initialValue = if (pulso) .88f else 1f,
        targetValue = if (pulso) 1.08f else 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Reverse),
        label = "halo-scale"
    )
    val alpha by transition.animateFloat(
        initialValue = if (pulso) .20f else .12f,
        targetValue = if (pulso) .42f else .12f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Reverse),
        label = "halo-alpha"
    )
    Canvas(modifier = modifier) {
        drawCircle(
            color = color.copy(alpha = alpha * .5f),
            radius = size.minDimension * .5f * scale
        )
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = size.minDimension * .34f * scale
        )
    }
}

fun Modifier.tapScale(
    scale: Float = .95f,
    onClick: () -> Unit
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val actual by animateFloatAsState(
        targetValue = if (pressed) scale else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = .55f),
        label = "tap-scale"
    )
    this
        .graphicsLayer { scaleX = actual; scaleY = actual }
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}
