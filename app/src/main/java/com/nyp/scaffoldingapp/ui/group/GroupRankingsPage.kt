package com.nyp.scaffoldingapp.ui.group

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.groups.Group
import com.nyp.scaffoldingapp.data.groups.GroupStudyRecord
import com.nyp.scaffoldingapp.ui.components.RankingRow
import com.nyp.scaffoldingapp.utils.formatStudyTime
import com.nyp.scaffoldingapp.utils.moveStudyPeriod
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

@Composable
internal fun GroupRankingsPage(
    group: Group,
    studyRecords: List<GroupStudyRecord>,
    viewModel: GroupViewModel
) {
    var selectedPeriod by rememberSaveable { mutableStateOf("Daily") }
    var selectedDate by rememberSaveable { mutableStateOf(LocalDate.now().toString())}
    var expanded by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.parse(selectedDate)
    val rankedRecords = remember(
        studyRecords,
        group.groupID,
        selectedDate,
        selectedPeriod
    ) {
        viewModel.calculateGroupRankings(
            studyRecords = studyRecords,
            groupID = group.groupID,
            selectedDate = selectedDate,
            selectedPeriod = selectedPeriod
        )
    }

    val totalStudyTime = rankedRecords.sumOf { it.studyTimeSeconds }
    val averageStudyTime = if (rankedRecords.isNotEmpty()) {
        totalStudyTime / rankedRecords.size
    } else { 0L }

    Column(modifier = Modifier.fillMaxSize()
        .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Rankings",
            style = MaterialTheme.typography.titleLarge
        )
        Surface(modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(modifier = Modifier.padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    selectedDate = moveStudyPeriod(
                        date,
                        selectedPeriod,
                        -1L
                    ).toString()
                }) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Previous"
                    )
                }
                Text(
                    text = when (selectedPeriod) {
                        "Weekly" -> {
                            val start = date.with(
                                TemporalAdjusters.previousOrSame(
                                    DayOfWeek.MONDAY
                                )
                            )
                            val end = start.plusDays(6)
                            "${start.format(DateTimeFormatter.ofPattern("MMM d"))} - " +
                                    end.format(DateTimeFormatter.ofPattern("MMM d"))
                        }

                        "Monthly" -> {
                            date.format(DateTimeFormatter.ofPattern("MMM yyyy"))
                        }
                        else -> {
                            date.format(DateTimeFormatter.ofPattern("MMM d"))
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium
                )

                IconButton(onClick = {
                    selectedDate = moveStudyPeriod(
                        date,
                        selectedPeriod,
                        1L
                    ).toString()
                }) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Next"
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Box {
                    Row(modifier = Modifier
                        .widthIn(min = 100.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { expanded = true }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = selectedPeriod,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(expanded = expanded,
                        onDismissRequest = { expanded = false}
                    ) {
                        listOf("Daily", "Weekly", "Monthly").forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    selectedPeriod = option
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = "Total time ${formatStudyTime(totalStudyTime)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Average time ${formatStudyTime(averageStudyTime)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "My rank ",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${group.dailyGoalTime / 3600}h",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        LazyColumn {
            if (rankedRecords.isEmpty()) {
                item {
                    Text(
                        text = "No study records for this period",
                        modifier = Modifier.fillMaxWidth()
                            .padding(vertical = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            else {
                itemsIndexed(rankedRecords) { index, record ->
                    RankingRow(
                        modifier = Modifier.animateItem(),
                        rank = index + 1,
                        nickname = record.nickname,
                        yearOfStudy = record.yearOfStudy,
                        studyTimeSeconds = record.studyTimeSeconds,
                        dailyGoalSeconds = record.dailyGoalSeconds
                    )
                }
            }
        }
    }
}