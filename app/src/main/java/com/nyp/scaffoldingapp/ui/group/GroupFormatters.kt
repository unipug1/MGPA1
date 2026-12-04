package com.nyp.scaffoldingapp.ui.group

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun formatRelativeTime(timestamp: Long): String {
    val currentTime = System.currentTimeMillis()
    val difference = (currentTime - timestamp).coerceAtLeast(0L)

    val minutes = difference / (1000 * 60)
    val hours = difference / (1000 * 60 * 60)
    val days = difference / (1000 * 60 * 60 * 24)

    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        else -> "${days}d ago"
    }
}

internal fun formatMessageTime(timestamp: Long): String {
    val formatter = SimpleDateFormat(
        "h:mm:a",
        Locale.getDefault()
    )

    return formatter.format(Date(timestamp))
}
internal fun formatMessageDate(timestamp: Long): String {
    val formatter = SimpleDateFormat(
        "EEE, MMM d,yyyy",
        Locale.getDefault()
    )

    return formatter.format(Date(timestamp))
}

internal fun formatGroupCreationDate(timestamp: Long): String {
    val dateFormat = SimpleDateFormat(
        "dd MMM yyyy",
        Locale.getDefault()
    )

    return dateFormat.format(Date(timestamp))
}