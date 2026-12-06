package com.estela.music.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.text.font.FontWeight
import com.estela.music.ui.theme.ThemeState
import androidx.compose.ui.unit.dp
import com.estela.music.BuildConfig
import com.estela.music.data.EstelaPrefs
import com.estela.music.ui.components.AnimatedSwitch
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.SobreLuz
import com.estela.music.ui.theme.Sup
import com.estela.music.ui.theme.Sup2
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    eqPreset: String,
    speed: Float,
    timer: Int?,
    carpetasActivas: Map<String, Boolean>,
    cortos: Boolean = true,
    onCortos: (Boolean) -> Unit = {},
    desconectar: Boolean = true,
    onDesconectar: (Boolean) -> Unit = {},
    vibrar: Boolean = true,
    onVibrar: (Boolean) -> Unit = {},
    continuo: Boolean = true,
    onContinuo: (Boolean) -> Unit = {},
    fundido: Float = 0f,
    onFundido: (Float) -> Unit = {},
    nivelar: Boolean = false,
    onNivelar: (Boolean) -> Unit = {},
    onOpenEqualizer: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenFolders: () -> Unit,
    onRescan: () -> Unit,
    accesoTodoLetras: Boolean = false,
    onOpenLyricsAccess: () -> Unit = {},
    onOpenWelcome: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenShade: () -> Unit,
    onToggleFolder: (String) -> Unit
) {
    val ctx = LocalContext.current
    val sistemaOscuro = isSystemInDarkTheme()
    var theme by remember { mutableStateOf(EstelaPrefs.str(ctx, "aj_theme", "Noche")) }
    // Aplicar el tema guardado al estado global al entrar.
    LaunchedEffect(theme, sistemaOscuro) {
        ThemeState.isLight.value = when (theme) {
            "Día" -> true
            "Sistema" -> !sistemaOscuro
            else -> false
        }
    }
    var marco by remember { mutableStateOf(EstelaPrefs.bool(ctx, "aj_marco", true)) }
    var botones by remember { mutableStateOf(EstelaPrefs.bool(ctx, "aj_botones", true)) }
    var brillo by remember { mutableStateOf(EstelaPrefs.str(ctx, "aj_brillo", "Media")) }
    var rapidez by remember { mutableStateOf(EstelaPrefs.float(ctx, "aj_rapidez", 50f)) }

    val carpetasActivasTxt = carpetasActivas.count { it.value }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 30.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Texto)
                }
                Text("Ajustes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }
        }
        item {
            Group("Apariencia") {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Tema", fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Sup2)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Noche", "Día", "Sistema").forEach { t ->
                            val on = theme == t
                            val fondo by animateColorAsState(if (on) Luz else Sup2, tween(240), label = "tema-fondo")
                            val frente by animateColorAsState(if (on) SobreLuz else Texto, tween(240), label = "tema-texto")
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(fondo)
                                    .clickable { theme = t; EstelaPrefs.setStr(ctx, "aj_theme", t) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(t, color = frente, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Text(
                        "Tema aplicado al instante a toda la app.",
                        color = Texto2,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
        item {
            Group("La estela de luz") {
                SwitchRow("Luz en el marco", "Recorre el borde de la pantalla", marco) { marco = it; EstelaPrefs.setBool(ctx, "aj_marco", it) }
                SwitchRow("Luz en los botones", "Recorre los controles principales", botones) { botones = it; EstelaPrefs.setBool(ctx, "aj_botones", it) }
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Intensidad", fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Suave", "Media", "Viva").forEach { t ->
                            val on = brillo == t
                            val fondo by animateColorAsState(if (on) Luz else Sup2, tween(240), label = "brillo-fondo")
                            val frente by animateColorAsState(if (on) SobreLuz else Texto, tween(240), label = "brillo-texto")
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(fondo)
                                    .clickable { brillo = t; EstelaPrefs.setStr(ctx, "aj_brillo", t) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(t, color = frente, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                SliderRow("Velocidad", rapidez) { rapidez = it; EstelaPrefs.setFloat(ctx, "aj_rapidez", it) }
            }
        }
        item {
            Group("Reproducción") {
                SliderRow("Fundido de salida y entrada", fundido, suffix = " s", range = 0f..12f) { onFundido(it) }
                Text(
                    "Desvanece el final de una canción y el comienzo de la siguiente.",
                    color = Texto2,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
                SwitchRow("Sin pausas", "Une las canciones de un mismo disco", continuo) { onContinuo(it) }
                SwitchRow("Nivelar volumen", "Usa ReplayGain real de tus archivos", nivelar) { onNivelar(it) }
                LinkRow(
                    Icons.Filled.Equalizer,
                    "Ecualizador",
                    if (eqPreset == "Plano") "Plano" else eqPreset
                ) { onOpenEqualizer() }
                LinkRow(
                    Icons.Filled.Speed,
                    "Velocidad de reproducción",
                    "${if (speed == 1f) "1" else speed.toString().removeSuffix(".0")}×"
                ) { onOpenSpeed() }
                LinkRow(
                    Icons.Filled.Bedtime,
                    "Temporizador para dormir",
                    when (timer) {
                        null -> "Desactivado"
                        -1 -> "Al terminar la canción"
                        else -> "$timer min"
                    }
                ) { onOpenTimer() }
            }
        }
        item {
            Group("Tus archivos") {
                LinkRow(
                    Icons.Filled.Folder,
                    "Carpetas de música",
                    "$carpetasActivasTxt de ${carpetasActivas.size} incluidas"
                ) { onOpenFolders() }
                LinkRow(Icons.Filled.Refresh, "Volver a escanear", "Busca canciones nuevas") { onRescan() }
                LinkRow(
                    Icons.Filled.Lyrics,
                    "Letras automáticas",
                    if (accesoTodoLetras) "Activo: detecta y asigna .lrc y .str"
                    else "Da acceso a todos los archivos para leerlas"
                ) { onOpenLyricsAccess() }
                SwitchRow("Ignorar audios cortos", "Menos de 30 segundos, como notas de voz", cortos) { onCortos(it) }
            }
        }
        item {
            Group("General") {
                SwitchRow("Vibración al tocar", "", vibrar) { onVibrar(it) }
                SwitchRow("Desconectar al salir", "Pausa si se desconectan los audífonos", desconectar) { onDesconectar(it) }
                LinkRow(Icons.Filled.Notifications, "Notificaciones", "Abre los controles del sistema para Estela") { onOpenNotificationSettings() }
                LinkRow(Icons.Filled.Notifications, "Vista previa del reproductor", "Panel de control tal como se ve en la app") { onOpenShade() }
                LinkRow(Icons.Filled.Refresh, "Ver la bienvenida", "Repite los primeros pasos") { onOpenWelcome() }
                LinkRow(Icons.Filled.Info, "Acerca de Estela", "Versión ${BuildConfig.VERSION_NAME}") { onOpenAbout() }
            }
        }
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Carpetas activas", color = Luz, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Sup)
                ) {
                    carpetasActivas.keys.forEach { nombre ->
                        val activa = carpetasActivas[nombre] == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleFolder(nombre) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Folder, contentDescription = null, tint = if (activa) Luz else Texto2, modifier = Modifier.size(20.dp))
                            Text(nombre, modifier = Modifier.weight(1f).padding(start = 12.dp), fontWeight = FontWeight.SemiBold)
                            AnimatedSwitch(checked = activa, onCheckedChange = { onToggleFolder(nombre) }, contentDescription = nombre)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(title, color = Luz, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp, bottom = 6.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Sup)
        ) { content() }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (subtitle.isNotEmpty()) Text(subtitle, color = Texto2, style = MaterialTheme.typography.labelSmall)
        }
        AnimatedSwitch(checked = checked, onCheckedChange = onChange, contentDescription = title)
    }
}

@Composable
private fun SliderRow(
    title: String,
    value: Float,
    suffix: String = "",
    range: ClosedFloatingPointRange<Float> = 0f..100f,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row {
            Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("${value.toInt()}$suffix", color = Texto2)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.semantics { contentDescription = title }
        )
    }
}

@Composable
private fun LinkRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Texto2, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Texto2, style = MaterialTheme.typography.labelSmall)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Texto2)
    }
}
