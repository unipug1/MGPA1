package com.nyp.scaffoldingapp.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nyp.scaffoldingapp.data.UserCategory
import com.nyp.scaffoldingapp.data.UserViewModel
import com.nyp.scaffoldingapp.data.User
import coil3.compose.AsyncImage

enum class SettingOpen{
    DEFAULT,
    NAME,
    CATEGORY,
    LOGOUT
}


@Composable
fun CategoryPage(viewModel: UserViewModel, onDismiss : ()->Unit, onSelect : (UserCategory)->Unit){
    val user = viewModel.user.collectAsStateWithLifecycle()

    val selectedCategory = rememberSaveable() { mutableStateOf(user.value!!.userCategory) }
    Scaffold(
        topBar = {
            Column() {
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

            }

        }
    ) { paddingValues ->
        Box(Modifier.padding(paddingValues)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                for (category in UserCategory.entries) {
                    if (category.name.contains("TYPE_")) {
                        Text(category.categoryName)
                    }
                    else {
                        Button(onClick = {selectedCategory.value = category}, colors = ButtonDefaults.buttonColors( containerColor = if (selectedCategory.value == category) Color.Yellow else Color.LightGray)){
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
                Button(onClick ={
                    onDismiss()
                    onSelect(name.value, description.value)
                }){
                    Text("Done")
                }
            }
        }
    ){ paddingValues ->
        Column(Modifier.padding(paddingValues), horizontalAlignment = Alignment.CenterHorizontally){
            Text("NickName")
            OutlinedTextField(
                value = name.value,
                onValueChange = {name.value = it},
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth(0.95f)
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
                    "Settings",
                    color = Color.Black,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    ) {paddingValues ->
        Column(Modifier.padding(paddingValues)) {
            //profile settings
            Button(onClick = {onSelect(SettingOpen.NAME)}){
                Scaffold(topBar = {
                    Row() {
                        Text("Main Profile")
                        Spacer(Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Back",
                            tint = Color.Black
                        )
                    }
                }) { paddingValues ->
                    Row(Modifier.padding(paddingValues)) {
                        AsyncImage(
                            model = "https://media.istockphoto.com/id/1196083861/vector/simple-man-head-icon-set.jpg?s=612x612&w=0&k=20&c=a8fwdX6UKUVCOedN_p0pPszu8B4f6sjarDmUGHngvdM=" ,
                            contentDescription = "Profile picture",
                            modifier = Modifier.size(120.dp),
                            contentScale = ContentScale.Crop
                        )

                        Column(){
                            Text(user.name, style = MaterialTheme.typography.titleSmall)
                            Text(if (user.description != "") user.description else "No status messages")
                        }

                    }
                }
            }
            //category settings
            Button(onClick = {onSelect(SettingOpen.CATEGORY)}){
                Text("Category")
                Spacer(Modifier.weight(1f))
                Text(user.userCategory.categoryName)
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Back",
                    tint = Color.Black
                )
            }
            //logout acc
            // TODO: ADD LOGOUT BUTTON - CALL VIEWMODEL.LOGOUT
        }
    }
}

fun LogOutPage(){

}

@Composable
fun SettingsPage(viewModel: UserViewModel, onDismiss: () -> Unit) {
    var page = rememberSaveable() { mutableStateOf(SettingOpen.DEFAULT)}
    val user = viewModel.GetUser()!!
    when (page.value){
        SettingOpen.DEFAULT->{
            DefaultPage(user, {onDismiss()}) { page.value = it}
        }

        SettingOpen.CATEGORY->{
            CategoryPage(viewModel, {page.value = SettingOpen.DEFAULT}) { user.userCategory = it }
        }

        SettingOpen.NAME->{
            NamePage(user, {page.value = SettingOpen.DEFAULT}, {
                name, description -> user.name = name
                user.description = description
            })
        }

        SettingOpen.LOGOUT->{
            //LogOutPage()
        }
    }
}