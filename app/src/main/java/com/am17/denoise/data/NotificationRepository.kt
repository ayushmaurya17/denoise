package com.am17.denoise.data

import kotlinx.coroutines.flow.Flow

/**
 * Thin repository abstraction over [NotificationDao] so UI and service layers
 * stay decoupled from Room implementation details.
 */
class NotificationRepository(
    private val notificationDao: NotificationDao
) {
    fun observeAll(): Flow<List<NotificationEntity>> = notificationDao.observeAll()

    fun observeCount(): Flow<Int> = notificationDao.observeCount()

    fun observeNoiseSummary(sinceTimestamp: Long): Flow<NoiseSummaryRow> =
        notificationDao.observeNoiseSummary(sinceTimestamp)

    fun observeHourlyNoise(sinceTimestamp: Long): Flow<List<HourlyNoiseRow>> =
        notificationDao.observeHourlyNoise(sinceTimestamp)

    fun observeChannelAudit(sinceTimestamp: Long): Flow<List<ChannelAuditRow>> =
        notificationDao.observeChannelAudit(sinceTimestamp)

    fun observeAutoRuleCandidates(sinceTimestamp: Long): Flow<List<AutoRuleSuggestion>> =
        notificationDao.observeAutoRuleCandidates(sinceTimestamp)

    suspend fun getExportableNotifications(): List<ExportableNotificationRow> =
        notificationDao.getExportableNotifications()

    suspend fun getTelemetryEventsLast24h(sinceTimestamp: Long): List<TelemetryEventRow> =
        notificationDao.getTelemetryEventsLast24h(sinceTimestamp)

    suspend fun logNotification(entity: NotificationEntity): Long =
        notificationDao.insert(entity)

    suspend fun countRecentByPackageAndChannel(
        packageName: String,
        channelId: String?,
        sinceTimestamp: Long
    ): Int = notificationDao.countRecentByPackageAndChannel(
        packageName = packageName,
        channelId = channelId,
        sinceTimestamp = sinceTimestamp
    )

    suspend fun existsExactDuplicate(
        packageName: String,
        channelId: String?,
        title: String?,
        text: String?,
        timestamp: Long
    ): Boolean = notificationDao.existsExactDuplicate(
        packageName = packageName,
        channelId = channelId,
        title = title,
        text = text,
        timestamp = timestamp
    )

    suspend fun markOpenedByKey(sbnKey: String): Int =
        notificationDao.markOpenedByKey(sbnKey)

    suspend fun markDismissedByKey(sbnKey: String): Int =
        notificationDao.markDismissedByKey(sbnKey)

    suspend fun clearAll(): Int = notificationDao.clearAll()
}
