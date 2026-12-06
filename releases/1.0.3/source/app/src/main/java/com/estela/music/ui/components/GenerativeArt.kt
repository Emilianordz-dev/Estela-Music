package com.estela.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.estela.music.data.CoverStore
import com.estela.music.data.EstelaData
import com.estela.music.model.Album
import com.estela.music.model.Artista
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun colorDe(hex: String?): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex ?: "#7a4d9c")) }
        .getOrDefault(Color(0xFF7A4D9C))

fun paletaDe(album: Album?): List<Color> {
    val artista = album?.let { a -> EstelaData.artistas.firstOrNull { it.id == a.artista } }
    val base = (artista?.pal?.map { colorDe(it) } ?: emptyList()) + listOf(colorDe(album?.tinte), Color(0xFF3A2749))
    return base.distinct().take(4).ifEmpty { listOf(Color(0xFF7A4D9C), Color(0xFFE84A8A), Color(0xFFFFC15E), Color(0xFF2B1C38)) }
}

fun paletaArtista(artista: Artista?): List<Color> =
    artista?.pal?.map { colorDe(it) } ?: listOf(Color(0xFF7A4D9C), Color(0xFFE84A8A), Color(0xFFFFC15E), Color(0xFF2B1C38))

@Composable
fun AlbumArt(
    albumId: String?,
    modifier: Modifier = Modifier,
    corner: Dp = 18.dp,
    vivo: Boolean = false,
    trackId: String? = null,
    trackUri: String? = null
) {
    val context = LocalContext.current
    val album = albumId?.let { id -> EstelaData.albumes.firstOrNull { it.id == id } }
    val pal = paletaDe(album)
    // Si nos pasan una pista concreta, la carátula sale de ESE archivo. Así
    // cada canción muestra su propia imagen y no la de otra del mismo álbum.
    val porPista = trackId != null && !trackUri.isNullOrBlank()
    val artKey = if (porPista) CoverStore.trackKey(trackId!!) else albumId
    val artSource = if (porPista) trackUri else albumId?.let { EstelaData.albumSource[it] }
    var portada by remember(artKey) { mutableStateOf<Any?>(null) }
    LaunchedEffect(artKey) {
        portada = null
        if (artKey != null) {
            portada = withContext(Dispatchers.IO) {
                var arte = CoverStore.resolve(context, artKey, artSource)
                // Si el archivo no trae imagen, usa la del álbum como respaldo.
                if (arte == null && porPista && albumId != null) {
                    arte = CoverStore.resolve(context, albumId, EstelaData.albumSource[albumId])
                }
                arte
            }
        }
    }
    val transition = rememberInfiniteTransition(label = "art")
    val giro by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(42000, easing = LinearEasing), RepeatMode.Restart),
        label = "giro"
    )
    val pulso by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulso"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(pal))
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                Brush.linearGradient(
                    colors = listOf(pal[0], pal.getOrElse(1) { pal[0] }.copy(alpha = .9f), pal.last().copy(alpha = .96f)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )
            val tipo = album?.tipo ?: "abstracto"
            val k = if (vivo) pulso else 1f
            when (tipo) {
                "sol" -> dibujarSol(pal, k)
                "ventanas" -> dibujarVentanas(pal)
                "ondas" -> dibujarOndas(pal, if (vivo) giro else 0f)
                "flor" -> dibujarFlor(pal, k, if (vivo) giro * 0.15f else 0f)
                "azulejo" -> dibujarAzulejo(pal)
                "arcos" -> dibujarArcos(pal)
                "carta" -> dibujarCarta(pal)
                "media" -> dibujarMedia(pal, k)
                else -> dibujarAbstracto(pal, k)
            }
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = .10f), Color.Transparent, Color.Black.copy(alpha = .22f))
                )
            )
        }
        if (portada != null) {
            AsyncImage(
                model = portada,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
fun ArtistArt(artistaId: String?, modifier: Modifier = Modifier, corner: Dp = 999.dp) {
    val context = LocalContext.current
    val artista = artistaId?.let { id -> EstelaData.artistas.firstOrNull { it.id == id } }
    val pal = paletaArtista(artista)
    var portada by remember(artistaId) { mutableStateOf<Any?>(null) }
    LaunchedEffect(artistaId) {
        portada = null
        if (artistaId != null) {
            val album = EstelaData.albumes.firstOrNull { it.artista == artistaId }
            if (album != null) {
                portada = withContext(Dispatchers.IO) {
                    CoverStore.resolve(context, album.id, EstelaData.albumSource[album.id])
                }
            }
        }
    }
    val transition = rememberInfiniteTransition(label = "retrato")
    val brillo by transition.animateFloat(
        initialValue = .35f,
        targetValue = .7f,
        animationSpec = infiniteRepeatable(tween(3800), RepeatMode.Reverse),
        label = "brillo"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(Brush.radialGradient(listOf(pal.getOrElse(1) { pal[0] }, pal[0])))
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawRect(Brush.linearGradient(listOf(pal[0], pal.getOrElse(1) { pal[0] }), start = Offset(0f, 0f), end = Offset(w, h)))
            drawCircle(pal.getOrElse(2) { pal[1] }.copy(alpha = .5f), radius = w * .34f, center = Offset(w * .22f, h * .22f))
            drawCircle(pal.getOrElse(3) { pal[0] }.copy(alpha = .55f), radius = w * .24f, center = Offset(w * .84f, h * .78f))
            drawCircle(Color.Black.copy(alpha = .18f), radius = w * .3f, center = Offset(w * .5f, h * .54f))
            drawOval(
                color = pal.last().copy(alpha = .9f),
                topLeft = Offset(w * .18f, h * .62f),
                size = Size(w * .64f, h * .62f)
            )
            drawCircle(
                color = Color(0xFFF0D8C8).copy(alpha = .92f),
                radius = w * .19f,
                center = Offset(w * .5f, h * .42f)
            )
            drawArc(
                color = pal.getOrElse(1) { pal[0] }.copy(alpha = .85f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * .31f, h * .22f),
                size = Size(w * .38f, h * .3f)
            )
            drawCircle(Color.White.copy(alpha = brillo * .25f), radius = w * .1f, center = Offset(w * .72f, h * .16f))
        }
        if (portada != null) {
            AsyncImage(
                model = portada,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

private fun DrawScope.dibujarSol(pal: List<Color>, k: Float) {
    val w = size.width
    val h = size.height
    val cx = w * .5f
    val cy = h * .42f
    val r = w * .19f * k
    for (i in 0 until 16) {
        val ang = (i * 22.5f) * PI.toFloat() / 180f
        val x1 = cx + cos(ang) * r * 1.45f
        val y1 = cy + sin(ang) * r * 1.45f
        val x2 = cx + cos(ang) * r * 2.4f
        val y2 = cy + sin(ang) * r * 2.4f
        drawLine(pal.getOrElse(1) { Color.White }.copy(alpha = .45f), Offset(x1, y1), Offset(x2, y2), strokeWidth = w * .012f, cap = StrokeCap.Round)
    }
    drawCircle(pal.getOrElse(2) { Color.White }, radius = r, center = Offset(cx, cy))
    drawCircle(Color.White.copy(alpha = .22f), radius = r * .7f, center = Offset(cx - r * .2f, cy - r * .2f))
    for (i in 0 until 5) {
        val y = h * (.66f + i * .06f)
        drawLine(pal.getOrElse(3) { Color.Black }.copy(alpha = .55f), Offset(0f, y), Offset(w, y), strokeWidth = h * .018f)
    }
}

private fun DrawScope.dibujarVentanas(pal: List<Color>) {
    val w = size.width
    val h = size.height
    val cols = 4
    val rows = 5
    val cellW = w / cols
    val cellH = h / rows
    for (r in 0 until rows) for (c in 0 until cols) {
        val lit = (r * 3 + c * 5) % 4 == 0
        val x = c * cellW + cellW * .18f
        val y = r * cellH + cellH * .16f
        drawRoundRect(
            color = if (lit) pal.getOrElse(2) { Color(0xFFFFD166) } else pal.last().copy(alpha = .75f),
            topLeft = Offset(x, y),
            size = Size(cellW * .64f, cellH * .6f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cellW * .06f)
        )
        drawLine(Color.White.copy(alpha = .18f), Offset(x, y + cellH * .3f), Offset(x + cellW * .64f, y + cellH * .3f), strokeWidth = 1.5f)
    }
}

private fun DrawScope.dibujarOndas(pal: List<Color>, fase: Float) {
    val w = size.width
    val h = size.height
    for (i in 0 until 7) {
        val path = Path()
        val baseY = h * (.18f + i * .1f)
        var x = 0f
        while (x <= w) {
            val y = baseY + sin((x / w * 4f * PI.toFloat()) + i * .8f + fase / 40f) * h * .045f
            if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
            x += w / 60f
        }
        drawPath(path, pal.getOrElse(i % pal.size) { Color.White }.copy(alpha = .55f), style = Stroke(width = h * .012f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.dibujarFlor(pal: List<Color>, k: Float, giro: Float) {
    val w = size.width
    val h = size.height
    val cx = w * .5f
    val cy = h * .48f
    rotate(giro, Offset(cx, cy)) {
        for (i in 0 until 8) {
            rotate(i * 45f, Offset(cx, cy)) {
                drawOval(
                    color = pal.getOrElse(i % 2) { Color.White }.copy(alpha = .7f),
                    topLeft = Offset(cx - w * .1f, cy - h * .34f),
                    size = Size(w * .2f, h * .3f * k)
                )
            }
        }
    }
    drawCircle(pal.getOrElse(2) { Color(0xFFFFD166) }, radius = w * .1f * k, center = Offset(cx, cy))
    drawCircle(Color.White.copy(alpha = .35f), radius = w * .04f, center = Offset(cx, cy))
    drawCircle(pal.last().copy(alpha = .5f), radius = w * .4f, center = Offset(w * .86f, h * .9f))
}

private fun DrawScope.dibujarAzulejo(pal: List<Color>) {
    val w = size.width
    val h = size.height
    val n = 5
    val cw = w / n
    val ch = h / n
    for (r in 0 until n) for (c in 0 until n) {
        val x = c * cw
        val y = r * ch
        val color = pal.getOrElse((r + c) % pal.size) { Color.White }.copy(alpha = .55f)
        drawRect(color.copy(alpha = .16f), Offset(x, y), Size(cw, ch))
        drawLine(color, Offset(x + cw / 2, y + ch * .12f), Offset(x + cw * .88f, y + ch / 2), strokeWidth = h * .008f)
        drawLine(color, Offset(x + cw * .88f, y + ch / 2), Offset(x + cw / 2, y + ch * .88f), strokeWidth = h * .008f)
        drawLine(color, Offset(x + cw / 2, y + ch * .88f), Offset(x + cw * .12f, y + ch / 2), strokeWidth = h * .008f)
        drawLine(color, Offset(x + cw * .12f, y + ch / 2), Offset(x + cw / 2, y + ch * .12f), strokeWidth = h * .008f)
        drawCircle(color.copy(alpha = .8f), radius = cw * .06f, center = Offset(x + cw / 2, y + ch / 2))
    }
}

private fun DrawScope.dibujarArcos(pal: List<Color>) {
    val w = size.width
    val h = size.height
    for (i in 0 until 4) {
        val left = w * (.08f + i * .12f)
        val right = w * (.92f - i * .12f)
        val top = h * (.16f + i * .1f)
        val path = Path().apply {
            moveTo(left, h * .92f)
            lineTo(left, top + (right - left) / 2)
            cubicTo(left, top, right, top, right, top + (right - left) / 2)
            lineTo(right, h * .92f)
        }
        drawPath(path, pal.getOrElse(i % pal.size) { Color.White }.copy(alpha = .45f), style = Stroke(width = w * .014f))
    }
    drawRect(pal.last().copy(alpha = .35f), Offset(0f, h * .86f), Size(w, h * .14f))
}

private fun DrawScope.dibujarCarta(pal: List<Color>) {
    val w = size.width
    val h = size.height
    val left = w * .12f
    val top = h * .22f
    val right = w * .88f
    val bottom = h * .78f
    drawRoundRect(
        color = Color(0xFFF6EEDC),
        topLeft = Offset(left, top),
        size = Size(right - left, bottom - top),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * .03f)
    )
    val path = Path().apply {
        moveTo(left, top)
        lineTo(w * .5f, h * .55f)
        lineTo(right, top)
    }
    drawPath(path, pal.getOrElse(1) { Color.White }.copy(alpha = .8f), style = Stroke(width = w * .018f))
    for (i in 0 until 3) {
        val y = h * (.62f + i * .05f)
        drawLine(Color(0xFF8A7A66).copy(alpha = .5f), Offset(w * .2f, y), Offset(w * .7f, y), strokeWidth = 2.5f)
    }
    drawRect(pal.getOrElse(2) { Color.White }.copy(alpha = .9f), Offset(w * .7f, h * .26f), Size(w * .12f, h * .1f))
    drawCircle(pal.getOrElse(3) { Color.White }.copy(alpha = .5f), radius = w * .2f, center = Offset(w * .9f, h * .9f))
}

private fun DrawScope.dibujarMedia(pal: List<Color>, k: Float) {
    val w = size.width
    val h = size.height
    drawCircle(pal.getOrElse(2) { Color.White }.copy(alpha = .75f), radius = w * .3f * k, center = Offset(w * .5f, h * .42f))
    drawCircle(pal[0].copy(alpha = .88f), radius = w * .26f, center = Offset(w * .6f, h * .36f))
    for (i in 0 until 22) {
        val x = (i * 53 % 100) / 100f * w
        val y = (i * 37 % 100) / 100f * h
        drawCircle(Color.White.copy(alpha = .5f), radius = w * .006f, center = Offset(x, y))
    }
    drawRect(pal.last().copy(alpha = .5f), Offset(0f, h * .8f), Size(w, h * .2f))
}

private fun DrawScope.dibujarAbstracto(pal: List<Color>, k: Float) {
    val w = size.width
    val h = size.height
    drawCircle(pal.getOrElse(1) { Color.White }.copy(alpha = .7f), radius = w * .28f * k, center = Offset(w * .3f, h * .3f))
    drawCircle(pal.getOrElse(2) { Color.White }.copy(alpha = .6f), radius = w * .22f, center = Offset(w * .72f, h * .62f))
    drawCircle(pal.getOrElse(3) { Color.White }.copy(alpha = .5f), radius = w * .14f, center = Offset(w * .62f, h * .26f))
}