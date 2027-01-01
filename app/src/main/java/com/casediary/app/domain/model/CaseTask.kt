package com.casediary.app.domain.model

data class CaseTask(
    val id: Long = 0L,
    val caseId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val createdAtEpochMillis: Long = 0L,
)

data class TaskProgress(
    val completedCount: Int,
    val totalCount: Int,
) {
    val allDone: Boolean
        get() = totalCount > 0 && completedCount == totalCount
}
