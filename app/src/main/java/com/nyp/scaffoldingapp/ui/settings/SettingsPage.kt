package com.nyp.scaffoldingapp.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nyp.scaffoldingapp.data.users.UserCategory
import com.nyp.scaffoldingapp.data.users.UserViewModel
import com.nyp.scaffoldingapp.data.users.User
import coil3.compose.AsyncImage
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import com.nyp.scaffoldingapp.ui.login.LoginUIState
import androidx.compose.runtime.getValue

enum class SettingOpen{
    DEFAULT,
    NAME,
    CATEGORY,
    LOGOUT
}


@Composable
fun CategoryPage(viewModel: UserViewModel, onDismiss : ()->Unit, onSelect : (UserCategory)->Unit){
//    val user = remember { mutableStateOf(viewModel.GetUser() )}
//
//    val selectedCategory = rememberSaveable() { mutableStateOf(user.value!!.userCategory) }
    val uiState by viewModel.uiState.collectAsState()

    val user = (uiState as? LoginUIState.Success)?.user
        ?: return

    val selectedCategory = rememberSaveable(user.userCategory) {
        mutableStateOf(user.userCategory)
    }
    Scaffold(
        topBar = {
            Column() {
                IconButton(
                    onClick = {
                        onDismiss()
                        onSelect(selectedCategory.value)
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = Color.Black
                    )
                }

            }

        }
    ) { paddingValues ->
        Box(Modifier.padding(paddingValues).fillMaxWidth()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                for (category in UserCategory.entries) {
                    if (category == UserCategory.TYPE_SCHOOL) {
                        Text(category.categoryName)
                    }
                    else {
                        Button(onClick = {selectedCategory.value = category}, colors = ButtonDefaults.buttonColors(contentColor = Color.Black,containerColor = if (selectedCategory.value == category) Color.Yellow else Color.LightGray)){
                            Text(category.categoryName)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NamePage(user : User,onDismiss: () -> Unit, onSelect : (name: String, description: String)->Unit){

    val nameSizeLimit = 60

    var name = rememberSaveable() { mutableStateOf(user.name) }
    var description = rememberSaveable() { mutableStateOf(user.description) }

    val nameError = when {
        name.value.isBlank() ->
            "Nickname is required"

        name.value.length > nameSizeLimit ->
            "Nickname cannot exceed 60 characters"

        else -> null
    }

    Scaffold(modifier = Modifier.padding(15.dp),
        topBar = {
            Row(Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = { onDismiss() }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = Color.Black
                    )
                }
                Spacer(Modifier.weight(1f))
                Text("Change nickname")
                Spacer(Modifier.weight(1f))
                Button(
                    enabled = nameError == null,
                    onClick = {
                        onSelect(
                            name.value.trim(),
                            description.value
                        )
                        onDismiss()
                    }
                ) {
                    Text("Done")
                }
            }
        }
    ){ paddingValues ->
        Column(Modifier.padding(paddingValues), horizontalAlignment = Alignment.CenterHorizontally){
            Text("NickName")
            OutlinedTextField(
                value = name.value,
                onValueChange = { name.value = it },
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth(0.95f),
                isError = nameError != null,
                supportingText = {
                    nameError?.let { Text(it) }
                }
            )
            Spacer(Modifier.height(10.dp))
            Text("${name.value.length} / ${nameSizeLimit}")

            Spacer(Modifier.height(30.dp))
            Text("Description")
            OutlinedTextField(
                value = description.value,
                onValueChange = {description.value = it},
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth(0.95f),
                singleLine = false
            )
        }
    }
}

@Composable
fun DefaultPage(user : User, onDismiss: () -> Unit, onSelect: (SettingOpen)->Unit){
    Scaffold(
        modifier = Modifier.padding(start = 5.dp),
        topBar = {
            Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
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
                        "Settings",
                        color = Color.Black,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    ) {paddingValues ->
        Column(Modifier.padding(paddingValues).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            //profile settings
            Button(onClick = {onSelect(SettingOpen.NAME)}, modifier = Modifier.fillMaxWidth(0.8f).shadow(3.dp, RoundedCornerShape(5.dp)), shape = RoundedCornerShape(5.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)){
                Column(){
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Main Profile")
                        Spacer(Modifier.height(10.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Back",
                            tint = Color.Black,
                        )
                    }
                    Row(Modifier.padding(paddingValues)) {
                        AsyncImage(
                            model = user.pfpUrl ,
                            contentDescription = "Profile picture",
                            modifier = Modifier.size(60.dp).padding(end = 10.dp).border(2.dp, Color.Black),
                            contentScale = ContentScale.Crop,
                        )

                        Column(){
                            Text(user.name, style = MaterialTheme.typography.titleMedium)
                            Text(if (user.description.isNotBlank()) user.description else "No status messages")
                        }

                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            //category settings
            Button(onClick = {onSelect(SettingOpen.CATEGORY)}, modifier = Modifier.fillMaxWidth(0.8f).shadow(3.dp, RoundedCornerShape(5.dp)), shape = RoundedCornerShape(5.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)) {
                Column(Modifier.fillMaxWidth()) {

                    Row() {
                        Text("Category")
                        Spacer(Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Back",
                            tint = Color.Black
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(user.userCategory.categoryName)

                }
            }
            Spacer(Modifier.height(10.dp))
            Button(onClick = {onSelect(SettingOpen.LOGOUT)}, modifier = Modifier.fillMaxWidth(0.8f).shadow(3.dp, RoundedCornerShape(5.dp)), shape = RoundedCornerShape(5.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)) {
                Text("Log out")
            }
            //logout acc
            // TODO: ADD LOGOUT BUTTON - CALL VIEWMODEL.LOGOUT
        }
    }
}

@Composable
fun LogOutPage(onDismiss: () -> Unit, onLogOut: () -> Unit){
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .height(200.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFAEAEBD))
        ) {

            Scaffold(
                topBar = {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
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
                                "Logout",
                                color = Color.Black,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }

                },
                bottomBar = {
                    Row(Modifier.fillMaxWidth()){
                        Modifier.weight(1f)
                        Button(colors = ButtonDefaults.buttonColors(containerColor = Color.Red), onClick = {onLogOut()}){
                            Text("Log Out")
                        }
                    }
                }
            ) { paddingValues ->
                Column(Modifier.padding(paddingValues)) {
                    Text("Do you want to log Out?", style = MaterialTheme.typography.headlineLarge)
                }
            }
        }

    }
}

@Composable
fun SettingsPage(viewModel: UserViewModel, onDismiss: () -> Unit, onLogOut: ()->Unit) {
    var page = rememberSaveable() { mutableStateOf(SettingOpen.DEFAULT)}
    val uiState by viewModel.uiState.collectAsState()

    val user = (uiState as? LoginUIState.Success)?.user

    if (user == null) {
        Text("User profile unavailable")
        return
    }
    BackHandler {
        when (page.value) {
            SettingOpen.DEFAULT -> onDismiss()
            SettingOpen.NAME,
            SettingOpen.CATEGORY,
            SettingOpen.LOGOUT -> {
                page.value = SettingOpen.DEFAULT
            }
        }
    }
    AnimatedContent(
        targetState = page.value,
        transitionSpec = {
            slideInHorizontally(
                animationSpec = tween(300),
                initialOffsetX = { fullWidth -> fullWidth }
            ) togetherWith slideOutHorizontally(
                animationSpec = tween(300),
                targetOffsetX = { fullWidth -> -fullWidth }
            )
        },
        label = "SettingsPageTransition"
    ) { targetPage ->

        when (targetPage) {
            SettingOpen.DEFAULT -> {
                DefaultPage(user, { onDismiss() }) {
                    page.value = it
                }
            }

            SettingOpen.CATEGORY -> {
                CategoryPage(viewModel, {
                    page.value = SettingOpen.DEFAULT
                }) {
                    viewModel.UpdateUserCategory(it)
                }
            }

            SettingOpen.NAME -> {
                NamePage(user, {
                    page.value = SettingOpen.DEFAULT
                }) { name, description ->
                    viewModel.UpdateUserProfile(name, description)
                }
            }

            SettingOpen.LOGOUT -> {
                LogOutPage({
                    page.value = SettingOpen.DEFAULT
                }, onLogOut)
            }
        }
    }
}