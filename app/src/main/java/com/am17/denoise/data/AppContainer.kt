package com.am17.denoise.data

import android.content.Context

/**
 * Simple manual dependency container to avoid heavy DI frameworks.
 */
class AppContainer(context: Context) {
    private val database: AppDatabase by lazy { AppDatabase.getInstance(context) }

    val notificationRepository: NotificationRepository by lazy {
        NotificationRepository(database.notificationDao())
    }

    val dismissedSuggestionsStore: DismissedSuggestionsStore by lazy {
        DismissedSuggestionsStore(context.applicationContext)
    }

    val focusProfileStore: FocusProfileStore by lazy {
        FocusProfileStore(context.applicationContext)
    }
}
