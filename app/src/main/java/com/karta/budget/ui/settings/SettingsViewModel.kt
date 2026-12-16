package com.karta.budget.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.repository.CloudSyncRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val cloudSyncRepository: CloudSyncRepository
) : ViewModel() {

    private val isEditingProfile = MutableStateFlow(false)
    private val usernameDraft = MutableStateFlow<String?>(null)
    private val savedMessage = MutableStateFlow<String?>(null)
    private val syncPinDraft = MutableStateFlow<String?>(null)
    private val syncServerUrlDraft = MutableStateFlow<String?>(null)
    private val isSyncing = MutableStateFlow(false)
    private val syncStatusMessage = MutableStateFlow<String?>(null)
    private val syncErrorMessage = MutableStateFlow<String?>(null)

    private data class SyncUiInputs(
        val pinDraft: String?,
        val urlDraft: String?,
        val syncing: Boolean,
        val statusMsg: String?,
        val errorMsg: String?
    )

    private val syncInputsFlow = combine(
        syncPinDraft,
        syncServerUrlDraft,
        isSyncing,
        syncStatusMessage,
        syncErrorMessage
    ) { pin, url, syncing, status, error ->
        SyncUiInputs(pin, url, syncing, status, error)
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
                username = prefs.username,
                usernameDraft = nameDraft ?: prefs.username,
                isEditingProfile = editing,
                profileSavedMessage = message,
                syncPin = syncInputs.pinDraft ?: prefs.syncPin,
                syncServerUrl = syncInputs.urlDraft ?: prefs.syncServerUrl,
                lastSyncedTimestamp = prefs.lastSyncedTimestamp,
                isSyncing = syncInputs.syncing,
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
            preferencesRepository.updateProfile(username = name, neonSyncId = "")
            usernameDraft.value = null
            isEditingProfile.value = false
            savedMessage.value = "Saved locally"
        }
    }

    fun onSyncPinChange(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(6)
        syncPinDraft.value = digitsOnly
        syncErrorMessage.value = null
        syncStatusMessage.value = null
        viewModelScope.launch {
            preferencesRepository.updateCloudSyncConfig(
                syncPin = digitsOnly,
                syncServerUrl = syncServerUrlDraft.value ?: uiState.value.syncServerUrl
            )
        }
    }

    fun onSyncServerUrlChange(value: String) {
        syncServerUrlDraft.value = value
        syncErrorMessage.value = null
        syncStatusMessage.value = null
        viewModelScope.launch {
            preferencesRepository.updateCloudSyncConfig(
                syncPin = syncPinDraft.value ?: uiState.value.syncPin,
                syncServerUrl = value
            )
        }
    }

    fun backupNow() {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            syncErrorMessage.value = null
            syncStatusMessage.value = null
            preferencesRepository.updateCloudSyncConfig(
                syncPin = uiState.value.syncPin,
                syncServerUrl = uiState.value.syncServerUrl
            )
            cloudSyncRepository.backupNow().fold(
                onSuccess = { result ->
                    syncStatusMessage.value = result.message
                },
                onFailure = { error ->
                    syncErrorMessage.value = error.message ?: "Backup failed"
                }
            )
            isSyncing.value = false
        }
    }

    fun restoreFromCloud() {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            syncErrorMessage.value = null
            syncStatusMessage.value = null
            preferencesRepository.updateCloudSyncConfig(
                syncPin = uiState.value.syncPin,
                syncServerUrl = uiState.value.syncServerUrl
            )
            cloudSyncRepository.restoreFromCloud().fold(
                onSuccess = { result ->
                    syncStatusMessage.value = result.message
                },
                onFailure = { error ->
                    syncErrorMessage.value = error.message ?: "Restore failed"
                }
            )
            isSyncing.value = false
        }
    }

    companion object {
        fun provideFactory(
            preferencesRepository: UserPreferencesRepository,
            cloudSyncRepository: CloudSyncRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                    return SettingsViewModel(preferencesRepository, cloudSyncRepository) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
