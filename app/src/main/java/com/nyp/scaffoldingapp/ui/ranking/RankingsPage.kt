package com.nyp.scaffoldingapp.ui.ranking

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.remember
import com.nyp.scaffoldingapp.ui.components.RankingRow

@Composable
fun RankingsPage(
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    userYearOfStudy: String,
    currentUserID: String,
    currentUserName: String,
    localStudyTimeByDate: Map<String, Long>,
    viewModel: RankingsViewModel
) {
    val uiState by viewModel.uiState.collectAsState()

    BackHandler(onBack = onBack)

    LaunchedEffect(viewModel) {
        if (viewModel.uiState.value is RankingsUIState.Loading) {
            viewModel.fetchRankings()
        }
    }

    DisposableEffect(viewModel) {
        onDispose {
            viewModel.cancelFetchRankings()
        }
    }

    val categoryOptions = listOf("All", userYearOfStudy)
    var selectedCategory by rememberSaveable(userYearOfStudy) {
        mutableStateOf("All")
    }
    var categoryExpanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(userYearOfStudy) {
        if (selectedCategory !in categoryOptions) {
            selectedCategory = "All"
        }
    }

    val periodOptions = listOf("Day", "Week", "Month")
    var selectedPeriod by rememberSaveable { mutableStateOf(periodOptions[0]) }

    var selectedDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val currentDate = LocalDate.parse(selectedDate)

    val studyRecords = when (val state = uiState) {
        RankingsUIState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return
        }

        is RankingsUIState.Error -> {
            Column(
                modifier = modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(state.message)

                Spacer(modifier = Modifier.height(12.dp))

                Button(onClick = { viewModel.fetchRankings() }) {
                    Text("Retry")
                }

                TextButton(onClick = onBack) {
                    Text("Back")
                }
            }
            return
        }

        is RankingsUIState.Success -> state.studyRecords
    }

    val combinedRecords = remember(
        studyRecords,
        localStudyTimeByDate,
        currentUserID,
        currentUserName,
        userYearOfStudy
    ) {
        viewModel.combineStudyRecords(
            apiRecords = studyRecords,
            localStudyTimeByDate = localStudyTimeByDate,
            currentUserID = currentUserID,
            currentUserName = currentUserName,
            userYearOfStudy = userYearOfStudy
        )
    }
    val rankings = viewModel.calculateRankings(
        records = combinedRecords,
        selectedDate = selectedDate,
        selectedPeriod = selectedPeriod,
        selectedCategory = selectedCategory
    )

    val todayCount = rankings.size
    val myRankIndex = rankings.indexOfFirst { record ->
        record.userID == currentUserID
    }
    val myRank = if (myRankIndex >= 0) {
        myRankIndex + 1
    } else {
        null
    }
    val topPercentage = if (myRank != null && todayCount > 0) {
        (myRank * 100 + todayCount - 1) / todayCount
    } else {
        null
    }

    val dateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
    val monthFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)

    val dateText = when (selectedPeriod) {
        "Day" -> currentDate.format(dateFormatter)
        "Week" -> {
            val weekStart = currentDate.with(
                TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
            )
            val weekEnd = weekStart.plusDays(6)
            "${weekStart.format(dateFormatter)} ~ ${weekEnd.format(dateFormatter)}"
        }
        "Month" -> currentDate.format(monthFormatter)
        else -> ""
    }

    Column(modifier = modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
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
                text = "Total rankings",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.align(Alignment.Center)
            )
            Box(modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Row(modifier = Modifier.clickable{ categoryExpanded = true }
                    .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = selectedCategory,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    categoryOptions.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                selectedCategory = option
                                categoryExpanded = false
                            }
                        )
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
        Row(modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp)
            .background(
                MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium
            ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    val previousDate = when (selectedPeriod) {
                        "Day" -> currentDate.minusDays(1)
                        "Week" -> currentDate.minusWeeks(1)
                        "Month" -> currentDate.minusMonths(1)
                        else -> currentDate
                    }
                    selectedDate = previousDate.toString()
                }
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Previous period"
                )
            }
            Text(
                text = dateText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = {
                    val nextDate = when (selectedPeriod) {
                        "Day" -> currentDate.plusDays(1)
                        "Week" -> currentDate.plusWeeks(1)
                        "Month" -> currentDate.plusMonths(1)
                        else -> currentDate
                    }
                    selectedDate = nextDate.toString()
                }
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Next period"
                )
            }
        }
        if (selectedPeriod == "Day") {
            Row(modifier = Modifier.fillMaxWidth()
                .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$todayCount",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Column {
                    Text(
                        text = "My rank",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = myRank?.toString() ?: "-",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Column {
                    Text(
                        text = "Top",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = topPercentage?.let { "$it%" } ?: "-",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp)
        ) {
            if (rankings.isEmpty()) {
                item {
                    Text(
                        text = "No study records for this period",
                        modifier = Modifier.padding(vertical = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                itemsIndexed(
                    items = rankings,
                    key = { _, record -> record.userID }
                ) { index, record ->
                    RankingRow(
                        rank = index + 1,
                        nickname = record.userName,
                        yearOfStudy = record.yearOfStudy,
                        studyTimeSeconds = record.totalDurationSeconds,
                        dailyGoalSeconds = rankings.first().totalDurationSeconds
                    )
                }
            }
        }

    }
}

@Preview
@Composable
private fun MockRankingsPagePreview() {
    MaterialTheme {
        RankingsPage(
            modifier = Modifier,
            onBack = {},
            userYearOfStudy = "Poly & ITE",
            currentUserID = "1234",
            currentUserName = "Preview User",
            viewModel = RankingsViewModel(),
            localStudyTimeByDate = emptyMap()
        )
    }
}