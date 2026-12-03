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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nyp.scaffoldingapp.R

import com.nyp.scaffoldingapp.data.UserViewModel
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

    val user by viewModel.GetUserFlow().collectAsStateWithLifecycle(initialValue = null)

    val error by viewModel.GetErrorFlow().collectAsStateWithLifecycle(initialValue = null)

    val success by viewModel.GetSuccessFlow().collectAsStateWithLifecycle(initialValue = null)


    val scope = rememberCoroutineScope()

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
            OutlinedTextField(
                value = email.value,
                label = {
                    Text("Email")
                },
                onValueChange = { email.value = it},
                singleLine = true
            )

            OutlinedTextField(
                value = password.value,
                label = {
                    Text("Password")
                },
                onValueChange = { password.value = it},
                singleLine = true
            )
            Button(onClick = {
                scope.launch {
                    viewModel.signIn(email.value, password.value)
                }

            }){
                Text("Sign In")
            }
            if (error != null) Text(error!!, color = Color.Red)
            if (success != null) Text(success!!, color = Color.Green)
        }
    }
    LaunchedEffect(user) {
        if (user != null) {
            onSignIn()
            // onDismiss()
            // Log.d("Signin", viewModel.GetUser()!!.name)
        }
    }
}

@Composable
fun SignUpPage(viewModel: UserViewModel, onDismiss : () ->Unit){
    var email = rememberSaveable() { mutableStateOf("") }
    var password = rememberSaveable() { mutableStateOf("") }

    val success by viewModel.GetSuccessFlow().collectAsStateWithLifecycle(initialValue = null)

    val error by viewModel.GetErrorFlow().collectAsStateWithLifecycle(initialValue = null)

    val scope = rememberCoroutineScope()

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
                label = {
                    Text("Email")
                },
                onValueChange = { email.value = it },
                singleLine = true
            )

            OutlinedTextField(
                value = password.value,
                label = {
                    Text("Password")
                },
                onValueChange = { password.value = it },
                singleLine = true
            )
            Button(onClick = {
                scope.launch {
                    viewModel.signUp(email.value, password.value)
                }
            }) {
                Text("Sign Up")
            }
            if (error != null) Text(error!!, color = Color.Red)
            if (success != null) {
                Text(success!!, color = Color.Green)

            }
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