package com.karta.budget.ui.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kartaPreferencesStore: DataStore<Preferences> by preferencesDataStore(
    name = "karta_preferences"
)

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentColor: AppAccentColor = AppAccentColor.MONOCHROME,
    val currency: AppCurrency = AppCurrency.PHP,
    val username: String = "",
    val neonSyncId: String = "",
    val syncPin: String = "",
    val lastSyncedTimestamp: Long? = null
) {
    val isSignedIn: Boolean
        get() = neonSyncId.isNotBlank() && username.isNotBlank()
}

class UserPreferencesRepository(
    private val context: Context
) {
    val preferencesFlow: Flow<UserPreferences> = context.kartaPreferencesStore.data.map { prefs ->
        val themeMode = prefs[KEY_THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.DARK

        val accentColor = prefs[KEY_ACCENT_COLOR]?.let { name ->
            AppAccentColor.entries.firstOrNull { it.name == name }
        } ?: AppAccentColor.MONOCHROME

        val currency = prefs[KEY_CURRENCY]?.let { code ->
            AppCurrency.entries.firstOrNull { it.code == code || it.name == code }
        } ?: AppCurrency.PHP

        UserPreferences(
            themeMode = themeMode,
            accentColor = accentColor,
            currency = currency,
            username = prefs[KEY_USERNAME].orEmpty(),
            neonSyncId = prefs[KEY_NEON_SYNC_ID].orEmpty(),
            syncPin = prefs[KEY_SYNC_PIN].orEmpty(),
            lastSyncedTimestamp = prefs[KEY_LAST_SYNCED_TIMESTAMP]
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setAccentColor(accent: AppAccentColor) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_ACCENT_COLOR] = accent.name
        }
    }

    suspend fun setCurrency(currency: AppCurrency) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_CURRENCY] = currency.code
        }
    }

    suspend fun updateProfile(username: String, neonSyncId: String) {
        context.kartaPreferencesStore.edit { prefs ->
            val previousUsername = prefs[KEY_USERNAME].orEmpty()
            val trimmedUsername = username.trim()
            prefs[KEY_USERNAME] = trimmedUsername
            if (neonSyncId.isNotBlank()) {
                prefs[KEY_NEON_SYNC_ID] = neonSyncId.trim()
            } else if (!previousUsername.equals(trimmedUsername, ignoreCase = true)) {
                prefs.remove(KEY_NEON_SYNC_ID)
            }
        }
    }

    suspend fun updateCloudSyncPin(syncPin: String) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_SYNC_PIN] = syncPin.trim()
        }
    }

    suspend fun saveAuthSession(accountId: String, username: String, syncPin: String) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_NEON_SYNC_ID] = accountId
            prefs[KEY_USERNAME] = username.trim()
            prefs[KEY_SYNC_PIN] = syncPin.trim()
        }
    }

    suspend fun clearAuthSession() {
        context.kartaPreferencesStore.edit { prefs ->
            prefs.remove(KEY_NEON_SYNC_ID)
            prefs.remove(KEY_USERNAME)
            prefs.remove(KEY_SYNC_PIN)
            prefs.remove(KEY_LAST_SYNCED_TIMESTAMP)
        }
    }

    suspend fun updateSyncStatus(accountId: String, lastSyncedTimestamp: Long) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_NEON_SYNC_ID] = accountId
            prefs[KEY_LAST_SYNCED_TIMESTAMP] = lastSyncedTimestamp
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_ACCENT_COLOR = stringPreferencesKey("accent_color")
        val KEY_CURRENCY = stringPreferencesKey("currency")
        val KEY_USERNAME = stringPreferencesKey("username")
        val KEY_NEON_SYNC_ID = stringPreferencesKey("neon_sync_id")
        val KEY_SYNC_PIN = stringPreferencesKey("sync_pin")
        val KEY_LAST_SYNCED_TIMESTAMP = longPreferencesKey("last_synced_timestamp")
    }
}
