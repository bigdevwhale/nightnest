package app.nightnest.work

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.nightnest.MainActivity
import app.nightnest.R
import app.nightnest.domain.World
import app.nightnest.domain.tr
import app.nightnest.store
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** One quiet evening note, half an hour before the usual bedtime. Inexact on purpose: a few minutes either way don't matter. */
class Remind : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val w = ctx.store.now()
        val today = LocalDate.now().toEpochDay()
        val started = w.evening?.day == today
        if (w.settings.remind && w.settings.onboarded && !started) post(ctx, w)
        schedule(ctx, w)
    }

    companion object {
        private const val CHANNEL = "evening"
        private const val ID = 7

        fun schedule(ctx: Context, w: World) {
            val am = ctx.getSystemService(AlarmManager::class.java) ?: return
            val pi = PendingIntent.getBroadcast(ctx, 0, Intent(ctx, Remind::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            am.cancel(pi)
            if (!w.settings.remind) return
            val min = ((w.settings.bedMin - 30) % 1440 + 1440) % 1440
            var at = LocalDate.now().atStartOfDay().plusMinutes(min.toLong())
            if (!at.isAfter(LocalDateTime.now().plusMinutes(1))) at = at.plusDays(1)
            val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            am.setWindow(AlarmManager.RTC_WAKEUP, ms, 10 * 60_000L, pi)
        }

        private fun post(ctx: Context, w: World) {
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(CHANNEL, tr("Вечером", "In the evening"), NotificationManager.IMPORTANCE_DEFAULT))
            val who = w.creatures.filter { it.here }.let { list -> list.firstOrNull { it.fav } ?: list.randomOrNull() }
            val text = if (who != null) tr("${who.name} уже зевает. Пора готовить гнездо.", "${who.name} is yawning already. Time to get the nest ready.")
            else tr("Пора готовить гнездо и класть яйцо.", "Time to get the nest ready and lay an egg.")
            val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java).putExtra("open", "evening").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            nm.notify(ID, NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_mono)
                .setContentTitle(tr("Скоро отбой", "Bedtime soon"))
                .setContentText(text)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build())
        }
    }
}

/** Alarms don't survive a reboot or an update; set the evening note again. */
class Boot : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) = Remind.schedule(ctx, ctx.store.now())
}
