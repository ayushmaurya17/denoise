package com.am17.denoise.ui.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.am17.denoise.classifier.NotificationCategory
import com.am17.denoise.data.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VaultViewModel(
    private val repository: NotificationRepository
) : ViewModel() {

    private val isListenerEnabled = MutableStateFlow(false)
    private val selectedCategory = MutableStateFlow<NotificationCategory?>(null)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<VaultUiState> = combine(
        isListenerEnabled,
        selectedCategory,
        searchQuery,
        repository.observeCount(),
        repository.observeAll()
    ) { enabled, categoryFilter, query, count, items ->
        val trimmedQuery = query.trim().lowercase()
        val filteredItems = items.filter { item ->
            val matchesCategory = categoryFilter == null || item.category == categoryFilter.name
            val matchesQuery = trimmedQuery.isEmpty() ||
                item.appName.lowercase().contains(trimmedQuery) ||
                item.title.orEmpty().lowercase().contains(trimmedQuery) ||
                item.text.orEmpty().lowercase().contains(trimmedQuery) ||
                item.channelName.orEmpty().lowercase().contains(trimmedQuery) ||
                item.channelId.orEmpty().lowercase().contains(trimmedQuery)
            matchesCategory && matchesQuery
        }
        VaultUiState(
            isListenerEnabled = enabled,
            totalLoggedCount = count,
            searchQuery = query,
            selectedCategory = categoryFilter,
            notifications = filteredItems
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = VaultUiState()
    )

    fun refreshPermissionStatus(enabled: Boolean) {
        isListenerEnabled.value = enabled
    }

    fun selectCategory(category: NotificationCategory?) {
        selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    class Factory(
        private val repository: NotificationRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(VaultViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return VaultViewModel(repository) as T
        }
    }
}
