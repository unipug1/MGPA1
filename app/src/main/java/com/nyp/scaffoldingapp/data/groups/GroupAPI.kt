package com.nyp.scaffoldingapp.data.groups

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONObject
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeParseException

class IncorrectGroupPasswordException : IOException()

object GroupAPI {
    private const val ENDPOINT = "https://3bj90x.mockapi.dog/api/groups"
    private const val TIMEOUT_MS = 10_000

    suspend fun fetchGroups(): GroupData = withContext(Dispatchers.IO) {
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

    suspend fun createGroup(group: Group): Unit = withContext(Dispatchers.IO) {
        val requestBody = JSONObject().apply {
            put("action", "createGroup")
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

    suspend fun joinGroup(groupID: String, password: String): Unit = withContext(Dispatchers.IO) {
        val requestBody = JSONObject().apply {
            put("action", "joinGroup")
            put("groupID", groupID)
            put("password", password)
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

            connection.outputStream
                .bufferedWriter(Charsets.UTF_8)
                .use { writer ->
                    writer.write(requestBody.toString())
                }

            val responseCode = connection.responseCode

            if (responseCode == HttpURLConnection.HTTP_FORBIDDEN) {
                throw IncorrectGroupPasswordException()
            }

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

    private fun parse(body: String): GroupData {
        val response = JSONObject(body)
        val jsonArray = response.getJSONArray("groups")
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

        val messages = mutableListOf<ChatMessage>()
        val messagesArray = response.getJSONArray("messages")

        for (i in 0 until messagesArray.length()) {
            val json = messagesArray.getJSONObject(i)

            messages.add(
                ChatMessage(
                    messageID = json.getString("messageID"),
                    groupID = json.getString("groupID"),
                    senderName = json.getString("senderName"),
                    message = json.getString("message"),
                    timestamp = json.getLong("timestamp"),
                    isMine = json.getBoolean("isMine")
                )
            )
        }

        val notifications = mutableListOf<GroupNotification>()
        val notificationsArray = response.getJSONArray("notifications")

        for (i in 0 until notificationsArray.length()) {
            val json = notificationsArray.getJSONObject(i)

            notifications.add(
                GroupNotification(
                    notificationID = json.getString("notificationID"),
                    groupID = json.getString("groupID"),
                    message = json.getString("message"),
                    date = json.getLong("date")
                )
            )
        }

        val studyRecords = mutableListOf<GroupStudyRecord>()
        val studyRecordsArray = response.getJSONArray("studyRecords")

        for (i in 0 until studyRecordsArray.length()) {
            val json = studyRecordsArray.getJSONObject(i)

            studyRecords.add(
                GroupStudyRecord(
                    groupID = json.getString("groupID"),
                    memberID = json.getString("memberID"),
                    nickname = json.getString("nickname"),
                    yearOfStudy = json.getString("yearOfStudy"),
                    date = json.getString("date"),
                    studyTimeSeconds = json.getLong("studyTimeSeconds"),
                    dailyGoalSeconds = json.getLong("dailyGoalSeconds")
                )
            )
        }

        val groupIDs = groups.map { it.groupID }.toSet()

        if (messages.any { it.messageID.isBlank() ||
                        it.groupID !in groupIDs ||
                        it.senderName.isBlank() ||
                        it.message.isBlank() ||
                        it.timestamp < 0L }
        ) {
            throw JSONException("Invalid chat message.")
        }

        if (messages.map { it.messageID }.distinct().size != messages.size) {
            throw JSONException("Duplicate message ID.")
        }

        if (notifications.any { it.notificationID.isBlank() ||
                        it.groupID !in groupIDs ||
                        it.message.isBlank() ||
                        it.date < 0L }
        ) {
            throw JSONException("Invalid group notification.")
        }

        if (notifications.map { it.notificationID }.distinct().size != notifications.size) {
            throw JSONException("Duplicate notification ID.")
        }

        studyRecords.forEach { record ->
            if (record.groupID !in groupIDs ||
                record.memberID.isBlank() ||
                record.nickname.isBlank() ||
                record.yearOfStudy.isBlank() ||
                record.studyTimeSeconds < 0L ||
                record.dailyGoalSeconds < 0L
            ) {
                throw JSONException("Invalid member study record.")
            }

            try {
                LocalDate.parse(record.date)
            } catch (e: DateTimeParseException) {
                throw JSONException("Invalid study record date.")
            }
        }
        val memberStatuses = mutableListOf<GroupMemberStatus>()
        val statusesArray = response.getJSONArray("memberStatuses")

        for (i in 0 until statusesArray.length()) {
            val json = statusesArray.getJSONObject(i)

            memberStatuses.add(
                GroupMemberStatus(
                    groupID = json.getString("groupID"),
                    memberID = json.getString("memberID"),
                    isStudying = json.getBoolean("isStudying")
                )
            )
        }

        return GroupData(
            groups = groups,
            messages = messages,
            notifications = notifications,
            studyRecords = studyRecords,
            memberStatuses = memberStatuses
        )
    }

    suspend fun sendMessage(groupID: String, messageText: String): Unit = withContext(Dispatchers.IO) {
        val requestBody = JSONObject().apply {
            put("action", "sendMessage")
            put("groupID", groupID)
            put("message", messageText)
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

            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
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
}