package com.estela.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.LuzViva

@Composable
fun LightBorder(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    color: androidx.compose.ui.graphics.Color = Luz,
    strokeWidth: Dp = 1.6.dp,
    durationMillis: Int = 6000
) {
    val transition = rememberInfiniteTransition(label = "light-border")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(modifier = modifier) {
        val radius = CornerRadius(cornerRadius.toPx())
        val width = strokeWidth.toPx()
        val dash = PathEffect.dashPathEffect(floatArrayOf(60f, 260f), phase * 320f)
        drawRoundRect(
            color = color.copy(alpha = 0.20f),
            cornerRadius = radius,
            style = Stroke(width = width, pathEffect = dash)
        )
        drawRoundRect(
            color = color.copy(alpha = 0.10f),
            cornerRadius = radius,
            style = Stroke(width = width * 3f)
        )
        drawRoundRect(
            color = LuzViva.copy(alpha = 0.55f),
            cornerRadius = radius,
            style = Stroke(width = width * 0.9f, pathEffect = dash)
        )
    }
}
