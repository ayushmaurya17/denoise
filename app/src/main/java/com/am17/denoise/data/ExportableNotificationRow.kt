package com.am17.denoise.data

/**
 * Privacy-safe SQL projection for opt-in anonymized JSON export.
 *
 * Intentionally omits `title`, `text`, and `sbnKey` at the SQL query level so
 * human-readable notification content is never loaded into memory during export.
 */
data class ExportableNotificationRow(
    val packageName: String,
    val channelId: String?,
    val hourOfDay: Int,
    val dayOfWeek: Int,
    val category: String,
    val wasOpened: Boolean,
    val wokeScreen: Boolean
)
