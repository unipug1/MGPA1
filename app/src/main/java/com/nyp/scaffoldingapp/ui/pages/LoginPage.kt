package com.nyp.scaffoldingapp.ui.pages

import android.R
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
<<<<<<< Updated upstream:app/src/main/java/com/nyp/scaffoldingapp/ui/pages/LoginPage.kt
import com.nyp.scaffoldingapp.ui.KaiserClasses.MusicViewModel
import com.nyp.scaffoldingapp.ui.KaiserClasses.User
import com.nyp.scaffoldingapp.ui.KaiserClasses.UserViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import retrofit2.http.GET
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
=======
import com.nyp.scaffoldingapp.R
import com.nyp.scaffoldingapp.data.UserViewModel
import kotlinx.coroutines.launch
>>>>>>> Stashed changes:app/src/main/java/com/nyp/scaffoldingapp/ui/user/LoginPage.kt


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
            IconButton(
                onClick = { onDismiss() }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = Color.Black
                )
            }
        }
    ) { paddingValues ->
        Column(Modifier.padding(paddingValues)){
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
            onDismiss()
            Log.d("Signin", viewModel.GetUser()!!.name)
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
            IconButton(
                onClick = { onDismiss() }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = Color.Black
                )
            }
        }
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
                    viewModel.SignUp(email.value, password.value)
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



    when (page.value) {
        AccountPage.DEFAULT -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center){
            Column(
                modifier = Modifier.fillMaxWidth(),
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