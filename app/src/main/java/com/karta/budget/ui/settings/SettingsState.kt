package com.karta.budget.ui.settings

data class SettingsState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentColor: AppAccentColor = AppAccentColor.MONOCHROME,
    val currency: AppCurrency = AppCurrency.PHP,
    val username: String = "",
    val usernameDraft: String = "",
    val isEditingProfile: Boolean = false,
    val profileSavedMessage: String? = null,
    val syncPin: String = "",
    val syncServerUrl: String = DEFAULT_SYNC_SERVER_URL,
    val lastSyncedTimestamp: Long? = null,
    val isSyncing: Boolean = false,
    val syncStatusMessage: String? = null,
    val syncErrorMessage: String? = null
)
