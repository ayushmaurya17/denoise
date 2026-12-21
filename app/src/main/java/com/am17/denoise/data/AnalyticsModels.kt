package com.am17.denoise.data

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Aggregated SQL row for total non-protected, non-excluded noise over a time window.
 */
data class NoiseSummaryRow(
    val totalCount: Int = 0,
    val openedCount: Int = 0,
    val dismissedCount: Int = 0,
    val wokeScreenCount: Int = 0
)

/**
 * Aggregated SQL row for hourly Peak Noise heatmap (hourOfDay: 0..23).
 */
data class HourlyNoiseRow(
    val hourOfDay: Int,
    val count: Int
)

/**
 * Aggregated SQL row per app + channel for Audit reports and Usefulness Score.
 */
data class ChannelAuditRow(
    val packageName: String,
    val appName: String,
    val channelId: String?,
    val channelName: String?,
    val totalCount: Int,
    val openedCount: Int,
    val dismissedCount: Int,
    val wokeScreenCount: Int
) {
    /**
     * Intuitive 0–100 Cleanliness / Usefulness Score (higher = cleaner, lower = noisier):
     *   Starts at 100 and subtracts three transparent penalties:
     *   1. Frequency penalty (0–35): min(1.0, totalCount / 25.0) * 35
     *   2. Screen-wake penalty (0–30): (wokeScreenCount / totalCount) * 30
     *   3. Unopened penalty (0–35): ((totalCount - openedCount) / totalCount) * 35
     */
    val usefulnessScore: Int
        get() {
            if (totalCount <= 0) return 100
            val denom = totalCount.toDouble()
            val unopenedCount = (totalCount - openedCount).coerceAtLeast(0).toDouble()

            val frequencyPenalty = min(1.0, totalCount / 25.0) * 35.0
            val wakePenalty = (wokeScreenCount.toDouble() / denom) * 30.0
            val unopenedPenalty = (unopenedCount / denom) * 35.0

            return (100.0 - frequencyPenalty - wakePenalty - unopenedPenalty)
                .roundToInt()
                .coerceIn(0, 100)
        }

    /** Flagged as "SUGGEST MUTE" when score < 40 and at least 3 notifications arrived. */
    val isSuggestedTurnOff: Boolean
        get() = usefulnessScore < 40 && totalCount >= 3
}

enum class AuditWindow(val days: Long) {
    DAILY(1L),
    WEEKLY(7L)
}
