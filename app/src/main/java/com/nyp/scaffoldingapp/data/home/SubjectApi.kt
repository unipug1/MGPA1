package com.nyp.scaffoldingapp.data.home

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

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

            val subject = Subject(
                id = json.getString("id"),
                name = json.getString("name"),
                timeSpentSeconds = json.getLong("timeSpentSeconds"),
                colorHex = if (json.isNull("colorHex")) {
                    "#9E9E9E"
                } else {
                    json.getString("colorHex")
                },
                isArchived = json.getBoolean("isArchived")
            )

            subjects.add(subject)
        }
        return subjects
    }
}