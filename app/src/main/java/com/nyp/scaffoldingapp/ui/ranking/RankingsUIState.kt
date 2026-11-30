package com.nyp.scaffoldingapp.ui.ranking

import com.nyp.scaffoldingapp.data.rankings.RankingStudyRecord

sealed interface RankingsUIState {
    object Loading : RankingsUIState

    data class Success (
        val studyRecords: List<RankingStudyRecord>
    ) : RankingsUIState

    data class Error(val message: String) : RankingsUIState

}