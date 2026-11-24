package com.beckarby.daio.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SubjectSyncDto(
    val id: String,
    @SerialName("period_id") val periodId: String,
    @SerialName("teacher_id") val teacherId: String? = null,
    val name: String,
    val code: String,
    val credits: Int,
    val classroom: String,
    @SerialName("grading_scale") val gradingScale: String,
    @SerialName("passing_grade") val passingGrade: Double,
    @SerialName("link_to_curriculum") val linkToCurriculum: Boolean,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
)

@Serializable
data class ScheduleBlockSyncDto(
    val id: String,
    @SerialName("subject_id") val subjectId: String,
    @SerialName("days_csv") val daysCsv: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    @SerialName("block_type") val blockType: String,
    val classroom: String,
    val position: Int,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
)

@Serializable
data class EvaluationSyncDto(
    val id: String,
    @SerialName("subject_id") val subjectId: String,
    val name: String,
    @SerialName("weight_percent") val weightPercent: Double,
    val grade: Double? = null,
    @SerialName("date_label") val dateLabel: String? = null,
    val position: Int,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
)
