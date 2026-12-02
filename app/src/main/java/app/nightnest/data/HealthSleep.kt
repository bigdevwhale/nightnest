package app.nightnest.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import app.nightnest.domain.Engine
import java.time.Instant

/**
 * Last night from Health Connect: the phone's shared health store, where Samsung Health, Mi Fitness,
 * Zepp Life, Fitbit, Sleep as Android, watches and bands put the sleep they record. Only sleep sessions
 * are read, only while the app is open, and only when turned on in settings; nothing leaves the phone.
 */
class HealthSleep(private val context: Context) {
    private val status: Int get() = HealthConnectClient.getSdkStatus(context)

    /** Health Connect is on the phone and ready. */
    val available: Boolean get() = status == HealthConnectClient.SDK_AVAILABLE

    /** Health Connect could work here once it is installed or updated from the store. */
    val installable: Boolean get() = status == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED

    private val client: HealthConnectClient?
        get() = if (!available) null else runCatching { HealthConnectClient.getOrCreate(context) }
            .onFailure { Log.w(TAG, "client", it) }.getOrNull()

    suspend fun allowed(): Boolean {
        val c = client ?: return false
        return runCatching { READ in c.permissionController.getGrantedPermissions() }.getOrDefault(false)
    }

    /** Bed and wake of the night that ended on the morning [today] (epoch day); null if there is none or it can't be read. */
    suspend fun night(today: Long): Pair<Long, Long>? {
        val c = client ?: return null
        return runCatching {
            // A wide window: sessions that began before it or end after it are clipped by Engine.healthNight.
            val filter = TimeRangeFilter.between(
                Instant.ofEpochMilli(Engine.at(today - 1, 12 * 60)),
                Instant.ofEpochMilli(minOf(Engine.at(today, 20 * 60), System.currentTimeMillis())),
            )
            val sessions = mutableListOf<Pair<Long, Long>>()
            var page: String? = null
            do {
                val res = c.readRecords(ReadRecordsRequest(SleepSessionRecord::class, filter, pageSize = 200, pageToken = page))
                res.records.mapTo(sessions) { it.startTime.toEpochMilli() to it.endTime.toEpochMilli() }
                page = res.pageToken
            } while (page != null)
            Engine.healthNight(sessions, today)
        }.onFailure { Log.w(TAG, "read", it) }.getOrNull()
    }

    /** The store page where Health Connect can be installed or updated. */
    fun storeIntent(): Intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$PROVIDER&url=healthconnect%3A%2F%2Fonboarding"))
        .setPackage("com.android.vending")
        .putExtra("overlay", true)
        .putExtra("callerId", context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    companion object {
        private const val TAG = "HealthSleep"
        const val PROVIDER = "com.google.android.apps.healthdata"
        val READ = HealthPermission.getReadPermission(SleepSessionRecord::class)

        /** Health Connect's own screen for granting permissions. */
        fun requestContract() = PermissionController.createRequestPermissionResultContract()
    }
}
