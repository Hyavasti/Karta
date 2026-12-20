package com.karta.budget.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.repository.AuthRepository
import com.karta.budget.data.repository.RateLimitException
import com.karta.budget.domain.validation.InputSanitizers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val PIN_LENGTH = 4

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val lockedUntilByUsername = mutableMapOf<String, Long>()
    private var lockTickerJob: Job? = null

    fun syncRememberedUsername(remembered: String) {
        val normalized = remembered.trim().lowercase()
        _uiState.update { state ->
            val updated = state.copy(rememberedUsername = normalized)
            val activeUser = activeUsernameFor(updated)
            updated.copy(remainingLockSeconds = computeRemainingSeconds(activeUser))
        }
        ensureLockTickerIfNeeded()
    }

    fun syncBiometricPreference(enabled: Boolean) {
        _uiState.update { it.copy(biometricEnabled = enabled) }
    }

    fun syncBiometricAvailability(available: Boolean) {
        _uiState.update { it.copy(isBiometricAvailable = available) }
    }

    fun openPinPad(notice: String? = null) {
        _uiState.update {
            it.copy(
                pinPadSelected = true,
                biometricNotice = notice,
                pinError = null,
                errorMessage = null
            )
        }
    }

    fun unlockWithBiometrics(onAuthenticated: () -> Unit) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    loadingStatusText = "Unlocking Karta...",
                    biometricNotice = null,
                    errorMessage = null
                )
            }
            val result = authRepository.unlockSessionWithBiometrics()
            result.onSuccess {
                _uiState.update { it.copy(isLoading = false, pin = "", biometricNotice = null) }
                onAuthenticated()
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        pinPadSelected = true,
                        biometricNotice = "Session expired. Please enter your PIN."
                    )
                }
            }
        }
    }

    fun selectMode(mode: AuthMode) {
        if (_uiState.value.mode == mode || _uiState.value.isLoading) return
        val current = _uiState.value
        val remembered = current.rememberedUsername
        _uiState.value = AuthUiState(
            mode = mode,
            rememberedUsername = remembered,
            biometricEnabled = current.biometricEnabled,
            isBiometricAvailable = current.isBiometricAvailable,
            remainingLockSeconds = if (mode == AuthMode.LOGIN && remembered.isNotBlank()) {
                computeRemainingSeconds(remembered)
            } else {
                0
            }
        )
        ensureLockTickerIfNeeded()
    }

    fun onUsernameChange(value: String) {
        val sanitized = InputSanitizers.sanitizeUsername(value)
        val normalized = sanitized.trim().lowercase()
        _uiState.update {
            it.copy(
                username = sanitized,
                usernameError = null,
                errorMessage = null,
                remainingLockSeconds = computeRemainingSeconds(normalized)
            )
        }
        ensureLockTickerIfNeeded()
    }

    fun onPinChange(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(PIN_LENGTH)
        _uiState.update {
            it.copy(
                pin = digitsOnly,
                pinError = null,
                errorMessage = null
            )
        }
    }

    fun appendPinDigit(digit: Char, onAuthenticated: () -> Unit) {
        if (!digit.isDigit()) return
        val current = _uiState.value
        if (current.pin.length >= PIN_LENGTH || current.isLoading || current.remainingLockSeconds > 0) {
            return
        }
        val nextPin = current.pin + digit
        _uiState.update {
            it.copy(
                pin = nextPin,
                pinError = null,
                errorMessage = null
            )
        }
        if (nextPin.length == PIN_LENGTH && current.isQuickUnlock) {
            submit(onAuthenticated)
        }
    }

    fun backspacePin() {
        _uiState.update { state ->
            if (state.pin.isEmpty() || state.isLoading) {
                state
            } else {
                state.copy(
                    pin = state.pin.dropLast(1),
                    pinError = null,
                    errorMessage = null
                )
            }
        }
    }

    fun onConfirmPinChange(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(PIN_LENGTH)
        _uiState.update {
            it.copy(
                confirmPin = digitsOnly,
                confirmPinError = null,
                errorMessage = null
            )
        }
    }

    fun togglePinVisibility() {
        _uiState.update { it.copy(isPinVisible = !it.isPinVisible) }
    }

    fun toggleConfirmPinVisibility() {
        _uiState.update { it.copy(isConfirmPinVisible = !it.isConfirmPinVisible) }
    }

    fun onRememberMeChange(checked: Boolean) {
        _uiState.update { it.copy(rememberMe = checked) }
    }

    fun switchToFullLogin() {
        if (_uiState.value.isLoading) return
        val biometricEnabled = _uiState.value.biometricEnabled
        val isBiometricAvailable = _uiState.value.isBiometricAvailable
        viewModelScope.launch {
            authRepository.signOut()
            _uiState.value = AuthUiState(
                mode = AuthMode.LOGIN,
                biometricEnabled = biometricEnabled,
                isBiometricAvailable = isBiometricAvailable
            )
        }
    }

    fun resetToLogin() {
        val biometricEnabled = _uiState.value.biometricEnabled
        val isBiometricAvailable = _uiState.value.isBiometricAvailable
        _uiState.value = AuthUiState(
            mode = AuthMode.LOGIN,
            biometricEnabled = biometricEnabled,
            isBiometricAvailable = isBiometricAvailable
        )
    }

    fun submit(onAuthenticated: () -> Unit) {
        val current = _uiState.value
        if (current.isLoading) return

        val targetUsername = activeUsernameFor(current)
        val remaining = computeRemainingSeconds(targetUsername)
        if (remaining > 0) {
            _uiState.update { it.copy(remainingLockSeconds = remaining) }
            ensureLockTickerIfNeeded()
            return
        }

        val usernameErr = when {
            current.isQuickUnlock -> null
            targetUsername.isBlank() -> "Username is required"
            targetUsername.length < 2 -> "Username must be at least 2 characters"
            else -> null
        }
        val pinErr = when {
            current.pin.isBlank() -> "PIN is required"
            !current.pin.matches(Regex("^\\d{$PIN_LENGTH}$")) -> "Enter a 4-digit PIN"
            else -> null
        }
        val confirmPinErr = when {
            current.mode != AuthMode.SIGN_UP -> null
            current.confirmPin.isBlank() -> "Confirm your PIN"
            current.confirmPin != current.pin -> "PINs do not match"
            else -> null
        }

        if (usernameErr != null || pinErr != null || confirmPinErr != null) {
            _uiState.update {
                it.copy(
                    usernameError = usernameErr,
                    pinError = pinErr,
                    confirmPinError = confirmPinErr,
                    errorMessage = null,
                    errorTrigger = it.errorTrigger + 1
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    loadingStatusText = if (current.mode == AuthMode.SIGN_UP) {
                        "Creating account..."
                    } else {
                        "Signing you in..."
                    },
                    usernameError = null,
                    pinError = null,
                    confirmPinError = null,
                    errorMessage = null
                )
            }
            val result = authRepository.authenticate(
                username = targetUsername,
                syncPin = current.pin,
                mode = current.mode,
                rememberMe = if (current.isQuickUnlock) true else current.rememberMe
            )
            result.onFailure { error ->
                if (error is RateLimitException) {
                    val unlockAt = System.currentTimeMillis() + (error.retryAfterSeconds * 1000L)
                    lockedUntilByUsername[targetUsername] = unlockAt
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pin = if (it.isQuickUnlock) "" else it.pin,
                            remainingLockSeconds = computeRemainingSeconds(activeUsernameFor(it)),
                            errorMessage = null,
                            errorTrigger = it.errorTrigger + 1
                        )
                    }
                    ensureLockTickerIfNeeded()
                    return@onFailure
                }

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
                        pin = if (it.isQuickUnlock && isCredentialError) "" else it.pin,
                        usernameError = when {
                            isCredentialError && !it.isQuickUnlock -> "Invalid username or PIN"
                            isUsernameTaken -> message
                            else -> null
                        },
                        pinError = when {
                            isCredentialError && it.isQuickUnlock -> "Invalid PIN. Try again."
                            isCredentialError -> "Invalid username or PIN"
                            else -> null
                        },
                        errorMessage = if (!isCredentialError && !isUsernameTaken) message else null,
                        errorTrigger = it.errorTrigger + 1
                    )
                }
            }
            result.onSuccess {
                lockedUntilByUsername.remove(targetUsername)
                _uiState.value = AuthUiState(mode = AuthMode.LOGIN)
                onAuthenticated()
            }
        }
    }

    private fun activeUsernameFor(state: AuthUiState): String =
        if (state.isQuickUnlock) state.rememberedUsername else state.username.trim().lowercase()

    private fun computeRemainingSeconds(normalizedUsername: String): Int {
        if (normalizedUsername.isBlank()) return 0
        val unlockAt = lockedUntilByUsername[normalizedUsername] ?: return 0
        val diffMillis = unlockAt - System.currentTimeMillis()
        if (diffMillis <= 0L) {
            lockedUntilByUsername.remove(normalizedUsername)
            return 0
        }
        return ((diffMillis + 999L) / 1000L).toInt()
    }

    private fun ensureLockTickerIfNeeded() {
        val currentRemaining = _uiState.value.remainingLockSeconds
        if (currentRemaining <= 0) {
            lockTickerJob?.cancel()
            lockTickerJob = null
            return
        }
        if (lockTickerJob?.isActive == true) return
        lockTickerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val active = activeUsernameFor(_uiState.value)
                val next = computeRemainingSeconds(active)
                _uiState.update { it.copy(remainingLockSeconds = next) }
                if (next <= 0) break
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
