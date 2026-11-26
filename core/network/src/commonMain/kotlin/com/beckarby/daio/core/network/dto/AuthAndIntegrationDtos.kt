package com.beckarby.daio.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestDto(
    val username: String,
    val password: String,
)

@Serializable
data class RegisterRequestDto(
    val username: String,
    val password: String,
    val first_name: String,
    val last_name: String,
)

@Serializable
data class AuthUserDto(
    val users_id: String,
    val users_username: String,
    val users_first_name: String,
    val users_last_name: String,
)

@Serializable
data class AuthResponseDto(
    val token: String,
    val user: AuthUserDto,
)

@Serializable
data class GoogleConnectRequestDto(
    val auth_code: String,
    val redirect_uri: String? = null,
)

@Serializable
data class GoogleIntegrationStatusDto(
    val connected: Boolean,
    val provider: String = "google_calendar",
    val scope: String? = null,
    val updated_at: String? = null,
)

@Serializable
data class SearchHitDto(
    val kind: String,
    val id: String,
    val title: String,
)

@Serializable
data class CreateLabelRequestDto(
    val label_name: String,
    val label_color: String,
)

@Serializable
data class LabelDto(
    val label_id: String,
    val fk_users_id: String,
    val label_name: String,
    val label_color: String,
    val updated_at: String,
)
