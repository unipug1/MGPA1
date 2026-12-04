package com.nyp.scaffoldingapp.ui.statistic

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextAlign
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.nyp.scaffoldingapp.utils.formatStudyTime
import com.nyp.scaffoldingapp.utils.formatHoursMinutes
import com.nyp.scaffoldingapp.utils.getPeriodStart
import com.nyp.scaffoldingapp.utils.getPeriodEnd
import androidx.compose.runtime.remember
import com.nyp.scaffoldingapp.utils.mergeStudyTimeByDate

@Composable
fun StatisticsPage(
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    userID: String,
    viewModel: StatisticsViewModel,
    currentUserID: String,
    currentUserName: String,
    currentUserYearOfStudy: String,
    localStudyTimeByDate: Map<String, Long>
) {
    val uiState by viewModel.uiState.collectAsState()

    BackHandler(onBack = onBack)

    // fetch stats when requested user changes
    // or when no successful results are available
    LaunchedEffect(viewModel, userID) {
        val state = viewModel.uiState.value
        if (state !is StatisticsUIState.Success ||
            state.profile.userID != userID) {
            viewModel.fetchStatistics(userID)
        }
    }
    // cancel stats request when leaving screen
    // or switching to another user stats
    DisposableEffect(viewModel, userID) {
        onDispose {
            viewModel.cancelFetchStatistics()
        }
    }

    var selectedMonth by rememberSaveable(userID) {
        mutableStateOf(LocalDate.now().withDayOfMonth(1).toString())
    }
    var selectedPeriod by rememberSaveable(userID) {
        mutableStateOf("Day")
    }
    var selectedDate by rememberSaveable(userID) {
        mutableStateOf(LocalDate.now().toString())
    }

    val successState = when (val state = uiState) {
        StatisticsUIState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return
        }

        is StatisticsUIState.Error -> {
            Column(
                modifier = modifier.fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(state.message)
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.fetchStatistics(userID) }
                ) {
                    Text("Retry")
                }
                TextButton(onClick = onBack) {
                    Text("Back")
                }
            }
            return
        }

        is StatisticsUIState.Success -> {
            // prevent previous user stats from being displayed while
            // requested user stats are loading
            if (state.profile.userID != userID) {
                Box(
                    modifier = modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
                return
            }
            state
        }
    }

    // use current user latest profile info
    val profile = if (userID == currentUserID) {
        successState.profile.copy(
            userName = currentUserName,
            yearOfStudy = currentUserYearOfStudy
        )
    } else {
        successState.profile
    }

    val studyTimeByDate = remember(
        successState.studyTimeByDate,
        localStudyTimeByDate,
        userID,
        currentUserID
    ) {
        if (userID == currentUserID) {
            // combine api records with recorded study time locally
            // only when viewing currently signed-in user stats
            mergeStudyTimeByDate(
                apiStudyTime = successState.studyTimeByDate,
                localStudyTime = localStudyTimeByDate
            )
        } else {
            successState.studyTimeByDate
        }
    }

    val currentDate = LocalDate.parse(selectedDate)
    val periodStart = getPeriodStart(currentDate, selectedPeriod)
    val periodEnd = getPeriodEnd(currentDate, selectedPeriod)

    val dateFormatter = DateTimeFormatter.ofPattern(
        "EEE, MMM d",
        Locale.ENGLISH
    )
    val monthFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)

    val dateText = when (selectedPeriod) {
        "Day" -> currentDate.format(dateFormatter)
        "Week" -> "${periodStart.format(dateFormatter)} ~ ${periodEnd.format(dateFormatter)}"
        "Month" -> currentDate.format(monthFormatter)
        else -> ""
    }

    val currentMonth = LocalDate.parse(selectedMonth)

    val calendarStart = currentMonth.with(
        TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
    )
    val calendarDates = (0 until 42).map { dayOffset ->
        calendarStart.plusDays(dayOffset.toLong())
    }
    val weekdays = listOf(
        "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"
    )
    val periodOptions = listOf(
        "Day", "Week", "Month"
    )

    val studySummary = remember(
        studyTimeByDate,
        periodStart,
        periodEnd
    ) {
        viewModel.calculateStudySummary(
            studyTimeByDate = studyTimeByDate,
            periodStart = periodStart,
            periodEnd = periodEnd
        )
    }

    val totalStudyTimeFullText = formatStudyTime(studySummary.totalStudySeconds)
    val averageStudyTimeText = formatHoursMinutes(studySummary.averageStudySeconds)

    Column(modifier = modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .verticalScroll(rememberScrollState())
    ) {
        Box(modifier = Modifier.fillMaxWidth()
            .height(56.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Back"
                )
            }
            Text(
                text = "Statistics",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        Row(modifier = Modifier.fillMaxWidth()
            .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(modifier = Modifier.size(64.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column {
                Text(
                    text = profile.yearOfStudy,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = profile.userName,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
        Text(
            text = "Joined on ${
                LocalDate.parse(profile.joinedDate).format(
                    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)
                )
            }",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
        Row(modifier = Modifier.fillMaxWidth()
            .padding(vertical = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    selectedMonth = currentMonth.minusMonths(1).toString()
                }
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Previous month"
                )
            }
            Text(
                text = currentMonth.format(monthFormatter),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = {
                    selectedMonth = currentMonth.plusMonths(1).toString()
                }
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Next month"
                )
            }
        }
        Text(
            text = "Focus time",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp)
        )
        Row(modifier = Modifier.fillMaxWidth()
            .padding(16.dp)
        ) {
            weekdays.forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        Column(modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp)
        ) {
            calendarDates.chunked(7).forEach { weekDates ->
                Row(modifier = Modifier.fillMaxWidth()
                ) {
                    weekDates.forEach { date ->
                        val studySeconds = studyTimeByDate[date.toString()] ?: 0L
                        val studyHours = studySeconds / 3600f
                        val backgroundAlpha = when {
                            studyHours >= 8f -> 0.35f
                            studyHours >= 4f -> 0.25f
                            studyHours >= 1f -> 0.15f
                            studySeconds > 0L -> 0.08f
                            else -> 0f
                        }
                        val isSelectedDate = date == currentDate

                        Box(modifier = Modifier.weight(1f)
                            .height(64.dp)
                            .background(
                                MaterialTheme.colorScheme.onSurface.
                                copy(alpha = backgroundAlpha))
                            .clickable {
                                selectedDate = date.toString()
                            }
                            .border(
                                width = if (isSelectedDate) 2.dp else 0.dp,
                                color = if (isSelectedDate) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.background
                                }
                            ),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Column(modifier = Modifier.padding(top = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    // if date outside selected month = lighter
                                    color = if (date.month == currentMonth.month &&
                                        date.year == currentMonth.year) {
                                        MaterialTheme.colorScheme.onBackground
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    }
                                )
                                if (studySeconds > 0L) {
                                    Text(
                                        text = formatHoursMinutes(studySeconds),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()
            .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            periodOptions.forEach { option ->
                val isSelected = selectedPeriod == option

                Column(modifier = Modifier.weight(1f)
                    .clickable{ selectedPeriod = option },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (isSelected) {
                        Box(modifier = Modifier.width(26.dp)
                            .height(2.dp)
                            .background(MaterialTheme.colorScheme.onBackground)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                }
            }
        }
        Text(
            text = dateText,
            modifier = Modifier.fillMaxWidth()
                .padding(16.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (studySummary.totalStudySeconds == 0L) {
            Text(
                text = "No study time recorded for this period.",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (selectedPeriod in listOf("Day", "Week", "Month")) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Total study time",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = totalStudyTimeFullText,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        if (selectedPeriod != "Day") {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Avg study time",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = averageStudyTimeText,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Preview
@Composable
private fun MockStatisticsPagePreview() {
    MaterialTheme {
        StatisticsPage(
            modifier = Modifier,
            onBack = {},
            userID = "1234",
            viewModel = StatisticsViewModel(),
            currentUserID = "1234",
            currentUserName = "Preview User",
            currentUserYearOfStudy = "Poly & ITE",
            localStudyTimeByDate = emptyMap()
        )
    }
}