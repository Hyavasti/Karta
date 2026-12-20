package com.karta.budget.ui.auth

enum class AuthMode(val label: String, val apiValue: String) {
    LOGIN("Login", "login"),
    SIGN_UP("Sign Up", "signup")
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val rememberedUsername: String = "",
    val username: String = "",
    val pin: String = "",
    val confirmPin: String = "",
    val isPinVisible: Boolean = false,
    val isConfirmPinVisible: Boolean = false,
    val rememberMe: Boolean = true,
    val biometricEnabled: Boolean = true,
    val isBiometricAvailable: Boolean = false,
    val pinPadSelected: Boolean = false,
    val biometricNotice: String? = null,
    val isLoading: Boolean = false,
    val loadingStatusText: String = "Signing you in...",
    val usernameError: String? = null,
    val pinError: String? = null,
    val confirmPinError: String? = null,
    val errorMessage: String? = null,
    val errorTrigger: Int = 0,
    val remainingLockSeconds: Int = 0
) {
    val isQuickUnlock: Boolean
        get() = rememberedUsername.isNotBlank() && mode == AuthMode.LOGIN

    val showMethodChooser: Boolean
        get() = isQuickUnlock && biometricEnabled && isBiometricAvailable && !pinPadSelected
}
