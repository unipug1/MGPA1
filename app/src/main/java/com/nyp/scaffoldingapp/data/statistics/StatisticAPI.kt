package com.nyp.scaffoldingapp.data.statistics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeParseException

object StatisticAPI {
    private const val ENDPOINT = "https://3bj90x.mockapi.dog/api/statistics"
    private const val TIMEOUT_MS = 10_000

    suspend fun fetchStatistics(): StatisticsData = withContext(Dispatchers.IO) {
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
            // check for coroutine cancellation before parsing response
            currentCoroutineContext().ensureActive()
            parse(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(body: String): StatisticsData {
        val response = JSONObject(body)

        val profiles = mutableListOf<StatisticsProfile>()
        val profilesArray = response.getJSONArray("profiles")

        for (i in 0 until profilesArray.length()) {
            val json = profilesArray.getJSONObject(i)

            val profile = StatisticsProfile(
                userID = json.getString("userID"),
                userName = json.getString("userName"),
                yearOfStudy = json.getString("yearOfStudy"),
                joinedDate = json.getString("joinedDate")
            )

            if (profile.userID.isBlank() ||
                profile.userName.isBlank() ||
                profile.yearOfStudy.isBlank()
            ) {
                throw JSONException("Profile information cannot be blank.")
            }

            if (profiles.any { it.userID == profile.userID }) {
                throw JSONException("Duplicate profile ID.")
            }

            try {
                LocalDate.parse(profile.joinedDate)
            } catch (e: DateTimeParseException) {
                throw JSONException("Invalid profile joining date.")
            }

            profiles.add(profile)
        }

        val studyRecords = mutableListOf<StatisticsStudyRecord>()
        val recordsArray = response.getJSONArray("studyRecords")
        val profileIDs = profiles.map { it.userID }.toSet()

        for (i in 0 until recordsArray.length()) {
            val json = recordsArray.getJSONObject(i)

            val record = StatisticsStudyRecord(
                userID = json.getString("userID"),
                date = json.getString("date"),
                durationSeconds = json.getLong("durationSeconds")
            )

            if (record.userID !in profileIDs) {
                throw JSONException("Study record refers to an unknown user.")
            }

            if (record.durationSeconds < 0L) {
                throw JSONException("Study duration cannot be negative.")
            }

            try {
                LocalDate.parse(record.date)
            } catch (e: DateTimeParseException) {
                throw JSONException("Invalid study record date.")
            }

            studyRecords.add(record)
        }

        return StatisticsData(
            profiles = profiles,
            studyRecords = studyRecords
        )
    }
}