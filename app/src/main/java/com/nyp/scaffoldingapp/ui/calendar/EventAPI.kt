package com.nyp.scaffoldingapp.ui.calendar


import android.util.Log
import android.util.Log.e
import com.nyp.scaffoldingapp.ui.todo.Routine
import com.nyp.scaffoldingapp.ui.todo.RoutineType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset


fun Long.toLocalDateTime(zone: ZoneId = ZoneId.systemDefault()): LocalDateTime =
    LocalDateTime.ofInstant(Instant.ofEpochMilli(this), zone)

fun Long.toLocalTime(zone: ZoneId = ZoneId.systemDefault()): LocalTime =
    Instant.ofEpochMilli(this).atZone(zone).toLocalTime()

object EventAPI {

    private const val ENDPOINT = "https://1kc618.mockapi.dog/"

    private const val TIMEOUT_MS = 10_000

    suspend fun GetEvents() : MutableList<Event>{
        try {
            val eventStr = request("GET", "events/list/")
            val eventJson = JSONObject(eventStr)
            val events = eventJson.getJSONArray("events")
            val eventList = mutableListOf<Event>()
            for (i in 1..events.length()) {
                val jsonObj = events.getJSONObject(i - 1)
                val newEvent = Event(
                    name = jsonObj.getString("name"),
                    wholeDay = jsonObj.getBoolean("wholeDay"),
                    startTime = jsonObj.getLong("startTime").toLocalTime(),
                    endTime = jsonObj.getLong("endTime").toLocalTime(),
                    routine = Routine(
                        routineType = RoutineType.valueOf(
                            jsonObj.getJSONObject("routine").getString("routineType")
                        ),
                        startDate = jsonObj.getJSONObject("routine").getLong("startDate")
                            .toLocalDateTime().toLocalDate(),
                        endDate = jsonObj.getJSONObject("routine").getLong("endDate")
                            .toLocalDateTime()
                            .toLocalDate()
                    )
                )

                eventList.add(newEvent)
                return eventList
            }
        }
        catch(e : Exception){
            Log.e("Event", e.message!!)
        }

        return mutableListOf()
    }

    suspend fun CreateEvent(event: Event){
        val eventJson = JSONObject()
        val routineJson = JSONObject()
        routineJson.apply {
            put("routine", event.routine.routineType)
            put("startDate", event.routine.startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
            put("endDate", event.routine.endDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli())
        }
        eventJson.apply{
            put("name", event.name)
            put("wholeDay", event.wholeDay)
            put("startTime", event.startTime
                .atDate(LocalDate.now())
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli())
            put("endTime", event.endTime
                .atDate(LocalDate.now())
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli())
            put("routine", routineJson)
        }
        request("POST", "events/create/", eventJson)
    }

    suspend fun request(method: String, path : String, body: JSONObject? = null) : String
            = withContext(Dispatchers.IO){
        val connection = (URL(EventAPI.ENDPOINT + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = EventAPI.TIMEOUT_MS
            readTimeout = EventAPI.TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true   // required to send a body
                setRequestProperty("Content-Type", "application/json")
            }
        }
        try {
            if (body != null){
                connection.getOutputStream().use {it.write(body.toString().toByteArray(Charsets.UTF_8))}
            }
            val code = connection.responseCode
            val stream = if(code in 200..299) connection.getInputStream() else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }?:""

            if (code !in 200..299) throw IOException("HTTP $code: $text")
            text
        } finally {
            connection.disconnect()
        }
    }

}