package com.am17.denoise.telemetry

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.telemetryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "telemetry_preferences"
)

data class MutedChannelEntry(
    val packageName: String,
    val channelId: String?
) {
    fun toStorageKey(): String = "$packageName||${channelId.orEmpty()}"

    companion object {
        fun fromStorageKey(raw: String): MutedChannelEntry {
            val parts = raw.split("||", limit = 2)
            val pkg = parts.getOrElse(0) { raw }
            val channel = parts.getOrNull(1)?.takeIf { it.isNotEmpty() }
            return MutedChannelEntry(packageName = pkg, channelId = channel)
        }
    }
}

class TelemetryPreferencesStore(private val context: Context) {

    val telemetryOptIn: Flow<Boolean> = context.telemetryDataStore.data.map { prefs ->
        prefs[KEY_TELEMETRY_OPT_IN] ?: false
    }

    val installId: Flow<String> = context.telemetryDataStore.data.map { prefs ->
        prefs[KEY_INSTALL_ID].orEmpty()
    }

    val mutedChannels: Flow<List<MutedChannelEntry>> = context.telemetryDataStore.data.map { prefs ->
        (prefs[KEY_MUTED_CHANNELS] ?: emptySet())
            .map(MutedChannelEntry::fromStorageKey)
            .sortedBy { "${it.packageName}:${it.channelId.orEmpty()}" }
    }

    suspend fun getOrCreateInstallId(): String {
        val current = context.telemetryDataStore.data.first()[KEY_INSTALL_ID]
        if (!current.isNullOrBlank()) return current

        val generated = UUID.randomUUID().toString()
        context.telemetryDataStore.edit { prefs ->
            if (prefs[KEY_INSTALL_ID].isNullOrBlank()) {
                prefs[KEY_INSTALL_ID] = generated
            }
        }
        return context.telemetryDataStore.data.first()[KEY_INSTALL_ID] ?: generated
    }

    suspend fun isOptedIn(): Boolean {
        return context.telemetryDataStore.data.first()[KEY_TELEMETRY_OPT_IN] ?: false
    }

    suspend fun setTelemetryOptIn(enabled: Boolean) {
        if (enabled) {
            getOrCreateInstallId()
        }
        context.telemetryDataStore.edit { prefs ->
            prefs[KEY_TELEMETRY_OPT_IN] = enabled
        }
    }

    suspend fun addMutedChannel(packageName: String, channelId: String?) {
        val entry = MutedChannelEntry(packageName = packageName, channelId = channelId).toStorageKey()
        context.telemetryDataStore.edit { prefs ->
            val current = prefs[KEY_MUTED_CHANNELS] ?: emptySet()
            prefs[KEY_MUTED_CHANNELS] = current + entry
        }
    }

    suspend fun removeMutedChannel(packageName: String, channelId: String?) {
        val entry = MutedChannelEntry(packageName = packageName, channelId = channelId).toStorageKey()
        context.telemetryDataStore.edit { prefs ->
            val current = prefs[KEY_MUTED_CHANNELS] ?: emptySet()
            prefs[KEY_MUTED_CHANNELS] = current - entry
        }
    }

    private companion object {
        val KEY_TELEMETRY_OPT_IN = booleanPreferencesKey("telemetry_opt_in")
        val KEY_INSTALL_ID = stringPreferencesKey("install_id")
        val KEY_MUTED_CHANNELS = stringSetPreferencesKey("muted_channels")
    }
}
