package com.nyp.scaffoldingapp.ui.statistic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nyp.scaffoldingapp.data.statistics.StatisticAPI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONException
import java.io.IOException
import java.net.SocketTimeoutException
import com.nyp.scaffoldingapp.data.statistics.StudySummary
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class StatisticsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<StatisticsUIState>(StatisticsUIState.Loading)

    val uiState = _uiState.asStateFlow() // read only

    private var fetchStatisticsJob: Job? = null

    fun fetchStatistics(userID: String) {
        fetchStatisticsJob?.cancel()

        fetchStatisticsJob = viewModelScope.launch {
            _uiState.value = StatisticsUIState.Loading

            try {
                val data = StatisticAPI.fetchStatistics()
                // prevent cancelled request from updating ui state
                currentCoroutineContext().ensureActive()

                val profile = data.profiles.firstOrNull {
                    it.userID == userID
                }

                if (profile == null) {
                    _uiState.value = StatisticsUIState.Error(
                        "This user's statistics are not available."
                    )
                } else {
                    // filter records by user and combine study durations
                    // recorded on same date
                    val studyTimeByDate = data.studyRecords
                        .filter { it.userID == userID }
                        .groupBy { it.date }
                        .mapValues { (_, records) ->
                            records.sumOf { it.durationSeconds }
                        }

                    _uiState.value = StatisticsUIState.Success(
                        profile = profile,
                        studyTimeByDate = studyTimeByDate
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SocketTimeoutException) {
                currentCoroutineContext().ensureActive()

                _uiState.value = StatisticsUIState.Error(
                    "Loading statistics took too long. Please try again."
                )
            } catch (e: IOException) {
                currentCoroutineContext().ensureActive()

                _uiState.value = StatisticsUIState.Error(
                    "Couldn't load statistics. Check your Internet connection and try again."
                )
            } catch (e: JSONException) {
                currentCoroutineContext().ensureActive()

                _uiState.value = StatisticsUIState.Error(
                    "The statistics information couldn't be read. Please try again."
                )
            }
        }
    }

    fun cancelFetchStatistics() {
        fetchStatisticsJob?.cancel()
        fetchStatisticsJob = null
    }

    fun calculateStudySummary(
        studyTimeByDate: Map<String, Long>,
        periodStart: LocalDate,
        periodEnd: LocalDate
    ): StudySummary {
        // include records within period, including both boundary dates
        val filteredStudyTimes = studyTimeByDate.filter { (date, _) ->
            val studyDate = LocalDate.parse(date)
            !studyDate.isBefore(periodStart) && !studyDate.isAfter(periodEnd)
        }

        val totalStudySeconds = filteredStudyTimes.values.sum()

        val numberOfDays = ChronoUnit.DAYS.between(
            periodStart,
            periodEnd
        ) + 1

        val averageStudySeconds = if (numberOfDays > 0) {
            totalStudySeconds / numberOfDays
        } else {
            0L
        }

        return StudySummary(
            totalStudySeconds = totalStudySeconds,
            averageStudySeconds = averageStudySeconds
        )
    }
}