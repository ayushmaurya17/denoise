package com.am17.denoise.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for local notification logs.
 *
 * Milestone v0.1 provides silent insertion, interaction updates (`wasOpened` /
 * `wasDismissed`), and reactive observation for the Vault screen.
 * Aggregation queries using SQL `GROUP BY` will be added in Milestone v0.3.
 */
@Dao
interface NotificationDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: NotificationEntity): Long

    @Query(
        """
        UPDATE notifications
        SET wasOpened = 1
        WHERE id = (
            SELECT id FROM notifications
            WHERE sbnKey = :sbnKey
            ORDER BY timestamp DESC
            LIMIT 1
        )
        """
    )
    suspend fun markOpenedByKey(sbnKey: String): Int

    @Query(
        """
        UPDATE notifications
        SET wasDismissed = 1
        WHERE id = (
            SELECT id FROM notifications
            WHERE sbnKey = :sbnKey
            ORDER BY timestamp DESC
            LIMIT 1
        )
        """
    )
    suspend fun markDismissedByKey(sbnKey: String): Int

    @Query(
        """
        SELECT COUNT(*) FROM notifications
        WHERE packageName = :packageName
          AND channelId IS :channelId
          AND timestamp >= :sinceTimestamp
        """
    )
    suspend fun countRecentByPackageAndChannel(
        packageName: String,
        channelId: String?,
        sinceTimestamp: Long
    ): Int

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM notifications
            WHERE packageName = :packageName
              AND channelId IS :channelId
              AND title IS :title
              AND text IS :text
              AND timestamp = :timestamp
        )
        """
    )
    suspend fun existsExactDuplicate(
        packageName: String,
        channelId: String?,
        title: String?,
        text: String?,
        timestamp: Long
    ): Boolean

    @Query(
        """
        SELECT
            COUNT(*) AS totalCount,
            COALESCE(SUM(CASE WHEN wasOpened = 1 THEN 1 ELSE 0 END), 0) AS openedCount,
            COALESCE(SUM(CASE WHEN wasDismissed = 1 THEN 1 ELSE 0 END), 0) AS dismissedCount,
            COALESCE(SUM(CASE WHEN wokeScreen = 1 THEN 1 ELSE 0 END), 0) AS wokeScreenCount
        FROM notifications
        WHERE timestamp >= :sinceTimestamp
        """
    )
    fun observeNoiseSummary(sinceTimestamp: Long): Flow<NoiseSummaryRow>

    @Query(
        """
        SELECT hourOfDay, COUNT(*) AS count
        FROM notifications
        WHERE timestamp >= :sinceTimestamp
        GROUP BY hourOfDay
        ORDER BY hourOfDay ASC
        """
    )
    fun observeHourlyNoise(sinceTimestamp: Long): Flow<List<HourlyNoiseRow>>

    @Query(
        """
        SELECT
            packageName,
            MAX(appName) AS appName,
            channelId,
            MAX(channelName) AS channelName,
            COUNT(*) AS totalCount,
            COALESCE(SUM(CASE WHEN wasOpened = 1 THEN 1 ELSE 0 END), 0) AS openedCount,
            COALESCE(SUM(CASE WHEN wasDismissed = 1 THEN 1 ELSE 0 END), 0) AS dismissedCount,
            COALESCE(SUM(CASE WHEN wokeScreen = 1 THEN 1 ELSE 0 END), 0) AS wokeScreenCount
        FROM notifications
        WHERE timestamp >= :sinceTimestamp
        GROUP BY packageName, channelId
        ORDER BY totalCount DESC
        """
    )
    fun observeChannelAudit(sinceTimestamp: Long): Flow<List<ChannelAuditRow>>

    @Query(
        """
        SELECT
            packageName,
            channelId,
            hourOfDay,
            dayOfWeek,
            category,
            wasOpened,
            wokeScreen
        FROM notifications
        WHERE isProtected = 0
          AND isExcludedFromReport = 0
        ORDER BY timestamp DESC
        """
    )
    suspend fun getExportableNotifications(): List<ExportableNotificationRow>

    @Query(
        """
        SELECT
            packageName,
            MAX(appName) AS appName,
            channelId,
            COUNT(*) AS totalAlerts,
            COALESCE(SUM(CASE WHEN wasOpened = 1 THEN 1 ELSE 0 END), 0) AS openedAlerts
        FROM notifications
        WHERE timestamp >= :sinceTimestamp
        GROUP BY packageName, channelId
        ORDER BY totalAlerts DESC
        """
    )
    fun observeAutoRuleCandidates(sinceTimestamp: Long): Flow<List<AutoRuleSuggestion>>

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications")
    fun observeCount(): Flow<Int>

    @Query(
        """
        SELECT
            packageName,
            channelId,
            category,
            hourOfDay,
            COUNT(*) AS count,
            COALESCE(SUM(CASE WHEN wasOpened = 1 THEN 1 ELSE 0 END), 0) AS opened,
            COALESCE(SUM(CASE WHEN wokeScreen = 1 THEN 1 ELSE 0 END), 0) AS wokeScreen
        FROM notifications
        WHERE timestamp >= :sinceTimestamp
          AND isProtected = 0
          AND isExcludedFromReport = 0
        GROUP BY packageName, channelId, category, hourOfDay
        ORDER BY count DESC
        """
    )
    suspend fun getTelemetryEventsLast24h(sinceTimestamp: Long): List<TelemetryEventRow>

    @Query("DELETE FROM notifications")
    suspend fun clearAll(): Int
}

data class TelemetryEventRow(
    val packageName: String,
    val channelId: String?,
    val category: String?,
    val hourOfDay: Int,
    val count: Int,
    val opened: Int,
    val wokeScreen: Int
)
