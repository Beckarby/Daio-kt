package com.beckarby.daio.feature.auth.domain.usecase

import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.feature.auth.domain.model.AuthSession
import com.beckarby.daio.feature.auth.domain.model.PasswordValidation
import com.beckarby.daio.feature.auth.domain.repository.AuthRepository

class ValidatePasswordUseCase {
    operator fun invoke(password: String): PasswordValidation = PasswordValidation(
        hasMinLength = password.length >= 8,
        hasUppercase = password.any { it.isUpperCase() },
        hasDigit = password.any { it.isDigit() },
    )
}

class ValidateEmailUseCase {
    operator fun invoke(email: String): Boolean {
        val trimmed = email.trim()
        val atIndex = trimmed.indexOf('@')
        val dotIndex = trimmed.lastIndexOf('.')
        return trimmed.isNotEmpty() &&
            atIndex > 0 &&
            dotIndex > atIndex + 1 &&
            dotIndex < trimmed.length - 1 &&
            !trimmed.contains(' ')
    }
}

class LoginUseCase(
    private val repository: AuthRepository,
    private val validateEmail: ValidateEmailUseCase = ValidateEmailUseCase(),
) {
    suspend operator fun invoke(
        email: String,
        password: String,
        rememberSession: Boolean,
    ): AppResult<AuthSession> {
        val errors = buildMap {
            if (!validateEmail(email)) {
                put("email", "Ingresa un correo electrónico válido")
            }
            if (password.isBlank()) {
                put("password", "Ingresa tu contraseña")
            }
        }
        if (errors.isNotEmpty()) {
            return AppResult.Failure(AppError.Validation(fieldErrors = errors))
        }
        return repository.login(email.trim(), password, rememberSession)
    }
}

class RegisterUseCase(
    private val repository: AuthRepository,
    private val validateEmail: ValidateEmailUseCase = ValidateEmailUseCase(),
    private val validatePassword: ValidatePasswordUseCase = ValidatePasswordUseCase(),
) {
    suspend operator fun invoke(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
        acceptedTerms: Boolean,
    ): AppResult<AuthSession> {
        val errors = buildMap {
            if (fullName.trim().length < 2) {
                put("fullName", "Ingresa tu nombre y apellido")
            }
            if (!validateEmail(email)) {
                put("email", "Ingresa un correo electrónico válido")
            }
            if (!validatePassword(password).isValid) {
                put("password", "La contraseña no cumple todos los requisitos")
            }
            if (confirmPassword != password) {
                put("confirmPassword", "Las contraseñas no coinciden")
            }
            if (!acceptedTerms) {
                put("terms", "Debes aceptar los términos y la política de privacidad")
            }
        }
        if (errors.isNotEmpty()) {
            return AppResult.Failure(AppError.Validation(fieldErrors = errors))
        }
        return repository.register(fullName.trim(), email.trim(), password)
    }
}

class RequestPasswordResetUseCase(
    private val repository: AuthRepository,
    private val validateEmail: ValidateEmailUseCase = ValidateEmailUseCase(),
) {
    suspend operator fun invoke(email: String): AppResult<Unit> {
        if (!validateEmail(email)) {
            return AppResult.Failure(
                AppError.Validation(fieldErrors = mapOf("email" to "Ingresa un correo electrónico válido")),
            )
        }
        return repository.requestPasswordReset(email.trim())
    }
}

class ResetPasswordUseCase(
    private val repository: AuthRepository,
    private val validatePassword: ValidatePasswordUseCase = ValidatePasswordUseCase(),
) {
    suspend operator fun invoke(
        token: String,
        newPassword: String,
        confirmPassword: String,
    ): AppResult<Unit> {
        val errors = buildMap {
            if (!validatePassword(newPassword).isValid) {
                put("password", "La contraseña no cumple todos los requisitos")
            }
            if (confirmPassword != newPassword) {
                put("confirmPassword", "Las contraseñas no coinciden")
            }
        }
        if (errors.isNotEmpty()) {
            return AppResult.Failure(AppError.Validation(fieldErrors = errors))
        }
        return repository.resetPassword(token, newPassword)
    }
}
