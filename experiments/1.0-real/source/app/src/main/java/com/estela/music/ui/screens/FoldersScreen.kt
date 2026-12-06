package com.estela.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.estela.music.model.Pista
import com.estela.music.ui.components.SheetOption
import com.estela.music.ui.theme.Fondo
import com.estela.music.ui.theme.Linea
import com.estela.music.ui.theme.Luz
import com.estela.music.ui.theme.Sup
import com.estela.music.ui.theme.Sup2
import com.estela.music.ui.theme.Texto
import com.estela.music.ui.theme.Texto2

@Composable
fun FoldersScreen(
    modifier: Modifier = Modifier,
    pistas: List<Pista>,
    carpetasActivas: Map<String, Boolean>,
    onOpenFolder: (String) -> Unit,
    onRescan: () -> Unit,
    onPickFolders: () -> Unit,
    onFolderMenu: (String) -> Unit
) {
    val todas = pistas.groupBy { it.carpeta }
    val carpetas = todas.keys.sorted()
    val activas = carpetas.filter { carpetasActivas[it] != false }
    val totalMb = pistas.sumOf { it.mb.toDouble() }.toInt()

    LazyColumn(
        modifier = modifier.fillMaxSize().background(Fondo),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(bottom = 30.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Carpetas", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("${carpetas.size} carpetas · $totalMb MB", color = Texto2, style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = onRescan) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Volver a escanear", tint = Texto2)
                }
            }
        }
        item {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = Texto2, modifier = Modifier.size(18.dp))
                Text("Almacenamiento interno", color = Texto2, fontWeight = FontWeight.SemiBold)
            }
        }
        if (activas.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No hay carpetas activas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Elige al menos una carpeta para ver tu música.",
                        color = Texto2,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
        items(carpetas) { carpeta ->
            val grupo = todas[carpeta].orEmpty()
            val mb = grupo.sumOf { it.mb.toDouble() }.toInt()
            val activa = carpetasActivas[carpeta] != false
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 1.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = activa) { onOpenFolder(carpeta) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (activa) Sup2 else Sup.copy(alpha = .5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Folder,
                        contentDescription = null,
                        tint = if (activa) Luz else Texto2.copy(alpha = .4f)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        carpeta,
                        fontWeight = FontWeight.SemiBold,
                        color = if (activa) Texto else Texto2
                    )
                    Text(
                        "${grupo.size} canciones, $mb MB" + if (activa) "" else " · oculta",
                        color = Texto2,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                IconButton(onClick = { onFolderMenu(carpeta) }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Opciones", tint = Texto2)
                }
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .height(1.dp)
                    .background(Linea)
            )
        }
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text("Carpetas incluidas", fontWeight = FontWeight.Bold, color = Luz, modifier = Modifier.padding(bottom = 8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Sup)
                ) {
                    carpetas.forEach { carpeta ->
                        val activa = carpetasActivas[carpeta] != false
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onFolderMenu(carpeta) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Folder, contentDescription = null, tint = if (activa) Luz else Texto2, modifier = Modifier.size(20.dp))
                            Text(
                                carpeta,
                                modifier = Modifier.weight(1f).padding(start = 12.dp),
                                fontWeight = FontWeight.SemiBold
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = 46.dp, height = 28.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (activa) Luz else Sup2),
                                contentAlignment = if (activa) Alignment.CenterEnd else Alignment.CenterStart
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (activa) com.estela.music.ui.theme.SobreLuz else Texto2)
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Sup2)
                    .clickable(onClick = onPickFolders)
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Text("Elegir carpetas", color = Texto, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FolderSheet(
    carpeta: String,
    activa: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    com.estela.music.ui.components.SheetFrame(title = carpeta, onDismiss = onDismiss) {
        SheetOption(
            icon = Icons.Filled.Folder,
            title = if (activa) "Ocultar esta carpeta" else "Incluir esta carpeta",
            subtitle = "Se aplica al instante en toda la app",
            onClick = onToggle
        )
        SheetOption(
            icon = Icons.Filled.Refresh,
            title = "Abrir carpeta",
            subtitle = "Ver las canciones que contiene",
            onClick = onOpen
        )
        Spacer(Modifier.size(1.dp))
    }
}
