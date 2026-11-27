package com.beckarby.daio.feature.auth.presentation

import androidx.compose.runtime.Immutable
import com.beckarby.daio.feature.auth.domain.model.PasswordValidation

@Immutable
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val rememberSession: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false,
)

@Immutable
data class RegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val acceptedTerms: Boolean = false,
    val passwordValidation: PasswordValidation = PasswordValidation(
        hasMinLength = false,
        hasUppercase = false,
        hasDigit = false,
    ),
    val fullNameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val termsError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false,
)

@Immutable
data class ForgotPasswordUiState(
    val email: String = "",
    val emailError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false,
)

@Immutable
data class LinkSentUiState(
    val email: String = "",
    val secondsRemaining: Int = 59,
    val isResending: Boolean = false,
    val message: String? = null,
) {
    val canResend: Boolean get() = secondsRemaining == 0 && !isResending
}

@Immutable
data class NewPasswordUiState(
    val password: String = "",
    val confirmPassword: String = "",
    val passwordValidation: PasswordValidation = PasswordValidation(
        hasMinLength = false,
        hasUppercase = false,
        hasDigit = false,
    ),
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false,
)

sealed interface AuthEffect {
    data class Authenticated(val session: com.beckarby.daio.feature.auth.domain.model.AuthSession) : AuthEffect
    data class NavigateToLinkSent(val email: String) : AuthEffect
    data object PasswordResetSuccess : AuthEffect
}
