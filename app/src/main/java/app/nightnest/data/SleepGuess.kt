package app.nightnest.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import app.nightnest.domain.Engine

/**
 * Guesses last night from the phone's screen: the longest stretch with the screen off between
 * 20:00 yesterday and 14:00 today, if it is at least three hours. Needs usage access, which the
 * owner grants in the system settings; nothing leaves the phone.
 */
object SleepGuess {
    @Suppress("DEPRECATION")
    fun allowed(ctx: Context): Boolean {
        val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName) == AppOpsManager.MODE_ALLOWED
    }

    fun guess(ctx: Context, morning: Long): Pair<Long, Long>? {
        if (!allowed(ctx)) return null
        val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val from = Engine.at(morning - 1, 20 * 60)
        val to = minOf(Engine.at(morning, 14 * 60), System.currentTimeMillis())
        val events = runCatching { usm.queryEvents(from, to) }.getOrNull() ?: return null
        val e = UsageEvents.Event()
        var offAt = from
        var best: Pair<Long, Long>? = null
        var screenOn = true
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> { if (screenOn) { offAt = e.timeStamp; screenOn = false } }
                UsageEvents.Event.SCREEN_INTERACTIVE -> {
                    if (!screenOn) {
                        val gap = e.timeStamp - offAt
                        if (gap >= 3 * 3_600_000L && (best == null || gap > best.second - best.first)) best = offAt to e.timeStamp
                    }
                    screenOn = true
                }
            }
        }
        return best
    }
}
