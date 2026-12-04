package com.nyp.scaffoldingapp.utils

import com.nyp.scaffoldingapp.data.home.StudySession
import java.time.Instant
import java.time.ZoneId

fun calculateStudyTimeByDate(sessions: List<StudySession>): Map<String, Long> {
    // converts existing studying sessions into map containing total study duration for each date
    val studyTimeByDate = mutableMapOf<String, Long>()
    val zone = ZoneId.systemDefault()

    for (session in sessions) {
        var startMillis = session.startedAtMillis
        var remainingSeconds = session.durationSeconds

        while (startMillis < session.endedAtMillis && remainingSeconds > 0L
        ) {
            val date = Instant.ofEpochMilli(startMillis).atZone(zone).toLocalDate()

            val nextDayMillis = date.plusDays(1).atStartOfDay(zone).toInstant()
                .toEpochMilli()

            val endMillis = minOf(nextDayMillis, session.endedAtMillis)
            val durationSeconds = minOf((endMillis - startMillis) / 1000L,
                remainingSeconds)
            val dateText = date.toString()

            studyTimeByDate[dateText] = (studyTimeByDate[dateText] ?: 0L) + durationSeconds

            remainingSeconds -= durationSeconds
            startMillis = endMillis
        }
    }
    return studyTimeByDate
}

fun mergeStudyTimeByDate(
    apiStudyTime: Map<String, Long>,
    localStudyTime: Map<String, Long>
): Map<String, Long> {
    // combines historical api study time with newly recorded local study time
    val combined = apiStudyTime.toMutableMap()

    localStudyTime.forEach { (date, seconds) ->
        combined[date] = (combined[date] ?: 0L) + seconds
    }
    return combined
}