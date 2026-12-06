package com.estela.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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

private val LightColors = lightColorScheme(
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
        colorScheme = if (ThemeState.isLight.value) LightColors else DarkColors,
        typography = EstelaTypography,
        content = content
    )
}
