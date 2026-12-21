package com.am17.denoise.data

import com.am17.denoise.classifier.ExcludedPackages
import org.json.JSONArray
import org.json.JSONObject

/**
 * Immutable result of running the anonymized JSON export pipeline.
 */
data class AnonymizedExportResult(
    val json: String,
    val recordCount: Int,
    val droppedExcludedCount: Int
)

/**
 * Mandatory sanitization pipeline for opt-in anonymized JSON export
 * (see `skills/anonymized-export.md`).
 *
 * Guarantees:
 *  1. Hard-strips any row whose `packageName` is in [ExcludedPackages].
 *  2. Operates strictly on [ExportableNotificationRow], which omits `title`, `text`,
 *     `subText`, and `sbnKey` at the SQL query level.
 *  3. Uses only Android's built-in `org.json` APIs (zero extra dependencies).
 */
object AnonymizedJsonExporter {

    private const val INDENT_SPACES = 2

    fun buildJson(
        rows: List<ExportableNotificationRow>,
        deviceBrand: String,
        androidSdk: Int,
        excludedPackages: Set<String> = ExcludedPackages.DEFAULT_EXCLUDED_MESSAGING_PACKAGES
    ): AnonymizedExportResult {
        val normalizedBrand = deviceBrand.trim().lowercase()
        val jsonArray = JSONArray()
        var droppedCount = 0

        for (row in rows) {
            // Defense-in-depth: hard-strip excluded messaging packages even if present in DB.
            if (ExcludedPackages.isExcluded(row.packageName, excludedPackages)) {
                droppedCount++
                continue
            }

            val obj = JSONObject().apply {
                put("device_brand", normalizedBrand)
                put("android_sdk", androidSdk)
                put("package_name", row.packageName)
                put("channel_id", row.channelId ?: JSONObject.NULL)
                put("hour_of_day", row.hourOfDay)
                put("day_of_week", row.dayOfWeek)
                put("category", row.category)
                put("was_opened", row.wasOpened)
                put("woke_screen", row.wokeScreen)
            }
            jsonArray.put(obj)
        }

        return AnonymizedExportResult(
            json = jsonArray.toString(INDENT_SPACES),
            recordCount = jsonArray.length(),
            droppedExcludedCount = droppedCount
        )
    }
}
