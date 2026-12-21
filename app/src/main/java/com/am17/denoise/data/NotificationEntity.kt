package com.am17.denoise.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.am17.denoise.classifier.NotificationCategory

/**
 * Local-only notification log entry stored on-device in Room (SQLite).
 *
 * Privacy note: [title] and [text] are stored strictly on-device for the user's Vault
 * history and must never be included in any future anonymized export.
 */
@Entity(
    tableName = "notifications",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["packageName"]),
        Index(value = ["hourOfDay"]),
        Index(value = ["category"]),
        Index(value = ["sbnKey"])
    ]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val sbnKey: String,
    val packageName: String,
    val appName: String,
    val channelId: String? = null,
    val channelName: String? = null,
    val title: String? = null,
    val text: String? = null,
    val timestamp: Long,
    val hourOfDay: Int,
    val dayOfWeek: Int,
    val category: String = NotificationCategory.OTHER.name,
    val isProtected: Boolean = false,
    val isExcludedFromReport: Boolean = false,
    val wasOpened: Boolean = false,
    val wasDismissed: Boolean = false,
    val wokeScreen: Boolean = false
)
