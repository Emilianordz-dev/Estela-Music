package com.estela.music

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Surface
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.estela.music.data.EstelaData
import com.estela.music.data.MediaScanner
import com.estela.music.ui.EstelaApp
import com.estela.music.ui.theme.EstelaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    // Solo el permiso de audio condiciona el arranque. El de notificaciones es
    // opcional: si se pedía junto y el usuario lo denegaba, la app volvía a
    // mostrar el diálogo en cada apertura aunque la música ya funcionara.
    private val audioPermissions: Array<String> = if (Build.VERSION.SDK_INT >= 33) {
        arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
    } else {
        arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        )
    }

    private var contentSet = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val launcher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            scanAndSetContent()
        }
        val notifLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
        if (audioPermissions.all { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }) {
            scanAndSetContent()
        } else {
            launcher.launch(audioPermissions)
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            // Se pide aparte para que la reproducción no dependa de ella.
            runCatching { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
    }

    private fun scanAndSetContent() {
        if (contentSet) return
        contentSet = true
        lifecycleScope.launch {
            val ignorarCortos = com.estela.music.data.EstelaPrefs.bool(this@MainActivity, "ignorar_cortos", true)
            val tracks = withContext(Dispatchers.IO) { MediaScanner.scan(this@MainActivity, ignorarCortos) }
            EstelaData.poblar(tracks)
            if (tracks.isNotEmpty()) {
                com.estela.music.data.EstelaPrefs.pruneMetaOverrides(
                    this@MainActivity, tracks.map { it.id }.toSet()
                )
            }
            EstelaData.aplicarOverrides(
                com.estela.music.data.EstelaPrefs.metaOverrides(this@MainActivity)
            )
            com.estela.music.data.ReplayGainStore.clear()
            com.estela.music.playback.PlayerHolder.init(this@MainActivity)
            val temaGuardado = com.estela.music.data.EstelaPrefs.str(this@MainActivity, "aj_theme", "Noche")
            val sistemaOscuro = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
            com.estela.music.ui.theme.ThemeState.isLight.value = when (temaGuardado) {
                "Día" -> true
                "Sistema" -> !sistemaOscuro
                else -> false
            }
            setContent {
                EstelaTheme {
                    Surface {
                        EstelaApp()
                    }
                }
            }
            // Las letras se buscan DESPUÉS de mostrar la app: el barrido de
            // carpetas puede tardar y no debe retrasar el arranque. Al ser un
            // mapa de estado, la UI se actualiza sola cuando terminan.
            val manual = com.estela.music.data.EstelaPrefs.lyrics(this@MainActivity)
            val auto = withContext(Dispatchers.IO) {
                com.estela.music.data.LyricsScanner.escanear(this@MainActivity, tracks)
            }
            val resultado = LinkedHashMap<String, com.estela.music.data.Letra>(
                auto.size + manual.size
            )
            resultado.putAll(auto)
            resultado.putAll(manual)
            EstelaData.letras.clear()
            EstelaData.letras.putAll(resultado)
        }
    }
}