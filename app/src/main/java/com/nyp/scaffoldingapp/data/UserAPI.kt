package com.nyp.scaffoldingapp.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL



object UserApi {
    private const val ENDPOINT = "https://1kc618.mockapi.dog/"

    private const val TIMEOUT_MS = 10_000
    suspend fun fetchUser(email : String, password : String): User = withContext(Dispatchers.IO) {
        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
        }
        try {
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parseUser(body, email, password)
        } finally {
            connection.disconnect()
        }
    }

    suspend fun createUser(email: String, password : String): Boolean{
        val passObj = JSONObject()
        passObj.apply {
            put("email", email)
            put("password", password)
        }

        val json = JSONObject(request("POST", "accounts", passObj))
        return json.getBoolean("success")
    }


    suspend fun request(method: String, path : String, body: JSONObject) : String
    = withContext(Dispatchers.IO){
        val connection = (URL(ENDPOINT + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = TIMEOUT_MS
            readTimeout =  TIMEOUT_MS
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
            val stream = if(code in 200..299) connection.getInputStream() else connection.getInputStream()
            val text = stream?.bufferedReader()?.use { it.readText() }?:""

            if (code !in 200..299) throw IOException("HTTP $code: $text")
            text
        } finally {
            connection.disconnect()
        }
    }


    private fun parseUser(body : String, email: String, password : String) : User {
        val json = JSONObject(body)
        //val user = json.getJSONObject(email)
        return User(
            json.getString("name"),
            email,
            password,
            "",
            json.getString("icon"),
            id = json.getString("id")
        )
    }
    private fun parseSuccess(body: String) : Boolean{
        val json = JSONObject(body)
        return json.getBoolean("success")
    }
}

