package com.estela.music.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.estela.music.MainActivity
import com.estela.music.data.CoverStore
import com.google.common.util.concurrent.ListenableFuture

/**
 * Servicio de reproducción estándar de Media3.
 *
 * Al extender [MediaSessionService], la librería publica por sí sola:
 *  - la notificación MediaStyle con carátula y controles,
 *  - los controles de la pantalla bloqueada,
 *  - la integración con Bluetooth, auriculares y Android Auto.
 *
 * El reproductor sigue viviendo en [PlayerHolder] (misma instancia que usa la
 * app), así que la sesión solo lo envuelve para exponerlo al sistema.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class MusicService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        PlayerHolder.init(applicationContext)
        val player = PlayerHolder.exoPlayer() ?: return

        val abrirApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        session = MediaSession.Builder(this, player)
            .setSessionActivity(abrirApp)
            // Resuelve las carátulas en segundo plano (incluidas las que la
            // app extrae del propio archivo de audio) y las entrega al sistema.
            .setBitmapLoader(CacheBitmapLoader(CoverBitmapLoader(this)))
            .build()

        // La app reproduce con PlayerHolder directamente (sin MediaController),
        // así que registramos la sesión a mano para que Media3 publique la
        // notificación MediaStyle y los controles de pantalla bloqueada.
        session?.let { addSession(it) }

        // Limpia la notificación del servicio antiguo, si venía de una
        // instalación anterior.
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            nm.cancel(1)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                nm.deleteNotificationChannel("estela_playback")
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        // El reproductor es compartido con la actividad (PlayerHolder), así que
        // aquí solo se libera la sesión; el player lo gestiona la app.
        session?.release()
        session = null
        super.onDestroy()
    }

    companion object {
        /** Arranca el servicio desde la app (siempre en primer plano al pulsar reproducir). */
        fun start(context: Context) {
            context.startService(Intent(context, MusicService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MusicService::class.java))
        }
    }
}

/**
 * Cargador de carátulas para Media3. Los MediaItem usan un URI propio
 * `estela-artwork://cover/<albumId>`; aquí se traduce a la imagen real que ya
 * resuelve [CoverStore] (extraída del archivo o del proveedor de MediaStore).
 */
@androidx.annotation.OptIn(UnstableApi::class)
private class CoverBitmapLoader(private val context: Context) : BitmapLoader {
    private val delegate = DataSourceBitmapLoader(context)

    override fun supportsMimeType(mimeType: String): Boolean = true

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> =
        delegate.decodeBitmap(data)

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        val album = CoverStore.albumOf(uri)
        if (album != null) {
            val bytes = CoverStore.bytesFor(context, album)
            if (bytes != null) return delegate.decodeBitmap(bytes)
        }
        return delegate.loadBitmap(uri)
    }

    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? {
        val uri = metadata.artworkUri
        val album = uri?.let { CoverStore.albumOf(it) }
        if (album != null) {
            val bytes = CoverStore.bytesFor(context, album)
            return bytes?.let { delegate.decodeBitmap(it) }
        }
        return delegate.loadBitmapFromMetadata(metadata)
    }
}