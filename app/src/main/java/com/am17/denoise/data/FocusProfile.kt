package com.am17.denoise.data

import com.am17.denoise.classifier.NotificationCategory

/**
 * One-tap Focus Mode profiles controlling silent notification filtering.
 */
enum class FocusProfile(
    val displayName: String,
    val whitelistedCategories: Set<String> = DEFAULT_WHITELIST
) {
    OFF(displayName = "Off"),
    DEEP_WORK(displayName = "Deep Work"),
    SLEEP(displayName = "Sleep"),
    WEEKEND(displayName = "Weekend");

    fun isWhitelisted(categoryName: String): Boolean {
        return categoryName in whitelistedCategories
    }

    companion object {
        val DEFAULT_WHITELIST: Set<String> = setOf(
            "OTP",
            "CALL",
            "IMPORTANT",
            NotificationCategory.PROTECTED_OTP.name,
            NotificationCategory.PROTECTED_CALL_ALARM.name,
            NotificationCategory.PROTECTED_FINANCE.name
        )

        fun fromName(name: String?): FocusProfile {
            return entries.firstOrNull { it.name == name } ?: OFF
        }
    }
}
