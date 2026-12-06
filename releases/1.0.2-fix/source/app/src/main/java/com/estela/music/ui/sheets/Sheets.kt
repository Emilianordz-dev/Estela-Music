package com.estela.music.ui.sheets

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToQueue
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.PlaylistRemove
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estela.music.data.EstelaData
import com.estela.music.data.SystemState
import com.estela.music.model.Lista
import com.estela.music.model.Pista
import com.estela.music.ui.components.AlbumArt
import com.estela.music.ui.components.AnimatedSwitch
import com.estela.music.ui.components.LikeHeart
import com.estela.music.ui.components.OrbitBorder
import com.estela.music.ui.components.SheetArtHeader
import com.estela.music.ui.components.SheetFrame
import com.estela.music.ui.components.SheetOption
import com.estela.music.ui.components.nCanciones
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.SobreLuz
import com.estela.music.ui.theme.Sup2
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2
import kotlinx.coroutines.delay
import kotlin.math.PI

@Composable
fun TrackMenuSheet(
    pista: Pista,
    liked: Boolean,
    onLike: () -> Unit,
    onPlayNext: () -> Unit,
    onAddQueue: () -> Unit,
    onAddToList: () -> Unit,
    onArtist: () -> Unit,
    onAlbum: () -> Unit,
    onEdit: () -> Unit,
    onRingtone: () -> Unit,
    onShare: () -> Unit,
    onInfo: () -> Unit,
    onRemoveFromList: (() -> Unit)?,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val album = EstelaData.albumes.firstOrNull { it.id == pista.album }
    val artista = EstelaData.artistas.firstOrNull { it.id == pista.artista }
    SheetFrame(onDismiss = onDismiss) {
        SheetArtHeader(
            albumId = album?.id,
            title = pista.titulo,
            subtitle = artista?.nombre ?: "",
            trackId = pista.id,
            trackUri = pista.uri,
            trailing = {
                LikeHeart(liked = liked, onToggle = onLike)
            }
        )
        SheetOption(Icons.Filled.PlaylistPlay, "Reproducir a continuación", onClick = onPlayNext)
        SheetOption(Icons.Filled.AddToQueue, "Añadir al final de la fila", onClick = onAddQueue)
        SheetOption(Icons.Filled.PlaylistAdd, "Agregar a una lista", onClick = onAddToList)
        SheetOption(Icons.Filled.Person, "Ir al artista", onClick = onArtist)
        SheetOption(Icons.Filled.Album, "Ir al álbum", onClick = onAlbum)
        SheetOption(Icons.Filled.Edit, "Editar etiquetas", onClick = onEdit)
        SheetOption(Icons.Filled.MusicNote, "Usar como tono de llamada", onClick = onRingtone)
        SheetOption(Icons.Filled.Share, "Compartir archivo", onClick = onShare)
        SheetOption(Icons.Filled.Info, "Detalles del archivo", onClick = onInfo)
        if (onRemoveFromList != null) {
            SheetOption(Icons.Filled.PlaylistRemove, "Quitar de esta lista", onClick = onRemoveFromList)
        }
        SheetOption(Icons.Filled.Delete, "Eliminar del teléfono", danger = true, onClick = onDelete)
    }
}

@Composable
fun CollectionMenuSheet(
    albumId: String?,
    title: String,
    subtitle: String,
    isAlbum: Boolean,
    isFija: Boolean,
    onPlay: () -> Unit,
    onAddQueue: () -> Unit,
    onShare: () -> Unit,
    onArtist: (() -> Unit)?,
    onRename: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    SheetFrame(onDismiss = onDismiss) {
        SheetArtHeader(albumId, title, subtitle)
        SheetOption(Icons.Filled.PlayArrow, "Reproducir", onClick = onPlay)
        SheetOption(Icons.Filled.AddToQueue, "Añadir a la fila", onClick = onAddQueue)
        SheetOption(Icons.Filled.Share, "Compartir archivos", onClick = onShare)
        if (onArtist != null) SheetOption(Icons.Filled.Person, "Ir al artista", onClick = onArtist)
        if (!isAlbum && !isFija) {
            if (onRename != null) SheetOption(Icons.Filled.Edit, "Cambiar nombre", onClick = onRename)
            if (onDelete != null) SheetOption(Icons.Filled.Delete, "Eliminar lista", danger = true, onClick = onDelete)
        }
    }
}

@Composable
fun AddToListSheet(
    lists: List<Lista>,
    ids: List<String>,
    onNewList: () -> Unit,
    onAdd: (String) -> Unit,
    onDismiss: () -> Unit
) {
    SheetFrame(title = "Agregar a una lista", onDismiss = onDismiss) {
        SheetOption(Icons.Filled.Add, "Nueva lista", onClick = onNewList)
        lists.filter { it.id != "fav" }.forEach { lista ->
            val todos = ids.isNotEmpty() && ids.all { it in lista.pistas }
            SheetOption(
                icon = Icons.Filled.PlaylistAdd,
                title = lista.titulo,
                subtitle = nCanciones(lista.pistas.size),
                selected = todos,
                onClick = { onAdd(lista.id) }
            )
        }
    }
}

@Composable
fun NewListSheet(
    onCreate: (String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    val portadas = EstelaData.albumes.take(6).map { it.id }.ifEmpty { listOf("") }
    var portada by remember { mutableStateOf(portadas.first()) }
    SheetFrame(title = "Nueva lista", onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Sup2)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = nombre,
                    onValueChange = { if (it.length <= 40) nombre = it },
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Texto),
                    singleLine = true,
                    decorationBox = { inner ->
                        if (nombre.isEmpty()) Text("Nombre de la lista", color = Texto2)
                        inner()
                    }
                )
            }
            Text("Portada", color = Texto2, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp), fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                portadas.take(3).forEach { id ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(84.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(if (portada == id) 2.dp else 0.dp, if (portada == id) Luz else Color.Transparent, RoundedCornerShape(16.dp))
                            .clickable { portada = id }
                    ) {
                        AlbumArt(id, Modifier.fillMaxSize(), corner = 16.dp)
                        if (portada == id) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Luz),
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Filled.Check, contentDescription = null, tint = SobreLuz, modifier = Modifier.size(15.dp)) }
                        }
                    }
                }
            }
            Row(modifier = Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                portadas.drop(3).forEach { id ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(84.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(if (portada == id) 2.dp else 0.dp, if (portada == id) Luz else Color.Transparent, RoundedCornerShape(16.dp))
                            .clickable { portada = id }
                    ) {
                        AlbumArt(id, Modifier.fillMaxSize(), corner = 16.dp)
                        if (portada == id) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Luz),
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Filled.Check, contentDescription = null, tint = SobreLuz, modifier = Modifier.size(15.dp)) }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .padding(top = 22.dp)
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(25.dp))
                    .background(if (nombre.isBlank()) Sup2 else Luz)
                    .clickable(enabled = nombre.isNotBlank()) { onCreate(nombre.trim(), portada) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = if (nombre.isBlank()) Texto2 else SobreLuz)
                Text(
                    "Crear lista",
                    modifier = Modifier.padding(start = 8.dp),
                    color = if (nombre.isBlank()) Texto2 else SobreLuz,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun NameSheet(
    title: String,
    initial: String,
    action: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var nombre by remember { mutableStateOf(initial) }
    SheetFrame(title = title, onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Sup2)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = nombre,
                    onValueChange = { if (it.length <= 60) nombre = it },
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Texto),
                    singleLine = true,
                    decorationBox = { inner ->
                        if (nombre.isEmpty()) Text("Escribe un nombre", color = Texto2)
                        inner()
                    }
                )
            }
            Row(
                modifier = Modifier
                    .padding(top = 18.dp)
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(25.dp))
                    .background(if (nombre.isBlank()) Sup2 else Luz)
                    .clickable(enabled = nombre.isNotBlank()) { onConfirm(nombre.trim()) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    action,
                    color = if (nombre.isBlank()) Texto2 else SobreLuz,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

val EQ_PRESETS = linkedMapOf(
    "Plano" to listOf(50, 50, 50, 50, 50),
    "Cálido" to listOf(72, 64, 52, 44, 40),
    "Voz" to listOf(34, 46, 72, 68, 48),
    "Brillante" to listOf(40, 46, 54, 70, 82),
    "Fiesta" to listOf(82, 62, 42, 62, 76)
)

@Composable
fun EqualizerSheet(
    bands: List<Int>,
    preset: String,
    bass: Boolean,
    onBand: (Int, Int) -> Unit,
    onPreset: (String) -> Unit,
    onBass: () -> Unit,
    onDismiss: () -> Unit
) {
    val nombres = listOf("60 Hz", "230 Hz", "910 Hz", "4 kHz", "14 kHz")
    SheetFrame(title = "Ecualizador", onDismiss = onDismiss) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            EQ_PRESETS.keys.forEach { nombre ->
                val on = nombre == preset
                val fondo by animateColorAsState(if (on) Luz else Sup2, tween(240), label = "preset-fondo")
                val frente by animateColorAsState(if (on) SobreLuz else Texto, tween(240), label = "preset-texto")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(fondo)
                        .clickable { onPreset(nombre) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        nombre,
                        color = frente,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            bands.forEachIndexed { i, value ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("${value - 50}", color = Texto2, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(6.dp))
                    VerticalBand(
                        value = value,
                        label = "${nombres.getOrElse(i) { "Banda ${i + 1}" }}, ${value - 50} decibelios",
                        onChange = { onBand(i, it) }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(nombres.getOrElse(i) { "" }, color = Texto2, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Sup2)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Equalizer, contentDescription = null, tint = Luz)
            Text(
                "Refuerzo de graves",
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                fontWeight = FontWeight.SemiBold
            )
            AnimatedSwitch(checked = bass, onCheckedChange = { onBass() }, contentDescription = "Refuerzo de graves")
        }
    }
}

@Composable
private fun VerticalBand(value: Int, label: String, onChange: (Int) -> Unit) {
    var arrastrando by remember { mutableStateOf(false) }
    val animado by animateFloatAsState(
        targetValue = value.toFloat(),
        animationSpec = tween(durationMillis = if (arrastrando) 0 else 220),
        label = "banda-eq"
    )
    Box(
        modifier = Modifier
            .width(38.dp)
            .height(148.dp)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value.toFloat(),
                    range = 0f..100f,
                    steps = 99
                )
                setProgress { objetivo ->
                    onChange(objetivo.toInt().coerceIn(0, 100))
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onChange((100f - offset.y / size.height * 100f).toInt().coerceIn(0, 100))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        arrastrando = true
                        onChange((100f - offset.y / size.height * 100f).toInt().coerceIn(0, 100))
                    },
                    onDrag = { change, _ ->
                        onChange((100f - change.position.y / size.height * 100f).toInt().coerceIn(0, 100))
                    },
                    onDragEnd = { arrastrando = false },
                    onDragCancel = { arrastrando = false }
                )
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            drawLine(
                color = Sup2,
                start = androidx.compose.ui.geometry.Offset(cx, 0f),
                end = androidx.compose.ui.geometry.Offset(cx, h),
                strokeWidth = w * .38f,
                cap = StrokeCap.Round
            )
            val y = h * (1f - animado / 100f)
            drawLine(
                color = Luz,
                start = androidx.compose.ui.geometry.Offset(cx, h),
                end = androidx.compose.ui.geometry.Offset(cx, y),
                strokeWidth = w * .38f,
                cap = StrokeCap.Round
            )
            drawCircle(Luz, radius = w * .38f, center = androidx.compose.ui.geometry.Offset(cx, y))
            drawCircle(SobreLuz, radius = w * .16f, center = androidx.compose.ui.geometry.Offset(cx, y))
        }
    }
}

@Composable
fun DevicesSheet(
    output: String,
    volume: Int,
    onOutput: (SystemState.SalidaAudio?) -> Unit,
    onVolume: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val salidas = remember {
        SystemState.salidasAudio(ctx).filter {
            it.device.type != AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
        }
    }
    SheetFrame(title = "Salida y volumen", onDismiss = onDismiss) {
        Text(
            "Salida de audio",
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp),
            color = Texto2,
            style = MaterialTheme.typography.labelSmall
        )
        SheetOption(
            icon = Icons.Filled.PhoneAndroid,
            title = "Este teléfono",
            subtitle = "Ruta automática del sistema",
            selected = output == "Este teléfono",
            onClick = { onOutput(null) }
        )
        salidas.forEach { salida ->
            SheetOption(
                icon = iconoSalida(salida.device.type),
                title = salida.nombre,
                subtitle = "Reproducir por esta salida",
                selected = output == salida.nombre,
                onClick = { onOutput(salida) }
            )
        }
        Text(
            "Volumen",
            modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 14.dp),
            color = Texto2,
            style = MaterialTheme.typography.labelSmall
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.VolumeDown, contentDescription = null, tint = Texto2)
            Slider(
                value = volume.toFloat(),
                onValueChange = { onVolume(it.toInt()) },
                valueRange = 0f..100f,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
                    .semantics { contentDescription = "Volumen del teléfono" },
                colors = SliderDefaults.colors(
                    thumbColor = Luz,
                    activeTrackColor = Luz,
                    inactiveTrackColor = Sup2
                )
            )
            Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = Texto2)
        }
        if (volume == 0) {
            Text(
                "Sin sonido: sube el volumen para escuchar.",
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                textAlign = TextAlign.Center,
                color = Luz,
                style = MaterialTheme.typography.labelSmall
            )
        }
        Text(
            if (volume == 0) "Sin sonido · 0 %" else "$volume %",
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            textAlign = TextAlign.Center,
            color = Texto2,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

private fun iconoSalida(tipo: Int) = when (tipo) {
    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
    AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
    26, 27, 30 -> Icons.Filled.Bluetooth // BLE headset/speaker/broadcast
    AudioDeviceInfo.TYPE_USB_HEADSET,
    AudioDeviceInfo.TYPE_USB_DEVICE,
    AudioDeviceInfo.TYPE_USB_ACCESSORY -> Icons.Filled.Usb
    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
    AudioDeviceInfo.TYPE_WIRED_HEADSET -> Icons.Filled.Headphones
    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
    AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> Icons.Filled.PhoneAndroid
    AudioDeviceInfo.TYPE_HDMI,
    AudioDeviceInfo.TYPE_HDMI_ARC,
    29 -> Icons.Filled.Devices // HDMI eARC
    else -> Icons.Filled.Speaker
}

@Composable
fun TimerSheet(
    current: Int?,
    onSet: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val opciones = listOf(
        Triple<Int?, String, String?>(null, "Desactivado", null),
        Triple(5, "5 minutos", null),
        Triple(15, "15 minutos", null),
        Triple(30, "30 minutos", null),
        Triple(60, "1 hora", null),
        Triple(-1, "Al terminar la canción", null)
    )
    SheetFrame(title = "Temporizador para dormir", onDismiss = onDismiss) {
        opciones.forEach { (valor, titulo, sub) ->
            SheetOption(
                icon = Icons.Filled.Bedtime,
                title = titulo,
                subtitle = sub,
                selected = current == valor,
                onClick = { onSet(valor) }
            )
        }
    }
}

@Composable
fun SortSheet(current: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    SheetFrame(title = "Ordenar por", onDismiss = onDismiss) {
        listOf("Recientes", "Título", "Artista").forEach { opcion ->
            SheetOption(
                icon = Icons.Filled.MusicNote,
                title = opcion,
                selected = current == opcion,
                onClick = { onPick(opcion) }
            )
        }
    }
}

@Composable
fun SpeedSheet(current: Float, onPick: (Float) -> Unit, onDismiss: () -> Unit) {
    SheetFrame(title = "Velocidad de reproducción", onDismiss = onDismiss) {
        listOf(.75f, 1f, 1.25f, 1.5f, 2f).forEach { v ->
            SheetOption(
                icon = Icons.Filled.PlayArrow,
                title = "${if (v == 1f) "1" else v.toString().removeSuffix(".0")}×",
                subtitle = if (v == 1f) "Normal" else null,
                selected = current == v,
                onClick = { onPick(v) }
            )
        }
    }
}

@Composable
fun ShareSheet(
    albumId: String?,
    title: String,
    subtitle: String,
    onSend: (String) -> Unit,
    onDismiss: () -> Unit
) {
    SheetFrame(title = "Compartir", onDismiss = onDismiss) {
        SheetArtHeader(albumId, title, subtitle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(
                "Quick Share" to Icons.Filled.Devices,
                "Bluetooth" to Icons.Filled.Bluetooth,
                "Mensajes" to Icons.Filled.Chat,
                "Correo" to Icons.Filled.Mail
            ).forEach { (nombre, icono) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(Sup2)
                            .clickable { onSend(nombre) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icono, contentDescription = null, tint = Luz)
                    }
                    Text(
                        nombre,
                        modifier = Modifier.padding(top = 7.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Texto2
                    )
                }
            }
        }
    }
}

@Composable
fun InfoSheet(pista: Pista, onDismiss: () -> Unit) {
    val album = EstelaData.albumes.firstOrNull { it.id == pista.album }
    val artista = EstelaData.artistas.firstOrNull { it.id == pista.artista }
    val campos = listOf(
        "Nombre" to pista.archivo,
        "Ubicación" to pista.ruta.ifBlank { "/storage/emulated/0/${pista.carpeta}/${pista.archivo}" },
        "Formato" to (if (pista.kbps > 0) "${pista.formato}, ${pista.kbps} kbps" else pista.formato),
        "Tamaño" to "${pista.mb} MB",
        "Duración" to "${pista.dur / 60}:${(pista.dur % 60).toString().padStart(2, '0')}",
        "Artista" to (artista?.nombre ?: ""),
        "Álbum" to (album?.let { if (it.anio > 0) "${it.titulo} · ${it.anio}" else it.titulo } ?: "")
    )
    SheetFrame(title = "Detalles del archivo", onDismiss = onDismiss) {
        campos.forEach { (clave, valor) ->
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)) {
                Text(clave, color = Texto2, style = MaterialTheme.typography.labelSmall)
                Text(valor, fontWeight = FontWeight.SemiBold, color = Texto)
            }
        }
    }
}

@Composable
fun ScanSheet(tracks: List<Pista>, onDone: () -> Unit) {
    var n by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        // El escaneo real ocurre en segundo plano; esta animación no debe
        // alargarse con bibliotecas grandes (85 ms por pista podía tardar
        // minutos con miles de canciones).
        val inicio = System.currentTimeMillis()
        val duracion = 1800L
        while (true) {
            val avance = ((System.currentTimeMillis() - inicio).toFloat() / duracion).coerceIn(0f, 1f)
            n = (tracks.size * avance).toInt().coerceIn(0, tracks.size)
            if (avance >= 1f) break
            delay(40)
        }
        n = tracks.size
        delay(550)
        onDone()
    }
    SheetFrame(title = "Escaneando", onDismiss = onDone) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScanOrb(count = n)
            Text(
                tracks.getOrNull(n - 1)?.let { "/${it.carpeta}/${it.archivo}" } ?: "Buscando archivos de audio",
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                color = Texto2,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ScanOrb(count: Int) {
    val transition = rememberInfiniteTransition(label = "scan")
    val fase by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "scan-fase"
    )
    Box(modifier = Modifier.size(150.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 8f
            val c = center
            drawCircle(Sup2, radius = r)
            drawCircle(Luz.copy(alpha = .12f), radius = r, style = Stroke(2.dp.toPx()))
            val per = 2f * PI.toFloat() * r
            val dash = per * .18f
            drawCircle(
                color = Luz,
                radius = r,
                style = Stroke(
                    width = 3.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, per - dash), fase * per)
                )
            )
            drawCircle(Luz.copy(alpha = .25f), radius = r * .72f)
        }
        Text(
            "$count",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = Texto
        )
    }
}

@Composable
fun VoiceSheet(onResult: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var lanzado by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val texto = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (res.resultCode == Activity.RESULT_OK && !texto.isNullOrBlank()) onResult(texto) else onDismiss()
    }
    LaunchedEffect(Unit) {
        if (!lanzado) {
            lanzado = true
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Di el nombre de una canción o artista")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, java.util.Locale.getDefault().toLanguageTag())
            }
            runCatching { launcher.launch(intent) }.onFailure { onDismiss() }
        }
    }
    SheetFrame(title = "Te escucho", onDismiss = onDismiss) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .padding(horizontal = 30.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val transition = rememberInfiniteTransition(label = "voz")
            (0 until 7).forEach { i ->
                val v by transition.animateFloat(
                    initialValue = .2f,
                    targetValue = .95f,
                    animationSpec = infiniteRepeatable(
                        tween(300 + i * 45, easing = LinearEasing),
                        RepeatMode.Reverse
                    ),
                    label = "voz$i"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((80 * v).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Luz.copy(alpha = .8f))
                )
            }
        }
        Text(
            "Di el nombre de una canción o artista",
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
            color = Texto2,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun FoldersSheet(
    carpetas: Map<String, Boolean>,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    SheetFrame(title = "Carpetas de música", onDismiss = onDismiss) {
        carpetas.keys.forEach { nombre ->
            val activa = carpetas[nombre] == true
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle(nombre) }
                    .padding(horizontal = 20.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Sup2),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Folder, contentDescription = null, tint = if (activa) Luz else Texto2) }
                Text(nombre, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                AnimatedSwitch(checked = activa, onCheckedChange = { onToggle(nombre) }, contentDescription = nombre)
            }
        }
    }
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val entrada = remember { Animatable(0f) }
    LaunchedEffect(Unit) { entrada.animateTo(1f, tween(250)) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = .7f * entrada.value))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(32.dp)
                .graphicsLayer {
                    val e = .88f + .12f * entrada.value
                    scaleX = e
                    scaleY = e
                    alpha = entrada.value
                }
                .clip(RoundedCornerShape(28.dp))
                .background(Sup2)
                .clickable(onClick = {})
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.size(74.dp)) {
                OrbitBorder(modifier = Modifier.fillMaxSize(), cornerRadius = 37.dp, durationMillis = 5000)
                Box(
                    modifier = Modifier
                        .padding(12.dp)
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Luz),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.MusicNote, contentDescription = null, tint = SobreLuz, modifier = Modifier.size(26.dp)) }
            }
            Text(
                "Estela",
                modifier = Modifier.padding(top = 16.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Reproductor de tu música local. Lee los archivos de audio del teléfono y muestra sus carátulas, artistas y álbumes reales.",
                modifier = Modifier.padding(top = 8.dp),
                color = Texto2,
                textAlign = TextAlign.Center
            )
            Row(
                modifier = Modifier
                    .padding(top = 18.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(Luz)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 26.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Entendido", color = SobreLuz, fontWeight = FontWeight.Bold)
            }
        }
    }
}
