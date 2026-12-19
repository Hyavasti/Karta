package com.karta.budget.ui.settings

data class SettingsState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentColor: AppAccentColor = AppAccentColor.MONOCHROME,
    val currency: AppCurrency = AppCurrency.PHP,
    val username: String = "",
    val usernameDraft: String = "",
    val isEditingProfile: Boolean = false,
    val profileSavedMessage: String? = null,
    val lastSyncedTimestamp: Long? = null,
    val hasPendingSync: Boolean = false,
    val showSignOutConfirmDialog: Boolean = false,
    val isSyncing: Boolean = false,
    val syncActionLabel: String = "",
    val isSigningOut: Boolean = false,
    val signingOutMessage: String = "Signing out...",
    val syncStatusMessage: String? = null,
    val syncErrorMessage: String? = null
)
