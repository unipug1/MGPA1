package com.nyp.scaffoldingapp.ui.ranking

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.lifecycle.viewModelScope
import com.nyp.scaffoldingapp.data.rankings.RankingAPI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import org.json.JSONException
import java.io.IOException
import java.net.SocketTimeoutException
import com.nyp.scaffoldingapp.data.rankings.RankingEntry
import com.nyp.scaffoldingapp.data.rankings.RankingStudyRecord
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters

class RankingsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<RankingsUIState>(RankingsUIState.Loading)

    val uiState = _uiState.asStateFlow() // read only

    private var fetchRankingsJob: Job? = null

    fun fetchRankings() {
        fetchRankingsJob?.cancel()

        fetchRankingsJob = viewModelScope.launch {
            _uiState.value = RankingsUIState.Loading

            try {
                val records = RankingAPI.fetchStudyRecords()

                currentCoroutineContext().ensureActive()

                _uiState.value = RankingsUIState.Success(
                    studyRecords = records
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: SocketTimeoutException) {
                currentCoroutineContext().ensureActive()

                _uiState.value = RankingsUIState.Error(
                    "Loading rankings took too long. Please try again."
                )
            } catch (e: IOException) {
                currentCoroutineContext().ensureActive()

                _uiState.value = RankingsUIState.Error(
                    "Couldn't load rankings. Check your Internet connection and try again."
                )
            } catch (e: JSONException) {
                currentCoroutineContext().ensureActive()

                _uiState.value = RankingsUIState.Error(
                    "The ranking information couldn't be read. Please try again."
                )
            }
        }
    }

    fun cancelFetchRankings() {
        fetchRankingsJob?.cancel()
        fetchRankingsJob = null
    }

    fun calculateRankings(
        records: List<RankingStudyRecord>,
        selectedDate: String,
        selectedPeriod: String,
        selectedCategory: String
    ): List<RankingEntry> {

        val date = LocalDate.parse(selectedDate)

        val periodStart = when (selectedPeriod) {
            "Week" -> date.with(
                TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
            )
            "Month" -> date.withDayOfMonth(1)
            else -> date
        }

        val periodEnd = when (selectedPeriod) {
            "Week" -> periodStart.plusDays(6)
            "Month" -> periodStart.plusMonths(1).minusDays(1)
            else -> date
        }

        return records.filter { record ->
            val recordDate = LocalDate.parse(record.date)

            !recordDate.isBefore(periodStart) &&
                    !recordDate.isAfter(periodEnd) &&
                    (selectedCategory == "All" || record.yearOfStudy == selectedCategory)
        }
            .groupBy { it.userID }.map { (_, userRecords) ->
                val user = userRecords.first()

                RankingEntry(
                    userID = user.userID,
                    userName = user.userName,
                    yearOfStudy = user.yearOfStudy,
                    totalDurationSeconds = userRecords.sumOf {
                        it.durationSeconds
                    }
                )
            }
            .sortedWith(compareByDescending<RankingEntry> {
                it.totalDurationSeconds }.thenBy { it.userID }
            )
    }
}