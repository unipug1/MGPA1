package com.nyp.scaffoldingapp.ui.statistic

import com.nyp.scaffoldingapp.data.statistics.StatisticsProfile

sealed interface StatisticsUIState {
    object Loading : StatisticsUIState

    data class Success (
        val profile: StatisticsProfile,
        val studyTimeByDate: Map<String, Long>
    ) : StatisticsUIState

    data class Error(val message: String) : StatisticsUIState
}