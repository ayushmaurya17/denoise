package com.am17.denoise.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.focusProfileDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "focus_profile_prefs"
)

class FocusProfileStore(private val context: Context) {

    val activeProfile: Flow<FocusProfile> = context.focusProfileDataStore.data.map { prefs ->
        FocusProfile.fromName(prefs[ACTIVE_PROFILE_KEY])
    }

    suspend fun setFocusProfile(profile: FocusProfile) {
        context.focusProfileDataStore.edit { prefs ->
            prefs[ACTIVE_PROFILE_KEY] = profile.name
        }
    }

    companion object {
        private val ACTIVE_PROFILE_KEY = stringPreferencesKey("active_focus_profile")
    }
}
