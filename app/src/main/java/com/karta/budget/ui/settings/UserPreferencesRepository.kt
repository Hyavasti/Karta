package com.karta.budget.ui.settings

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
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
    val budgetCycleType: BudgetCycleType = BudgetCycleType.END_OF_MONTH,
    val customPaydayDay: Int? = null,
    val smartCaptureEnabled: Boolean = false,
    val smartCaptureAutoLog: Boolean = false,
    val lastPaymentType: String = "CASH",
    val lastPaymentCardId: Long? = null,
    val lastPaymentEWalletId: String? = null,
    val hasCompletedOnboarding: Boolean = false,
    val hideWalletBalances: Boolean = false,
    val cashCardLabel: String = "Cash on Hand",
    val cashColorStartHex: String? = null,
    val cashColorEndHex: String? = null,
    val cashUseCustomColor: Boolean = false,
    val username: String = "",
    val displayName: String = "",
    val rememberedUsername: String = "",
    val rememberMe: Boolean = true,
    val biometricEnabled: Boolean = true,
    val neonSyncId: String = "",
    val sessionToken: String = "",
    val lastSyncedTimestamp: Long? = null,
    val lastPulledAt: Long = 0L,
    val hasPendingSync: Boolean = false
) {
    val isSignedIn: Boolean
        get() = sessionToken.isNotBlank() && neonSyncId.isNotBlank() && username.isNotBlank()

    val effectiveDisplayName: String
        get() = displayName.ifBlank { username }
}

class UserPreferencesRepository(
    private val context: Context
) {
    val preferencesFlow: Flow<UserPreferences> = context.kartaPreferencesStore.data.map { prefs ->
        val themeMode = when (val savedMode = prefs[KEY_THEME_MODE]) {
            ThemeMode.DARK.name -> ThemeMode.DARK
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            "SYSTEM" -> {
                val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                if (nightMask == Configuration.UI_MODE_NIGHT_YES) ThemeMode.DARK else ThemeMode.LIGHT
            }
            else -> ThemeMode.DARK
        }

        val accentColor = prefs[KEY_ACCENT_COLOR]?.let { name ->
            AppAccentColor.entries.firstOrNull { it.name == name }
        } ?: AppAccentColor.MONOCHROME

        val currency = AppCurrency.PHP

        val legacyPaydayDay = prefs[KEY_PAYDAY_DAY_OF_MONTH]?.takeIf { it in 1..31 }
        val savedCycleType = prefs[KEY_BUDGET_CYCLE_TYPE]?.let { name ->
            BudgetCycleType.entries.firstOrNull { it.name == name }
        }
        val budgetCycleType = savedCycleType
            ?: if (legacyPaydayDay != null) BudgetCycleType.CUSTOM_DAY else BudgetCycleType.END_OF_MONTH
        val customPaydayDay = prefs[KEY_CUSTOM_PAYDAY_DAY]?.takeIf { it in 1..31 } ?: legacyPaydayDay

        UserPreferences(
            themeMode = themeMode,
            accentColor = accentColor,
            currency = currency,
            budgetCycleType = budgetCycleType,
            customPaydayDay = customPaydayDay,
            smartCaptureEnabled = prefs[KEY_SMART_CAPTURE_ENABLED] ?: false,
            smartCaptureAutoLog = prefs[KEY_SMART_CAPTURE_AUTO_LOG] ?: false,
            lastPaymentType = prefs[KEY_LAST_PAYMENT_TYPE] ?: "CASH",
            lastPaymentCardId = prefs[KEY_LAST_PAYMENT_CARD_ID],
            lastPaymentEWalletId = prefs[KEY_LAST_PAYMENT_EWALLET_ID],
            hasCompletedOnboarding = prefs[KEY_HAS_COMPLETED_ONBOARDING] ?: false,
            hideWalletBalances = prefs[KEY_HIDE_WALLET_BALANCES] ?: false,
            cashCardLabel = prefs[KEY_CASH_CARD_LABEL]?.takeIf { it.isNotBlank() } ?: "Cash on Hand",
            cashColorStartHex = prefs[KEY_CASH_COLOR_START_HEX],
            cashColorEndHex = prefs[KEY_CASH_COLOR_END_HEX],
            cashUseCustomColor = prefs[KEY_CASH_USE_CUSTOM_COLOR] ?: false,
            username = prefs[KEY_USERNAME].orEmpty(),
            displayName = prefs[KEY_DISPLAY_NAME].orEmpty(),
            rememberedUsername = prefs[KEY_REMEMBERED_USERNAME].orEmpty(),
            rememberMe = prefs[KEY_REMEMBER_ME] ?: true,
            biometricEnabled = prefs[KEY_BIOMETRIC_ENABLED] ?: true,
            neonSyncId = prefs[KEY_NEON_SYNC_ID].orEmpty(),
            sessionToken = prefs[KEY_SESSION_TOKEN].orEmpty(),
            lastSyncedTimestamp = prefs[KEY_LAST_SYNCED_TIMESTAMP],
            lastPulledAt = prefs[KEY_LAST_PULLED_AT] ?: 0L,
            hasPendingSync = prefs[KEY_HAS_PENDING_SYNC] ?: false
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

    suspend fun setBudgetCycle(cycleType: BudgetCycleType, customDay: Int? = null) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_BUDGET_CYCLE_TYPE] = cycleType.name
            if (customDay != null && customDay in 1..31) {
                prefs[KEY_CUSTOM_PAYDAY_DAY] = customDay
            } else if (cycleType != BudgetCycleType.CUSTOM_DAY) {
                prefs.remove(KEY_CUSTOM_PAYDAY_DAY)
            }
            prefs.remove(KEY_PAYDAY_DAY_OF_MONTH)
        }
    }

    suspend fun updateDisplayName(displayName: String) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_DISPLAY_NAME] = displayName.trim()
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setSmartCaptureEnabled(enabled: Boolean) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_SMART_CAPTURE_ENABLED] = enabled
        }
    }

    suspend fun setSmartCaptureAutoLog(enabled: Boolean) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_SMART_CAPTURE_AUTO_LOG] = enabled
        }
    }

    suspend fun setLastPaymentMethod(
        paymentType: String,
        cardId: Long?,
        eWalletId: String?
    ) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_LAST_PAYMENT_TYPE] = paymentType
            if (cardId != null) {
                prefs[KEY_LAST_PAYMENT_CARD_ID] = cardId
            } else {
                prefs.remove(KEY_LAST_PAYMENT_CARD_ID)
            }
            if (!eWalletId.isNullOrBlank()) {
                prefs[KEY_LAST_PAYMENT_EWALLET_ID] = eWalletId
            } else {
                prefs.remove(KEY_LAST_PAYMENT_EWALLET_ID)
            }
        }
    }

    suspend fun setHasCompletedOnboarding(completed: Boolean) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_HAS_COMPLETED_ONBOARDING] = completed
        }
    }

    suspend fun setHideWalletBalances(hide: Boolean) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_HIDE_WALLET_BALANCES] = hide
        }
    }

    suspend fun setCashCardLabel(label: String) {
        val cleaned = label.trim().ifBlank { "Cash on Hand" }
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_CASH_CARD_LABEL] = cleaned
        }
    }

    suspend fun setCashCardColor(
        startHex: String?,
        endHex: String?,
        useCustomColor: Boolean
    ) {
        context.kartaPreferencesStore.edit { prefs ->
            if (startHex.isNullOrBlank()) prefs.remove(KEY_CASH_COLOR_START_HEX)
            else prefs[KEY_CASH_COLOR_START_HEX] = startHex
            if (endHex.isNullOrBlank()) prefs.remove(KEY_CASH_COLOR_END_HEX)
            else prefs[KEY_CASH_COLOR_END_HEX] = endHex
            prefs[KEY_CASH_USE_CUSTOM_COLOR] = useCustomColor
        }
    }

    suspend fun saveAuthSession(
        accountId: String,
        username: String,
        sessionToken: String,
        rememberMe: Boolean
    ) {
        val normalized = username.trim().lowercase()
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_NEON_SYNC_ID] = accountId
            prefs[KEY_USERNAME] = normalized
            if (rememberMe) {
                prefs[KEY_REMEMBERED_USERNAME] = normalized
            } else {
                prefs.remove(KEY_REMEMBERED_USERNAME)
            }
            prefs[KEY_REMEMBER_ME] = rememberMe
            if (prefs[KEY_DISPLAY_NAME].isNullOrBlank()) {
                prefs[KEY_DISPLAY_NAME] = username.trim()
            }
            prefs[KEY_SESSION_TOKEN] = sessionToken
            prefs[KEY_LAST_PULLED_AT] = 0L
            prefs[KEY_HAS_PENDING_SYNC] = false
        }
    }

    suspend fun clearAuthSession() {
        context.kartaPreferencesStore.edit { prefs ->
            prefs.remove(KEY_NEON_SYNC_ID)
            prefs.remove(KEY_USERNAME)
            prefs.remove(KEY_DISPLAY_NAME)
            prefs.remove(KEY_REMEMBERED_USERNAME)
            prefs.remove(KEY_REMEMBER_ME)
            prefs.remove(KEY_SESSION_TOKEN)
            prefs.remove(KEY_LAST_SYNCED_TIMESTAMP)
            prefs.remove(KEY_LAST_PULLED_AT)
            prefs.remove(KEY_HAS_PENDING_SYNC)
        }
    }

    suspend fun markPendingSync() {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_HAS_PENDING_SYNC] = true
        }
    }

    suspend fun markPushSucceeded(syncedAt: Long) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_HAS_PENDING_SYNC] = false
            prefs[KEY_LAST_SYNCED_TIMESTAMP] = syncedAt
        }
    }

    suspend fun markPullSucceeded(pulledAt: Long) {
        context.kartaPreferencesStore.edit { prefs ->
            prefs[KEY_LAST_PULLED_AT] = pulledAt
            prefs[KEY_LAST_SYNCED_TIMESTAMP] = pulledAt
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_ACCENT_COLOR = stringPreferencesKey("accent_color")
        val KEY_CURRENCY = stringPreferencesKey("currency")
        val KEY_PAYDAY_DAY_OF_MONTH = intPreferencesKey("payday_day_of_month")
        val KEY_BUDGET_CYCLE_TYPE = stringPreferencesKey("budget_cycle_type")
        val KEY_CUSTOM_PAYDAY_DAY = intPreferencesKey("custom_payday_day")
        val KEY_USERNAME = stringPreferencesKey("username")
        val KEY_DISPLAY_NAME = stringPreferencesKey("display_name")
        val KEY_REMEMBERED_USERNAME = stringPreferencesKey("remembered_username")
        val KEY_REMEMBER_ME = booleanPreferencesKey("remember_me")
        val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val KEY_SMART_CAPTURE_ENABLED = booleanPreferencesKey("smart_capture_enabled")
        val KEY_SMART_CAPTURE_AUTO_LOG = booleanPreferencesKey("smart_capture_auto_log")
        val KEY_LAST_PAYMENT_TYPE = stringPreferencesKey("last_payment_type")
        val KEY_LAST_PAYMENT_CARD_ID = longPreferencesKey("last_payment_card_id")
        val KEY_LAST_PAYMENT_EWALLET_ID = stringPreferencesKey("last_payment_ewallet_id")
        val KEY_HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val KEY_HIDE_WALLET_BALANCES = booleanPreferencesKey("hide_wallet_balances")
        val KEY_CASH_CARD_LABEL = stringPreferencesKey("cash_card_label")
        val KEY_CASH_COLOR_START_HEX = stringPreferencesKey("cash_color_start_hex")
        val KEY_CASH_COLOR_END_HEX = stringPreferencesKey("cash_color_end_hex")
        val KEY_CASH_USE_CUSTOM_COLOR = booleanPreferencesKey("cash_use_custom_color")
        val KEY_NEON_SYNC_ID = stringPreferencesKey("neon_sync_id")
        val KEY_SESSION_TOKEN = stringPreferencesKey("session_token")
        val KEY_LAST_SYNCED_TIMESTAMP = longPreferencesKey("last_synced_timestamp")
        val KEY_LAST_PULLED_AT = longPreferencesKey("last_pulled_at")
        val KEY_HAS_PENDING_SYNC = booleanPreferencesKey("has_pending_sync")
    }
}
