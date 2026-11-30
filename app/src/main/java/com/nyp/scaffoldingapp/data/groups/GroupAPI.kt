package com.nyp.scaffoldingapp.data.groups

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONObject
import java.io.IOException

object GroupAPI {
    private const val ENDPOINT = "https://3bj90x.mockapi.dog/api/groups"
    private const val TIMEOUT_MS = 10_000

    suspend fun fetchGroups(): List<Group> = withContext(Dispatchers.IO) {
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

    suspend fun createGroup(group: Group): Unit = withContext(Dispatchers.IO) {
        val requestBody = JSONObject().apply {
            put("groupName", group.groupName)
            put("yearOfStudy", group.yearOfStudy)
            put("capacity", group.capacity)
            put("privacyStatus", group.privacyStatus)
            put("dailyGoalTime", group.dailyGoalTime)
            put("description", group.description)
            put("joinMethod", group.joinMethod)
            put("password", group.password)
        }

        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            doOutput = true
            setRequestProperty(
                "Content-Type",
                "application/json; charset=UTF-8"
            )
        }

        try {
            currentCoroutineContext().ensureActive()

            connection.outputStream.bufferedWriter(Charsets.UTF_8)
                .use { writer ->
                    writer.write(requestBody.toString())
                }

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IOException("HTTP error: $responseCode")
            }
            connection.inputStream.bufferedReader().use { reader ->
                reader.readText()
            }
            currentCoroutineContext().ensureActive()
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(body: String): List<Group> {
        val jsonArray = JSONArray(body)
        val groups = mutableListOf<Group>()

        for (i in 0 until jsonArray.length()) {
            val json = jsonArray.getJSONObject(i)

            val group = Group(
                groupID = json.getString("groupID"),
                groupName = json.getString("groupName"),
                yearOfStudy = json.getString("yearOfStudy"),
                memberCount = json.getInt("memberCount"),
                capacity = json.getInt("capacity"),
                ownerName = json.getString("ownerName"),
                privacyStatus = json.getString("privacyStatus"),
                dailyGoalTime = json.getLong("dailyGoalTime"),
                totalStudyTime = json.getLong("totalStudyTime"),
                description = json.getString("description"),
                creationDate = json.getLong("creationDate"),
                joinMethod = json.getString("joinMethod"),
                isOwnedByMe = json.getBoolean("isOwnedByMe"),
                isJoined = json.getBoolean("isJoined")
            )

            if (group.groupID.isBlank() || group.groupName.isBlank()) {
                throw JSONException("Group ID and name cannot be blank.")
            }

            if (groups.any { it.groupID == group.groupID }) {
                throw JSONException("Duplicate group ID.")
            }

            if (group.capacity <= 0 ||
                group.memberCount < 0 ||
                group.memberCount > group.capacity
            ) {
                throw JSONException("Invalid group capacity or member count.")
            }

            if (group.dailyGoalTime < 0L || group.totalStudyTime < 0L) {
                throw JSONException("Study time cannot be negative.")
            }

            if (group.isOwnedByMe && !group.isJoined) {
                throw JSONException("An owned group must also be joined.")
            }

            groups.add(group)
        }
        return groups
    }
}