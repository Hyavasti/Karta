package com.karta.budget.ui.auth

enum class AuthMode(val label: String, val apiValue: String) {
    LOGIN("Login", "login"),
    SIGN_UP("Sign Up", "signup")
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val username: String = "",
    val pin: String = "",
    val isPinVisible: Boolean = false,
    val isLoading: Boolean = false,
    val usernameError: String? = null,
    val pinError: String? = null,
    val errorMessage: String? = null
)
