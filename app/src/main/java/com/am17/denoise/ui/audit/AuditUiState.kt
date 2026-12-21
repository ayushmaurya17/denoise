package com.am17.denoise.ui.audit

import com.am17.denoise.data.AuditWindow
import com.am17.denoise.data.AutoRuleSuggestion
import com.am17.denoise.data.ChannelAuditRow
import com.am17.denoise.data.FocusProfile
import com.am17.denoise.data.HourlyNoiseRow
import com.am17.denoise.data.NoiseSummaryRow

data class AuditUiState(
    val selectedWindow: AuditWindow = AuditWindow.DAILY,
    val activeFocusProfile: FocusProfile = FocusProfile.OFF,
    val summary: NoiseSummaryRow = NoiseSummaryRow(),
    val hourlyNoise: List<HourlyNoiseRow> = emptyList(),
    val channels: List<ChannelAuditRow> = emptyList(),
    val isListenerEnabled: Boolean = false,
    val topSuggestion: AutoRuleSuggestion? = null
)
