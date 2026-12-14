package com.eduvault.data.remote.dto

import com.google.gson.annotations.SerializedName

data class CatalogDto(
    val version: Int = 1,
    val title: String = "",
    val regulation: String = "R25",
    val branch: String = "",
    val college: String = "",
    val semesters: List<SemesterDto> = emptyList(),
)

data class SemesterDto(
    val id: Long,
    @SerializedName("semester_key") val semesterKey: String,
    val name: String,
    val subjects: List<SubjectDto> = emptyList(),
)

data class SubjectDto(
    val id: Long,
    @SerializedName("semester_id") val semesterId: Long,
    val code: String,
    val name: String,
    @SerializedName("is_theory") val isTheory: Boolean = true,
    @SerializedName("mapping_note") val mappingNote: String = "",
    val resources: List<ResourceDto> = emptyList(),
)

data class ResourceDto(
    val id: Long,
    @SerializedName("subject_id") val subjectId: Long,
    val unit: String = "",
    val type: String = "",
    @SerializedName("file_name") val fileName: String,
    val url: String,
    val description: String = "",
    val website: String = "",
    @SerializedName("source_regulation") val sourceRegulation: String = "R25",
)

data class HealthDto(
    val status: String = "",
    val semesters: Int = 0,
    val subjects: Int = 0,
    val resources: Int = 0,
)
