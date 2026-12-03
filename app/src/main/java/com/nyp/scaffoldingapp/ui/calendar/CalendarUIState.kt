package com.nyp.scaffoldingapp.ui.calendar

import java.time.Month
import java.time.YearMonth

sealed interface CalendarUIState {
    object Loading : CalendarUIState

    data class Success(
        val event: EventList = EventList(),
        val displayedMonth: YearMonth = YearMonth.now()
    ) : CalendarUIState

    data class Error(
        val retryFunction : ()->Unit ={},
        val message : String = ""
    ) : CalendarUIState
}