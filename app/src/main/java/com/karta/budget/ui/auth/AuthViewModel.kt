package com.karta.budget.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun selectMode(mode: AuthMode) {
        if (_uiState.value.mode == mode || _uiState.value.isLoading) return
        _uiState.value = AuthUiState(mode = mode)
    }

    fun onUsernameChange(value: String) {
        _uiState.update {
            it.copy(
                username = value,
                usernameError = null,
                errorMessage = null
            )
        }
    }

    fun onPinChange(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(6)
        _uiState.update {
            it.copy(
                pin = digitsOnly,
                pinError = null,
                errorMessage = null
            )
        }
    }

    fun togglePinVisibility() {
        _uiState.update { it.copy(isPinVisible = !it.isPinVisible) }
    }

    fun submit() {
        val current = _uiState.value
        if (current.isLoading) return

        val normalizedUsername = current.username.trim().lowercase()
        val usernameErr = if (normalizedUsername.length < 2) {
            "Enter a username (at least 2 characters)"
        } else {
            null
        }
        val pinErr = if (!current.pin.matches(Regex("^\\d{4,6}$"))) {
            "Enter a 4–6 digit PIN"
        } else {
            null
        }

        if (usernameErr != null || pinErr != null) {
            _uiState.update {
                it.copy(
                    usernameError = usernameErr,
                    pinError = pinErr,
                    errorMessage = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    usernameError = null,
                    pinError = null,
                    errorMessage = null
                )
            }
            val result = authRepository.authenticate(
                username = normalizedUsername,
                syncPin = current.pin,
                mode = current.mode
            )
            result.onFailure { error ->
                val message = error.message ?: "Unable to connect. Please try again."
                val isCredentialError = current.mode == AuthMode.LOGIN && (
                    message.contains("account not found", ignoreCase = true) ||
                        message.contains("invalid pin", ignoreCase = true) ||
                        message.contains("invalid", ignoreCase = true)
                    )
                val isUsernameTaken = current.mode == AuthMode.SIGN_UP &&
                    message.contains("already taken", ignoreCase = true)

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        usernameError = when {
                            isCredentialError -> "Invalid username or PIN"
                            isUsernameTaken -> message
                            else -> null
                        },
                        pinError = if (isCredentialError) "Invalid username or PIN" else null,
                        errorMessage = if (!isCredentialError && !isUsernameTaken) message else null
                    )
                }
            }
            result.onSuccess {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    companion object {
        fun provideFactory(
            authRepository: AuthRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                    return AuthViewModel(authRepository) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
