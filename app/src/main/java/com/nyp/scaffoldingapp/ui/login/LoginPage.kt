package com.nyp.scaffoldingapp.ui.login

import android.app.Activity
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nyp.scaffoldingapp.R

import com.nyp.scaffoldingapp.data.users.UserViewModel
import kotlinx.coroutines.launch


enum class AccountPage{
    DEFAULT,
    SIGN_UP,
    SIGN_IN
}

@Composable
fun SignInPage(viewModel: UserViewModel, onDismiss : () ->Unit, onSignIn : ()->Unit){
    var email = rememberSaveable() { mutableStateOf("") }
    var password = rememberSaveable() { mutableStateOf("") }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()

    var emailEdited by rememberSaveable { mutableStateOf(false) }

    var passwordEdited by rememberSaveable { mutableStateOf(false) }



    val emailError = when {
        email.value.isBlank() ->
            "Email is required"

        !android.util.Patterns.EMAIL_ADDRESS
            .matcher(email.value).matches() ->
            "Enter a valid email address"

        else -> null
    }

    val passwordError = when {
        password.value.isBlank() ->
            "Password is required"

        else -> null
    }
    val canSubmit = emailError == null && passwordError == null
    Scaffold(
        topBar = {
            Box(Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = { onDismiss() }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = Color.Black
                    )
                }


                Text(
                    "Log In",
                    color = Color.Black,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        },
        modifier = Modifier.padding(top = 50.dp, start =20.dp)
    ) { paddingValues ->
        Column(Modifier.padding(paddingValues).padding(start = 10.dp)){
            if (uiState is LoginUIState.Loading) {
                CircularProgressIndicator()
            }

            OutlinedTextField(
                value = email.value,
                onValueChange = { email.value = it
                emailEdited = true},
                label = {Text("Email")},
                isError = emailEdited && emailError != null,
                supportingText = { if (emailEdited) emailError?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true
            )

            OutlinedTextField(
                value = password.value,
                onValueChange = { password.value = it
                passwordEdited = true
                },
                label = {Text("Password")},
                isError = passwordEdited && passwordError != null,
                supportingText = { if (passwordEdited) passwordError?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true
            )
            Button(onClick = {
                passwordEdited = true
                emailEdited = true
                scope.launch {

                    if (canSubmit) {
                        viewModel.signIn(email.value, password.value)
                    }
                }

            }){
                Text("Sign In")
            }
            (uiState as? LoginUIState.Error)?.let{Text(it.message, color = Color.Red)}
            (uiState as? LoginUIState.Success)?.let{Text(it.message, color = Color.Green)}
        }
    }
    LaunchedEffect(uiState) {
        val state = uiState as? LoginUIState.Success

        if (state?.user != null) {
            onSignIn()
        }
    }
}

@Composable
fun SignUpPage(viewModel: UserViewModel, onDismiss : () ->Unit){
    var email = rememberSaveable() { mutableStateOf("") }
    var password = rememberSaveable() { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var passwordEdited by rememberSaveable { mutableStateOf(false) }


    val emailError = when {
        email.value.isBlank() ->
            "Email is required"

        !android.util.Patterns.EMAIL_ADDRESS
            .matcher(email.value).matches() ->
            "Enter a valid email address"

        else -> null
    }

    val passwordError = when {
        password.value.isBlank() ->
            "Password is required"

        else -> null
    }
    var emailEdited by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val canSubmit = emailError == null && passwordError == null && uiState !is LoginUIState.Loading

    Scaffold(
        topBar = {
            Box(Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = { onDismiss() }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = Color.Black
                    )
                }


                Text(
                    "Create Account",
                    color = Color.Black,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        },
        modifier = Modifier.padding(top = 30.dp, start =20.dp)
    ) { paddingValues ->
        Column(Modifier.padding(paddingValues)) {

            OutlinedTextField(
                value = email.value,
                onValueChange = { email.value = it
                    emailEdited = true},
                isError = emailEdited && emailError != null,
                supportingText = { if (emailEdited) emailError?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                label = {Text("Email")}
            )

            OutlinedTextField(
                value = password.value,
                onValueChange = { password.value = it
                    passwordEdited = true
                },
                isError = passwordEdited && passwordError != null,
                supportingText = { if (passwordEdited) passwordError?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                label = {Text("Password")}
            )
            Button(onClick = {
                passwordEdited = true
                emailEdited = true
                scope.launch {
                    if (canSubmit)
                    viewModel.signUp(email.value, password.value)
                }
            }) {
                Text("Sign Up")
            }
            (uiState as? LoginUIState.Error)?.let{Text(it.message, color = Color.Red)}
            (uiState as? LoginUIState.Success)?.let{Text(it.message, color = Color.Green)}

        }
    }
}

@Composable
fun LoginPage(viewModel : UserViewModel, onSignIn: () -> Unit) {
    val page = rememberSaveable() { mutableStateOf(AccountPage.DEFAULT) }
    val context = LocalContext.current
    BackHandler() {
        when (page.value){
            AccountPage.DEFAULT->{
                (context as? Activity)?.finish()
            }

            AccountPage.SIGN_UP->{
                page.value = AccountPage.DEFAULT
            }

            AccountPage.SIGN_IN->{
                page.value = AccountPage.DEFAULT
            }
        }
    }

    when (page.value) {
        AccountPage.DEFAULT -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center){
            Column(
                modifier = Modifier.fillMaxWidth().padding(30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
        ) {
                Spacer(Modifier.weight(1f))
                Image(
                    painter = painterResource(R.drawable.pencilicon),
                    contentDescription = "Music Icon",
                    alignment = Alignment.Center
                )
                Spacer(Modifier.weight(1f))
                Button(onClick = { page.value = AccountPage.SIGN_IN },Modifier.fillMaxWidth(0.7f).height(60.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x665E280B)),

                ) {
                    Text("Sign in")
                }
                Spacer(Modifier.height(10.dp))
                Button(onClick = { page.value = AccountPage.SIGN_UP },Modifier.fillMaxWidth(0.7f).height(60.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6600))
                    ) {
                    Text("Create Account")
                }
            }
        }
        AccountPage.SIGN_UP ->{
            SignUpPage(viewModel) { page.value = AccountPage.DEFAULT }
        }
        AccountPage.SIGN_IN ->{SignInPage(viewModel, { page.value = AccountPage.DEFAULT}, {
            onSignIn()
        })}
    }
}