package com.karta.budget.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.repository.AuthRepository
import com.karta.budget.data.repository.CloudSyncRepository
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

    val uiState: StateFlow<SettingsState> =
        combine(
            preferencesRepository.preferencesFlow,
            isEditingProfile,
            usernameDraft,
            savedMessage,
            signOutUiFlow
        ) { prefs, editing, nameDraft, message, signOutUi ->
            SettingsState(
                themeMode = prefs.themeMode,
                accentColor = prefs.accentColor,
                currency = prefs.currency,
                username = prefs.effectiveDisplayName,
                usernameDraft = nameDraft ?: prefs.effectiveDisplayName,
                isEditingProfile = editing,
                profileSavedMessage = message,
                biometricEnabled = prefs.biometricEnabled,
                isBiometricSupported = isBiometricSupported,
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

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBiometricEnabled(enabled)
        }
    }

    fun startEditingProfile() {
        usernameDraft.value = uiState.value.username
        savedMessage.value = null
        isEditingProfile.value = true
    }

    fun cancelEditingProfile() {
        usernameDraft.value = null
        isEditingProfile.value = false
    }

    fun onUsernameDraftChange(value: String) {
        usernameDraft.value = value
    }

    fun saveProfile() {
        val name = usernameDraft.value ?: uiState.value.username
        savedMessageDismissJob?.cancel()
        viewModelScope.launch {
            preferencesRepository.updateDisplayName(name)
            usernameDraft.value = null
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
