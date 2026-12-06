package com.estela.music.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.estela.music.MainActivity
import com.estela.music.R

class MusicService : Service() {
    private val channelId = "estela_playback"
    private val notifId = 1

    override fun onCreate() {
        super.onCreate()
        PlayerHolder.init(applicationContext)
        createChannel()
        PlayerHolder.addListener(updateNotif)
    }

    private val updateNotif: () -> Unit = {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notifId, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> PlayerHolder.resume()
            ACTION_PAUSE -> PlayerHolder.pause()
            ACTION_TOGGLE -> PlayerHolder.toggle()
            ACTION_NEXT -> PlayerHolder.next()
            ACTION_PREV -> PlayerHolder.prev()
            ACTION_STOP -> {
                PlayerHolder.pause()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }
        startForeground(notifId, buildNotification())
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        PlayerHolder.removeListener(updateNotif)
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(channelId) == null) {
                val ch = NotificationChannel(channelId, "Reproducción", NotificationManager.IMPORTANCE_LOW)
                ch.description = "Controles de reproducción de Estela"
                nm.createNotificationChannel(ch)
            }
        }
    }

    private fun buildNotification(): Notification {
        val track = PlayerHolder.currentTrack
        val title = track?.title ?: "Estela"
        val text = track?.artist ?: "Tu música"

        val openIntent = Intent(this, MainActivity::class.java)
        val contentPi = PendingIntent.getActivity(this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val prevPi = servicePendingIntent(ACTION_PREV)
        val togglePi = servicePendingIntent(ACTION_TOGGLE)
        val nextPi = servicePendingIntent(ACTION_NEXT)
        val stopPi = servicePendingIntent(ACTION_STOP)

        val playIcon = if (PlayerHolder.isPlaying()) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(contentPi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(android.R.drawable.ic_media_previous, "Anterior", prevPi)
            .addAction(playIcon, if (PlayerHolder.isPlaying()) "Pausar" else "Reproducir", togglePi)
            .addAction(android.R.drawable.ic_media_next, "Siguiente", nextPi)
            .addAction(android.R.drawable.ic_delete, "Cerrar", stopPi)
            .build()
    }

    private fun servicePendingIntent(action: String): PendingIntent {
        val intent = Intent(this, MusicService::class.java).apply { this.action = action }
        return PendingIntent.getService(this, action.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    companion object {
        const val ACTION_PLAY = "com.estela.music.PLAY"
        const val ACTION_PAUSE = "com.estela.music.PAUSE"
        const val ACTION_TOGGLE = "com.estela.music.TOGGLE"
        const val ACTION_NEXT = "com.estela.music.NEXT"
        const val ACTION_PREV = "com.estela.music.PREV"
        const val ACTION_STOP = "com.estela.music.STOP"

        fun start(context: Context) {
            val intent = Intent(context, MusicService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MusicService::class.java))
        }
    }
}