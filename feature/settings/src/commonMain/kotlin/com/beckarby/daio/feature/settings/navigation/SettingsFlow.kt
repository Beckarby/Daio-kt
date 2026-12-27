package com.beckarby.daio.feature.settings.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.designsystem.theme.daioSlideSpec
import com.beckarby.daio.core.sync.SyncStatus
import com.beckarby.daio.feature.settings.domain.repository.SettingsRepository
import com.beckarby.daio.feature.settings.presentation.SettingsViewModel
import com.beckarby.daio.feature.settings.ui.screens.ChangePasswordScreen
import com.beckarby.daio.feature.settings.ui.screens.ProfileScreen
import com.beckarby.daio.feature.settings.ui.screens.SettingsScreen
import com.beckarby.daio.feature.settings.ui.screens.ThemePresetsScreen

sealed interface SettingsDestination {
    data object Home : SettingsDestination
    data object Profile : SettingsDestination
    data object ChangePassword : SettingsDestination
    data object Themes : SettingsDestination
}

@Composable
fun SettingsFlow(
    userId: String,
    repository: SettingsRepository,
    activePeriodStore: ActivePeriodStore,
    syncStatus: SyncStatus,
    isRemoteAccount: Boolean,
    googleConnected: Boolean,
    onToggleGoogleCalendar: (Boolean) -> Unit,
    onCreateAccountClick: () -> Unit,
    onUpdateActivePeriod: ((name: String, totalWeeks: Int, currentWeek: Int) -> Unit)? = null,
    onLogoutClick: () -> Unit,
    onAccountDeleted: () -> Unit,
    initialDestination: SettingsDestination = SettingsDestination.Home,
    onSubScreenChanged: (Boolean) -> Unit = {},
) {
    var destination by remember(initialDestination) { mutableStateOf(initialDestination) }
    val viewModel: SettingsViewModel = viewModel(key = "settings-$userId") {
        SettingsViewModel(userId, repository, activePeriodStore)
    }

    val state by viewModel.uiState.collectAsState()
    val backupDialog by viewModel.backupDialog.collectAsState()
    val profileDraft by viewModel.profileDraft.collectAsState()

    LaunchedEffect(destination) {
        onSubScreenChanged(destination != SettingsDestination.Home)
    }

    AnimatedContent(
        targetState = destination,
        transitionSpec = {
            daioSlideSpec(isForward = targetState != SettingsDestination.Home)
        },
        label = "SettingsFlowTransition",
    ) { dest ->
    when (dest) {
        SettingsDestination.Home -> SettingsScreen(
            state = state,
            syncStatus = syncStatus,
            isRemoteAccount = isRemoteAccount,
            googleConnected = googleConnected,
            backupDialog = backupDialog,
            onOpenProfileClick = {
                viewModel.startEditingProfile()
                destination = SettingsDestination.Profile
            },
            onOpenThemesClick = { destination = SettingsDestination.Themes },
            onCreateAccountClick = onCreateAccountClick,
            onToggleGoogleCalendar = onToggleGoogleCalendar,
            onLanguageSelected = viewModel::setLanguage,
            onTogglePushNotifications = viewModel::togglePushNotifications,
            onToggleReminderAlerts = viewModel::toggleReminderAlerts,
            onThemeModeSelected = viewModel::setThemeMode,
            onFontScaleSelected = viewModel::setFontScalePreset,
            onCalendarInitialViewSelected = viewModel::setCalendarInitialView,
            onExportBackupClick = viewModel::openExportBackup,
            onRestoreBackupClick = viewModel::openRestoreBackup,
            onBackupJsonChange = viewModel::updateBackupJson,
            onConfirmRestoreBackup = viewModel::confirmRestoreBackup,
            onDismissBackupDialog = viewModel::dismissBackupDialog,
            onDismissStatusMessage = viewModel::dismissStatusMessage,
            onUpdateActivePeriod = onUpdateActivePeriod,
            onLogoutClick = onLogoutClick,
        )

        SettingsDestination.Profile -> ProfileScreen(
            draft = profileDraft ?: state.profile,
            syncStatus = syncStatus,
            isRemoteAccount = isRemoteAccount,
            onCreateAccountClick = onCreateAccountClick,
            onBackClick = { destination = SettingsDestination.Home },
            onUpdateDraft = viewModel::updateProfileDraft,
            onUploadPhoto = viewModel::uploadProfilePhoto,
            onChangePasswordClick = { destination = SettingsDestination.ChangePassword },
            onSaveClick = {
                viewModel.saveProfile()
                destination = SettingsDestination.Home
            },
            onLogoutClick = onLogoutClick,
            onDeleteAccountConfirm = {
                viewModel.deleteAccount(onAccountDeleted)
            },
        )

        SettingsDestination.ChangePassword -> ChangePasswordScreen(
            onBackClick = { destination = SettingsDestination.Profile },
            onSubmitPassword = { current, new, onResult ->
                viewModel.changePassword(current, new) { err ->
                    onResult(err)
                    if (err == null) destination = SettingsDestination.Profile
                }
            },
        )

        SettingsDestination.Themes -> ThemePresetsScreen(
            activeThemeId = state.preferences.themeId,
            onBackClick = { destination = SettingsDestination.Home },
            onApplyTheme = viewModel::setThemeId,
        )
    }
    }
}
