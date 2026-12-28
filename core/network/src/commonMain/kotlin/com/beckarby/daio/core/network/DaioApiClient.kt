package com.beckarby.daio.core.network

import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.platform.SecureStorage
import com.beckarby.daio.core.network.dto.AcceptShareRequestDto
import com.beckarby.daio.core.network.dto.AuthResponseDto
import com.beckarby.daio.core.network.dto.AuthUserDto
import com.beckarby.daio.core.network.dto.ChangePasswordRequestDto
import com.beckarby.daio.core.network.dto.CreateAcademicShareRequestDto
import com.beckarby.daio.core.network.dto.CreateLabelRequestDto
import com.beckarby.daio.core.network.dto.CreatePlanningShareRequestDto
import com.beckarby.daio.core.network.dto.CreateReminderRequestDto
import com.beckarby.daio.core.network.dto.CreateTaskLogRequestDto
import com.beckarby.daio.core.network.dto.CurriculumDto
import com.beckarby.daio.core.network.dto.CurriculumPrelationDto
import com.beckarby.daio.core.network.dto.CurriculumSubjectDto
import com.beckarby.daio.core.network.dto.GoogleConnectRequestDto
import com.beckarby.daio.core.network.dto.GoogleIntegrationStatusDto
import com.beckarby.daio.core.network.dto.InstitutionDto
import com.beckarby.daio.core.network.dto.InstitutionProgramDto
import com.beckarby.daio.core.network.dto.LabelDto
import com.beckarby.daio.core.network.dto.LoginRequestDto
import com.beckarby.daio.core.network.dto.ProgramDto
import com.beckarby.daio.core.network.dto.RegisterRequestDto
import com.beckarby.daio.core.network.dto.ReminderWithDatesDto
import com.beckarby.daio.core.network.dto.SearchHitDto
import com.beckarby.daio.core.network.dto.ShareOfferSummaryDto
import com.beckarby.daio.core.network.dto.SubjectDocumentDto
import com.beckarby.daio.core.network.dto.SyncPayloadDto
import com.beckarby.daio.core.network.dto.SyncResponseDto
import com.beckarby.daio.core.network.dto.TaskLogDto
import com.beckarby.daio.core.network.dto.UpdatePreferencesRequestDto
import com.beckarby.daio.core.network.dto.UpdateProfileRequestDto
import com.beckarby.daio.core.network.dto.UserPreferencesDto
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.delete
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess

/**
 * Typed HTTP client aligned with `daio-back` endpoints (`/api/v1/...`).
 */
class DaioApiClient(
    private val httpClient: HttpClient,
) {
    suspend fun login(username: String, password: String): AppResult<AuthResponseDto> = safeCall {
        val response = httpClient.post("auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequestDto(username = username, password = password))
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "Credenciales inválidas (${response.status.value})"))
        }
        AppResult.Success(response.body<AuthResponseDto>())
    }

    suspend fun register(
        username: String,
        password: String,
        firstName: String,
        lastName: String,
    ): AppResult<AuthResponseDto> = safeCall {
        val response = httpClient.post("auth/register") {
            contentType(ContentType.Application.Json)
            setBody(
                RegisterRequestDto(
                    username = username,
                    password = password,
                    first_name = firstName,
                    last_name = lastName,
                ),
            )
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "No se pudo registrar (${response.status.value})"))
        }
        AppResult.Success(response.body<AuthResponseDto>())
    }

    suspend fun logout(): AppResult<Unit> = safeCall {
        httpClient.post("auth/logout")
        AppResult.Success(Unit)
    }

    suspend fun getCurrentUser(): AppResult<AuthUserDto> = safeCall {
        val response = httpClient.get("auth/me")
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(response.body<AuthUserDto>())
    }

    suspend fun updateProfile(request: UpdateProfileRequestDto): AppResult<AuthUserDto> = safeCall {
        val response = httpClient.patch("auth/me") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "No se pudo actualizar el perfil (${response.status.value})"))
        }
        AppResult.Success(response.body<AuthUserDto>())
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): AppResult<Unit> = safeCall {
        val response = httpClient.post("auth/change-password") {
            contentType(ContentType.Application.Json)
            setBody(
                ChangePasswordRequestDto(
                    current_password = currentPassword,
                    new_password = newPassword,
                ),
            )
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (response.status == HttpStatusCode.BadRequest) {
            return AppResult.Failure(AppError.Validation(message = "La contraseña actual es incorrecta o la nueva contraseña no cumple los requisitos."))
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "No se pudo cambiar la contraseña (${response.status.value})"))
        }
        AppResult.Success(Unit)
    }

    suspend fun deleteAccount(): AppResult<Unit> = safeCall {
        val response = httpClient.delete("auth/me")
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("No se pudo eliminar la cuenta (${response.status.value})"))
        }
        AppResult.Success(Unit)
    }

    suspend fun uploadProfilePhoto(
        fileName: String,
        bytes: ByteArray,
        mimeType: String = "image/jpeg",
    ): AppResult<AuthUserDto> = safeCall {
        val safeName = sanitizeMultipartFileName(fileName)
        val response = httpClient.submitFormWithBinaryData(
            url = "auth/me/photo",
            formData = formData {
                append(
                    key = "file",
                    value = bytes,
                    headers = Headers.build {
                        append(HttpHeaders.ContentType, mimeType)
                        append(HttpHeaders.ContentDisposition, "filename=\"$safeName\"")
                    },
                )
            },
        ) {
            timeout {
                requestTimeoutMillis = 60_000
                socketTimeoutMillis = 60_000
            }
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("No se pudo subir la foto de perfil (${response.status.value})"))
        }
        AppResult.Success(response.body<AuthUserDto>())
    }

    suspend fun downloadProfilePhoto(): AppResult<ByteArray> = getBytes("auth/me/photo")

    suspend fun getPreferences(): AppResult<UserPreferencesDto> = safeCall {
        val response = httpClient.get("auth/preferences")
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(response.body<UserPreferencesDto>())
    }

    suspend fun updatePreferences(request: UpdatePreferencesRequestDto): AppResult<UserPreferencesDto> = safeCall {
        val response = httpClient.put("auth/preferences") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "No se pudieron guardar las preferencias (${response.status.value})"))
        }
        AppResult.Success(response.body<UserPreferencesDto>())
    }

    suspend fun sync(payload: SyncPayloadDto): AppResult<SyncResponseDto> = safeCall {
        val response = httpClient.post("sync") {
            timeout {
                requestTimeoutMillis = 30_000
                socketTimeoutMillis = 30_000
            }
            contentType(ContentType.Application.Json)
            setBody(payload)
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            val detail = runCatching { response.bodyAsText().trim() }.getOrNull().orEmpty().take(200)
            val suffix = if (detail.isNotBlank()) ": $detail" else ""
            return AppResult.Failure(AppError.Unknown("Sync error ${response.status.value}$suffix"))
        }
        AppResult.Success(response.body<SyncResponseDto>())
    }

    suspend fun getGoogleIntegration(): AppResult<GoogleIntegrationStatusDto> = safeCall {
        val response = httpClient.get("auth/integrations/google")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(response.body<GoogleIntegrationStatusDto>())
    }

    suspend fun connectGoogleIntegration(
        authCode: String,
        redirectUri: String? = null,
    ): AppResult<GoogleIntegrationStatusDto> = safeCall {
        val response = httpClient.post("auth/integrations/google") {
            contentType(ContentType.Application.Json)
            setBody(GoogleConnectRequestDto(auth_code = authCode, redirect_uri = redirectUri))
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "No se pudo conectar Google Calendar"))
        }
        AppResult.Success(response.body<GoogleIntegrationStatusDto>())
    }

    suspend fun disconnectGoogleIntegration(): AppResult<Unit> = safeCall {
        val response = httpClient.delete("auth/integrations/google")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(Unit)
    }

    suspend fun searchUnified(query: String): AppResult<List<SearchHitDto>> = safeCall {
        val response = httpClient.get("planning/search") {
            parameter("q", query)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(response.body<List<SearchHitDto>>())
    }

    suspend fun listLabels(): AppResult<List<LabelDto>> = safeCall {
        val response = httpClient.get("planning/labels")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(response.body<List<LabelDto>>())
    }

    suspend fun createLabel(name: String, colorHex: String): AppResult<LabelDto> = safeCall {
        val response = httpClient.post("planning/labels") {
            contentType(ContentType.Application.Json)
            setBody(CreateLabelRequestDto(label_name = name, label_color = colorHex))
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "No se pudo crear etiqueta"))
        }
        AppResult.Success(response.body<LabelDto>())
    }

    suspend fun deleteLabel(labelId: String): AppResult<Unit> = safeCall {
        val response = httpClient.delete("planning/labels/$labelId")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(Unit)
    }

    suspend fun uploadSubjectDocument(
        userSubjectId: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String = "application/octet-stream",
    ): AppResult<SubjectDocumentDto> = safeCall {
        val safeName = sanitizeMultipartFileName(fileName)
        val response = httpClient.submitFormWithBinaryData(
            url = "academic/user-subjects/$userSubjectId/documents/upload",
            formData = formData {
                append(
                    key = "file",
                    value = bytes,
                    headers = Headers.build {
                        append(HttpHeaders.ContentType, mimeType)
                        append(HttpHeaders.ContentDisposition, "filename=\"$safeName\"")
                    },
                )
            },
        ) {
            timeout {
                requestTimeoutMillis = 60_000
                socketTimeoutMillis = 60_000
            }
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("No se pudo subir el documento (${response.status.value})"))
        }
        AppResult.Success(response.body<SubjectDocumentDto>())
    }

    suspend fun downloadDocument(documentId: String): AppResult<ByteArray> = safeCall {
        val response = httpClient.get("academic/documents/$documentId/download") {
            timeout {
                requestTimeoutMillis = 60_000
                socketTimeoutMillis = 60_000
            }
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("No se pudo descargar el documento (${response.status.value})"))
        }
        AppResult.Success(response.readRawBytes())
    }

    suspend fun deleteDocument(documentId: String): AppResult<Unit> = safeCall {
        val response = httpClient.delete("academic/documents/$documentId")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(Unit)
    }

    suspend fun listReminders(): AppResult<List<ReminderWithDatesDto>> = safeCall {
        val response = httpClient.get("planning/reminders")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(response.body<List<ReminderWithDatesDto>>())
    }

    suspend fun createReminder(request: CreateReminderRequestDto): AppResult<ReminderWithDatesDto> = safeCall {
        val response = httpClient.post("planning/reminders") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "No se pudo crear el recordatorio (${response.status.value})"))
        }
        AppResult.Success(response.body<ReminderWithDatesDto>())
    }

    suspend fun deleteReminder(reminderId: String): AppResult<Unit> = safeCall {
        val response = httpClient.delete("planning/reminders/$reminderId")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(Unit)
    }

    suspend fun listTaskLogs(taskId: String): AppResult<List<TaskLogDto>> = safeCall {
        val response = httpClient.get("planning/tasks/$taskId/logs")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(response.body<List<TaskLogDto>>())
    }

    suspend fun createTaskLog(
        taskId: String,
        dateIso: String,
        doneIso: String? = null,
    ): AppResult<TaskLogDto> = safeCall {
        val response = httpClient.post("planning/tasks/$taskId/logs") {
            contentType(ContentType.Application.Json)
            setBody(CreateTaskLogRequestDto(task_log_date = dateIso, task_log_done = doneIso))
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "No se pudo registrar el avance (${response.status.value})"))
        }
        AppResult.Success(response.body<TaskLogDto>())
    }

    suspend fun deleteTaskLog(logId: String): AppResult<Unit> = safeCall {
        val response = httpClient.delete("planning/task-logs/$logId")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(Unit)
    }

    suspend fun listInstitutions(): AppResult<List<InstitutionDto>> = safeCall {
        val response = httpClient.get("academic/institutions")
        if (!response.status.isSuccess()) return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        AppResult.Success(response.body<List<InstitutionDto>>())
    }

    suspend fun listPrograms(): AppResult<List<ProgramDto>> = safeCall {
        val response = httpClient.get("academic/programs")
        if (!response.status.isSuccess()) return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        AppResult.Success(response.body<List<ProgramDto>>())
    }

    suspend fun listInstitutionPrograms(): AppResult<List<InstitutionProgramDto>> = safeCall {
        val response = httpClient.get("academic/institution-programs")
        if (!response.status.isSuccess()) return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        AppResult.Success(response.body<List<InstitutionProgramDto>>())
    }

    suspend fun listCurriculums(): AppResult<List<CurriculumDto>> = safeCall {
        val response = httpClient.get("academic/curriculums")
        if (!response.status.isSuccess()) return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        AppResult.Success(response.body<List<CurriculumDto>>())
    }

    suspend fun listCurriculumSubjects(curriculumId: String): AppResult<List<CurriculumSubjectDto>> = safeCall {
        val response = httpClient.get("academic/curriculums/$curriculumId/subjects")
        if (!response.status.isSuccess()) return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        AppResult.Success(response.body<List<CurriculumSubjectDto>>())
    }

    suspend fun listCurriculumPrelations(curriculumId: String): AppResult<List<CurriculumPrelationDto>> = safeCall {
        val response = httpClient.get("academic/curriculums/$curriculumId/prelations")
        if (!response.status.isSuccess()) return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        AppResult.Success(response.body<List<CurriculumPrelationDto>>())
    }

    suspend fun getPeriodSummary(periodId: String): AppResult<JsonElement> =
        getJson("academic/summary/periods/$periodId")

    suspend fun getCareerSummary(): AppResult<JsonElement> =
        getJson("academic/summary/career")

    suspend fun getAcademicHistory(): AppResult<JsonElement> =
        getJson("academic/summary/history")

    suspend fun exportProgramPdf(institutionProgramId: String): AppResult<ByteArray> =
        getBytes("academic/programs/$institutionProgramId/export/pdf")

    suspend fun exportSubjectPdf(userSubjectId: String): AppResult<ByteArray> =
        getBytes("academic/user-subjects/$userSubjectId/export/pdf")

    suspend fun shareAcademic(
        toUsername: String,
        resourceType: String,
        resourceId: String,
    ): AppResult<ShareOfferSummaryDto> = safeCall {
        val response = httpClient.post("academic/shares") {
            contentType(ContentType.Application.Json)
            setBody(
                CreateAcademicShareRequestDto(
                    to_username = toUsername,
                    resource_type = resourceType,
                    resource_id = resourceId,
                ),
            )
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "No se pudo compartir (${response.status.value})"))
        }
        AppResult.Success(response.body<ShareOfferSummaryDto>())
    }

    suspend fun sharePlanning(
        toUsername: String,
        resourceId: String,
    ): AppResult<ShareOfferSummaryDto> = safeCall {
        val response = httpClient.post("planning/shares") {
            contentType(ContentType.Application.Json)
            setBody(CreatePlanningShareRequestDto(to_username = toUsername, resource_id = resourceId))
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "No se pudo compartir la planificación (${response.status.value})"))
        }
        AppResult.Success(response.body<ShareOfferSummaryDto>())
    }

    suspend fun listIncomingShares(): AppResult<List<ShareOfferSummaryDto>> = safeCall {
        val response = httpClient.get("shares/incoming")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(response.body<List<ShareOfferSummaryDto>>())
    }

    suspend fun acceptShare(offerId: String, targetPeriodId: String? = null): AppResult<Unit> = safeCall {
        val response = httpClient.post("shares/$offerId/accept") {
            contentType(ContentType.Application.Json)
            setBody(AcceptShareRequestDto(target_period_id = targetPeriodId))
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(Unit)
    }

    suspend fun rejectShare(offerId: String): AppResult<Unit> = safeCall {
        val response = httpClient.post("shares/$offerId/reject")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(Unit)
    }

    private suspend fun getJson(path: String): AppResult<JsonElement> = safeCall {
        val response = httpClient.get(path)
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(response.body<JsonElement>())
    }

    private suspend fun getBytes(path: String): AppResult<ByteArray> = safeCall {
        val response = httpClient.get(path) {
            timeout {
                requestTimeoutMillis = 60_000
                socketTimeoutMillis = 60_000
            }
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(response.readRawBytes())
    }

    private fun sanitizeMultipartFileName(raw: String): String =
        raw.replace(Regex("[\\r\\n\";\\\\/]"), "_").trim().ifBlank { "file" }

    private inline fun <T> safeCall(block: () -> AppResult<T>): AppResult<T> =
        try {
            block()
        } catch (c: CancellationException) {
            throw c
        } catch (s: SerializationException) {
            AppResult.Failure(AppError.Unknown("Error al interpretar la respuesta del servidor: ${s.message}"))
        } catch (t: Throwable) {
            val simpleName = t::class.simpleName.orEmpty()
            if (simpleName.contains("JsonConvert", ignoreCase = true) || simpleName.contains("ContentConvert", ignoreCase = true)) {
                AppResult.Failure(AppError.Unknown("Error al procesar datos del servidor: ${t.message}"))
            } else {
                AppResult.Failure(AppError.Network(t.message))
            }
        }
}

fun createDaioApiClient(
    secureStorage: SecureStorage,
    sessionExpiryBus: SessionExpiryBus,
    config: DaioNetworkConfig = DaioNetworkConfig(),
): DaioApiClient = DaioApiClient(
    createDaioHttpClient(
        secureStorage = secureStorage,
        sessionExpiryBus = sessionExpiryBus,
        config = config,
    ),
)
