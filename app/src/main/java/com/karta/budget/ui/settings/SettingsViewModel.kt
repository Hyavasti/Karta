package com.karta.budget.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.repository.AuthRepository
import com.karta.budget.data.repository.CloudSyncRepository
import com.karta.budget.domain.validation.InputSanitizers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val authRepository: AuthRepository,
    private val isBiometricSupported: Boolean = false
) : ViewModel() {

    private val isEditingProfile = MutableStateFlow(false)
    private val usernameDraft = MutableStateFlow<String?>(null)
    private val displayNameError = MutableStateFlow<String?>(null)
    private val savedMessage = MutableStateFlow<String?>(null)
    private val showSignOutConfirmDialog = MutableStateFlow(false)
    private val isSyncing = MutableStateFlow(false)
    private val isSigningOut = MutableStateFlow(false)
    private val signingOutMessage = MutableStateFlow("Signing out...")
    private val syncErrorMessage = MutableStateFlow<String?>(null)

    private var savedMessageDismissJob: Job? = null

    private data class SignOutUiState(
        val showSignOutDialog: Boolean,
        val syncing: Boolean,
        val signingOut: Boolean,
        val signOutMsg: String,
        val errorMsg: String?
    )

    private val signOutUiFlow = combine(
        showSignOutConfirmDialog,
        isSyncing,
        isSigningOut,
        signingOutMessage,
        syncErrorMessage
    ) { showDialog, syncing, signingOut, signOutMsg, error ->
        SignOutUiState(
            showSignOutDialog = showDialog,
            syncing = syncing,
            signingOut = signingOut,
            signOutMsg = signOutMsg,
            errorMsg = error
        )
    }

    private data class ProfileEditUiState(
        val isEditing: Boolean,
        val draft: String?,
        val nameError: String?,
        val savedMsg: String?
    )

    private val profileEditUiFlow = combine(
        isEditingProfile,
        usernameDraft,
        displayNameError,
        savedMessage
    ) { editing, draft, nameErr, message ->
        ProfileEditUiState(
            isEditing = editing,
            draft = draft,
            nameError = nameErr,
            savedMsg = message
        )
    }

    val uiState: StateFlow<SettingsState> =
        combine(
            preferencesRepository.preferencesFlow,
            profileEditUiFlow,
            signOutUiFlow
        ) { prefs, profileUi, signOutUi ->
            SettingsState(
                themeMode = prefs.themeMode,
                accentColor = prefs.accentColor,
                currency = prefs.currency,
                budgetCycleType = prefs.budgetCycleType,
                customPaydayDay = prefs.customPaydayDay,
                username = prefs.effectiveDisplayName,
                usernameDraft = profileUi.draft ?: prefs.effectiveDisplayName,
                isEditingProfile = profileUi.isEditing,
                displayNameError = profileUi.nameError,
                profileSavedMessage = profileUi.savedMsg,
                biometricEnabled = prefs.biometricEnabled,
                isBiometricSupported = isBiometricSupported,
                smartCaptureEnabled = prefs.smartCaptureEnabled,
                smartCaptureAutoLog = prefs.smartCaptureAutoLog,
                lastSyncedTimestamp = prefs.lastSyncedTimestamp,
                hasPendingSync = prefs.hasPendingSync,
                showSignOutConfirmDialog = signOutUi.showSignOutDialog,
                isSyncing = signOutUi.syncing,
                isSigningOut = signOutUi.signingOut,
                signingOutMessage = signOutUi.signOutMsg,
                syncErrorMessage = signOutUi.errorMsg
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = SettingsState()
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setAccentColor(accent: AppAccentColor) {
        viewModelScope.launch {
            preferencesRepository.setAccentColor(accent)
        }
    }

    fun setCurrency(currency: AppCurrency) {
        viewModelScope.launch {
            preferencesRepository.setCurrency(currency)
        }
    }

    fun setBudgetCycle(cycleType: BudgetCycleType, customDay: Int? = null) {
        viewModelScope.launch {
            preferencesRepository.setBudgetCycle(cycleType, customDay)
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBiometricEnabled(enabled)
        }
    }

    fun setSmartCaptureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSmartCaptureEnabled(enabled)
        }
    }

    fun setSmartCaptureAutoLog(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSmartCaptureAutoLog(enabled)
        }
    }

    fun startEditingProfile() {
        usernameDraft.value = InputSanitizers.sanitizeDisplayName(uiState.value.username)
        displayNameError.value = null
        savedMessage.value = null
        isEditingProfile.value = true
    }

    fun cancelEditingProfile() {
        usernameDraft.value = null
        displayNameError.value = null
        isEditingProfile.value = false
    }

    fun onUsernameDraftChange(value: String) {
        usernameDraft.value = InputSanitizers.sanitizeDisplayName(value)
        displayNameError.value = null
    }

    fun saveProfile() {
        val trimmed = (usernameDraft.value ?: uiState.value.username).trim()
        if (trimmed.isBlank()) {
            displayNameError.value = "Display name is required"
            return
        }
        savedMessageDismissJob?.cancel()
        viewModelScope.launch {
            preferencesRepository.updateDisplayName(trimmed)
            usernameDraft.value = null
            displayNameError.value = null
            isEditingProfile.value = false
            savedMessage.value = "Display name updated"
            savedMessageDismissJob = launch {
                delay(2_500L)
                savedMessage.value = null
            }
        }
    }

    fun clearTransientMessages() {
        savedMessageDismissJob?.cancel()
        savedMessage.value = null
        syncErrorMessage.value = null
    }

    fun requestSignOut() {
        if (isSigningOut.value) return
        if (uiState.value.hasPendingSync) {
            showSignOutConfirmDialog.value = true
        } else {
            viewModelScope.launch {
                isSigningOut.value = true
                signingOutMessage.value = "Signing out..."
                authRepository.signOut()
            }
        }
    }

    fun syncAndSignOut() {
        if (isSyncing.value || isSigningOut.value) return
        showSignOutConfirmDialog.value = false
        viewModelScope.launch {
            isSyncing.value = true
            isSigningOut.value = true
            signingOutMessage.value = "Syncing & signing out..."
            syncErrorMessage.value = null
            val result = cloudSyncRepository.backupNow()
            isSyncing.value = false
            result.fold(
                onSuccess = {
                    authRepository.signOut()
                },
                onFailure = { error ->
                    isSigningOut.value = false
                    syncErrorMessage.value = error.message ?: "Sync failed before sign out"
                }
            )
        }
    }

    fun confirmSignOutAnyway() {
        if (isSigningOut.value) return
        showSignOutConfirmDialog.value = false
        viewModelScope.launch {
            isSigningOut.value = true
            signingOutMessage.value = "Signing out..."
            authRepository.signOut()
        }
    }

    fun dismissSignOutDialog() {
        if (!isSyncing.value && !isSigningOut.value) {
            showSignOutConfirmDialog.value = false
        }
    }

    companion object {
        fun provideFactory(
            preferencesRepository: UserPreferencesRepository,
            cloudSyncRepository: CloudSyncRepository,
            authRepository: AuthRepository,
            isBiometricSupported: Boolean = false
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                    return SettingsViewModel(
                        preferencesRepository = preferencesRepository,
                        cloudSyncRepository = cloudSyncRepository,
                        authRepository = authRepository,
                        isBiometricSupported = isBiometricSupported
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
