package com.karta.budget.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.repository.AuthRepository
import com.karta.budget.data.repository.CloudSyncRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val isEditingProfile = MutableStateFlow(false)
    private val usernameDraft = MutableStateFlow<String?>(null)
    private val savedMessage = MutableStateFlow<String?>(null)
    private val showSignOutConfirmDialog = MutableStateFlow(false)
    private val isSyncing = MutableStateFlow(false)
    private val syncActionLabel = MutableStateFlow("")
    private val syncStatusMessage = MutableStateFlow<String?>(null)
    private val syncErrorMessage = MutableStateFlow<String?>(null)

    private data class SyncUiInputs(
        val showSignOutDialog: Boolean,
        val syncing: Boolean,
        val actionLabel: String,
        val statusMsg: String?,
        val errorMsg: String?
    )

    private val syncInputsFlow = combine(
        showSignOutConfirmDialog,
        isSyncing,
        syncActionLabel,
        syncStatusMessage,
        syncErrorMessage
    ) { showDialog, syncing, actionLabel, status, error ->
        SyncUiInputs(showDialog, syncing, actionLabel, status, error)
    }

    val uiState: StateFlow<SettingsState> =
        combine(
            preferencesRepository.preferencesFlow,
            isEditingProfile,
            usernameDraft,
            savedMessage,
            syncInputsFlow
        ) { prefs, editing, nameDraft, message, syncInputs ->
            SettingsState(
                themeMode = prefs.themeMode,
                accentColor = prefs.accentColor,
                currency = prefs.currency,
                username = prefs.effectiveDisplayName,
                usernameDraft = nameDraft ?: prefs.effectiveDisplayName,
                isEditingProfile = editing,
                profileSavedMessage = message,
                lastSyncedTimestamp = prefs.lastSyncedTimestamp,
                hasPendingSync = prefs.hasPendingSync,
                showSignOutConfirmDialog = syncInputs.showSignOutDialog,
                isSyncing = syncInputs.syncing,
                syncActionLabel = syncInputs.actionLabel,
                syncStatusMessage = syncInputs.statusMsg,
                syncErrorMessage = syncInputs.errorMsg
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
        viewModelScope.launch {
            preferencesRepository.updateDisplayName(name)
            usernameDraft.value = null
            isEditingProfile.value = false
            savedMessage.value = "Display name updated"
        }
    }

    fun backupNow() {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            syncActionLabel.value = "Backing up..."
            syncErrorMessage.value = null
            syncStatusMessage.value = null
            cloudSyncRepository.backupNow().fold(
                onSuccess = { result ->
                    syncStatusMessage.value = result.message
                },
                onFailure = { error ->
                    syncErrorMessage.value = error.message ?: "Backup failed"
                }
            )
            isSyncing.value = false
            syncActionLabel.value = ""
        }
    }

    fun restoreFromCloud() {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            syncActionLabel.value = "Restoring..."
            syncErrorMessage.value = null
            syncStatusMessage.value = null
            cloudSyncRepository.restoreFromCloud().fold(
                onSuccess = { result ->
                    syncStatusMessage.value = result.message
                },
                onFailure = { error ->
                    syncErrorMessage.value = error.message ?: "Restore failed"
                }
            )
            isSyncing.value = false
            syncActionLabel.value = ""
        }
    }

    fun requestSignOut() {
        if (uiState.value.hasPendingSync) {
            showSignOutConfirmDialog.value = true
        } else {
            viewModelScope.launch {
                authRepository.signOut()
            }
        }
    }

    fun syncAndSignOut() {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            syncActionLabel.value = "Syncing changes..."
            syncErrorMessage.value = null
            val result = cloudSyncRepository.backupNow()
            isSyncing.value = false
            syncActionLabel.value = ""
            result.fold(
                onSuccess = {
                    showSignOutConfirmDialog.value = false
                    authRepository.signOut()
                },
                onFailure = { error ->
                    showSignOutConfirmDialog.value = false
                    syncErrorMessage.value = error.message ?: "Sync failed before sign out"
                }
            )
        }
    }

    fun confirmSignOutAnyway() {
        showSignOutConfirmDialog.value = false
        viewModelScope.launch {
            authRepository.signOut()
        }
    }

    fun dismissSignOutDialog() {
        if (!isSyncing.value) {
            showSignOutConfirmDialog.value = false
        }
    }

    companion object {
        fun provideFactory(
            preferencesRepository: UserPreferencesRepository,
            cloudSyncRepository: CloudSyncRepository,
            authRepository: AuthRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                    return SettingsViewModel(preferencesRepository, cloudSyncRepository, authRepository) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
