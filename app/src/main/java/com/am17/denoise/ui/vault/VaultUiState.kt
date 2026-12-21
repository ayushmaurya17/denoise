package com.am17.denoise.ui.vault

import com.am17.denoise.classifier.NotificationCategory
import com.am17.denoise.data.NotificationEntity

data class VaultUiState(
    val isListenerEnabled: Boolean = false,
    val totalLoggedCount: Int = 0,
    val searchQuery: String = "",
    val selectedCategory: NotificationCategory? = null,
    val notifications: List<NotificationEntity> = emptyList()
)
