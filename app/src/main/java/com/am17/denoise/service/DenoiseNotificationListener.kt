package com.am17.denoise.service

import android.app.Notification
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.am17.denoise.DenoiseApplication
import com.am17.denoise.classifier.NotificationClassifier
import com.am17.denoise.data.FocusProfile
import com.am17.denoise.data.FocusProfileStore
import com.am17.denoise.data.NotificationEntity
import com.am17.denoise.data.NotificationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

/**
 * Silent, offline notification logger with deterministic classification and filtering.
 *
 * Logs personal/messaging apps locally under `PROTECTED_MESSAGE` (`isProtected = true`,
 * `isExcludedFromReport = true`) so they appear in Vault history while remaining excluded
 * from Audit noise stats and hard-stripped from Anonymized JSON exports.
 *
 * Skips:
 *  - Ongoing persistent notifications (`isOngoing`)
 *  - Group summary notifications (`FLAG_GROUP_SUMMARY`)
 *  - Denoise's own notifications
 *  - Exact duplicates (same package, channel, title, text, and post timestamp)
 */
class DenoiseNotificationListener : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val repository: NotificationRepository by lazy {
        (application as DenoiseApplication).container.notificationRepository
    }

    private val focusProfileStore: FocusProfileStore by lazy {
        (application as DenoiseApplication).container.focusProfileStore
    }

    // Small bounded in-memory guard to catch concurrent duplicate bursts before Room writes finish.
    private val recentSignaturesLock = Any()
    private val recentSignatures = object : LinkedHashMap<NotificationSignature, Boolean>(
        MAX_RECENT_SIGNATURES,
        0.75f,
        true
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<NotificationSignature, Boolean>?): Boolean {
            return size > MAX_RECENT_SIGNATURES
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        handleNotificationPosted(sbn, rankingMap = null)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification, rankingMap: RankingMap?) {
        handleNotificationPosted(sbn, rankingMap = rankingMap)
    }

    private fun handleNotificationPosted(sbn: StatusBarNotification, rankingMap: RankingMap?) {
        // 1. Skip persistent/ongoing notifications (e.g. music progress, charging indicators).
        if (sbn.isOngoing) return

        // 2. Avoid logging Denoise's own notifications.
        if (sbn.packageName == packageName) return

        val notification = sbn.notification ?: return

        // 3. Skip Android group summary notifications to avoid double-counting grouped alerts.
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras
        val channelId = notification.channelId
        val channelName = resolveChannelName(sbn.key, rankingMap)
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val timestamp = sbn.postTime

        // 5. Fast in-memory exact duplicate guard.
        val signature = NotificationSignature(
            packageName = sbn.packageName,
            channelId = channelId,
            title = title,
            text = text,
            timestamp = timestamp
        )
        if (!rememberIfNew(signature)) return

        val powerManager = getSystemService(PowerManager::class.java)
        val wokeScreen = powerManager?.isInteractive == false
        val zonedDateTime = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
        val appName = resolveAppName(sbn.packageName)
        val osCategory = notification.category

        serviceScope.launch {
            // 6. Persistent exact duplicate check (survives service restarts).
            if (repository.existsExactDuplicate(
                    packageName = sbn.packageName,
                    channelId = channelId,
                    title = title,
                    text = text,
                    timestamp = timestamp
                )
            ) {
                return@launch
            }

            // 7. Count recent notifications on the same package + channel (last 24h) for REPETITIVE rule.
            val recentCount = repository.countRecentByPackageAndChannel(
                packageName = sbn.packageName,
                channelId = channelId,
                sinceTimestamp = timestamp - TWENTY_FOUR_HOURS_MS
            )

            // 8. Pure deterministic offline classification.
            val classification = NotificationClassifier.classify(
                packageName = sbn.packageName,
                osCategory = osCategory,
                channelId = channelId,
                channelName = channelName,
                title = title,
                text = text,
                recentSameChannelCount = recentCount
            )

            val entity = NotificationEntity(
                sbnKey = sbn.key,
                packageName = sbn.packageName,
                appName = appName,
                channelId = channelId,
                channelName = channelName,
                title = title,
                text = text,
                timestamp = timestamp,
                hourOfDay = zonedDateTime.hour,
                dayOfWeek = zonedDateTime.dayOfWeek.value, // 1 (Monday) .. 7 (Sunday)
                category = classification.category.name,
                isProtected = classification.isProtected,
                isExcludedFromReport = classification.isExcludedFromReport,
                wokeScreen = wokeScreen
            )

            repository.logNotification(entity)

            val activeProfile = focusProfileStore.activeProfile.first()
            if (activeProfile != FocusProfile.OFF && !activeProfile.isWhitelisted(classification.category.name)) {
                runCatching { cancelNotification(sbn.key) }
            }
        }
    }

    override fun onNotificationRemoved(
        sbn: StatusBarNotification,
        rankingMap: RankingMap?,
        reason: Int
    ) {
        when (reason) {
            REASON_CLICK -> serviceScope.launch {
                repository.markOpenedByKey(sbn.key)
            }
            REASON_CANCEL, REASON_CANCEL_ALL -> serviceScope.launch {
                repository.markDismissedByKey(sbn.key)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun rememberIfNew(signature: NotificationSignature): Boolean {
        synchronized(recentSignaturesLock) {
            if (recentSignatures.containsKey(signature)) return false
            recentSignatures[signature] = true
            return true
        }
    }

    private fun resolveChannelName(sbnKey: String, rankingMap: RankingMap?): String? {
        val ranking = Ranking()
        val found = rankingMap?.getRanking(sbnKey, ranking) == true
        return if (found) ranking.channel?.name?.toString() else null
    }

    private fun resolveAppName(pkg: String): String {
        return try {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(pkg, 0)
            }
            packageManager.getApplicationLabel(appInfo).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            pkg
        }
    }

    private data class NotificationSignature(
        val packageName: String,
        val channelId: String?,
        val title: String?,
        val text: String?,
        val timestamp: Long
    )

    companion object {
        private const val TWENTY_FOUR_HOURS_MS = 24L * 60L * 60L * 1000L
        private const val MAX_RECENT_SIGNATURES = 128
    }
}
