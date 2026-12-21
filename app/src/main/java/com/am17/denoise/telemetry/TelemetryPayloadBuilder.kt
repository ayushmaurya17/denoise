package com.am17.denoise.telemetry

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.am17.denoise.BuildConfig
import com.am17.denoise.data.NotificationRepository
import com.am17.denoise.data.TelemetryEventRow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Builds an anonymized telemetry JSON payload from the last 24 hours of
 * local Room notification logs. Notification titles, text bodies, OTPs,
 * and contacts are strictly excluded.
 */
object TelemetryPayloadBuilder {

    private const val TWENTY_FOUR_HOURS_MS = 24L * 60L * 60L * 1000L

    suspend fun buildLast24hPayload(
        context: Context,
        repository: NotificationRepository,
        installId: String,
        nowMillis: Long = System.currentTimeMillis(),
        batchDate: String = LocalDate.now().toString()
    ): String {
        val sinceTimestamp = nowMillis - TWENTY_FOUR_HOURS_MS
        val rows = repository.getTelemetryEventsLast24h(sinceTimestamp)
        val batteryBucket = readBatteryBucket(context)
        return buildJson(
            installId = installId,
            appVersion = BuildConfig.VERSION_NAME,
            batchDate = batchDate,
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            androidVersion = Build.VERSION.SDK_INT,
            batteryBucket = batteryBucket,
            rows = rows
        )
    }

    fun buildJson(
        installId: String,
        appVersion: String,
        batchDate: String,
        brand: String,
        model: String,
        androidVersion: Int,
        batteryBucket: String,
        rows: List<TelemetryEventRow>
    ): String {
        val device = JSONObject().apply {
            put("brand", brand)
            put("model", model)
            put("android_version", androidVersion)
            put("battery_bucket", batteryBucket)
        }

        val events = JSONArray()
        for (row in rows) {
            events.put(
                JSONObject().apply {
                    put("package", row.packageName)
                    put("channel_id", row.channelId ?: JSONObject.NULL)
                    put("category", row.category ?: JSONObject.NULL)
                    put("hour_of_day", row.hourOfDay)
                    put("count", row.count)
                    put("opened", row.opened)
                    put("woke_screen", row.wokeScreen)
                }
            )
        }

        return JSONObject().apply {
            put("install_id", installId)
            put("app_version", appVersion)
            put("batch_date", batchDate)
            put("device", device)
            put("events", events)
        }.toString()
    }

    fun readBatteryBucket(context: Context): String {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return "unknown"
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return "unknown"
        val pct = (level * 100f) / scale
        return when {
            pct < 20f -> "0-20"
            pct < 50f -> "20-50"
            pct < 80f -> "50-80"
            else -> "80-100"
        }
    }
}
