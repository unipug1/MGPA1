package com.nyp.scaffoldingapp.utils

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

fun getPeriodStart(
    date: LocalDate,
    period: String
): LocalDate {
    return when (period) {
        "Week", "Weekly" -> date.with(
            TemporalAdjusters.previousOrSame(
                DayOfWeek.MONDAY
            )
        )

        "Month", "Monthly" -> date.withDayOfMonth(1)

        else -> date
    }
}

fun getPeriodEnd(
    date: LocalDate,
    period: String
): LocalDate {
    val start = getPeriodStart(date, period)

    return when (period) {
        "Week", "Weekly" -> start.plusDays(6)

        "Month", "Monthly" ->
            start.plusMonths(1).minusDays(1)

        else -> date
    }
}

fun moveStudyPeriod(
    date: LocalDate,
    period: String,
    direction: Long
): LocalDate {
    return when (period) {
        "Day", "Daily" -> date.plusDays(direction)
        "Week", "Weekly" -> date.plusWeeks(direction)
        "Month", "Monthly" -> date.plusMonths(direction)
        else -> date
    }
}