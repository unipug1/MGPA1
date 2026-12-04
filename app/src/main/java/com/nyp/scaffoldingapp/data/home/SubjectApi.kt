package com.nyp.scaffoldingapp.data.home

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONException

/**
 * Handles network requests for subjects.
 * The ViewModel calls fetchSubjects() without
 * needing to know the URL or connection details.
 */

object SubjectApi {
    private const val ENDPOINT = "https://3bj90x.mockapi.dog/api/subjects"
    private const val TIMEOUT_MS = 10_000

    suspend fun fetchSubjects(): List<Subject> = withContext(Dispatchers.IO) {
        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
        }

        try {
            val responseCode = connection.responseCode

            if (responseCode !in 200..299) {
                throw java.io.IOException("HTTP error: $responseCode")
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            currentCoroutineContext().ensureActive()
            parse(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(body: String): List<Subject> {
        val jsonArray = JSONArray(body)
        val subjects = mutableListOf<Subject>()

        for (i in 0 until jsonArray.length()) {
            val json = jsonArray.getJSONObject(i)

            val id = json.get("id") as? String
                ?: throw JSONException("Subject ID must be a string.")

            val name = json.get("name") as? String
                ?: throw JSONException("Subject name must be a string.")

            if (id.isBlank()) {
                throw JSONException("Subject ID cannot be blank.")
            }

            if (name.isBlank()) {
                throw JSONException("Subject name cannot be blank.")
            }

            if (subjects.any { it.id == id }) {
                throw JSONException("Duplicate subject ID.")
            }

            val timeValue = json.get("timeSpentSeconds")

            val timeSpentSeconds = when (timeValue) {
                is Int -> timeValue.toLong()
                is Long -> timeValue
                else -> throw JSONException(
                    "Study time must be a whole number."
                )
            }

            if (timeSpentSeconds < 0L) {
                throw JSONException("Study time cannot be negative.")
            }

            val isArchived = json.get("isArchived") as? Boolean
                ?: throw JSONException(
                    "Archive status must be a Boolean."
                )

            val colorHex = if (json.isNull("colorHex")) {
                "#9E9E9E"
            } else {
                val color = json.getString("colorHex")

                if (color.matches(Regex("#[0-9a-fA-F]{6}"))) {
                    color
                } else {
                    "#9E9E9E"
                }
            }

            subjects.add(
                Subject(
                    id = id,
                    name = name.trim(),
                    timeSpentSeconds = timeSpentSeconds,
                    colorHex = colorHex,
                    isArchived = isArchived
                )
            )
        }

        return subjects
    }
}