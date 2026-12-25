package com.beckarby.daio.feature.settings.presentation

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beckarby.daio.core.common.ActivePeriod
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.designsystem.theme.DaioStrings
import com.beckarby.daio.core.designsystem.theme.DaioThemeId
import com.beckarby.daio.core.designsystem.theme.DaioThemeMode
import com.beckarby.daio.core.sync.SyncStatus
import com.beckarby.daio.feature.settings.domain.model.AppLanguage
import com.beckarby.daio.feature.settings.domain.model.CalendarInitialView
import com.beckarby.daio.feature.settings.domain.model.FontScalePreset
import com.beckarby.daio.feature.settings.domain.model.UserPreferences
import com.beckarby.daio.feature.settings.domain.model.UserProfile
import com.beckarby.daio.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class BackupDialogState(
    val isExport: Boolean,
    val jsonText: String = "",
    val error: String? = null,
)

@Immutable
data class SettingsUiState(
    val profile: UserProfile = UserProfile(),
    val preferences: UserPreferences = UserPreferences(),
    val activePeriod: ActivePeriod? = null,
    val statusMessage: String? = null,
)

class SettingsViewModel(
    private val userId: String,
    private val repository: SettingsRepository,
    activePeriodStore: ActivePeriodStore,
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)

    private val _backupDialog = MutableStateFlow<BackupDialogState?>(null)
    val backupDialog: StateFlow<BackupDialogState?> = _backupDialog.asStateFlow()

    private val _profileDraft = MutableStateFlow<UserProfile?>(null)
    val profileDraft: StateFlow<UserProfile?> = _profileDraft.asStateFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.observeProfile(userId),
        repository.observePreferences(userId),
        activePeriodStore.activePeriod,
        statusMessage,
    ) { profile, prefs, period, msg ->
        if (_profileDraft.value == null) {
            _profileDraft.value = profile
        }
        SettingsUiState(
            profile = profile,
            preferences = prefs,
            activePeriod = period,
            statusMessage = msg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun dismissStatusMessage() {
        statusMessage.value = null
    }

    fun startEditingProfile() {
        _profileDraft.value = uiState.value.profile
    }

    fun updateProfileDraft(transform: (UserProfile) -> UserProfile) {
        _profileDraft.update { current -> (current ?: uiState.value.profile).let(transform) }
    }

    fun saveProfile() {
        val draft = _profileDraft.value ?: return
        viewModelScope.launch {
            when (val res = repository.saveProfile(userId, draft)) {
                is AppResult.Success -> statusMessage.value = "Perfil guardado correctamente."
                is AppResult.Failure -> statusMessage.value = res.error.readableMessage()
            }
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        onResult: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            when (val res = repository.changePassword(currentPassword, newPassword)) {
                is AppResult.Success -> {
                    statusMessage.value = "Contraseña actualizada correctamente."
                    onResult(null)
                }
                is AppResult.Failure -> onResult(res.error.readableMessage())
            }
        }
    }

    fun uploadProfilePhoto(localPath: String, fileName: String) {
        viewModelScope.launch {
            when (val res = repository.uploadProfilePhoto(userId, localPath, fileName)) {
                is AppResult.Success -> {
                    _profileDraft.update { it?.copy(photoPath = res.value) }
                    statusMessage.value = "Foto de perfil actualizada."
                }
                is AppResult.Failure -> statusMessage.value = res.error.readableMessage()
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.updatePreferences(userId) { it.copy(language = language) }
        }
    }

    fun togglePushNotifications(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences(userId) { it.copy(pushNotificationsEnabled = enabled) }
        }
    }

    fun toggleReminderAlerts(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences(userId) { it.copy(reminderAlertsEnabled = enabled) }
        }
    }

    fun setThemeMode(mode: DaioThemeMode) {
        viewModelScope.launch {
            repository.updatePreferences(userId) { it.copy(themeMode = mode) }
        }
    }

    fun setThemeId(themeId: DaioThemeId) {
        viewModelScope.launch {
            repository.updatePreferences(userId) { it.copy(themeId = themeId) }
        }
    }

    fun setFontScalePreset(preset: FontScalePreset) {
        viewModelScope.launch {
            repository.updatePreferences(userId) { it.copy(fontScalePreset = preset) }
        }
    }

    fun setCalendarInitialView(view: CalendarInitialView) {
        viewModelScope.launch {
            repository.updatePreferences(userId) { it.copy(calendarInitialView = view) }
        }
    }

    fun openExportBackup() {
        viewModelScope.launch {
            when (val res = repository.exportBackupJson(userId)) {
                is AppResult.Success -> _backupDialog.value = BackupDialogState(isExport = true, jsonText = res.value)
                is AppResult.Failure -> statusMessage.value = res.error.readableMessage()
            }
        }
    }

    fun openRestoreBackup() {
        _backupDialog.value = BackupDialogState(isExport = false, jsonText = "")
    }

    fun updateBackupJson(raw: String) {
        _backupDialog.update { it?.copy(jsonText = raw, error = null) }
    }

    fun dismissBackupDialog() {
        _backupDialog.value = null
    }

    fun confirmRestoreBackup() {
        val current = _backupDialog.value ?: return
        viewModelScope.launch {
            when (val res = repository.restoreBackupJson(userId, current.jsonText)) {
                is AppResult.Success -> {
                    _backupDialog.value = null
                    _profileDraft.value = null
                    statusMessage.value = "Respaldo restaurado correctamente."
                }
                is AppResult.Failure -> {
                    _backupDialog.value = current.copy(error = res.error.readableMessage())
                }
            }
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            when (val res = repository.deleteAccount(userId)) {
                is AppResult.Success -> onDeleted()
                is AppResult.Failure -> statusMessage.value = res.error.readableMessage()
            }
        }
    }
}

private fun AppError.readableMessage(): String = when (this) {
    is AppError.Network -> message ?: "Sin conexión"
    is AppError.Validation -> message ?: fieldErrors.values.firstOrNull() ?: "Datos inválidos"
    is AppError.Unknown -> message ?: "Error inesperado"
    AppError.Unauthorized -> "Sesión expirada"
}

internal fun SyncStatus.summaryLabel(strings: DaioStrings): String = when (this) {
    SyncStatus.Synced -> strings.tr("Todos los módulos sincronizados", "All modules synced")
    SyncStatus.Syncing -> strings.syncSyncing
    is SyncStatus.Pending -> strings.tr(
        "$count cambio(s) pendientes por sincronizar",
        "$count change(s) pending sync",
    )
    SyncStatus.Offline -> strings.tr("Modo sin conexión (guardado local)", "Offline mode (saved locally)")
    is SyncStatus.Error -> message
}
