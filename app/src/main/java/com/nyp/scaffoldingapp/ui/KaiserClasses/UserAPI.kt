package com.nyp.scaffoldingapp.ui.KaiserClasses

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import java.net.HttpURLConnection
import java.net.URL


data class SignInRequest(val email: String, val password: String)
data class SignUpResponse(val success: Boolean)

data class LogInResponse(val name: String, val id : String)
interface AuthAPI{
    @POST("accounts/")
    suspend fun SignUp(@Body request: SignInRequest) : SignUpResponse
    @GET("users/")
    suspend fun LogIn(@Body request: SignInRequest) : LogInResponse

}

object ApiClient {
    val authApi: AuthAPI = Retrofit.Builder()
        .baseUrl("https://1kc618.mockapi.dog/")   // must end with /
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AuthAPI::class.java)

}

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

    suspend fun FetchSignUp(email : String, pw : String) : Boolean{
        try{
            val newSign = ApiClient.authApi.SignUp(SignInRequest(email, pw))
            return newSign.success
        }
        catch (e : Exception){
            return false
        }
    }

<<<<<<< Updated upstream:app/src/main/java/com/nyp/scaffoldingapp/ui/KaiserClasses/UserAPI.kt
    private fun parseUser(body : String, email: String, password : String) : User{
=======
    suspend fun FetchLogIn(email: String, pw : String) : User?{
        try{
            val newSign = ApiClient.authApi.LogIn(SignInRequest(email, pw))

            return User(newSign.name, email, pw, id = newSign.id)
        }
        catch (e : Exception){
            return null
        }
    }


    private fun parseUser(body : String, email: String, password : String) : User {
>>>>>>> Stashed changes:app/src/main/java/com/nyp/scaffoldingapp/data/UserAPI.kt
        val json = JSONObject(body)
        //val user = json.getJSONObject(email)
        return User(
            json.getString("name"),
            email,
            password,
            id = json.getString("id")
        )
    }
    private fun parseSuccess(body: String) : Boolean{
        val json = JSONObject(body)
        return json.getBoolean("success")
    }
}

