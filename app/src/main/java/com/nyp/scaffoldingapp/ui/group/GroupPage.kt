package com.nyp.scaffoldingapp.ui.group

import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date
import java.time.LocalDate
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.itemsIndexed
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import com.nyp.scaffoldingapp.data.groups.ChatMessage
import com.nyp.scaffoldingapp.data.groups.Group
import com.nyp.scaffoldingapp.data.groups.GroupNotification
import com.nyp.scaffoldingapp.data.groups.GroupNotificationPreferences
import com.nyp.scaffoldingapp.data.groups.GroupStudyRecord
import java.util.UUID
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.remember
import com.nyp.scaffoldingapp.utils.formatStudyTime
import com.nyp.scaffoldingapp.utils.formatStudyDuration
import com.nyp.scaffoldingapp.ui.components.RankingRow
import com.nyp.scaffoldingapp.utils.getStudyCategories
import com.nyp.scaffoldingapp.utils.moveStudyPeriod

@Composable
fun GroupPage(
    modifier: Modifier = Modifier,
    viewModel: GroupViewModel,
    onOpenStatistics: (String) -> Unit = {},
    currentUserID: String,
    currentUserName: String,
    userYearOfStudy: String,
    localStudyTimeByDate: Map<String, Long>
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(viewModel) {
        if (viewModel.uiState.value is GroupUIState.Loading) {
            viewModel.fetchGroups()
        }
    }

    DisposableEffect(viewModel) {
        onDispose {
            viewModel.cancelFetchGroups()
        }
    }

    val successState = when (val state = uiState) {
        GroupUIState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return
        }

        is GroupUIState.Error -> {
            Column(
                modifier = modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(state.message)

                Spacer(modifier = Modifier.height(12.dp))

                Button(onClick = { viewModel.fetchGroups() }
                ) {
                    Text("Retry")
                }
            }
            return
        }

        is GroupUIState.Success -> state
    }

    val groups = successState.groups
    val discoverGroups = successState.discoverGroups

    val notifications by viewModel.notifications.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val apiStudyRecords by viewModel.studyRecords.collectAsState()
    val groupChatEnabledByGroup by viewModel.groupChatEnabled.collectAsState()
    val memberStatuses by viewModel.memberStatuses.collectAsState()
    val groupNicknames by viewModel.groupNicknames.collectAsState()

    val studyRecords = remember(
        groups,
        apiStudyRecords,
        groupNicknames,
        localStudyTimeByDate,
        currentUserID,
        currentUserName,
        userYearOfStudy
    ) {
        viewModel.combineStudyRecords(
            groups = groups,
            apiStudyRecords = apiStudyRecords,
            groupNicknames = groupNicknames,
            localStudyTimeByDate = localStudyTimeByDate,
            currentUserID = currentUserID,
            currentUserName = currentUserName,
            userYearOfStudy = userYearOfStudy
        )
    }

    var notificationPreferencesByGroup by rememberSaveable {
        mutableStateOf(emptyMap<String, GroupNotificationPreferences>()) }

    // opens group chat
    var selectedGroupID by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedGroup = groups.find {it.groupID == selectedGroupID }
    // open group home
    var selectedHomeGroupID by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedHomeGroup = groups.firstOrNull { it.groupID == selectedHomeGroupID }

    var showNotifications by rememberSaveable { mutableStateOf(false) }
    var showDiscoverGroups by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled =
        selectedGroupID != null || selectedHomeGroupID != null || showDiscoverGroups)
    {
        when {
            selectedHomeGroupID != null -> {
                selectedHomeGroupID = null
            }
            selectedGroupID != null -> {
                selectedGroupID = null
            }
            showDiscoverGroups -> {
                showDiscoverGroups = false
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
    ) {
        if (selectedHomeGroup != null) {
            val studyingCount = memberStatuses
                .filter {
                    it.groupID == selectedHomeGroup.groupID &&
                            it.isStudying
                }
                .distinctBy { it.memberID }
                .size

            GroupHomePage(
                group = selectedHomeGroup,
                viewModel = viewModel,
                studyingCount = studyingCount,
                studyRecords = studyRecords,
                onBack = {
                    selectedHomeGroupID = null
                },
                groupChatEnabled = groupChatEnabledByGroup[selectedHomeGroup.groupID] ?: true,
                onGroupChatEnabledChange = { enabled ->
                    viewModel.updateGroupChatEnabled(
                        groupID = selectedHomeGroup.groupID,
                        enabled = enabled
                    )
                },
                onUpdateGroup = { updatedGroup ->
                    viewModel.updateGroup(updatedGroup)
                },
                myGroupNickname = groupNicknames[selectedHomeGroup.groupID]
                        ?: studyRecords.firstOrNull {
                            it.groupID == selectedHomeGroup.groupID &&
                                    it.memberID == currentUserID
                        }?.nickname
                        ?: if (selectedHomeGroup.isOwnedByMe) {
                            selectedHomeGroup.ownerName
                        } else {
                            ""
                        },
                onMyGroupNicknameChange = { newNickname ->
                    viewModel.updateNickname(
                        groupID = selectedHomeGroup.groupID,
                        currentUserID = currentUserID,
                        nickname = newNickname
                    )
                },
                notificationPreferences =
                    notificationPreferencesByGroup[selectedHomeGroup.groupID] ?: GroupNotificationPreferences(),
                onNotificationPreferencesChange = { updatedPreferences ->
                    notificationPreferencesByGroup =
                        notificationPreferencesByGroup + (selectedHomeGroup.groupID to updatedPreferences)
                },
                onDisbandGroup = { groupID ->
                    viewModel.disbandGroup(groupID)
                    selectedHomeGroupID = null
                },
                onLeaveGroup = { groupID ->
                    viewModel.leaveGroup(groupID)
                    selectedHomeGroupID = null
                },
                onOpenStatistics = onOpenStatistics,
                currentUserID = currentUserID,
                kickingMemberID = successState.kickingMemberID,
                kickError = successState.kickError,
                kickFeedback = successState.kickFeedback,
                onKickMember = { memberID ->
                    viewModel.kickMember(
                        groupID = selectedHomeGroup.groupID,
                        memberID = memberID,
                        currentUserID = currentUserID
                    )
                },
                onCancelKick = viewModel::cancelKickMember,
                isNudging = successState.nudgingMemberID != null,
                nudgeError = successState.nudgeError,
                nudgeFeedback = successState.nudgeFeedback,

                onNudgeMember = { memberID ->
                    viewModel.nudgeMember(
                        groupID = selectedHomeGroup.groupID,
                        memberID = memberID,
                        currentUserID = currentUserID
                    )
                },

                onClearNudgeFeedback = viewModel::clearNudgeFeedback,
                onCancelNudge = viewModel::cancelNudgeMember
            )
        }
        else if (selectedGroup != null) {
            GroupChatPage(
                group = selectedGroup,
                groupMessages = messages.filter {
                    it.groupID == selectedGroup.groupID
                },
                onBack = { selectedGroupID = null },
                onSendMessage = { messageText ->
                    viewModel.sendMessage(selectedGroup.groupID, messageText)
                },
                isSending = successState.sendingMessageGroupID == selectedGroup.groupID,
                sendError = successState.sendMessageError,
                lastSentMessageID = successState.lastSentMessageID,
                onCancelSend = viewModel::cancelSendMessage
            )
        }
        else if (showDiscoverGroups) {
            DiscoverGroupsPage(
                userYearOfStudy = userYearOfStudy,
                discoverGroups = discoverGroups,
                isCreatingGroup = successState.isCreatingGroup,
                createGroupError = successState.createGroupError,
                myGroups = groups,
                onBack = { showDiscoverGroups = false },
                onCreateGroup = { newGroup ->
                    viewModel.createGroup(
                        newGroup.copy(ownerID = currentUserID)
                    )
                },
                onJoinGroup = { group, password ->
                    viewModel.requestJoinGroup(group, password)
                },
                joiningGroupID = successState.joiningGroupID,
                joinGroupError = successState.joinGroupError,
                onCancelJoinGroup = viewModel::cancelJoinGroup,
                onCancelCreateGroup = viewModel::cancelCreateGroup,
                onGroupJoined = { groupID ->
                    showDiscoverGroups = false
                    selectedHomeGroupID = groupID
                }
            )
        }
        else {
            Row(modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "My groups",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(
                    onClick = { showNotifications = true }
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsNone,
                        contentDescription = "Notifications"
                    )
                }
            }
            LazyColumn(modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
            ) {
                if (groups.isEmpty()) {
                    item {
                        Text(
                            text = "You have not joined any groups yet. " +
                                    "Tap + to discover or create a group.",
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                items(groups, key = {it.groupID}) { item ->
                    GroupRow(
                        group = item,
                        groupChatEnabled = groupChatEnabledByGroup[item.groupID] ?: true,
                        onGroupClicked = {
                            selectedHomeGroupID = item.groupID
                        },
                        onChatClicked = {
                            showNotifications = false
                            val isChatEnabled = groupChatEnabledByGroup[item.groupID] ?: true
                            if (isChatEnabled) {
                                selectedGroupID = item.groupID
                            }
                        }
                    )
                }
            }
            Box(modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                FloatingActionButton(onClick = { showDiscoverGroups = true },
                    modifier = Modifier.align(Alignment.BottomEnd)
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Discover groups"
                    )
                }
            }
        }
    }

    if (showNotifications && selectedGroup == null && !showDiscoverGroups) {
        Popup(
            alignment = Alignment.TopEnd,
            onDismissRequest = {
                showNotifications = false
            },
            properties = PopupProperties(
                focusable = true
            )
        ) {
            Surface(
                modifier = Modifier.width(250.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                Column(modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Notifications",
                            style = MaterialTheme.typography.titleLarge
                        )

                        TextButton(
                            onClick = { viewModel.clearNotifications() }
                        ) {
                            Text("Delete")
                        }
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 450.dp)
                    ) {
                        if (notifications.isEmpty()) {
                            item {
                                Text(
                                    text = "No notifications",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        else {
                            items(notifications, key = {it.notificationID}) { item ->
                                val group = groups.find { it.groupID == item.groupID }
                                val groupName = group?.groupName ?: "Unknown group"
                                NotificationRow(
                                    notification = item,
                                    groupName = groupName
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Preview
@Preview(showBackground = true)
@Composable
private fun MockGroupsPagePreview() {
    MaterialTheme {
        GroupPage(
            modifier = Modifier,
            viewModel = GroupViewModel(),
            currentUserID = "2",
            currentUserName = "Preview User",
            userYearOfStudy = "Poly & ITE",
            localStudyTimeByDate = emptyMap()
        )
    }
}