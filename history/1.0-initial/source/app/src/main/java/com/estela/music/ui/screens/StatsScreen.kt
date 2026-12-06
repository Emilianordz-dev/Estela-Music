package com.estela.music.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.estela.music.data.EstelaData
import com.estela.music.model.Pista
import com.estela.music.ui.components.TrackRow
import com.estela.music.ui.theme.Fondo
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.Sup
import com.estela.music.ui.theme.Sup2
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2

@Composable
fun StatsScreen(
    onBack: () -> Unit,
    pistas: List<Pista>,
    current: Pista,
    playing: Boolean,
    liked: Set<String>,
    onLike: (String) -> Unit,
    onTrackClick: (Pista) -> Unit,
    onTrackMenu: (Pista) -> Unit,
    seleccion: Set<String> = emptySet(),
    onTrackLong: (Pista) -> Unit = {}
) {
    val semana = listOf("L" to 48, "M" to 72, "M" to 35, "J" to 90, "V" to 64, "S" to 118, "D" to 41)
    val max = semana.maxOf { it.second }
    var selected by remember { mutableStateOf(5) }
    val grow by animateFloatAsState(1f, tween(700), label = "grow")
    val top = listOf("t10", "t22", "t1", "t16", "t7").mapNotNull { id -> pistas.firstOrNull { it.id == id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Fondo),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Volver", tint = Texto) }
                Text("Estadísticas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }
        }
        item {
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Sup)
                    .padding(20.dp)
            ) {
                Text("Esta semana escuchaste", color = Texto2)
                Text(
                    "${semana.sumOf { it.second }} min",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Texto
                )
                Row(
                    modifier = Modifier.fillMaxWidth().height(130.dp).padding(top = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    semana.forEachIndexed { i, (dia, minutos) ->
                        val on = i == selected
                        Column(
                            modifier = Modifier.weight(1f).clickable { selected = i },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((100f * minutos / max * grow).dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (on) Luz else Sup2)
                            )
                            Text(
                                dia,
                                modifier = Modifier.padding(top = 7.dp),
                                color = if (on) Texto else Texto2,
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
        item {
            Text(
                "Las que más suenan",
                modifier = Modifier.padding(start = 20.dp, top = 18.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        items(top.size) { index ->
            val p = top[index]
            TrackRow(
                pista = p,
                isCurrent = p.id == current.id,
                playing = playing,
                liked = liked.contains(p.id),
                number = index + 1,
                onLike = { onLike(p.id) },
                onMenu = { onTrackMenu(p) },
                selected = seleccion.contains(p.id),
                onLongClick = { onTrackLong(p) },
                onClick = { onTrackClick(p) }
            )
        }
    }
}
