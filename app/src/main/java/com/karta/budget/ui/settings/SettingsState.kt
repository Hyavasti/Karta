package com.karta.budget.ui.settings

data class SettingsState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentColor: AppAccentColor = AppAccentColor.MONOCHROME,
    val currency: AppCurrency = AppCurrency.PHP,
    val budgetCycleType: BudgetCycleType = BudgetCycleType.END_OF_MONTH,
    val customPaydayDay: Int? = null,
    val username: String = "",
    val usernameDraft: String = "",
    val isEditingProfile: Boolean = false,
    val displayNameError: String? = null,
    val profileSavedMessage: String? = null,
    val biometricEnabled: Boolean = true,
    val isBiometricSupported: Boolean = false,
    val smartCaptureEnabled: Boolean = false,
    val smartCaptureAutoLog: Boolean = false,
    val lastSyncedTimestamp: Long? = null,
    val hasPendingSync: Boolean = false,
    val showSignOutConfirmDialog: Boolean = false,
    val isSyncing: Boolean = false,
    val isSigningOut: Boolean = false,
    val signingOutMessage: String = "Signing out...",
    val syncErrorMessage: String? = null
)
