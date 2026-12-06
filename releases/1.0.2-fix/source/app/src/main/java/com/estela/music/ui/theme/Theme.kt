package com.estela.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun EstelaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (ThemeState.isLight.value) EstelaLightColors else EstelaDarkColors,
        typography = EstelaTypography,
        content = content
    )
}
