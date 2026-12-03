package com.nyp.scaffoldingapp.ui.home

import com.nyp.scaffoldingapp.data.home.SubjectApi
import com.nyp.scaffoldingapp.data.home.BreakLog
import com.nyp.scaffoldingapp.data.home.Subject
import com.nyp.scaffoldingapp.data.home.StudySession
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import android.os.SystemClock
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.net.SocketTimeoutException
import java.io.IOException
import org.json.JSONException

class HomeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<HomeUIState>(HomeUIState.Loading)
    private val breakLogs = mutableListOf<BreakLog>()
    private var timerJob: Job? = null
    private var breakJob: Job? = null
    private var fetchJob: Job? = null
    private var fetchWasCancelled = false
    private var focusStartedAtMillis = 0L
    private var breakStartedAtMillis: Long? = null
    private var focusStartedAtEpochMillis = 0L

    private val _studySessions = MutableStateFlow<List<StudySession>>(emptyList())
    val studySessions = _studySessions.asStateFlow()

    val uiState: StateFlow<HomeUIState> = _uiState.asStateFlow()

    init {
        fetchSubjectsFromNetwork()
    }

    fun fetchSubjectsFromNetwork() {
        // avoid fetching again when data is already loaded
        if (_uiState.value is HomeUIState.Success) return

        // prevent multiple network requests from running together
        if (fetchJob?.isActive == true) return

        fetchJob = viewModelScope.launch {
            _uiState.value = HomeUIState.Loading

            try {
                val subjects = SubjectApi.fetchSubjects()
                currentCoroutineContext().ensureActive()
                _uiState.value = HomeUIState.Success(
                    subjects = subjects,
                    currentFocusTime = 0L,
                    currentRestTime = 0L,
                    isTimerRunning = false,
                    activeSubject = null,
                    todayStudySeconds = 0L,
                    studyDay = currentStudyDay()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: SocketTimeoutException) {
                currentCoroutineContext().ensureActive()
                _uiState.value = HomeUIState.Error(
                    "The server took too long to respond. Please try again."
                )
            } catch (e: JSONException) {
                currentCoroutineContext().ensureActive()
                _uiState.value = HomeUIState.Error(
                    "We couldn't read the subjects returned by the server. Please try again."
                )
            } catch (e: IOException) {
                currentCoroutineContext().ensureActive()
                _uiState.value = HomeUIState.Error(
                    "Unable to load subjects. Check your connection and try again."
                )
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                _uiState.value = HomeUIState.Error(
                    "Something went wrong while loading subjects. Please try again."
                )
            }
        }
    }

    fun cancelSubjectFetch() {
        if (fetchJob?.isActive != true) return

        fetchWasCancelled = true
        fetchJob?.cancel()
        fetchJob = null
    }

    fun addSubject(name: String, color: String) {
        val state = _uiState.value as? HomeUIState.Success ?: return

        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return

        val newSubject = Subject(
            id = UUID.randomUUID().toString(),
            name = trimmedName,
            timeSpentSeconds = 0L,
            colorHex = color
        )

        _uiState.value = state.copy(
            subjects = state.subjects + newSubject
        )
    }

    fun updateSubject(id: String, newName: String, newColor: String) {
        val state = _uiState.value as? HomeUIState.Success ?: return

        val trimmedName = newName.trim()
        if (trimmedName.isEmpty()) return

        val updatedSubjects = state.subjects.map { subject ->
            if (subject.id == id) {
                subject.copy(
                    name = trimmedName,
                    colorHex = newColor
                )
            } else {
                subject
            }
        }

        _uiState.value = state.copy(
            subjects = updatedSubjects
        )
    }

    fun updateSubjects(update: (List<Subject>) -> List<Subject>) {
        val state = _uiState.value as? HomeUIState.Success ?: return

        _uiState.value = state.copy(
            subjects = update(state.subjects)
        )
    }

    fun deleteSubject(id: String) {
        val state = _uiState.value as? HomeUIState.Success ?: return

        // do not delete the subject currently being studied
        if (state.activeSubject?.id == id) return

        val subjectToDelete = state.subjects.firstOrNull {
            it.id == id
        } ?: return

        val remainingSubjects = state.subjects.filterNot {
            it.id == id
        }

        val updatedDeletedTime =
            state.deletedSubjectStudySeconds + subjectToDelete.timeSpentSeconds

        _uiState.value = state.copy(
            subjects = remainingSubjects,
            deletedSubjectStudySeconds = updatedDeletedTime
        )
    }

    fun setSubjectArchived(id: String, archived: Boolean) {
        val state = _uiState.value as? HomeUIState.Success ?: return

        // do not archive or restore the subject currently being studied
        if (state.activeSubject?.id == id) return

        val updatedSubjects = state.subjects.map { subject ->
            if (subject.id == id) {
                subject.copy(isArchived = archived)
            } else {
                subject
            }
        }

        _uiState.value = state.copy(
            subjects = updatedSubjects
        )
    }

    fun startTimer(subject: Subject) {
        val state = _uiState.value as? HomeUIState.Success ?: return
        if (state.activeSubject != null) return

        val selectedSubject = state.subjects.firstOrNull {
            it.id == subject.id && !it.isArchived
        } ?: return

        val now = SystemClock.elapsedRealtime()
        val breakSeconds = breakStartedAtMillis?.let {
            (now - it) / 1_000L
        }

        breakStartedAtMillis = null
        focusStartedAtMillis = now
        focusStartedAtEpochMillis = System.currentTimeMillis()

        breakJob?.cancel()
        breakJob = null

        _uiState.value = state.copy(
            activeSubject = selectedSubject,
            isTimerRunning = true,
            currentFocusTime = 0L,
            currentRestTime = state.currentRestTime + (breakSeconds ?: 0L),
            pendingBreakSeconds = breakSeconds?.takeIf { it > 0L },
            currentSessionTodaySeconds = 0L
        )

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(250L.milliseconds)
                refreshStudyDay()

                val currentState =
                    _uiState.value as? HomeUIState.Success ?: break

                if (!currentState.isTimerRunning) break

                val elapsed =
                    (SystemClock.elapsedRealtime() - focusStartedAtMillis) / 1_000L

                val sessionTodaySeconds = secondsInStudyDay(
                    startMillis = focusStartedAtEpochMillis,
                    endMillis = System.currentTimeMillis(),
                    studyDay = currentState.studyDay
                )

                if (
                    elapsed != currentState.currentFocusTime ||
                    sessionTodaySeconds != currentState.currentSessionTodaySeconds
                ) {
                    _uiState.value = currentState.copy(
                        currentFocusTime = elapsed,
                        currentSessionTodaySeconds = sessionTodaySeconds
                    )
                }
            }
        }
    }


    fun stopForBreak() {
        val state = _uiState.value as? HomeUIState.Success ?: return
        val activeSubject = state.activeSubject ?: return
        val subjectId = activeSubject.id

        val now = SystemClock.elapsedRealtime()
        val focusSeconds = (now - focusStartedAtMillis) / 1_000L

        val endedAtMillis = System.currentTimeMillis()

        if (focusSeconds > 0L) {
            val session = StudySession(
                sessionID = UUID.randomUUID().toString(),
                subjectID = subjectId,
                subjectName = activeSubject.name,
                startedAtMillis = focusStartedAtEpochMillis,
                endedAtMillis = endedAtMillis,
                durationSeconds = focusSeconds
            )

            _studySessions.value += session
        }

        val currentDay = currentStudyDay()

        val previousDailySeconds =
            if (state.studyDay == currentDay) {
                state.todayStudySeconds
            } else {
                0L
            }

        val sessionDailySeconds = secondsInStudyDay(
            startMillis = focusStartedAtEpochMillis,
            endMillis = System.currentTimeMillis(),
            studyDay = currentDay
        )

        val updatedSubjects = state.subjects.map { subject ->
            if (subject.id == subjectId) {
                subject.copy(
                    timeSpentSeconds = subject.timeSpentSeconds + focusSeconds
                )
            } else {
                subject
            }
        }

        timerJob?.cancel()
        timerJob = null
        breakStartedAtMillis = now

        _uiState.value = state.copy(
            subjects = updatedSubjects,
            activeSubject = null,
            isTimerRunning = false,
            currentFocusTime = 0L,
            pendingBreakSeconds = null,
            currentBreakSeconds = 0L,
            todayStudySeconds = previousDailySeconds + sessionDailySeconds,
            studyDay = currentDay,
            currentSessionTodaySeconds = 0L
        )

        breakJob?.cancel()
        breakJob = viewModelScope.launch {
            while (true) {
                delay(250L.milliseconds)
                refreshStudyDay()

                val currentState =
                    _uiState.value as? HomeUIState.Success ?: break

                if (currentState.activeSubject != null) break

                val elapsed =
                    (SystemClock.elapsedRealtime() - now) / 1_000L

                if (elapsed != currentState.currentBreakSeconds) {
                    _uiState.value = currentState.copy(
                        currentBreakSeconds = elapsed
                    )
                }
            }
        }
    }

    fun dismissBreakLog(tag: String? = null) {
        val state = _uiState.value as? HomeUIState.Success ?: return
        val seconds = state.pendingBreakSeconds ?: return

        if (tag != null) {
            breakLogs.add(BreakLog(durationSeconds = seconds, tag = tag))
        }

        _uiState.value = state.copy(pendingBreakSeconds = null)
    }

    private fun currentStudyDay(): String {
        return studyDayAt(System.currentTimeMillis())
    }

    private fun studyDayAt(epochMillis: Long): String {
        val localTime = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())

        val date = if (localTime.hour < 5) {
            localTime.toLocalDate().minusDays(1)
        } else {
            localTime.toLocalDate()
        }

        return date.toString()
    }

    private fun secondsInStudyDay(
        startMillis: Long,
        endMillis: Long,
        studyDay: String
    ): Long {
        val zone = ZoneId.systemDefault()
        val date = LocalDate.parse(studyDay)

        val dayStart = date.atTime(5, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val dayEnd = date.plusDays(1)
            .atTime(5, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val overlapStart = maxOf(startMillis, dayStart)
        val overlapEnd = minOf(endMillis, dayEnd)

        val overlapMillis = (overlapEnd - overlapStart).coerceAtLeast(0L)

        return overlapMillis / 1_000L
    }

    private fun refreshStudyDay() {
        val state = _uiState.value as? HomeUIState.Success ?: return
        val currentDay = currentStudyDay()

        if (state.studyDay == currentDay) return

        _uiState.value = state.copy(
            studyDay = currentDay,
            todayStudySeconds = 0L
        )
    }

    fun onHomeResumed() {
        refreshStudyDay()

        if (fetchWasCancelled) {
            fetchWasCancelled = false
            fetchSubjectsFromNetwork()
        }
    }
}