package com.nyp.scaffoldingapp.data



import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch


import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import java.util.UUID

enum class UserCategory(val categoryName: String){
    TYPE_SCHOOL("School Education"),
    PRIMARY_SCHOOL("Primary School & PSLE"),
    SECONDARY_SCHOOL("Secondary School, SEC & O-Level"),
    JUNIOR_COLLEGE("Junior College"),
    POLYTECHNIC("Polytechnic & ITE"),
    TYPE_UNIVERSITY("University"),
    UNIVERSITY("University"),
    TYPE_PROFESSIONAL_EXAMS("Professional Exams"),
    PROFESSIONAL_CERT("CA, ACCA, CFA, Bar & Professional certs"),
    TYPE_OTHERS("Others"),
    LANGUAGE_LEARNING("Language Learning"),
    OTHERS("Reading, self-study and other goals")
}


data class User(
    var name : String,
    var email : String,
    var password : String,
    var description : String,
    var pfpUrl : String = "https://media.istockphoto.com/id/1196083861/vector/simple-man-head-icon-set.jpg?s=612x612&w=0&k=20&c=a8fwdX6UKUVCOedN_p0pPszu8B4f6sjarDmUGHngvdM=",
    var userCategory: UserCategory = UserCategory.OTHERS,

    var id : String = UUID.randomUUID().toString()
)



class UserViewModel : ViewModel() {
    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _success = MutableStateFlow<String?>(null)
    val success: StateFlow<String?> = _success.asStateFlow()


    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            try {
                _user.value = UserApi.fetchUser(email, password)
                _error.value = null
            } catch (e: Exception) {
                _error.value = "Sign in failed: ${e.message}"
                _user.value = null
            }
        }
    }

    fun signOut(){
        _user.value = null
        _success.value = null
        _error.value = null
    }

    suspend fun signUp(email: String, pw: String) {
        try {
            if (UserApi.createUser(email, pw))
                _success.update {
                    "Created account"
                }
        }
        catch(e: Exception){
            _error.update {
                e.message
            }
        }
    }
    fun GetSuccessFlow() : Flow<String?>{
        return _success
    }

    fun GetUser() : User?{
        return _user.value
    }

    fun GetUserFlow() : Flow<User?>{
        return _user
    }

    fun SetUser(user : User?){
        _user.value = user
//        _user.update {
//            user?.let { it = null}
//            it?.copy(
//                name = user.name,
//
//            )
//        }
    }

    fun GetError() : String?{
        return _error.value
    }

    fun GetErrorFlow() : Flow<String?>{
        return _error
    }
}