package com.estela.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.estela.music.ui.theme.Luz

@Composable
fun Equalizer(playing: Boolean, modifier: Modifier = Modifier, bars: Int = 4, height: Int = 16) {
    val transition = rememberInfiniteTransition(label = "eq")
    val values = (0 until bars).map { i ->
        val base = 260 + i * 70
        transition.animateFloat(
            initialValue = .2f + (i % 3) * .2f,
            targetValue = 1f - (i % 2) * .45f,
            animationSpec = infiniteRepeatable(
                animation = tween(base, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "barra$i"
        )
    }
    Row(
        modifier = modifier.height(height.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        values.forEachIndexed { i, value ->
            val v by value
            val alt = if (i % 2 == 0) v else (1.05f - v).coerceIn(.15f, 1f)
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((height * if (playing) alt else .28f).dp)
                    .background(
                        if (i == bars / 2) Luz else Luz.copy(alpha = .8f),
                        RoundedCornerShape(2.dp)
                    )
            )
        }
    }
}
