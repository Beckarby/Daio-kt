package com.beckarby.daio.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.feature.auth.domain.repository.AuthRepository
import com.beckarby.daio.feature.auth.domain.usecase.LoginUseCase
import com.beckarby.daio.feature.auth.domain.usecase.RegisterUseCase
import com.beckarby.daio.feature.auth.domain.usecase.RequestPasswordResetUseCase
import com.beckarby.daio.feature.auth.domain.usecase.ResetPasswordUseCase
import com.beckarby.daio.feature.auth.domain.usecase.ValidatePasswordUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(
    private val repository: AuthRepository,
    private val loginUseCase: LoginUseCase = LoginUseCase(repository),
    private val registerUseCase: RegisterUseCase = RegisterUseCase(repository),
    private val requestPasswordResetUseCase: RequestPasswordResetUseCase = RequestPasswordResetUseCase(repository),
    private val resetPasswordUseCase: ResetPasswordUseCase = ResetPasswordUseCase(repository),
    private val validatePasswordUseCase: ValidatePasswordUseCase = ValidatePasswordUseCase(),
) : ViewModel() {

    private val _loginState = MutableStateFlow(LoginUiState())
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    private val _registerState = MutableStateFlow(RegisterUiState())
    val registerState: StateFlow<RegisterUiState> = _registerState.asStateFlow()

    private val _forgotPasswordState = MutableStateFlow(ForgotPasswordUiState())
    val forgotPasswordState: StateFlow<ForgotPasswordUiState> = _forgotPasswordState.asStateFlow()

    private val _linkSentState = MutableStateFlow(LinkSentUiState())
    val linkSentState: StateFlow<LinkSentUiState> = _linkSentState.asStateFlow()

    private val _newPasswordState = MutableStateFlow(NewPasswordUiState())
    val newPasswordState: StateFlow<NewPasswordUiState> = _newPasswordState.asStateFlow()

    private val _effects = MutableSharedFlow<AuthEffect>(extraBufferCapacity = 4)
    val effects: SharedFlow<AuthEffect> = _effects.asSharedFlow()

    private var countdownJob: Job? = null

    // --- Login ---

    fun continueOffline() {
        viewModelScope.launch {
            val result = repository.continueOffline()
            if (result is AppResult.Success) {
                _effects.emit(AuthEffect.Authenticated(result.value))
            }
        }
    }

    fun onLoginEmailChange(value: String) {
        _loginState.update { it.copy(email = value, emailError = null, generalError = null) }
    }

    fun onLoginPasswordChange(value: String) {
        _loginState.update { it.copy(password = value, passwordError = null, generalError = null) }
    }

    fun onRememberSessionChange(checked: Boolean) {
        _loginState.update { it.copy(rememberSession = checked) }
    }

    fun submitLogin() {
        val state = _loginState.value
        if (state.isLoading) return

        viewModelScope.launch {
            _loginState.update { it.copy(isLoading = true, generalError = null) }
            when (val result = loginUseCase(state.email, state.password, state.rememberSession)) {
                is AppResult.Success -> {
                    _loginState.update { it.copy(isLoading = false) }
                    _effects.emit(AuthEffect.Authenticated(result.value))
                }
                is AppResult.Failure -> {
                    val validation = result.error as? AppError.Validation
                    _loginState.update {
                        it.copy(
                            isLoading = false,
                            emailError = validation?.fieldErrors?.get("email"),
                            passwordError = validation?.fieldErrors?.get("password"),
                            generalError = if (validation == null) "No se pudo iniciar sesión" else validation.message,
                        )
                    }
                }
            }
        }
    }

    // --- Register ---

    fun onRegisterNameChange(value: String) {
        _registerState.update { it.copy(fullName = value, fullNameError = null, generalError = null) }
    }

    fun onRegisterEmailChange(value: String) {
        _registerState.update { it.copy(email = value, emailError = null, generalError = null) }
    }

    fun onRegisterPasswordChange(value: String) {
        _registerState.update {
            it.copy(
                password = value,
                passwordValidation = validatePasswordUseCase(value),
                passwordError = null,
                generalError = null,
            )
        }
    }

    fun onRegisterConfirmPasswordChange(value: String) {
        _registerState.update { it.copy(confirmPassword = value, confirmPasswordError = null, generalError = null) }
    }

    fun onRegisterTermsChange(checked: Boolean) {
        _registerState.update { it.copy(acceptedTerms = checked, termsError = null) }
    }

    fun submitRegister() {
        val state = _registerState.value
        if (state.isLoading) return

        viewModelScope.launch {
            _registerState.update { it.copy(isLoading = true, generalError = null) }
            val result = registerUseCase(
                fullName = state.fullName,
                email = state.email,
                password = state.password,
                confirmPassword = state.confirmPassword,
                acceptedTerms = true,
            )
            when (result) {
                is AppResult.Success -> {
                    _registerState.update { it.copy(isLoading = false) }
                    _effects.emit(AuthEffect.Authenticated(result.value))
                }
                is AppResult.Failure -> {
                    val validation = result.error as? AppError.Validation
                    _registerState.update {
                        it.copy(
                            isLoading = false,
                            fullNameError = validation?.fieldErrors?.get("fullName"),
                            emailError = validation?.fieldErrors?.get("email"),
                            passwordError = validation?.fieldErrors?.get("password"),
                            confirmPasswordError = validation?.fieldErrors?.get("confirmPassword"),
                            termsError = validation?.fieldErrors?.get("terms"),
                            generalError = if (validation == null) "No se pudo crear la cuenta" else validation.message,
                        )
                    }
                }
            }
        }
    }

    // --- Forgot Password & Link Sent ---

    fun onForgotEmailChange(value: String) {
        _forgotPasswordState.update { it.copy(email = value, emailError = null, generalError = null) }
    }

    fun submitForgotPassword() {
        val state = _forgotPasswordState.value
        if (state.isLoading) return

        viewModelScope.launch {
            _forgotPasswordState.update { it.copy(isLoading = true, generalError = null) }
            when (val result = requestPasswordResetUseCase(state.email)) {
                is AppResult.Success -> {
                    val sentEmail = state.email.trim()
                    _forgotPasswordState.update { it.copy(isLoading = false) }
                    _linkSentState.value = LinkSentUiState(email = sentEmail, secondsRemaining = 59)
                    startCountdown()
                    _effects.emit(AuthEffect.NavigateToLinkSent(sentEmail))
                }
                is AppResult.Failure -> {
                    val validation = result.error as? AppError.Validation
                    _forgotPasswordState.update {
                        it.copy(
                            isLoading = false,
                            emailError = validation?.fieldErrors?.get("email"),
                            generalError = if (validation == null) "No se pudo enviar el enlace" else validation.message,
                        )
                    }
                }
            }
        }
    }

    fun resendResetLink() {
        val state = _linkSentState.value
        if (!state.canResend) return

        viewModelScope.launch {
            _linkSentState.update { it.copy(isResending = true, message = null) }
            when (requestPasswordResetUseCase(state.email)) {
                is AppResult.Success -> {
                    _linkSentState.update {
                        it.copy(
                            isResending = false,
                            secondsRemaining = 59,
                            message = "Enlace reenviado",
                        )
                    }
                    startCountdown()
                }
                is AppResult.Failure -> {
                    _linkSentState.update {
                        it.copy(isResending = false, message = "No se pudo reenviar el enlace")
                    }
                }
            }
        }
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (_linkSentState.value.secondsRemaining > 0) {
                delay(1_000L)
                _linkSentState.update { state ->
                    state.copy(secondsRemaining = (state.secondsRemaining - 1).coerceAtLeast(0))
                }
            }
        }
    }

    // --- New Password ---

    fun onNewPasswordChange(value: String) {
        _newPasswordState.update {
            it.copy(
                password = value,
                passwordValidation = validatePasswordUseCase(value),
                passwordError = null,
                generalError = null,
            )
        }
    }

    fun onNewConfirmPasswordChange(value: String) {
        _newPasswordState.update { it.copy(confirmPassword = value, confirmPasswordError = null, generalError = null) }
    }

    fun submitNewPassword(resetToken: String = "") {
        val state = _newPasswordState.value
        if (state.isLoading) return

        viewModelScope.launch {
            _newPasswordState.update { it.copy(isLoading = true, generalError = null) }
            when (val result = resetPasswordUseCase(resetToken, state.password, state.confirmPassword)) {
                is AppResult.Success -> {
                    _newPasswordState.update { it.copy(isLoading = false) }
                    _effects.emit(AuthEffect.PasswordResetSuccess)
                }
                is AppResult.Failure -> {
                    val validation = result.error as? AppError.Validation
                    _newPasswordState.update {
                        it.copy(
                            isLoading = false,
                            passwordError = validation?.fieldErrors?.get("password"),
                            confirmPasswordError = validation?.fieldErrors?.get("confirmPassword"),
                            generalError = if (validation == null) "No se pudo guardar la contraseña" else validation.message,
                        )
                    }
                }
            }
        }
    }
}
