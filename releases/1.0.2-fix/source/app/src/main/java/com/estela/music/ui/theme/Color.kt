package com.estela.music.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color

/**
 * Estado global del tema claro/oscuro. Se inicializa al arrancar (a partir de
 * la preferencia guardada) y se actualiza desde Ajustes. Las propiedades de
 * color de abajo son getters que leen este estado, por lo que la interfaz se
 * recompone automáticamente al cambiar de tema sin tocar cada pantalla.
 */
object ThemeState {
    val isLight = mutableStateOf(false)
}

// ---------- Paleta oscura (original) ----------
private val DarkFondo = Color(0xFF1D1228)
private val DarkSup = Color(0xFF2B1C38)
private val DarkSup2 = Color(0xFF3A2749)
private val DarkLinea = Color(0x29D6BEFF)
private val DarkTexto = Color(0xFFFBF4FF)
private val DarkTexto2 = Color(0xFFBCAACA)
private val DarkLuz = Color(0xFFCDB2FF)
private val DarkLuzViva = Color(0xFFEFE5FF)
private val DarkSobreLuz = Color(0xFF2A1146)
private val DarkNav = Color(0xFF24162F)

// ---------- Paleta clara (ajustada, misma identidad morada) ----------
private val LightFondo = Color(0xFFF5F0FA)
private val LightSup = Color(0xFFFFFFFF)
private val LightSup2 = Color(0xFFEDE4F5)
private val LightLinea = Color(0x291D1228)
private val LightTexto = Color(0xFF1D1228)
private val LightTexto2 = Color(0xFFB09DCF)
private val LightLuz = Color(0xFF7A4D9C)
private val LightLuzViva = Color(0xFF5C3A80)
private val LightSobreLuz = Color(0xFFFBF4FF)
private val LightNav = Color(0xFFEDE4F5)

val Fondo get() = if (ThemeState.isLight.value) LightFondo else DarkFondo
val Sup get() = if (ThemeState.isLight.value) LightSup else DarkSup
val Sup2 get() = if (ThemeState.isLight.value) LightSup2 else DarkSup2
val Linea get() = if (ThemeState.isLight.value) LightLinea else DarkLinea
val Texto get() = if (ThemeState.isLight.value) LightTexto else DarkTexto
val Texto2 get() = if (ThemeState.isLight.value) LightTexto2 else DarkTexto2
val SelectedColor get() = if (ThemeState.isLight.value) Color(0xFFC0B5D2) else Luz
val MezclarColor get() = if (ThemeState.isLight.value) Color(0xFFC6B4DF) else Luz
val Luz get() = if (ThemeState.isLight.value) LightLuz else DarkLuz
val LuzViva get() = if (ThemeState.isLight.value) LightLuzViva else DarkLuzViva
val SobreLuz get() = if (ThemeState.isLight.value) LightSobreLuz else DarkSobreLuz
val Nav get() = if (ThemeState.isLight.value) LightNav else DarkNav

/**
 * Esquemas de Material3 construidos con los colores fijos de cada tema.
 * Antes se creaban una sola vez usando los getters dinámicos: al arrancar en
 * Noche, "LightColors" quedaba con los colores oscuros y, al cambiar a Día,
 * los textos de Material (los que no fijan color) seguían siendo claros.
 */
internal val EstelaDarkColors: ColorScheme = darkColorScheme(
    primary = DarkLuz,
    onPrimary = DarkSobreLuz,
    secondary = DarkLuzViva,
    background = DarkFondo,
    onBackground = DarkTexto,
    surface = DarkSup,
    onSurface = DarkTexto,
    surfaceVariant = DarkSup2,
    onSurfaceVariant = DarkTexto2,
    outline = DarkLuz
)

internal val EstelaLightColors: ColorScheme = lightColorScheme(
    primary = LightLuz,
    onPrimary = LightSobreLuz,
    secondary = LightLuzViva,
    background = LightFondo,
    onBackground = LightTexto,
    surface = LightSup,
    onSurface = LightTexto,
    surfaceVariant = LightSup2,
    onSurfaceVariant = LightTexto2,
    outline = LightLuz
)
