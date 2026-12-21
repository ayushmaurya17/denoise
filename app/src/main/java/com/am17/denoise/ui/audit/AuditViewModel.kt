package com.am17.denoise.ui.audit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.am17.denoise.data.AuditWindow
import com.am17.denoise.data.DismissedSuggestionsStore
import com.am17.denoise.data.FocusProfile
import com.am17.denoise.data.FocusProfileStore
import com.am17.denoise.data.NotificationRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AuditViewModel(
    private val repository: NotificationRepository,
    private val dismissedSuggestionsStore: DismissedSuggestionsStore,
    private val focusProfileStore: FocusProfileStore
) : ViewModel() {

    private val selectedWindow = MutableStateFlow(AuditWindow.DAILY)
    private val isListenerEnabled = MutableStateFlow(false)

    private val topSuggestionFlow = combine(
        repository.observeAutoRuleCandidates(System.currentTimeMillis() - SEVEN_DAYS_MS),
        dismissedSuggestionsStore.dismissedKeys
    ) { candidates, dismissedKeys ->
        candidates
            .filter { row ->
                row.totalAlerts >= MIN_SUGGESTION_ALERTS &&
                    (row.openedAlerts.toDouble() / row.totalAlerts.toDouble()) <= MAX_OPEN_RATE &&
                    row.suggestionKey !in dismissedKeys
            }
            .sortedByDescending { it.totalAlerts }
            .firstOrNull()
    }

    val uiState: StateFlow<AuditUiState> = selectedWindow.flatMapLatest { window ->
        val sinceTimestamp = System.currentTimeMillis() - (window.days * ONE_DAY_MS)
        combine(
            repository.observeNoiseSummary(sinceTimestamp),
            repository.observeHourlyNoise(sinceTimestamp),
            repository.observeChannelAudit(sinceTimestamp),
            isListenerEnabled,
            combine(topSuggestionFlow, focusProfileStore.activeProfile) { suggestion, profile ->
                suggestion to profile
            }
        ) { summary, hourly, channels, enabled, (topSuggestion, activeProfile) ->
            AuditUiState(
                selectedWindow = window,
                activeFocusProfile = activeProfile,
                summary = summary,
                hourlyNoise = hourly,
                channels = channels,
                isListenerEnabled = enabled,
                topSuggestion = topSuggestion
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AuditUiState()
    )

    fun selectWindow(window: AuditWindow) {
        selectedWindow.value = window
    }

    fun refreshPermissionStatus(enabled: Boolean) {
        isListenerEnabled.value = enabled
    }

    fun dismissSuggestion(packageName: String, channelId: String?) {
        dismissedSuggestionsStore.dismissSuggestion(packageName, channelId)
    }

    fun setFocusProfile(profile: FocusProfile) {
        viewModelScope.launch {
            focusProfileStore.setFocusProfile(profile)
        }
    }

    class Factory(
        private val repository: NotificationRepository,
        private val dismissedSuggestionsStore: DismissedSuggestionsStore,
        private val focusProfileStore: FocusProfileStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(AuditViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return AuditViewModel(repository, dismissedSuggestionsStore, focusProfileStore) as T
        }
    }

    companion object {
        private const val ONE_DAY_MS = 24L * 60L * 60L * 1000L
        private const val SEVEN_DAYS_MS = 7L * ONE_DAY_MS
        private const val MIN_SUGGESTION_ALERTS = 10
        private const val MAX_OPEN_RATE = 0.05
    }
}
