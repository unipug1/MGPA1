package com.nyp.scaffoldingapp.data.rankings

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeParseException

object RankingAPI {
    private const val ENDPOINT = "https://3bj90x.mockapi.dog/api/rankings"
    private const val TIMEOUT_MS = 10_000

    suspend fun fetchStudyRecords(): List<RankingStudyRecord> = withContext(Dispatchers.IO) {
        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
        }

        try {
            val responseCode = connection.responseCode

            if (responseCode !in 200..299) {
                throw IOException("HTTP error: $responseCode")
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            currentCoroutineContext().ensureActive()
            parse(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(body: String): List<RankingStudyRecord> {
        val jsonArray = JSONArray(body)
        val records = mutableListOf<RankingStudyRecord>()

        for (i in 0 until jsonArray.length()) {
            val json = jsonArray.getJSONObject(i)

            val record = RankingStudyRecord(
                userID = json.getString("userID"),
                userName = json.getString("userName"),
                yearOfStudy = json.getString("yearOfStudy"),
                date = json.getString("date"),
                durationSeconds = json.getLong("durationSeconds")
            )

            if (record.userID.isBlank() ||
                record.userName.isBlank() ||
                record.yearOfStudy.isBlank()
            ) {
                throw JSONException("User information cannot be blank.")
            }

            if (record.durationSeconds < 0L) {
                throw JSONException("Study duration cannot be negative.")
            }

            try {
                LocalDate.parse(record.date)
            } catch (e: DateTimeParseException) {
                throw JSONException("Invalid study record date.")
            }

            records.add(record)
        }

        return records
    }
}