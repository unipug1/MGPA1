package com.nyp.scaffoldingapp.ui.login

import com.nyp.scaffoldingapp.data.users.User

sealed interface LoginUIState {
    object Idle : LoginUIState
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