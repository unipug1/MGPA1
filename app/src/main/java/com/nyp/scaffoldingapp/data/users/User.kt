package com.nyp.scaffoldingapp.data.users



import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nyp.scaffoldingapp.ui.login.LoginUIState

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

import kotlinx.coroutines.launch


import java.util.UUID

enum class UserCategory(val categoryName: String, val studyCategory: String = categoryName) {
    TYPE_SCHOOL("School Education"),

    SECONDARY_SCHOOL(
        "Secondary School, SEC & O-Level",
        "Secondary"
    ),
    JUNIOR_COLLEGE_YEAR_1(
        "Junior College Year 1",
        "JC Year 1"
    ),
    JUNIOR_COLLEGE_YEAR_2(
        "Junior College Year 2",
        "JC Year 2"
    ),
    POLYTECHNIC(
        "Polytechnic & ITE",
        "Poly & ITE"
    )
}


data class User(
    var name : String,
    var email : String,
    var password : String,
    var description : String,
    var pfpUrl : String = "https://media.istockphoto.com/id/1196083861/vector/simple-man-head-icon-set.jpg?s=612x612&w=0&k=20&c=a8fwdX6UKUVCOedN_p0pPszu8B4f6sjarDmUGHngvdM=",
    var userCategory: UserCategory = UserCategory.POLYTECHNIC,

    var id : String = UUID.randomUUID().toString()
)



class UserViewModel : ViewModel() {


    private val _uiState = MutableStateFlow<LoginUIState>(LoginUIState.Idle)
    val uiState = _uiState.asStateFlow()

    fun signIn(email: String, password: String) {
        _uiState.value = LoginUIState.Loading
        viewModelScope.launch {
            try {
                _uiState.value = LoginUIState.Success(UserApi.fetchUser(email, password), "Sign in success")
            } catch (e: Exception) {
                _uiState.value = LoginUIState.Error({signIn(email, password)}, "Sign in failed")
            }
        }
    }

    fun signOut(){
        _uiState.value = LoginUIState.Success(null)
    }

    fun signUp(email: String, pw: String) {
        _uiState.value = LoginUIState.Loading

        viewModelScope.launch {
            try {
                if (UserApi.createUser(email, pw)) {
                    _uiState.value = LoginUIState.Success(
                        message = "Sign up success"
                    )
                } else {
                    _uiState.value = LoginUIState.Error(
                        { signUp(email, pw) },
                        "Unable to create account"
                    )
                }

            } catch (e: Exception) {
                _uiState.value = LoginUIState.Error(
                    { signUp(email, pw) },
                    "Sign up failed"
                )
            }
        }
    }
    fun GetSuccessMessage() : String{
        val state = _uiState.value as? LoginUIState.Success ?: return ""
        return state.message
    }

    fun GetUser() : User?{
        val state = _uiState.value as? LoginUIState.Success ?: return null
        return state.user
    }

    fun UpdateUserCategory(category: UserCategory) {
        if (category == UserCategory.TYPE_SCHOOL) return
        val state = _uiState.value as? LoginUIState.Success ?: return

        val user = state.user ?: return

        _uiState.value = state.copy(
            user = user.copy(
                userCategory = category
            )
        )
    }
    fun UpdateUserProfile(
        name: String,
        description: String
    ) {
        val state = _uiState.value as? LoginUIState.Success
            ?: return

        val user = state.user ?: return

        _uiState.value = state.copy(
            user = user.copy(
                name = name,
                description = description
            )
        )
    }

    fun GetError() : String?{
        val state = _uiState.value as? LoginUIState.Error ?: return null
        return state.message
    }

}