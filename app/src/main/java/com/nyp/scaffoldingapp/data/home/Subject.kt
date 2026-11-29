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