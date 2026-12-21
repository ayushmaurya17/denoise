package com.am17.denoise.ui.privacy

import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.am17.denoise.data.AnonymizedExportResult
import com.am17.denoise.data.AnonymizedJsonExporter
import com.am17.denoise.data.NotificationRepository
import com.am17.denoise.telemetry.MutedChannelEntry
import com.am17.denoise.telemetry.TelemetryPreferencesStore
import com.am17.denoise.telemetry.TelemetrySyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PrivacyExportUiState(
    val isGenerating: Boolean = false,
    val exportResult: AnonymizedExportResult? = null,
    val showPreviewDialog: Boolean = false
)

class PrivacyViewModel(
    private val repository: NotificationRepository,
    private val telemetryStore: TelemetryPreferencesStore
) : ViewModel() {

    private val _exportUiState = MutableStateFlow(PrivacyExportUiState())
    val exportUiState: StateFlow<PrivacyExportUiState> = _exportUiState.asStateFlow()

    val telemetryOptIn: StateFlow<Boolean> = telemetryStore.telemetryOptIn
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val installId: StateFlow<String> = telemetryStore.installId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val mutedChannels: StateFlow<List<MutedChannelEntry>> = telemetryStore.mutedChannels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setTelemetryOptIn(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            telemetryStore.setTelemetryOptIn(enabled)
            if (enabled) {
                TelemetrySyncWorker.schedule(context.applicationContext)
            } else {
                TelemetrySyncWorker.cancel(context.applicationContext)
            }
        }
    }

    fun recordMutedChannel(packageName: String, channelId: String?) {
        viewModelScope.launch {
            telemetryStore.addMutedChannel(packageName, channelId)
        }
    }

    fun removeMutedChannel(packageName: String, channelId: String?) {
        viewModelScope.launch {
            telemetryStore.removeMutedChannel(packageName, channelId)
        }
    }

    fun generateExportPreview() {
        if (_exportUiState.value.isGenerating) return

        _exportUiState.update { it.copy(isGenerating = true) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val rows = repository.getExportableNotifications()
                AnonymizedJsonExporter.buildJson(
                    rows = rows,
                    deviceBrand = Build.BRAND,
                    androidSdk = Build.VERSION.SDK_INT
                )
            }
            _exportUiState.value = PrivacyExportUiState(
                isGenerating = false,
                exportResult = result,
                showPreviewDialog = true
            )
        }
    }

    fun dismissExportPreview() {
        _exportUiState.update { it.copy(showPreviewDialog = false) }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearAll()
            _exportUiState.value = PrivacyExportUiState()
        }
    }

    class Factory(
        private val repository: NotificationRepository,
        private val telemetryStore: TelemetryPreferencesStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(PrivacyViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return PrivacyViewModel(repository, telemetryStore) as T
        }
    }
}
