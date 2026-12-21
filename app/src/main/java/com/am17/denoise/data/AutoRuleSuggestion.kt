package com.am17.denoise.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Aggregated 7-day candidate for a single Auto-Rule Suggestion banner.
 */
data class AutoRuleSuggestion(
    val packageName: String,
    val appName: String,
    val channelId: String?,
    val totalAlerts: Int,
    val openedAlerts: Int
) {
    val suggestionKey: String
        get() = "$packageName|${channelId.orEmpty()}"
}

/**
 * Offline persistence for permanently dismissed Auto-Rule Suggestions.
 * Uses Android's built-in SharedPreferences exposed via [StateFlow] so zero extra
 * dependencies are required.
 */
class DismissedSuggestionsStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _dismissedKeys = MutableStateFlow(
        prefs.getStringSet(KEY_DISMISSED, emptySet())?.toSet().orEmpty()
    )
    val dismissedKeys: StateFlow<Set<String>> = _dismissedKeys.asStateFlow()

    fun dismissSuggestion(packageName: String, channelId: String?) {
        val key = "$packageName|${channelId.orEmpty()}"
        val updated = _dismissedKeys.value + key
        _dismissedKeys.value = updated
        prefs.edit().putStringSet(KEY_DISMISSED, updated).apply()
    }

    companion object {
        private const val PREFS_NAME = "denoise_suggestions"
        private const val KEY_DISMISSED = "dismissed_suggestion_keys"
    }
}
