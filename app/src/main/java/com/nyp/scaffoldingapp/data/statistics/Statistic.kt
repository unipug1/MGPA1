package com.nyp.scaffoldingapp.data.statistics

data class StatisticsProfile(
    val userID: String,
    val userName: String,
    val yearOfStudy: String,
    val joinedDate: String
)

data class StatisticsStudyRecord(
    val userID: String,
    val date: String,
    val durationSeconds: Long
)

data class StatisticsData(
    val profiles: List<StatisticsProfile>,
    val studyRecords: List<StatisticsStudyRecord>
)

data class StudySummary(
    val totalStudySeconds: Long,
    val averageStudySeconds: Long
)