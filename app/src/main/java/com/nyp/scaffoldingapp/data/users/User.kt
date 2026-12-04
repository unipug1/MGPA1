package com.nyp.scaffoldingapp.data.users



import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nyp.scaffoldingapp.ui.login.LoginUIState

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

import kotlinx.coroutines.launch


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