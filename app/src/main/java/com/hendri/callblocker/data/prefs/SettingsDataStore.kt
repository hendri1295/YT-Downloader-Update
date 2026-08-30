package com.hendri.callblocker.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Immutable snapshot of the user's global settings. */
data class AppSettings(
    val blockingEnabled: Boolean = true,
    val blockUnknown: Boolean = false,
    val showNotifications: Boolean = true,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Thin wrapper over Jetpack DataStore exposing the app's global settings. */
class SettingsDataStore(private val context: Context) {

    private object Keys {
        val BLOCKING_ENABLED = booleanPreferencesKey("blocking_enabled")
        val BLOCK_UNKNOWN = booleanPreferencesKey("block_unknown")
        val SHOW_NOTIFICATIONS = booleanPreferencesKey("show_notifications")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            blockingEnabled = prefs[Keys.BLOCKING_ENABLED] ?: true,
            blockUnknown = prefs[Keys.BLOCK_UNKNOWN] ?: false,
            showNotifications = prefs[Keys.SHOW_NOTIFICATIONS] ?: true,
        )
    }

    /** Synchronous snapshot for the CallScreeningService. */
    suspend fun current(): AppSettings = settings.first()

    suspend fun setBlockingEnabled(value: Boolean) = edit { it[Keys.BLOCKING_ENABLED] = value }
    suspend fun setBlockUnknown(value: Boolean) = edit { it[Keys.BLOCK_UNKNOWN] = value }
    suspend fun setShowNotifications(value: Boolean) = edit { it[Keys.SHOW_NOTIFICATIONS] = value }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }
}
