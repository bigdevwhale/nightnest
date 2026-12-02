package app.nightnest.sound

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.IBinder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import app.nightnest.MainActivity
import app.nightnest.R
import app.nightnest.domain.tr
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Soft noise to fall asleep to, made on the phone (no recordings): rain is pink noise, the sea is brown
 * noise that swells and ebbs, wind is brown noise that rises and falls slowly. It fades out at the end.
 */
class Noise : Service() {
    @Volatile private var running = false
    private var thread: Thread? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) { stopNow(); return START_NOT_STICKY }
        val kind = intent?.getStringExtra("kind") ?: "rain"
        val minutes = intent?.getIntExtra("min", 30) ?: 30
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(CHANNEL, tr("Звуки сна", "Sleep sounds"), NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1, Intent(this, Noise::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        val n: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_mono)
            .setContentTitle(name(kind))
            .setContentText(tr("Затихнет через $minutes мин", "Fades out in $minutes min"))
            .setContentIntent(open)
            .addAction(0, tr("Выключить", "Stop"), stop)
            .setOngoing(true)
            .build()
        ServiceCompat.startForeground(this, 7, n, if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0)
        play(kind, minutes)
        return START_NOT_STICKY
    }

    private fun play(kind: String, minutes: Int) {
        running = false
        thread?.join(500)
        running = true
        playing = kind
        thread = Thread {
            val rate = 22050
            val buf = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(buf * 2)
                .build()
            track.play()
            val total = minutes * 60L * rate
            val fade = 90L * rate
            val chunk = ShortArray(2048)
            val rnd = Random(System.nanoTime())
            var b0 = 0.0; var b1 = 0.0; var b2 = 0.0; var brown = 0.0
            var t = 0L
            while (running && t < total) {
                for (i in chunk.indices) {
                    val white = rnd.nextDouble() * 2 - 1
                    val s = when (kind) {
                        "sea" -> {
                            brown = (brown + white * 0.02) * 0.997
                            val swell = 0.55 + 0.45 * sin(2 * PI * t / (rate * 9.0))
                            brown * 3.2 * swell
                        }
                        "wind" -> {
                            brown = (brown + white * 0.02) * 0.995
                            val gust = 0.5 + 0.5 * sin(2 * PI * t / (rate * 17.0)) * sin(2 * PI * t / (rate * 6.3))
                            brown * 2.6 * (0.4 + 0.6 * gust)
                        }
                        else -> { // rain: pink noise (Paul Kellet's economy filter)
                            b0 = 0.99765 * b0 + white * 0.0990460
                            b1 = 0.96300 * b1 + white * 0.2965164
                            b2 = 0.57000 * b2 + white * 1.0526913
                            (b0 + b1 + b2 + white * 0.1848) * 0.11
                        }
                    }
                    val left = total - t
                    val env = (if (t < rate * 3) t / (rate * 3.0) else 1.0) * (if (left < fade) left / fade.toDouble() else 1.0)
                    chunk[i] = (s.coerceIn(-1.0, 1.0) * env * 0.5 * Short.MAX_VALUE).toInt().toShort()
                    t++
                }
                track.write(chunk, 0, chunk.size)
            }
            runCatching { track.stop(); track.release() }
            if (running) stopNow()
        }.also { it.start() }
    }

    private fun stopNow() {
        running = false
        playing = ""
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() { running = false; playing = ""; super.onDestroy() }

    companion object {
        private const val CHANNEL = "sound"
        private const val STOP = "stop"
        var playing by mutableStateOf("")

        val KINDS = listOf("rain", "sea", "wind")
        fun name(kind: String) = when (kind) { "sea" -> tr("Прибой", "Surf"); "wind" -> tr("Ветер", "Wind"); else -> tr("Дождь", "Rain") }

        fun start(ctx: Context, kind: String, minutes: Int) {
            val i = Intent(ctx, Noise::class.java).putExtra("kind", kind).putExtra("min", minutes)
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i)
        }

        fun stop(ctx: Context) { if (playing.isNotEmpty()) ctx.startService(Intent(ctx, Noise::class.java).setAction(STOP)) }
    }
}
