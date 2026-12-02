package com.beckarby.daio.feature.auth.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.core.designsystem.theme.DaioThemeId
import com.beckarby.daio.core.designsystem.theme.DaioThemeMode
import com.beckarby.daio.core.designsystem.theme.daioSlideSpec
import com.beckarby.daio.feature.auth.domain.model.AuthSession
import com.beckarby.daio.feature.auth.domain.repository.AuthRepository
import com.beckarby.daio.feature.auth.presentation.AuthEffect
import com.beckarby.daio.feature.auth.presentation.AuthViewModel
import com.beckarby.daio.feature.auth.ui.screens.ForgotPasswordScreen
import com.beckarby.daio.feature.auth.ui.screens.LinkSentScreen
import com.beckarby.daio.feature.auth.ui.screens.LoginScreen
import com.beckarby.daio.feature.auth.ui.screens.NewPasswordScreen
import com.beckarby.daio.feature.auth.ui.screens.RegisterScreen
import com.beckarby.daio.feature.auth.ui.screens.WelcomeScreen

enum class AuthDestination {
    Welcome,
    Login,
    Register,
    ForgotPassword,
    LinkSent,
    NewPassword,
}

/**
 * Self-contained authentication flow entry point exposed by `:feature:auth`.
 */
@Composable
fun AuthFlow(
    repository: AuthRepository,
    onAuthenticated: (AuthSession) -> Unit,
    initialDestination: AuthDestination = AuthDestination.Welcome,
) {
    val viewModel: AuthViewModel = viewModel { AuthViewModel(repository) }
    val backStack = remember(initialDestination) { mutableStateListOf(initialDestination) }
    val current = backStack.lastOrNull() ?: AuthDestination.Welcome

    fun navigateTo(destination: AuthDestination) {
        if (backStack.lastOrNull() != destination) {
            backStack.add(destination)
        }
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is AuthEffect.Authenticated -> onAuthenticated(effect.session)
                is AuthEffect.NavigateToLinkSent -> navigateTo(AuthDestination.LinkSent)
                AuthEffect.PasswordResetSuccess -> {
                    backStack.clear()
                    backStack.add(AuthDestination.Welcome)
                    backStack.add(AuthDestination.Login)
                }
            }
        }
    }

    DaioTheme(
        themeId = DaioThemeId.Monochrome,
        themeMode = DaioThemeMode.Light,
    ) {
        AnimatedContent(
            targetState = current,
            transitionSpec = {
                daioSlideSpec(isForward = targetState != AuthDestination.Welcome)
            },
            label = "AuthFlowTransition",
        ) { screen ->
            when (screen) {
        AuthDestination.Welcome -> WelcomeScreen(
            onCreateAccountClick = { navigateTo(AuthDestination.Register) },
            onLoginClick = { navigateTo(AuthDestination.Login) },
            onContinueOfflineClick = viewModel::continueOffline,
        )

        AuthDestination.Login -> {
            val state by viewModel.loginState.collectAsState()
            LoginScreen(
                state = state,
                onBackClick = ::popBack,
                onEmailChange = viewModel::onLoginEmailChange,
                onPasswordChange = viewModel::onLoginPasswordChange,
                onRememberSessionChange = viewModel::onRememberSessionChange,
                onForgotPasswordClick = { navigateTo(AuthDestination.ForgotPassword) },
                onSubmitClick = viewModel::submitLogin,
                onCreateAccountClick = { navigateTo(AuthDestination.Register) },
            )
        }

        AuthDestination.Register -> {
            val state by viewModel.registerState.collectAsState()
            RegisterScreen(
                state = state,
                onBackClick = ::popBack,
                onNameChange = viewModel::onRegisterNameChange,
                onEmailChange = viewModel::onRegisterEmailChange,
                onPasswordChange = viewModel::onRegisterPasswordChange,
                onConfirmPasswordChange = viewModel::onRegisterConfirmPasswordChange,
                onTermsChange = viewModel::onRegisterTermsChange,
                onSubmitClick = viewModel::submitRegister,
                onLoginClick = { navigateTo(AuthDestination.Login) },
            )
        }

        AuthDestination.ForgotPassword -> {
            val state by viewModel.forgotPasswordState.collectAsState()
            ForgotPasswordScreen(
                state = state,
                onBackClick = ::popBack,
                onEmailChange = viewModel::onForgotEmailChange,
                onSubmitClick = viewModel::submitForgotPassword,
                onBackToLoginClick = { navigateTo(AuthDestination.Login) },
            )
        }

        AuthDestination.LinkSent -> {
            val state by viewModel.linkSentState.collectAsState()
            LinkSentScreen(
                state = state,
                onBackClick = ::popBack,
                onBackToLoginClick = {
                    backStack.clear()
                    backStack.add(AuthDestination.Welcome)
                    backStack.add(AuthDestination.Login)
                },
                onResendClick = viewModel::resendResetLink,
                onSimulateOpenResetLinkClick = { navigateTo(AuthDestination.NewPassword) },
            )
        }

        AuthDestination.NewPassword -> {
            val state by viewModel.newPasswordState.collectAsState()
            NewPasswordScreen(
                state = state,
                onBackClick = ::popBack,
                onPasswordChange = viewModel::onNewPasswordChange,
                onConfirmPasswordChange = viewModel::onNewConfirmPasswordChange,
                onSubmitClick = { viewModel.submitNewPassword() },
                onCancelClick = ::popBack,
            )
        }
        }
        }
    }
}
