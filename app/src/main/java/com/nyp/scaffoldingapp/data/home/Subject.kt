package com.nyp.scaffoldingapp.data.home

data class Subject(
    val id: String,
    val name: String,
    val timeSpentSeconds: Long,
    val colorHex: String,
    val isArchived: Boolean = false
)

data class BreakLog(
    val durationSeconds: Long,
    val tag: String
)

data class StudySession(
    val sessionID: String,
    val subjectID: String,
    val subjectName: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val durationSeconds: Long
)