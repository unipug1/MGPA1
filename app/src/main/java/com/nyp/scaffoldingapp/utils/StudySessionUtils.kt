package com.nyp.scaffoldingapp.utils

import com.nyp.scaffoldingapp.data.home.StudySession
import java.time.Instant
import java.time.ZoneId
import java.time.LocalDate

fun calculateStudyTimeByDate(sessions: List<StudySession>): Map<String, Long> {
    // converts existing studying sessions into map containing total study duration for each date
    val studyTimeByDate = mutableMapOf<String, Long>()
    val zone = ZoneId.systemDefault()

    for (session in sessions) {
        var startMillis = session.startedAtMillis
        var remainingSeconds = session.durationSeconds

        while (startMillis < session.endedAtMillis && remainingSeconds > 0L
        ) {
            val date = LocalDate.parse(studyDayAt(startMillis))

            val nextDayMillis = date.plusDays(1)
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()

            val endMillis = minOf(nextDayMillis, session.endedAtMillis)

            val durationSeconds =
                if (endMillis == session.endedAtMillis) {
                    remainingSeconds
                } else {
                    minOf(
                        (endMillis - startMillis) / 1000L,
                        remainingSeconds
                    )
                }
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

fun currentStudyDay(): String {
    // retrieve current study date
    return studyDayAt(System.currentTimeMillis())
}

fun studyDayAt(epochMillis: Long): String {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .toString()
}

fun secondsInStudyDay(startMillis: Long, endMillis: Long, studyDay: String): Long {
    val zone = ZoneId.systemDefault()
    val date = LocalDate.parse(studyDay)

    val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()

    val dayEnd = date.plusDays(1)
        .atStartOfDay(zone)
        .toInstant()
        .toEpochMilli()

    val overlapStart = maxOf(startMillis, dayStart)
    val overlapEnd = minOf(endMillis, dayEnd)

    val overlapMillis = (overlapEnd - overlapStart).coerceAtLeast(0L)

    return overlapMillis / 1_000L
}