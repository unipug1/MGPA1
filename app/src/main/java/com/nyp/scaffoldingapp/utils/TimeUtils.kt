package com.nyp.scaffoldingapp.utils

import java.util.Locale

private fun hours(seconds: Long): Long {
    return seconds / 3600
}

private fun minutes(seconds: Long): Long {
    return (seconds % 3600) / 60
}

private fun remainingSeconds(seconds: Long): Long {
    return seconds % 60
}

fun formatStudyTime(seconds: Long): String {
    return String.format(
        Locale.US,
        "%d:%02d:%02d",
        hours(seconds),
        minutes(seconds),
        remainingSeconds(seconds)
    )
}

fun formatHoursMinutes(seconds: Long): String {
    return String.format(
        Locale.US,
        "%d:%02d",
        hours(seconds),
        minutes(seconds)
    )
}

fun formatStudyDuration(seconds: Long): String {
    return "${hours(seconds)}h ${minutes(seconds)}m"
}

fun formatFullDuration(seconds: Long): String {
    return "${hours(seconds)}h " +
            "${minutes(seconds)}m " +
            "${remainingSeconds(seconds)}s"
}

fun formatRestTime(seconds: Long): String {
    return when {
        seconds < 60 -> "${seconds}s"

        seconds < 3600 ->
            "${minutes(seconds)}m ${remainingSeconds(seconds)}s"

        else -> formatFullDuration(seconds)
    }
}