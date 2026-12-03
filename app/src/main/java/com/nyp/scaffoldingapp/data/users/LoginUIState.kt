package com.nyp.scaffoldingapp.data.users

sealed interface LoginUIState {
    object Loading : LoginUIState
    data class Success(
        val user : User? = null,
        val message : String = ""
    ) : LoginUIState
    data class Error(
        val retryFunction: ()->Unit = {},
        val message : String = ""
    ) : LoginUIState
}