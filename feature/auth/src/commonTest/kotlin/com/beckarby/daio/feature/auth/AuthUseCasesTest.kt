package com.beckarby.daio.feature.auth

import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.platform.InMemorySecureStorage
import com.beckarby.daio.feature.auth.data.LocalAuthRepository
import com.beckarby.daio.feature.auth.domain.usecase.LoginUseCase
import com.beckarby.daio.feature.auth.domain.usecase.RegisterUseCase
import com.beckarby.daio.feature.auth.domain.usecase.ValidatePasswordUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AuthUseCasesTest {
    @Test
    fun passwordValidationChecksAllThreeRules() {
        val validate = ValidatePasswordUseCase()

        assertFalse(validate("abc").isValid)
        assertFalse(validate("abcdefgh").isValid)
        assertFalse(validate("Abcdefgh").isValid)
        assertTrue(validate("Abcdefg1").isValid)
    }

    @Test
    fun registerLoginAndSessionExpirationFlowWorks() = runBlocking {
        val storage = InMemorySecureStorage()
        val repository = LocalAuthRepository(storage)
        val register = RegisterUseCase(repository)
        val login = LoginUseCase(repository)

        val regResult = register(
            fullName = "Carlos Pérez",
            email = "carlos@ejemplo.com",
            password = "Password1",
            confirmPassword = "Password1",
            acceptedTerms = true,
        )
        assertIs<AppResult.Success<*>>(regResult)
        assertTrue(repository.isAuthenticated.first())

        repository.logout()
        assertFalse(repository.isAuthenticated.first())

        val badLogin = login("carlos@ejemplo.com", "WrongPass1", rememberSession = false)
        val failure = assertIs<AppResult.Failure>(badLogin)
        assertIs<AppError.Validation>(failure.error)

        val goodLogin = login("carlos@ejemplo.com", "Password1", rememberSession = true)
        assertIs<AppResult.Success<*>>(goodLogin)
        assertTrue(repository.isAuthenticated.first())

        repository.simulateSessionExpired()
        assertFalse(repository.isAuthenticated.first())
    }
}
