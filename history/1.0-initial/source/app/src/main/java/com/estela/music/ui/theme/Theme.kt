package com.estela.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColors = darkColorScheme(
    primary = Luz,
    onPrimary = SobreLuz,
    secondary = LuzViva,
    background = Fondo,
    surface = Sup,
    onBackground = Texto,
    onSurface = Texto
)

@Composable
fun EstelaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = EstelaTypography,
        content = content
    )
}
