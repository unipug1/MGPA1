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
import com.nyp.scaffoldingapp.data.users.UserViewModel
import com.nyp.scaffoldingapp.ui.calendar.CalendarPage
import com.nyp.scaffoldingapp.ui.flashcard.FlashcardsViewModel
import com.nyp.scaffoldingapp.ui.group.GroupPage
import com.nyp.scaffoldingapp.ui.group.GroupViewModel
import com.nyp.scaffoldingapp.ui.home.HomePage
import com.nyp.scaffoldingapp.ui.home.HomeViewModel
import com.nyp.scaffoldingapp.ui.login.LoginPage
import com.nyp.scaffoldingapp.ui.music.MusicPage
import com.nyp.scaffoldingapp.ui.flashcard.FlashcardsPage
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import com.nyp.scaffoldingapp.ui.home.HomeUIState
import com.nyp.scaffoldingapp.ui.ranking.RankingsPage
import com.nyp.scaffoldingapp.ui.ranking.RankingsViewModel
import com.nyp.scaffoldingapp.ui.settings.SettingsPage
import com.nyp.scaffoldingapp.ui.statistic.StatisticsPage
import com.nyp.scaffoldingapp.ui.statistic.StatisticsViewModel
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme
import com.nyp.scaffoldingapp.ui.todo.ToDoPage
import androidx.activity.compose.BackHandler
import com.nyp.scaffoldingapp.ui.login.LoginUIState
import com.nyp.scaffoldingapp.utils.calculateStudyTimeByDate
import com.nyp.scaffoldingapp.utils.mergeStudyTimeByDate

/**
 * The four bottom tabs. An enum keeps the list in one place — add a tab here
 * and the navigation bar updates itself.
 */
enum class Tab(val label: String, @DrawableRes val icon: Int) {
    PAGE1("Home", R.drawable.ic_home),
    PAGE2("To-Do", R.drawable.ic_todo),
    PAGE3("Calendar", R.drawable.ic_calendar),
    PAGE4("Groups", R.drawable.ic_group)
}


class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ScaffoldingTheme {
                val userViewModel: UserViewModel = viewModel()
                val uiState by userViewModel.uiState.collectAsState()

                val currentUser = (uiState as? LoginUIState.Success)?.user

                if (currentUser != null) {
                    AppScaffold(
                        userViewModel = userViewModel,
                        currentUserID = currentUser.id,
                        currentUserName = currentUser.name,
                        currentUserYearOfStudy =
                            currentUser.userCategory.studyCategory
                    )
                } else {
                    LoginPage(
                        viewModel = userViewModel,
                        onSignIn = {}
                    )
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun AppScaffold(
    userViewModel: UserViewModel,
    currentUserID: String,
    currentUserName: String,
    currentUserYearOfStudy: String
) {
    // rememberSaveable, not remember: the selected tab must survive a rotation.
    var selectedTab by rememberSaveable { mutableStateOf(Tab.PAGE1) }
    // preserve previously visited tabs across device rotation
    var tabHistory by rememberSaveable {
        mutableStateOf(arrayListOf<String>())
    }

    fun navigateToTab(tab: Tab) {
        if (selectedTab == tab) return

        tabHistory = ArrayList(
            tabHistory + selectedTab.name
        )

        selectedTab = tab
    }

    fun navigateBack() {
        if (tabHistory.isEmpty()) return

        selectedTab = Tab.valueOf(tabHistory.last())

        tabHistory = ArrayList(
            tabHistory.dropLast(1)
        )
    }

    var showFlashcards by rememberSaveable { mutableStateOf(false) }
    var showHomeStatistics by rememberSaveable { mutableStateOf(false) }
    var showHomeRankings by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showMusic by rememberSaveable { mutableStateOf(false) }
    var groupStatisticUserID by rememberSaveable { mutableStateOf<String?>(null) }
    // preserve home saved UI state when flashcards temporarily replaces it
    val homeStateHolder = rememberSaveableStateHolder()
    val groupStateHolder = rememberSaveableStateHolder()

    // view models:
    // kaiser
    val subjViewModel: SubjectViewModel = viewModel()
    val eventViewModel: EventViewModel = viewModel()
    val musicViewModel : MusicViewModel = viewModel()
    // val userViewModel : UserViewModel = viewModel()
    // sze yee:
    val homeViewModel : HomeViewModel = viewModel()
    val groupViewModel : GroupViewModel = viewModel()
    val flashcardsViewModel : FlashcardsViewModel = viewModel()
    val rankingsViewModel : RankingsViewModel = viewModel()
    val statisticsViewModel : StatisticsViewModel = viewModel()

    val homeState by homeViewModel.uiState.collectAsState()
    val homeSuccess = homeState as? HomeUIState.Success
    val studySessions by homeViewModel.studySessions.collectAsState()

    val completedStudyTimeByDate = remember(studySessions) {
        calculateStudyTimeByDate(studySessions)
    }

    val activeStudyDay = homeSuccess?.studyDay ?: ""
    val activeStudySeconds = homeSuccess?.currentSessionTodaySeconds ?: 0L

    val activeStudyTime = if (activeStudyDay.isNotBlank() && activeStudySeconds > 0L
        ) {
        mapOf(activeStudyDay to activeStudySeconds)
    } else {
        emptyMap()
    }

    val localStudyTimeByDate = remember(completedStudyTimeByDate, activeStudyTime
    ) {
        mergeStudyTimeByDate(
            apiStudyTime = completedStudyTimeByDate,
            localStudyTime = activeStudyTime
        )
    }

    subjViewModel.connectHomeViewModel(homeViewModel)

    BackHandler(
        enabled = tabHistory.isNotEmpty() ||
                selectedTab != Tab.PAGE1 ||
                showFlashcards ||
                showHomeStatistics ||
                showHomeRankings ||
                showSettings ||
                showMusic ||
                groupStatisticUserID != null
    ) {
        when {
            selectedTab == Tab.PAGE4 &&
                    groupStatisticUserID != null -> {
                groupStatisticUserID = null
            }

            selectedTab == Tab.PAGE1 && showFlashcards -> {
                showFlashcards = false
            }

            selectedTab == Tab.PAGE1 && showHomeStatistics -> {
                showHomeStatistics = false
            }

            selectedTab == Tab.PAGE1 && showHomeRankings -> {
                showHomeRankings = false
            }

            selectedTab == Tab.PAGE1 && showSettings -> {
                showSettings = false
            }

            selectedTab == Tab.PAGE1 && showMusic -> {
                showMusic = false
            }

            else -> {
                navigateBack()
            }
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { navigateToTab(tab) },
                        icon = {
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
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                Tab.PAGE1 -> {
                    val destination = when {
                        showFlashcards -> "flashcards"
                        showHomeStatistics -> "homeStatistics"
                        showHomeRankings -> "homeRankings"
                        showSettings -> "settings"
                        showMusic -> "music"
                        else -> "home"
                    }
                    homeStateHolder.SaveableStateProvider(destination) {
                        when {
                            showFlashcards -> {
                                FlashcardsPage(
                                    modifier = Modifier,
                                    viewModel = flashcardsViewModel,
                                    onBack = { showFlashcards = false }
                                )
                            }
                            showHomeStatistics -> {
                                StatisticsPage(
                                    modifier = Modifier,
                                    viewModel = statisticsViewModel,
                                    onBack = { showHomeStatistics = false },
                                    userID = currentUserID,
                                    currentUserID = currentUserID,
                                    currentUserName = currentUserName,
                                    currentUserYearOfStudy = currentUserYearOfStudy,
                                    localStudyTimeByDate = localStudyTimeByDate
                                )
                            }
                            showHomeRankings -> {
                                RankingsPage(
                                    modifier = Modifier,
                                    viewModel = rankingsViewModel,
                                    currentUserID = currentUserID,
                                    currentUserName = currentUserName,
                                    userYearOfStudy = currentUserYearOfStudy,
                                    localStudyTimeByDate = localStudyTimeByDate,
                                    onBack = {
                                        showHomeRankings = false
                                    }
                                )
                            }
                            showMusic -> {
                                MusicPage(
                                    viewModel = musicViewModel,
                                    {showMusic = false}
                                )
                            }
                            showSettings -> {
                                SettingsPage(
                                    viewModel = userViewModel,
                                    onDismiss = {
                                        showSettings = false
                                        //init viewmodel api data
                                    },
                                    onLogOut = {
                                        userViewModel.signOut()
                                    }
                                )
                            }
                            else -> {
                                HomePage(
                                    modifier = Modifier,
                                    viewModel = homeViewModel,
                                    groupViewModel = groupViewModel,
                                    onOpenFlashcards = { showFlashcards = true },
                                    onOpenStatistics = { showHomeStatistics = true },
                                    onOpenRankings = { showHomeRankings = true },
                                    onOpenMusic = { showMusic = true },
                                    onOpenSettings = { showSettings = true },
                                    currentUserID = currentUserID,
                                    currentUserName = currentUserName,
                                    userYearOfStudy = currentUserYearOfStudy,
                                    localStudyTimeByDate = localStudyTimeByDate
                                )
                            }
                        }
                    }
                }

                Tab.PAGE2 -> ToDoPage(
                    subjViewModel,
                    Modifier,
                    { navigateBack() }
                )

                Tab.PAGE3 -> CalendarPage(
                    eventViewModel,
                    Modifier,
                    { navigateBack() }
                )

                Tab.PAGE4 -> {
                    val selectedUserID = groupStatisticUserID
                    val destination = if (selectedUserID == null) {
                        "groups"
                    } else {
                        "groupStatistics:$selectedUserID"
                    }

                    groupStateHolder.SaveableStateProvider(destination) {
                        if (selectedUserID == null) {
                            GroupPage(
                                modifier = Modifier,
                                viewModel = groupViewModel,
                                onOpenStatistics = { memberID ->
                                    groupStatisticUserID = memberID
                                },
                                currentUserID = currentUserID,
                                currentUserName = currentUserName,
                                userYearOfStudy = currentUserYearOfStudy,
                                localStudyTimeByDate = localStudyTimeByDate
                            )
                        } else {
                            StatisticsPage(
                                modifier = Modifier,
                                viewModel = statisticsViewModel,
                                userID = selectedUserID,
                                currentUserID = currentUserID,
                                currentUserName = currentUserName,
                                currentUserYearOfStudy = currentUserYearOfStudy,
                                localStudyTimeByDate = localStudyTimeByDate,
                                onBack = {
                                    groupStatisticUserID = null
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}