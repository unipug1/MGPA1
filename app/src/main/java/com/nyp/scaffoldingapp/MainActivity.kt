package com.nyp.scaffoldingapp

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nyp.scaffoldingapp.ui.calendar.EventViewModel
import com.nyp.scaffoldingapp.ui.music.MusicViewModel
import com.nyp.scaffoldingapp.ui.todo.SubjectViewModel
import com.nyp.scaffoldingapp.data.UserViewModel
import com.nyp.scaffoldingapp.ui.calendar.CalendarPage
import com.nyp.scaffoldingapp.ui.flashcard.FlashcardsPage
import com.nyp.scaffoldingapp.ui.flashcard.FlashcardsViewModel
import com.nyp.scaffoldingapp.ui.group.GroupPage
import com.nyp.scaffoldingapp.ui.group.GroupViewModel
import com.nyp.scaffoldingapp.ui.home.HomePage
import com.nyp.scaffoldingapp.ui.home.HomeViewModel
import com.nyp.scaffoldingapp.ui.music.MusicPage
import com.nyp.scaffoldingapp.ui.pages.*
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme
import com.nyp.scaffoldingapp.ui.todo.ToDoPage
import com.nyp.scaffoldingapp.ui.user.LoginPage

/**
 * The four bottom tabs. An enum keeps the list in one place — add a tab here
 * and the navigation bar updates itself.
 */
enum class Tab(val label: String, @DrawableRes val icon: Int) {
    PAGE1("Page 1", R.drawable.ic_home),
    PAGE2("Page 2", R.drawable.ic_email),
    PAGE3("Page 3", R.drawable.ic_list),
    PAGE4("Page 4", R.drawable.ic_star)
}

class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ScaffoldingTheme {
                AppScaffold()
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun AppScaffold() {
    // rememberSaveable, not remember: the selected tab must survive a rotation.
    var selectedTab by rememberSaveable { mutableStateOf(Tab.PAGE1) }

    val subjViewModel: SubjectViewModel = viewModel()
    val eventViewModel: EventViewModel = viewModel()
    val musicViewModel : MusicViewModel = viewModel()
    val userViewModel : UserViewModel = viewModel()

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {
                            // Icon() tints the image with the theme colour,
                            // which is what gives you selected / unselected
                            // states for free. Use Image() instead if you
                            // want the picture's own colours.
                            Icon(
                                painter = painterResource(tab.icon),
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        // Use the padding Scaffold gives you, or your content hides behind
        // the navigation bar.
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                Tab.PAGE1 -> HomePage(Modifier, HomeViewModel())
                Tab.PAGE2 -> GroupPage(Modifier, GroupViewModel())
                Tab.PAGE3 -> FlashcardsPage(Modifier, FlashcardsViewModel())
                //Tab.PAGE1 -> ToDoPage(subjViewModel ,Modifier)
                Tab.PAGE1 -> LoginPage(userViewModel, { selectedTab = Tab.PAGE2 })
                Tab.PAGE2 -> CalendarPage(eventViewModel, Modifier)
                Tab.PAGE3 -> MusicPage(musicViewModel)
                Tab.PAGE4 -> ToDoPage(subjViewModel, Modifier);
                // Tab.PAGE1 -> LoginPage(userViewModel, { selectedTab = Tab.PAGE2 })
                //Tab.PAGE2 -> CalendarPage(eventViewModel, Modifier)
                //Tab.PAGE3 -> MusicPage(musicViewModel)
                Tab.PAGE4 -> Page4()
            }
        }
    }
}
