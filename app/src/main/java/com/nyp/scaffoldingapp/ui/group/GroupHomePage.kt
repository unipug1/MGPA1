package com.nyp.scaffoldingapp.ui.group

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.nyp.scaffoldingapp.data.groups.GroupNotificationPreferences
import com.nyp.scaffoldingapp.data.groups.GroupStudyRecord
import com.nyp.scaffoldingapp.utils.formatStudyTime
import java.time.LocalDate

@Composable
internal fun GroupHomePage(
    group: Group,
    viewModel: GroupViewModel,
    studyingCount: Int,
    studyRecords: List<GroupStudyRecord>,
    onBack: () -> Unit,
    groupChatEnabled: Boolean,
    onGroupChatEnabledChange: (Boolean) -> Unit,
    onUpdateGroup: (Group) -> Unit,
    myGroupNickname: String,
    onMyGroupNicknameChange: (String) -> Unit,
    notificationPreferences: GroupNotificationPreferences,
    onNotificationPreferencesChange: (GroupNotificationPreferences) -> Unit,
    onDisbandGroup: (String) -> Unit,
    onLeaveGroup: (String) -> Unit,
    onOpenStatistics: (String) -> Unit,
    currentUserID: String,
    kickingMemberID: String?,
    kickError: String?,
    kickFeedback: String?,
    onKickMember: (String) -> Unit,
    onCancelKick: () -> Unit,
    isNudging: Boolean,
    nudgeError: String?,
    nudgeFeedback: String?,
    onNudgeMember: (String) -> Unit,
    onClearNudgeFeedback: () -> Unit,
    onCancelNudge: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf("Home") }
    var showGroupSettings by rememberSaveable { mutableStateOf(false) }
    val isGroupLeader = group.isOwnedByMe
    var selectedMemberID by rememberSaveable(group.groupID) {
        mutableStateOf<String?>(null)
    }
    val members = remember(studyRecords, group.groupID
    ) {
        viewModel.getGroupMembers(
            studyRecords = studyRecords,
            groupID = group.groupID
        )
    }

    val today = LocalDate.now().toString()
    val todayTotals = remember(studyRecords, group.groupID, today
    ) {
        viewModel.getDailyMemberStudyTimes(
            studyRecords = studyRecords,
            groupID = group.groupID,
            date = today
        )
    }
    val selectedMember = members.firstOrNull { it.memberID == selectedMemberID }

    BackHandler(enabled = selectedTab == "Rankings" && !showGroupSettings) {
        selectedTab = "Home"
    }
    DisposableEffect(group.groupID) {
        onDispose {
            onCancelKick()
            onCancelNudge()
        }
    }

    if (showGroupSettings) {
        GroupSettingsPage(
            group = group,
            isGroupLeader = isGroupLeader,
            groupChatEnabled = groupChatEnabled,
            onGroupChatEnabledChange = onGroupChatEnabledChange,
            onUpdateGroup = onUpdateGroup,
            myGroupNickname = myGroupNickname,
            onMyGroupNicknameChange = onMyGroupNicknameChange,
            onBack = { showGroupSettings = false },
            notificationPreferences = notificationPreferences,
            onDisbandGroup = onDisbandGroup,
            onLeaveGroup = onLeaveGroup,
            onNotificationPreferencesChange = onNotificationPreferencesChange,
            members = members,
            currentUserID = currentUserID,
            kickingMemberID = kickingMemberID,
            kickError = kickError,
            kickFeedback = kickFeedback,
            onKickMember = onKickMember,
            onCancelKick = onCancelKick,
        )
    }
    else {
        Column(modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()
                .padding(16.dp)
            ) {
                IconButton(onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Back"
                    )
                }
                Text(
                    text = group.groupName,
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = {
                    showGroupSettings = true
                },
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Group settings"
                    )
                }
            }
            Column(modifier = Modifier.fillMaxWidth()
                .weight(1f)
                .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (selectedTab) {
                    "Home" -> {
                        Surface(modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column(modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Group description",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = group.description.ifBlank {
                                        "No group description."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Studying ",
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text(
                                    text = "$studyingCount members",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (members.isEmpty()) {
                                Text(
                                    text = "No member study records available.",
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }

                            LazyVerticalGrid(columns = GridCells.Fixed(4),
                                modifier = Modifier.fillMaxWidth()
                                    .heightIn(max = 300.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(count = members.size,
                                    key = { index -> members[index].memberID}
                                ) { index ->
                                    val member = members[index]
                                    val memberTodaySeconds = todayTotals[member.memberID] ?: 0L
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onClearNudgeFeedback()
                                                selectedMemberID = member.memberID
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f),
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(40.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = member.nickname,
                                            style = MaterialTheme.typography.bodyMedium,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = formatStudyTime(memberTodaySeconds),
                                            style = MaterialTheme.typography.bodySmall,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                    "Rankings" -> {
                        GroupRankingsPage(
                            group = group,
                            studyRecords = studyRecords,
                            viewModel = viewModel
                        )
                    }
                }
            }
            GroupHomeNavigation(
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    selectedTab = tab
                }
            )
        }
    }
    if (selectedMember != null) {
        GroupMemberDetailsSheet(
            member = selectedMember,
            canNudge = selectedMember.memberID != currentUserID,
            isNudging = isNudging,
            nudgeError = nudgeError,
            nudgeFeedback = nudgeFeedback,

            onNudge = {
                onNudgeMember(selectedMember.memberID)
            },

            onDismiss = {
                onCancelKick()
                onCancelNudge()
                selectedMemberID = null
            },

            onOpenStatistics = {
                onCancelNudge()
                onOpenStatistics(selectedMember.memberID)
            }
        )
    }
}

@Composable
private fun GroupHomeNavigation(
    selectedTab: String,
    onTabSelected: (String) -> Unit
) {
    NavigationBar {
        listOf("Home", "Rankings").forEach { tab ->
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = {
                    onTabSelected(tab)
                },
                icon = {
                    Icon(
                        imageVector = when (tab) {
                            "Home" -> Icons.Default.Home
                            else -> Icons.Default.Leaderboard
                        },
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        text = tab,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            )
        }
    }
}