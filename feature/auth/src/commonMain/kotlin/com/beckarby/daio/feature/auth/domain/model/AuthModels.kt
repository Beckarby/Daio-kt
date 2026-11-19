package com.beckarby.daio.feature.auth.domain.model

data class AuthSession(
    val token: String,
    val email: String,
    val fullName: String,
)

data class PasswordValidation(
    val hasMinLength: Boolean,
    val hasUppercase: Boolean,
    val hasDigit: Boolean,
) {
    val isValid: Boolean
        get() = hasMinLength && hasUppercase && hasDigit
}
