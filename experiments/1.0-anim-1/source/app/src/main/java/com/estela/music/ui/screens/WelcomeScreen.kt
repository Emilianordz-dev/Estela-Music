package com.estela.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.takeOrElse
import com.estela.music.model.Pista
import com.estela.music.ui.components.AlbumArt
import com.estela.music.ui.components.OrbitBorder
import com.estela.music.ui.theme.Fondo
import com.estela.music.ui.theme.Linea
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.SobreLuz
import com.estela.music.ui.theme.Sup
import com.estela.music.ui.theme.Sup2
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2
import kotlinx.coroutines.delay

@Composable
fun WelcomeScreen(
    pistas: List<Pista>,
    carpetas: Map<String, Boolean>,
    onToggleFolder: (String) -> Unit,
    onFinish: () -> Unit
) {
    var paso by remember { mutableIntStateOf(0) }
    var escaneando by remember { mutableStateOf(false) }
    var pedirPermiso by remember { mutableStateOf(false) }
    var cuenta by remember { mutableIntStateOf(0) }
    var ruta by remember { mutableStateOf("/Música") }

    LaunchedEffect(escaneando) {
        if (!escaneando) return@LaunchedEffect
        cuenta = 0
        while (cuenta < pistas.size) {
            delay(80)
            cuenta++
            pistas.getOrNull(cuenta - 1)?.let { ruta = "/${it.carpeta}/${it.archivo}" }
        }
        delay(650)
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF241534), Fondo, Fondo)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .padding(top = 24.dp, bottom = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(44.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) { i ->
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (i == paso) 28.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (i == paso) Luz else Sup2)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (!escaneando) {
                    Text(
                        "Saltar",
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onFinish)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        color = Texto2,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            AnimatedContent(
                targetState = if (escaneando) 3 else paso,
                transitionSpec = {
                    (fadeIn(tween(320)) + slideInHorizontally { it / 5 }) togetherWith
                        (fadeOut(tween(160)) + slideOutHorizontally { -it / 5 })
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "intro"
            ) { actual ->
                Column(
                    modifier = Modifier.fillMaxSize().padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    when (actual) {
                        0 -> {
                            val collage = com.estela.music.data.EstelaData.albumes.take(6)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CollageArt(0, collage.getOrNull(0)?.id, Modifier.weight(1f))
                                    CollageArt(1, collage.getOrNull(1)?.id, Modifier.weight(1f), offset = 18.dp)
                                    CollageArt(2, collage.getOrNull(2)?.id, Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CollageArt(3, collage.getOrNull(3)?.id, Modifier.weight(1f))
                                    CollageArt(4, collage.getOrNull(4)?.id, Modifier.weight(1f), offset = 18.dp)
                                    CollageArt(5, collage.getOrNull(5)?.id, Modifier.weight(1f))
                                }
                            }
                            Spacer(Modifier.height(28.dp))
                            Text(
                                "Tu música\ndeja estela",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = MaterialTheme.typography.headlineLarge.fontSize.takeOrElse { 34.sp } * 1.3f
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = MaterialTheme.typography.headlineLarge.lineHeight.takeOrElse { MaterialTheme.typography.headlineLarge.fontSize } * 1.05f
                            )
                            Text(
                                "Los archivos de tu teléfono, ordenados y a un toque. Sin cuentas ni internet.",
                                color = Texto2,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        1 -> {
                            Text(
                                "¿Dónde está\ntu música?",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = MaterialTheme.typography.headlineLarge.fontSize.takeOrElse { 34.sp } * 1.3f
                                ),
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text("Elige las carpetas que quieres escuchar.", color = Texto2)
                            Spacer(Modifier.height(14.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                carpetas.keys.forEach { nombre ->
                                    val on = carpetas[nombre] == true
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .clip(RoundedCornerShape(if (on) 25.dp else 16.dp))
                                            .background(if (on) Luz else Sup)
                                            .clickable { onToggleFolder(nombre) }
                                            .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Filled.Folder,
                                            contentDescription = null,
                                            tint = if (on) SobreLuz else Luz,
                                            modifier = Modifier.size(21.dp)
                                        )
                                        Text(
                                            nombre,
                                            modifier = Modifier.padding(start = 12.dp).weight(1f),
                                            color = if (on) SobreLuz else Texto,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            if (on) "Incluida" else "Oculta",
                                            color = if (on) SobreLuz.copy(alpha = .7f) else Texto2,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                        2 -> {
                            Box(
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                                contentAlignment = Alignment.Center
                            ) {
                                OrbitBorder(
                                    modifier = Modifier.size(170.dp),
                                    cornerRadius = 85.dp,
                                    durationMillis = 6000
                                )
                                Box(
                                    modifier = Modifier
                                        .size(150.dp)
                                        .clip(CircleShape)
                                        .background(Sup),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = Luz,
                                        modifier = Modifier.size(56.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(28.dp))
                            Text(
                                "Trae tu música",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = MaterialTheme.typography.headlineLarge.fontSize.takeOrElse { 34.sp } * 1.3f
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "Estela buscará las canciones guardadas en tu teléfono. Nada sale de tu dispositivo.",
                                color = Texto2,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        else -> {
                            Box(
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                                contentAlignment = Alignment.Center
                            ) {
                                ScanCircle()
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "$cuenta",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontSize = MaterialTheme.typography.headlineLarge.fontSize.takeOrElse { 34.sp } * 1.5f
                                        ),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        "de ${pistas.size}",
                                        color = Texto2,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            Spacer(Modifier.height(28.dp))
                            Text(
                                "Buscando canciones",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = MaterialTheme.typography.headlineLarge.fontSize.takeOrElse { 34.sp } * 1.3f
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                ruta,
                                color = Texto2,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            if (!escaneando) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            if (paso == 1 && carpetas.values.none { it }) Sup2
                            else Luz
                        )
                        .clickable(enabled = paso != 1 || carpetas.values.any { it }) {
                            if (paso < 2) paso++ else pedirPermiso = true
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        listOf("Empezar", "Continuar", "Buscar mi música")[paso],
                        color = if (paso == 1 && carpetas.values.none { it }) Texto2 else SobreLuz,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    "Nada sale de tu dispositivo",
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    color = Texto2,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        AnimatedVisibility(
            visible = pedirPermiso,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = .66f))
                    .clickable { pedirPermiso = false },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .padding(26.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(Sup2)
                        .clickable { }
                        .padding(24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Sup),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Folder,
                            contentDescription = null,
                            tint = Luz,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text(
                        "Permitir acceso a tus archivos",
                        modifier = Modifier.padding(top = 16.dp),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Texto
                    )
                    Text(
                        "Estela necesita leer las carpetas de audio del teléfono para encontrar tus canciones. No se envía nada a internet.",
                        modifier = Modifier.padding(top = 10.dp),
                        color = Texto2,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier.padding(top = 22.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    pedirPermiso = false
                                    onFinish()
                                }
                                .padding(horizontal = 16.dp, vertical = 11.dp)
                        ) {
                            Text("No permitir", color = Luz, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Luz)
                                .clickable {
                                    pedirPermiso = false
                                    escaneando = true
                                }
                                .padding(horizontal = 20.dp, vertical = 11.dp)
                        ) {
                            Text("Permitir", color = SobreLuz, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollageArt(index: Int, albumId: String?, modifier: Modifier = Modifier, offset: androidx.compose.ui.unit.Dp = 0.dp) {
    AlbumArt(
        albumId,
        modifier
            .padding(top = offset)
            .height(112.dp),
        corner = if (index % 2 == 0) 999.dp else 26.dp
    )
}

@Composable
private fun ScanCircle() {
    val transition = rememberInfiniteTransition(label = "intro-scan")
    val fase by transition.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "intro-fase"
    )
    val pulso by transition.animateFloat(
        .92f,
        1.04f,
        infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "intro-pulso"
    )
    Box(modifier = Modifier.size(160.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 10f
            drawCircle(Sup, radius = r)
            drawCircle(Luz.copy(alpha = .12f), radius = r * pulso, style = Stroke(2.dp.toPx()))
            val per = 2f * Math.PI.toFloat() * r
            val dash = per * .2f
            drawCircle(
                color = Luz,
                radius = r,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, per - dash), fase * per)
                )
            )
            drawCircle(
                color = Luz.copy(alpha = .2f),
                radius = r * .78f,
                center = Offset(center.x, center.y)
            )
            drawCircle(Linea, radius = r * .78f, style = Stroke(1.dp.toPx()))
        }
    }
}
