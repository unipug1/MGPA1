package com.nyp.scaffoldingapp.ui.home
import com.nyp.scaffoldingapp.data.home.Subject

sealed interface HomeUIState {
    object Loading : HomeUIState
    data class Success(
        val subjects: List<Subject>,
        val currentFocusTime: Long,
        val currentRestTime: Long,
        val isTimerRunning: Boolean,
        val activeSubject: Subject?,
        val pendingBreakSeconds: Long? = null,
        val currentBreakSeconds: Long = 0L,
        val deletedSubjectStudySeconds: Long = 0L,
        val todayStudySeconds: Long = 0L,
        val studyDay: String = "",
        val currentSessionTodaySeconds: Long = 0L
    ) : HomeUIState
    data class Error(val message: String) : HomeUIState
}