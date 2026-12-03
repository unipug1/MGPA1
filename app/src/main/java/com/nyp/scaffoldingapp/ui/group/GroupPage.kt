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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*

@Composable
fun GroupPage(
    modifier: Modifier = Modifier,
    viewModel: GroupViewModel,
    onOpenStatistics: (String) -> Unit = {},
    currentUserID: String,
    myStudyDay: String,
    myNewStudySeconds: Long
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

    val newStudyRecords = if (
        myStudyDay.isNotBlank() && myNewStudySeconds > 0L
    ) {
        groups.map { group ->
            val myRecord = apiStudyRecords.firstOrNull {
                it.groupID == group.groupID && it.memberID == currentUserID
            }
            GroupStudyRecord(
                groupID = group.groupID,
                memberID = currentUserID,
                nickname = groupNicknames[group.groupID]
                    ?: myRecord?.nickname
                    ?: if (group.isOwnedByMe) {
                        group.ownerName
                    } else {
                        "Me"
                    },
                yearOfStudy = myRecord?.yearOfStudy
                    ?: group.yearOfStudy,
                date = myStudyDay,
                studyTimeSeconds = myNewStudySeconds,
                dailyGoalSeconds = group.dailyGoalTime
            )
        }
    }
    else {
        emptyList()
    }

    val studyRecords = apiStudyRecords + newStudyRecords

    var notificationPreferencesByGroup by rememberSaveable {
        mutableStateOf(emptyMap<String, GroupNotificationPreferences>()) }

    // opens group chat
    var selectedGroupID by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedGroup = groups.find {it.groupID == selectedGroupID }
    // open group home
    var selectedHomeGroupID by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedHomeGroup = groups.firstOrNull { it.groupID == selectedHomeGroupID }

    // test value - to be replaced with user's value
    var userYearOfStudy by rememberSaveable { mutableStateOf("Poly & ITE") }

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

@Composable
private fun GroupRow(
    group: Group,
    groupChatEnabled: Boolean,
    onGroupClicked: (String) -> Unit,
    onChatClicked: (String) -> Unit
) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .clickable {
            onGroupClicked(group.groupID)
        }
        .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)
        ) {
            Text(
                text = group.groupName,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "${group.yearOfStudy} · " +
                        "${group.memberCount}/${group.capacity} people · " +
                        group.ownerName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        FilledTonalIconButton(
            onClick = { onChatClicked(group.groupID) },
            enabled = groupChatEnabled,
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ChatBubbleOutline,
                contentDescription = "Open chat for ${group.groupName}",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun NotificationRow(
    notification: GroupNotification,
    groupName: String
) {
    Column(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(groupName, style = MaterialTheme.typography.titleMedium)
        Text(notification.message, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = formatRelativeTime(notification.date),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GroupChatPage(
    group: Group,
    groupMessages: List<ChatMessage>,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    isSending: Boolean,
    sendError: String?,
    lastSentMessageID: String?,
    onCancelSend: () -> Unit
) {
    val sortedMessages = groupMessages.sortedBy { it.timestamp }
    var messageInput by rememberSaveable(group.groupID) {
        mutableStateOf("")
    }
    val messageError = if (
        messageInput.isNotEmpty() && messageInput.isBlank()
    ) {
        "Message cannot contain only spaces."
    } else {
        null
    }
    var handledSentMessageID by rememberSaveable(group.groupID) {
        mutableStateOf(lastSentMessageID)
    }

    LaunchedEffect(lastSentMessageID) {
        if (lastSentMessageID != null &&
            lastSentMessageID != handledSentMessageID
        ) {
            if (groupMessages.any { it.messageID == lastSentMessageID }) {
                messageInput = ""
            }

            handledSentMessageID = lastSentMessageID
        }
    }

    DisposableEffect(group.groupID) {
        onDispose {
            onCancelSend()
        }
    }
    val listState = rememberLazyListState() // keeps track of scrolling pos

    LaunchedEffect(group.groupID, groupMessages.size) {
        if (groupMessages.isNotEmpty()) {
            // go to last message
            listState.animateScrollToItem(groupMessages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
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
                text = "Group chat",
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        LazyColumn(modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
            state = listState
        ) {
            items(sortedMessages.size,
                key = { index -> sortedMessages[index].messageID }
            ) { item ->
                val message = sortedMessages[item]

                val currentDate = formatMessageDate(message.timestamp)
                val previousDate = if (item > 0) {
                    formatMessageDate(sortedMessages[item -1].timestamp)
                }
                else { null }

                if (currentDate != previousDate) {
                    Text(
                        text = currentDate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                MessageBubble(message = message)
            }
        }
        Row(modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextField(
                value = messageInput,
                onValueChange = {messageInput = it},
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text("Message")
                },
                shape = RoundedCornerShape(24.dp),
                enabled = !isSending,
                isError = messageError != null || sendError != null,
                supportingText = {
                    if (messageError != null) {
                        Text(messageError)
                    } else if (sendError != null) {
                        Text(sendError)
                    }
                }
            )
            Button(
                onClick = { onSendMessage(messageInput.trim()) },
                enabled = messageInput.isNotBlank() && !isSending
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message"
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage
) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = if (message.isMine) {
            Arrangement.End // right
        } else {
            Arrangement.Start // left
        }
    ) {
        Column(modifier = Modifier.widthIn(max = 250.dp)
        ) {
            if (!message.isMine) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = message.message,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Text(
                text = formatMessageTime(message.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(
                    if (message.isMine) {
                        Alignment.End // right
                    }
                    else {
                        Alignment.Start // left
                    }
                )
            )
        }
    }
}

@Composable
private fun DiscoverGroupsPage(
    userYearOfStudy: String,
    discoverGroups: List<Group>,
    isCreatingGroup: Boolean,
    createGroupError: String?,
    myGroups: List<Group>,
    onBack: () -> Unit,
    onCreateGroup: (Group) -> Unit,
    onJoinGroup: (Group, String) -> Unit,
    joiningGroupID: String?,
    joinGroupError: String?,
    onCancelJoinGroup: () -> Unit,
    onCancelCreateGroup: () -> Unit,
    onGroupJoined: (String) -> Unit
) {
    // 0 - new, 1 - study time
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var filterByYear by rememberSaveable { mutableStateOf(false) }
    var filterByAvailable by rememberSaveable { mutableStateOf(false) }
    var filterByPublic by rememberSaveable { mutableStateOf(false) }

    var showCreateGroup by rememberSaveable { mutableStateOf(false) }
    var pendingCreatedGroupID by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(myGroups, pendingCreatedGroupID) {
        val pendingID = pendingCreatedGroupID

        if (pendingID != null && myGroups.any { it.groupID == pendingID }
        ) {
            showCreateGroup = false
            pendingCreatedGroupID = null
            onGroupJoined(pendingID)
        }
    }

    var selectedDiscoverGroupID by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedDiscoverGroup = discoverGroups.firstOrNull { it.groupID == selectedDiscoverGroupID }

    var showPasswordDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(myGroups, selectedDiscoverGroupID) {
        val selectedID = selectedDiscoverGroupID

        if (selectedID != null &&
            myGroups.any { it.groupID == selectedID }
        ) {
            showPasswordDialog = false
            selectedDiscoverGroupID = null

            onGroupJoined(selectedID)
        }
    }

    DisposableEffect(selectedDiscoverGroupID) {
        onDispose {
            onCancelJoinGroup()
        }
    }

    var showSearch by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    BackHandler(enabled = showSearch && !showCreateGroup) {
        showSearch = false
        searchQuery = ""
    }

    if (showCreateGroup) {
        DisposableEffect(Unit) {
            onDispose {
                onCancelCreateGroup()
            }
        }
        CreateGroupPage(
            isCreatingGroup = isCreatingGroup,
            createGroupError = createGroupError,
            onBack = { showCreateGroup = false },
            onCreateGroup = { newGroup ->
                pendingCreatedGroupID = newGroup.groupID
                onCreateGroup(newGroup)
            }
        )
    }
    else {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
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
                        text = "Study group",
                        modifier = Modifier.align(Alignment.Center),
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(
                        onClick = {
                            showSearch = !showSearch
                            if (!showSearch) {
                                searchQuery = ""
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Icon(
                            imageVector = if (showSearch) {
                                Icons.Default.Close
                            } else {
                                Icons.Default.Search
                            },
                            contentDescription = if (showSearch) {
                                "Close search"
                            } else {
                                "Search groups"
                            }
                        )
                    }
                }

                if (showSearch) {
                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        placeholder = {
                            Text("Search groups")
                        },
                        singleLine = true
                    )
                }

                val tabs = listOf("New", "Study time")
                SecondaryTabRow(
                    selectedTabIndex = selectedTab
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = {
                                selectedTab = index
                            },
                            text = {
                                Text(title)
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = filterByYear,
                            onCheckedChange = {
                                filterByYear = it
                            }
                        )

                        Text(
                            text = userYearOfStudy,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = filterByAvailable,
                            onCheckedChange = {
                                filterByAvailable = it
                            }
                        )

                        Text(
                            text = "Available",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = filterByPublic,
                            onCheckedChange = {
                                filterByPublic = it
                            }
                        )

                        Text(
                            text = "Public",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                when (selectedTab) {
                    0 -> {
                        Text(
                            text = "Groups sorted by creation date",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    1 -> {
                        Text(
                            text = "Groups sorted by study time",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                val sortedGroups = when (selectedTab) {
                    0 -> discoverGroups.sortedByDescending { it.creationDate }
                    1 -> discoverGroups.sortedByDescending { it.totalStudyTime }
                    else -> discoverGroups
                }

                val filteredGroups = sortedGroups.filter { item ->
                    val matchesYear = !filterByYear ||
                            item.yearOfStudy == userYearOfStudy

                    val matchesAvailability = !filterByAvailable ||
                            item.memberCount < item.capacity

                    val matchesPrivacy = !filterByPublic ||
                            item.privacyStatus.equals("Public", ignoreCase = true)

                    val matchesSearch = searchQuery.isBlank() ||
                            item.groupName.contains (
                                searchQuery.trim(),
                                ignoreCase = true
                            )

                    matchesYear && matchesAvailability && matchesPrivacy && matchesSearch
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (filteredGroups.isEmpty()) {
                        item {
                            Text(
                                text = "No groups found",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    items(filteredGroups, key = { it.groupID }) { item ->
                        DiscoverGroupCard(
                            modifier = Modifier.animateItem(),
                            group = item,
                            onClick = {
                                selectedDiscoverGroupID= item.groupID
                            }
                        )
                    }
                }
            }

            FloatingActionButton(
                onClick = { showCreateGroup = true },
                modifier = Modifier.align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Create group"
                )
            }
        }

        if (selectedDiscoverGroup != null) {
            DiscoverGroupDetailsSheet(
                group = selectedDiscoverGroup,
                isJoining = joiningGroupID == selectedDiscoverGroup.groupID,
                joinError = if (showPasswordDialog) null else joinGroupError,
                onDismiss = {
                    showPasswordDialog = false
                    selectedDiscoverGroupID = null
                },
                onJoinClicked = {
                    if (selectedDiscoverGroup.joinMethod == "Join with password") {
                        showPasswordDialog = true
                    } else {
                        onJoinGroup(selectedDiscoverGroup, "")
                    }
                }
            )
        }

        if (showPasswordDialog && selectedDiscoverGroup != null) {
            PrivateGroupPasswordDialog(
                group = selectedDiscoverGroup,
                isJoining = joiningGroupID == selectedDiscoverGroup.groupID,
                errorMessage = joinGroupError,
                onDismiss = {
                    onCancelJoinGroup()
                    showPasswordDialog = false
                },
                onConfirm = { password ->
                    onJoinGroup(selectedDiscoverGroup, password)
                }
            )
        }
    }
}

@Composable
private fun DiscoverGroupCard(
    modifier: Modifier = Modifier,
    group: Group,
    onClick: () -> Unit
) {
    Card(onClick = onClick,
        modifier = modifier.fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = group.groupName,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "${group.yearOfStudy} · " +
                "${group.memberCount}/${group.capacity} members",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Group leader: ${group.ownerName}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Daily goal: ${formatStudyDuration(group.dailyGoalTime)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Total study time: ${formatStudyDuration(group.totalStudyTime)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = group.description.ifBlank {
                    "No group description."
                },
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Privacy: ${group.privacyStatus}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Created: ${formatGroupCreationDate(group.creationDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CreateGroupPage(
    isCreatingGroup: Boolean,
    createGroupError: String?,
    onBack: () -> Unit,
    onCreateGroup: (Group) -> Unit
) {
    var groupName by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("") }
    var selectedDailyGoal by rememberSaveable { mutableIntStateOf(0) }
    var selectedCapacity by rememberSaveable { mutableIntStateOf(0) }
    var description by rememberSaveable { mutableStateOf("") }
    var groupNickname by rememberSaveable { mutableStateOf("") }
    var selectedJoinMethod by rememberSaveable { mutableStateOf("Join now") }

    // 1 - group details, 2 - join method, 3 - group profile
    var currentStep by rememberSaveable { mutableIntStateOf(1) }
    BackHandler {
        if (currentStep > 1) {
            currentStep--
        } else {
            onBack()
        }
    }

    val categories = listOf(
        "Secondary", "JC Year 1", "JC Year 2", "Poly & ITE"
    )
    val dailyGoals = (1..10).toList()
    val capacity = (2..30).toList()

    var groupNameEdited by rememberSaveable { mutableStateOf(false) }
    val groupNameError = if (groupNameEdited && groupName.isBlank()) {
        "Enter a group name."
    } else {
        null
    }

    var passwordEdited by rememberSaveable { mutableStateOf(false) }
    val passwordError = if (passwordEdited && password.isBlank()) {
        "Enter a group password."
    } else {
        null
    }

    var nicknameEdited by rememberSaveable { mutableStateOf(false) }
    val nicknameError = if (nicknameEdited && groupNickname.isBlank()) {
        "Enter a group nickname."
    } else {
        null
    }

    Column(modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
        ) {
            IconButton(onClick = {
                if (currentStep > 1) {
                    currentStep--
                } else {
                    onBack()
                }
            },
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Back"
                )
            }
            Text(
                text = if (currentStep > 1) {
                    ""
                } else {
                    "Create group"
                },
                modifier = Modifier.align(Alignment.Center)
            )
        }

        when (currentStep) {
            1 -> {
                Column(modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column {
                            TextField(
                                value = groupName,
                                onValueChange = {
                                    groupName = it
                                    groupNameEdited = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = {
                                    Text("Enter group name")
                                },
                                singleLine = true,
                                isError = groupNameError != null,
                                supportingText = {
                                    if (groupNameError != null) {
                                        Text(groupNameError)
                                    }
                                }
                            )
                        }
                    }

                    Surface(modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column{
                            CreateGroupDropdownRow(
                                label = "Category",
                                selectedValue = selectedCategory.ifEmpty {
                                    "Select a category"
                                },
                                options = categories,
                                onValueSelected = { selectedCategory = it }
                            )
                            HorizontalDivider(modifier = Modifier.padding(16.dp))
                            CreateGroupDropdownRow(
                                label = "Daily goal time",
                                selectedValue = if (selectedDailyGoal == 0) {
                                    "Daily goal time"
                                } else {
                                    "$selectedDailyGoal hours"
                                },
                                options = dailyGoals.map { "$it hours per day" },
                                onValueSelected = { selected ->
                                    // substring extracts numeric parts of values
                                    selectedDailyGoal = selected.substringBefore(" ").toInt()
                                }
                            )
                            HorizontalDivider(modifier = Modifier.padding(16.dp))
                            CreateGroupDropdownRow(
                                label = "Capacity",
                                selectedValue = "$selectedCapacity people",
                                options = capacity.map { "$it people" },
                                onValueSelected = { selected ->
                                    selectedCapacity = selected.substringBefore(" ").toInt()
                                }
                            )
                        }
                    }

                    Surface(modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        TextField(
                            value = description,
                            onValueChange = { description = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp),
                            placeholder = {
                                Text("Description")
                            }
                        )
                    }
                }
                // next button
                Button(
                    onClick = {
                        currentStep = 2
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    enabled = groupName.isNotBlank() &&
                            selectedCategory.isNotBlank() &&
                            selectedDailyGoal > 0 &&
                            selectedCapacity > 0
                ) {
                    Text(
                        text = "Next 1/3",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            2 -> {
                Column(modifier = Modifier.fillMaxWidth()
                    .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Select a join method",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Card(modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(modifier = Modifier.clickable {
                                    selectedJoinMethod = "Join now"
                                }
                                    .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Join now",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Text(
                                            text = "Anyone can join",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    RadioButton(
                                        selected = selectedJoinMethod == "Join now",
                                        onClick = {
                                            selectedJoinMethod = "Join now"
                                        }
                                    )
                                }
                            }
                            Card(modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(modifier = Modifier.clickable {
                                    selectedJoinMethod = "Join with password"
                                }
                                    .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Join with password",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Text(
                                            text = "Members must enter the password to join",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    RadioButton(
                                        selected = selectedJoinMethod == "Join with password",
                                        onClick = {
                                            selectedJoinMethod = "Join with password"
                                        }
                                    )
                                }
                                if (selectedJoinMethod == "Join with password") {
                                    HorizontalDivider()

                                    TextField(
                                        value = password,
                                        onValueChange = {
                                            password = it
                                            passwordEdited = true
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        placeholder = {
                                            Text("Enter group password")
                                        },
                                        singleLine = true,
                                        isError = passwordError != null,
                                        supportingText = {
                                            if (passwordError != null) {
                                                Text(passwordError)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        currentStep = 3
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    enabled = selectedJoinMethod == "Join now" || password.isNotBlank()
                ) {
                    Text("Next 2/3")
                }
            }
            3 -> {
                Column(modifier = Modifier.fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Group Profile Settings",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Surface(modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        TextField(
                            value = groupNickname,
                            onValueChange = {
                                groupNickname = it
                                nicknameEdited = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text("Enter group nickname")
                            },
                            singleLine = true,
                            isError = nicknameError != null,
                            supportingText = {
                                if (nicknameError != null) {
                                    Text(nicknameError)
                                }
                            }
                        )
                    }

                    Text(
                        text = "Study icon",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    // placeholder box for icon
                    Surface(modifier = Modifier.size(80.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (createGroupError != null) {
                    Text(
                        text = createGroupError,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                Button(
                    onClick = {
                        val newGroup = Group(
                            groupID = UUID.randomUUID().toString(),
                            groupName = groupName.trim(),
                            yearOfStudy = selectedCategory,
                            memberCount = 1,
                            capacity = selectedCapacity,
                            ownerName = groupNickname.trim(),
                            privacyStatus = if (selectedJoinMethod == "Join with password") {
                                "Private"
                            } else {
                                "Public"
                            },
                            dailyGoalTime = selectedDailyGoal * 3600L,
                            description = description.trim(),
                            joinMethod = selectedJoinMethod,
                            password = if (selectedJoinMethod == "Join with password") {
                                password.trim()
                            } else {
                                ""
                            }
                        )
                        onCreateGroup(newGroup)
                    },
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    enabled = groupNickname.isNotBlank() && !isCreatingGroup
                ) {
                    Text(
                        text = if (isCreatingGroup) "Creating..." else "Done",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateGroupDropdownRow(
    label: String,
    selectedValue: String,
    options: List<String>,
    onValueSelected: (String) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = true }
            .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.weight(1f))

            Box {
                Row(verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedValue,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                onValueSelected(option)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupHomePage(
    group: Group,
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
    val members = studyRecords.filter { it.groupID == group.groupID }.distinctBy { it.memberID }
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
                                    val memberTodaySeconds = studyRecords.filter {
                                        it.groupID == group.groupID &&
                                                it.memberID == member.memberID &&
                                                it.date == LocalDate.now().toString()
                                    }.sumOf { it.studyTimeSeconds }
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
                            studyRecords = studyRecords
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

@Composable
private fun GroupRankingsPage(
    group: Group,
    studyRecords: List<GroupStudyRecord>
) {
    var selectedPeriod by rememberSaveable { mutableStateOf("Daily") }
    var selectedDate by rememberSaveable { mutableStateOf(LocalDate.now().toString())}
    var expanded by rememberSaveable { mutableStateOf(false) }

    val date = LocalDate.parse(selectedDate)
    val periodStart = when (selectedPeriod) {
        "Weekly" -> date.with(
            TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
        )
        "Monthly" -> date.withDayOfMonth(1)
        else -> date
    }
    val periodEnd = when (selectedPeriod) {
        "Weekly" -> periodStart.plusDays(6)
        "Monthly" -> periodStart.plusMonths(1).minusDays(1)
        else -> date
    }
    val filteredRecords = studyRecords.filter { record ->
        val recordDate = LocalDate.parse(record.date)
        record.groupID == group.groupID &&
                !recordDate.isBefore(periodStart) &&
                !recordDate.isAfter(periodEnd)
    }
    val rankedRecords = filteredRecords
        .groupBy { it.memberID }
        .map { (_, studyRecords ) ->
            val member = studyRecords.first()

            member.copy(
                studyTimeSeconds = studyRecords.sumOf { it.studyTimeSeconds }
            )
        }.sortedByDescending { it.studyTimeSeconds }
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
                    selectedDate = when (selectedPeriod) {
                        "Weekly" -> date.minusWeeks(1)
                        "Monthly" -> date.minusMonths(1)
                        else -> date.minusDays(1)
                    }.toString() }
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Back"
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
                    selectedDate = when (selectedPeriod) {
                        "Weekly" -> date.plusWeeks(1)
                        "Monthly" -> date.plusMonths(1)
                        else -> date.plusDays(1)
                    }.toString()
                }) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Next period"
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
                    GroupRankingRow(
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

@Composable
private fun GroupRankingRow(
    modifier: Modifier = Modifier,
    rank: Int,
    nickname: String,
    yearOfStudy: String,
    studyTimeSeconds: Long,
    dailyGoalSeconds: Long
) {
    val progress = if (dailyGoalSeconds > 0L) {
        (studyTimeSeconds.toFloat() / dailyGoalSeconds).coerceIn(0f, 1f)
    } else { 0F }
    val animatedProgress by animateFloatAsState(
        targetValue = progress
    )

    Row(modifier = modifier.fillMaxWidth()
        .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // rank badge
        Surface(modifier = Modifier.size(56.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Box(contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$rank",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        // member details
        Column(modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = yearOfStudy,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = nickname,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = String.format(
                        Locale.US,
                        "%d:%02d:%02d",
                        studyTimeSeconds / 3600,
                        (studyTimeSeconds % 3600) / 60,
                        studyTimeSeconds % 60
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun GroupSettingsPage(
    group: Group,
    isGroupLeader: Boolean,
    groupChatEnabled: Boolean,
    onGroupChatEnabledChange: (Boolean) -> Unit,
    onUpdateGroup: (Group) -> Unit,
    myGroupNickname: String,
    onMyGroupNicknameChange: (String) -> Unit,
    notificationPreferences: GroupNotificationPreferences,
    onNotificationPreferencesChange: (GroupNotificationPreferences) -> Unit,
    onDisbandGroup: (String) -> Unit,
    onLeaveGroup: (String) -> Unit,
    onBack: () -> Unit,
    members: List<GroupStudyRecord>,
    currentUserID: String,
    kickingMemberID: String?,
    kickError: String?,
    kickFeedback: String?,
    onKickMember: (String) -> Unit,
    onCancelKick: () -> Unit,
) {
    var showChatSettings by rememberSaveable { mutableStateOf(false) }
    var showEditGroupName by rememberSaveable { mutableStateOf(false) }
    var showEditGroupDescription by rememberSaveable { mutableStateOf(false) }
    var showEditPassword by rememberSaveable { mutableStateOf(false) }
    var showChangeJoinMethod by rememberSaveable { mutableStateOf(false) }
    var showChangeCategory by rememberSaveable { mutableStateOf(false) }
    var showChangeDailyGoal by rememberSaveable { mutableStateOf(false) }
    var showChangeCapacity by rememberSaveable { mutableStateOf(false) }
    var showGroupProfile by rememberSaveable { mutableStateOf(false) }
    var showNotificationSettings by rememberSaveable { mutableStateOf(false) }
    var showDisbandDialog by rememberSaveable { mutableStateOf(false) }
    var disbandAcknowledged by rememberSaveable { mutableStateOf(false) }
    var showLeaveGroupDialog by rememberSaveable { mutableStateOf(false) }
    var showManageMembers by rememberSaveable(group.groupID) {
        mutableStateOf(false)
    }

    BackHandler {
        when {
            showManageMembers -> showManageMembers = false
            showNotificationSettings -> showNotificationSettings = false
            showGroupProfile -> showGroupProfile = false
            showEditGroupName -> showEditGroupName = false
            showEditGroupDescription -> showEditGroupDescription = false
            showChangeJoinMethod -> showChangeJoinMethod = false
            showEditPassword -> showEditPassword = false
            showChangeCategory -> showChangeCategory = false
            showChangeDailyGoal -> showChangeDailyGoal = false
            showChangeCapacity -> showChangeCapacity = false
            showChatSettings -> showChatSettings = false
            else -> onBack()
        }
    }

    if (showManageMembers && isGroupLeader) {
        ManageGroupMembersPage(
            members = members,
            currentUserID = currentUserID,
            ownerID = group.ownerID,
            kickingMemberID = kickingMemberID,
            kickError = kickError,
            kickFeedback = kickFeedback,
            onRemoveMember = onKickMember,
            onCancelKick = onCancelKick,
            onBack = { showManageMembers = false }
        )
    }
    else if (showNotificationSettings) {
        GroupNotificationSettingsPage(
            preferences = notificationPreferences,
            onPreferencesChange = onNotificationPreferencesChange,
            onBack = {
                showNotificationSettings = false
            }
        )
    }
    else if (showGroupProfile) {
        GroupProfilePage(
            initialNickname = myGroupNickname,
            onBack = {
                showGroupProfile = false
            },
            onConfirm = { newNickname ->
                onMyGroupNicknameChange(newNickname)
                showGroupProfile = false
            }
        )
    }
    else if (showEditGroupName) {
        EditGroupTextPage(
            title = "Change group name",
            initialValue = group.groupName,
            onBack = { showEditGroupName = false },
            onConfirm = { newName ->
                onUpdateGroup(group.copy(groupName = newName))
                showEditGroupName = false
            }
        )
    }
    else if (showEditGroupDescription) {
        EditGroupTextPage(
            title = "Group description",
            allowEmpty = true,
            initialValue = group.description,
            onBack = { showEditGroupDescription = false },
            onConfirm = { newDescription ->
                onUpdateGroup(
                    group.copy(description = newDescription)
                )
                showEditGroupDescription = false
            }
        )
    }
    else if (showChangeJoinMethod) {
        ChangeJoinMethodPage(
            group = group,
            onBack = {
                showChangeJoinMethod = false
            },
            onConfirm = { updatedGroup ->
                onUpdateGroup(updatedGroup)
                showChangeJoinMethod = false
            }
        )
    }
    else if (showEditPassword) {
        EditGroupTextPage(
            title = "Change password",
            initialValue = group.password,
            isPassword = true,
            onBack = { showEditPassword = false },
            onConfirm = { newPassword ->
                if (newPassword.isNotBlank()) {
                    onUpdateGroup(
                        group.copy(
                            password = newPassword.trim()
                        )
                    )
                    showEditPassword = false
                }
            }
        )
    }
    else if (showChangeCategory) {
        GroupDropdownSettingsPage(
            title = "Change category",
            label = "Category",
            initialValue = group.yearOfStudy,
            options = listOf(
                "Secondary", "JC Year 1", "JC Year 2", "Poly & ITE"
            ),
            onBack = { showChangeCategory = false },
            onConfirm = { newCategory ->
                onUpdateGroup(
                    group.copy(yearOfStudy = newCategory)
                )
                showChangeCategory = false
            }
        )
    }
    else if (showChangeDailyGoal) {
        GroupDropdownSettingsPage(
            title = "Change daily goal",
            label = "Daily goal time",
            initialValue = "${group.dailyGoalTime / 3600} hours per day",
            options = (1..10).map { "$it hours per day" },
            onBack = { showChangeDailyGoal = false },
            onConfirm = { selectedGoal ->
                val hours = selectedGoal.substringBefore(" ").toLong()
                onUpdateGroup(
                    group.copy(
                        dailyGoalTime = hours * 3600L
                    )
                )
                showChangeDailyGoal = false
            }
        )
    }
    else if (showChangeCapacity) {
        GroupDropdownSettingsPage(
            title = "Change capacity",
            label = "Capacity",
            initialValue = "${group.capacity} people",
            options = (2..30)
                .filter { it >= group.memberCount }
                .map { "$it people" },
            onBack = { showChangeCapacity = false },
            onConfirm = { selectedCapacity ->
                val capacity = selectedCapacity.substringBefore(" ").toInt()
                onUpdateGroup(
                    group.copy(
                        capacity = capacity
                    )
                )
                showChangeCapacity = false
            }
        )
    }
    else if (showChatSettings) {
        GroupChatSettingsPage(
            isGroupLeader = isGroupLeader,
            groupChatEnabled = groupChatEnabled,
            onGroupChatEnabledChange = onGroupChatEnabledChange,
            onBack = { showChatSettings = false }
        )
    }
    else {
        Box(modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxWidth()
                    .padding(16.dp),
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
                        text = "Group settings",
                        modifier = Modifier.align(Alignment.Center),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Column(modifier = Modifier.weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Personal settings",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Card(modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column{
                                GroupSettingsRow(
                                    title = "Group profile",
                                    onClick = { showGroupProfile = true }
                                )
                                HorizontalDivider()
                                GroupSettingsRow(
                                    title = "Group notification settings",
                                    onClick = { showNotificationSettings = true }
                                )
                            }
                        }
                    }
                    if (isGroupLeader) {
                        Column(modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Group leader menu",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Card(modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column{
                                    GroupSettingsRow(
                                        title = "Change group name",
                                        onClick = { showEditGroupName = true }
                                    )
                                    HorizontalDivider()
                                    GroupSettingsRow(
                                        title = "Group description",
                                        value = group.description,
                                        onClick = { showEditGroupDescription = true }
                                    )
                                    HorizontalDivider()
                                    GroupSettingsRow(
                                        title = "Change category",
                                        value = group.yearOfStudy,
                                        onClick = { showChangeCategory = true }
                                    )
                                    HorizontalDivider()
                                    GroupSettingsRow(
                                        title = "Change daily goal",
                                        value = "${group.dailyGoalTime / 3600}h",
                                        onClick = { showChangeDailyGoal = true }
                                    )
                                    HorizontalDivider()
                                    GroupSettingsRow(
                                        title = "Change capacity",
                                        value = "${group.capacity} people",
                                        onClick = { showChangeCapacity = true }
                                    )
                                    HorizontalDivider()
                                    GroupSettingsRow(
                                        title = "Join method",
                                        value = group.joinMethod,
                                        onClick = { showChangeJoinMethod = true }
                                    )

                                    HorizontalDivider()
                                    GroupSettingsRow(
                                        title = "Change password",
                                        value = if (group.password.isBlank()) {
                                            "Not set"
                                        } else {
                                            "Set"
                                        },
                                        onClick = {
                                            if (group.password.isNotBlank()) {
                                                showEditPassword = true
                                            }
                                        }
                                    )
                                }
                            }
                            Card(modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column{
                                    GroupSettingsRow(
                                        title = "Manage group members",
                                        onClick = { showManageMembers = true }
                                    )
                                    HorizontalDivider()
                                    GroupSettingsRow(
                                        title = "Group chat",
                                        value = if (groupChatEnabled) "On" else "Off",
                                        onClick = { showChatSettings = true }
                                    )
                                }
                            }
                            Card(modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                GroupSettingsRow(
                                    title = "Disband group",
                                    onClick = {
                                        disbandAcknowledged = false
                                        showDisbandDialog = true
                                    }
                                )
                            }
                        }
                    }
                    if (!isGroupLeader) {
                        Column(modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Group info",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Card(modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column{
                                    GroupSettingsRow(
                                        title = "Group description",
                                        value = group.description,
                                        onClick = {}
                                    )
                                    HorizontalDivider()
                                    GroupSettingsRow(
                                        title = "Group leader",
                                        value = group.ownerName,
                                        onClick = {}
                                    )
                                }
                            }
                            Card(modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                GroupSettingsRow(
                                    title = "Category",
                                    value = group.yearOfStudy,
                                    onClick = {}
                                )
                                HorizontalDivider()
                                GroupSettingsRow(
                                    title = "Daily goal",
                                    value = "${group.dailyGoalTime / 3600}h",
                                    onClick = {}
                                )
                                HorizontalDivider()
                                GroupSettingsRow(
                                    title = "Capacity",
                                    value = "${group.capacity} people",
                                    onClick = {}
                                )
                            }
                            Card(modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                GroupSettingsRow(
                                    title = "Leave group",
                                    onClick = { showLeaveGroupDialog = true }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDisbandDialog && isGroupLeader) {
        AlertDialog(
            onDismissRequest = {
                showDisbandDialog = false
                disbandAcknowledged = false
            },
            title = { Text("Disband group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        "Are you sure you want to disband this group? " +
                                "All members will be removed and the group " +
                                "will no longer be accessible."
                    )

                    Row(verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = disbandAcknowledged,
                            onCheckedChange = { disbandAcknowledged = it }
                        )
                        Text("Got it.")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (disbandAcknowledged) {
                            showDisbandDialog = false
                            onDisbandGroup(group.groupID)
                        }
                    },
                    enabled = disbandAcknowledged
                ) {
                    Text("Disband")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDisbandDialog = false
                        disbandAcknowledged = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
    if (showLeaveGroupDialog && !isGroupLeader) {
        AlertDialog(
            onDismissRequest = { showLeaveGroupDialog = false },
            title = { Text("Leave group") },
            text = {
                Text(
                    "Are you sure you want to leave this group? " +
                            "You will no longer be a member, but you can " +
                            "join again if the group is still available."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveGroupDialog = false
                        onLeaveGroup(group.groupID)
                    }
                ) {
                    Text("Leave")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showLeaveGroupDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ManageGroupMembersPage(
    members: List<GroupStudyRecord>,
    currentUserID: String,
    ownerID: String,
    kickingMemberID: String?,
    kickError: String?,
    kickFeedback: String?,
    onRemoveMember: (String) -> Unit,
    onCancelKick: () -> Unit,
    onBack: () -> Unit
) {
    var pendingMemberID by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val pendingMember = members.firstOrNull {
        it.memberID == pendingMemberID
    }

    val manageableMembers = members.filter {
        it.memberID != currentUserID && it.memberID != ownerID
    }

    val requestRunning = kickingMemberID != null

    BackHandler(onBack = onBack)

    DisposableEffect(Unit) {
        onDispose {
            onCancelKick()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Text("‹")
            }

            Text(
                text = "Manage group members",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (requestRunning) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        kickError?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(16.dp)
            )
        }

        kickFeedback?.let {
            Text(
                text = it,
                modifier = Modifier.padding(16.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (manageableMembers.isEmpty()) {
                item {
                    Text("No member records available.")
                }
            }

            items(
                items = manageableMembers,
                key = { it.memberID }
            ) { member ->
                ManageGroupMemberRow(
                    member = member,
                    isMe = member.memberID == currentUserID,
                    enabled = !requestRunning &&
                            pendingMemberID == null,
                    onRequestRemove = {
                        pendingMemberID = member.memberID
                    }
                )
            }
        }
    }

    if (pendingMember != null) {
        AlertDialog(
            onDismissRequest = {
                pendingMemberID = null
            },
            title = {
                Text("Remove group member?")
            },
            text = {
                Column {
                    Text(
                        "Are you sure you want to remove " +
                                "this group member?"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(pendingMember.nickname)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !requestRunning,
                    onClick = {
                        onRemoveMember(pendingMember.memberID)
                        pendingMemberID = null
                    }
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingMemberID = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun GroupSettingsRow(
    title: String,
    value: String? = null,
    onClick: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ManageGroupMemberRow(
    member: GroupStudyRecord,
    isMe: Boolean,
    enabled: Boolean,
    onRequestRemove: () -> Unit
) {
    val swipeState = rememberSwipeToDismissBoxState()

    LaunchedEffect(swipeState.currentValue) {
        if (
            swipeState.currentValue == SwipeToDismissBoxValue.EndToStart
        ) {
            if (enabled && !isMe) {
                onRequestRemove()
            }

            swipeState.reset()
        }
    }

    SwipeToDismissBox(
        state = swipeState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = enabled && !isMe,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.errorContainer
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = "Remove",
                    color =
                        MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = member.nickname,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = if (isMe) {
                            "${member.yearOfStudy} · You"
                        } else {
                            member.yearOfStudy
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (!isMe) {
                    IconButton(
                        enabled = enabled,
                        onClick = onRequestRemove
                    ) {
                        Icon(
                            imageVector = Icons.Default.RemoveCircleOutline,
                            contentDescription = "Remove ${member.nickname}",
                            tint = if (enabled) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(
                                    alpha = 0.38f
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupChatSettingsPage(
    isGroupLeader: Boolean,
    groupChatEnabled: Boolean,
    onGroupChatEnabledChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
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
                text = "Group chat settings",
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.titleLarge
            )
        }
        Column(modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Group chat",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Card(modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Group chat",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = groupChatEnabled,
                        onCheckedChange = onGroupChatEnabledChange,
                        enabled = isGroupLeader
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupMemberDetailsSheet(
    member: GroupStudyRecord,
    onDismiss: () -> Unit,
    onOpenStatistics: () -> Unit,
    canNudge: Boolean,
    isNudging: Boolean,
    nudgeError: String?,
    nudgeFeedback: String?,
    onNudge: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(modifier = Modifier.size(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = onNudge,
                    enabled = canNudge && !isNudging
                ) {
                    Text(
                        if (isNudging) "Sending..." else "Nudge"
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(onClick = onOpenStatistics
                ) {
                    Text(
                        text = "Statistics",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            if (nudgeError != null) {
                Text(
                    text = nudgeError,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (nudgeFeedback != null) {
                Text(
                    text = nudgeFeedback,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = member.nickname,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = member.yearOfStudy,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiscoverGroupDetailsSheet(
    group: Group,
    isJoining: Boolean,
    joinError: String?,
    onDismiss: () -> Unit,
    onJoinClicked: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()
                .padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = group.groupName,
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "${group.yearOfStudy} · ${formatGroupCreationDate(group.creationDate)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Goal ${formatStudyDuration(group.dailyGoalTime)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Members ${group.memberCount}/${group.capacity} people",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Group leader ${group.ownerName}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Study time ${formatStudyDuration(group.totalStudyTime)}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            HorizontalDivider()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Group description",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = group.description.ifBlank {
                        "No group description available."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Close")
                }
                Button(onClick = onJoinClicked,
                    modifier = Modifier.weight(1.5f),
                    enabled = !isJoining && group.memberCount < group.capacity
                ) {
                    Text(
                        if (isJoining) "Joining..." else "Join",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            if (joinError != null) {
                Text(
                    text = joinError,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun PrivateGroupPasswordDialog(
    group: Group,
    isJoining: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var enteredPassword by rememberSaveable(group.groupID) { mutableStateOf("") }
    var passwordEdited by rememberSaveable(group.groupID) {
        mutableStateOf(false)
    }
    val passwordError = if (
        passwordEdited && enteredPassword.isBlank()
    ) {
        "Enter the group password."
    } else {
        null
    }

    AlertDialog(onDismissRequest = onDismiss,
        title = { Text("Private group") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TextField(
                    value = enteredPassword,
                    onValueChange = {
                        enteredPassword = it
                        passwordEdited = true
                    },
                    enabled = !isJoining,
                    placeholder = { Text("Enter password") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    isError = passwordError != null,
                    supportingText = {
                        if (passwordError != null) {
                            Text(passwordError)
                        }
                    }
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(enteredPassword) },
                enabled = enteredPassword.isNotBlank() && !isJoining
            ) {
                Text(if (isJoining) "Joining..." else "OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun EditGroupTextPage(
    title: String,
    initialValue: String,
    onBack: () -> Unit,
    onConfirm: (String) -> Unit,
    isPassword: Boolean = false,
    allowEmpty: Boolean = false
) {
    var text by rememberSaveable(initialValue) { mutableStateOf(initialValue) }
    var textEdited by rememberSaveable(initialValue) { mutableStateOf(false) }
    val textError = if (textEdited && !allowEmpty && text.isBlank()) {
        if (isPassword) {
            "Enter a group password."
        } else {
            "Enter a group name."
        }
    } else {
        null
    }

    val hasChanged = text.trim() != initialValue.trim()
    val canConfirm = hasChanged && (allowEmpty || text.isNotBlank())

    Column(modifier = Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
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
                text = title,
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.titleLarge
            )

            TextButton(
                onClick = { onConfirm(text.trim()) },
                enabled = canConfirm,
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Text("Confirm")
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Surface(modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            TextField(
                value = text,
                onValueChange = {
                    text = it
                    textEdited = true
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = !allowEmpty,
                isError = textError != null,
                supportingText = {
                    if (textError != null) {
                        Text(textError)
                    }
                }
            )
        }
    }
}

@Composable
private fun ChangeJoinMethodPage(
    group: Group,
    onBack: () -> Unit,
    onConfirm: (Group) -> Unit
) {
    var selectedJoinMethod by rememberSaveable(group.groupID) {
        mutableStateOf(
            if (group.password.isNotBlank()) {
                "Join with password"
            } else {
                "Join now"
            }
        )
    }
    var password by rememberSaveable(group.groupID) {
        mutableStateOf(group.password) }
    var passwordEdited by rememberSaveable(group.groupID) {
        mutableStateOf(false)
    }
    val passwordError = if (
        selectedJoinMethod == "Join with password" &&
        passwordEdited &&
        password.isBlank()
    ) {
        "Enter a group password."
    } else {
        null
    }

    val originalJoinMethod = if (group.password.isNotBlank()) {
        "Join with password"
    } else {
        "Join now"
    }

    val hasChanged = selectedJoinMethod != originalJoinMethod ||
            (selectedJoinMethod == "Join with password" && password != group.password)
    val canConfirm = hasChanged &&
            (selectedJoinMethod == "Join now" || password.isNotBlank())

    Column(modifier = Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
    ) {
        Box(modifier = Modifier.fillMaxWidth()
            .padding(16.dp)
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
                text = "Join method",
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.titleLarge
            )
        }

        Column(modifier = Modifier.fillMaxWidth()
            .weight(1f)
            .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Select a join method",
                style = MaterialTheme.typography.titleMedium
            )

            Card(modifier = Modifier.fillMaxWidth(),
                onClick = {
                    selectedJoinMethod = "Join now"
                }
            ) {
                Row(modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Join now",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Anyone can join",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    RadioButton(
                        selected = selectedJoinMethod == "Join now",
                        onClick = {
                            selectedJoinMethod = "Join now"
                        }
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth(),
                onClick = {
                    selectedJoinMethod = "Join with password"
                }
            ) {
                Column {
                    Row(modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Join with password",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "Members must enter a password to join",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        RadioButton(
                            selected = selectedJoinMethod == "Join with password",
                            onClick = {
                                selectedJoinMethod = "Join with password"
                            }
                        )
                    }

                    if (selectedJoinMethod == "Join with password") {
                        HorizontalDivider()
                        TextField(
                            value = password,
                            onValueChange = {
                                password = it
                                passwordEdited = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            placeholder = {
                                Text("Enter group password")
                            },
                            singleLine = true,
                            isError = passwordError != null,
                            supportingText = {
                                if (passwordError != null) {
                                    Text(passwordError)
                                }
                            }
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                val requiresPassword = selectedJoinMethod == "Join with password"
                onConfirm(
                    group.copy(
                        joinMethod = selectedJoinMethod,
                        privacyStatus = if (requiresPassword) {
                            "Private"
                        } else {
                            "Public"
                        },
                        password = if (requiresPassword) {
                            password.trim()
                        } else {
                            ""
                        }
                    )
                )
            },
            enabled = canConfirm,
            modifier = Modifier.fillMaxWidth()
                .padding(16.dp)
        ) {
            Text("Confirm")
        }
    }
}

@Composable
private fun GroupDropdownSettingsPage(
    title: String,
    label: String,
    initialValue: String,
    options: List<String>,
    onBack: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var selectedValue by rememberSaveable(initialValue) { mutableStateOf(initialValue) }

    Column(modifier = Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
    ) {
        Box(modifier = Modifier.fillMaxWidth()
            .padding(16.dp)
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
                text = title,
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.titleLarge
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Card(modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp)
        ) {
            CreateGroupDropdownRow(
                label = label,
                selectedValue = selectedValue,
                options = options,
                onValueSelected = {
                    selectedValue = it
                }
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                onConfirm(selectedValue)
            },
            enabled = selectedValue != initialValue,
            modifier = Modifier.fillMaxWidth()
                .padding(16.dp)
        ) {
            Text("Confirm")
        }
    }
}

@Composable
private fun GroupProfilePage(
    initialNickname: String,
    onBack: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var nickname by rememberSaveable(initialNickname) {
        mutableStateOf(initialNickname) }
    var nicknameEdited by rememberSaveable(initialNickname) {
        mutableStateOf(false)
    }

    val nicknameError = if (
        nicknameEdited && nickname.isBlank()
    ) {
        "Enter a group nickname."
    } else {
        null
    }
    val hasChanged = nickname.trim() != initialNickname.trim()

    Column(modifier = Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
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
                text = "Group profile",
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.titleLarge
            )
        }

        Column(modifier = Modifier.weight(1f)
            .fillMaxWidth()
            .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Group Profile Settings",
                style = MaterialTheme.typography.titleMedium
            )

            Surface(modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                TextField(
                    value = nickname,
                    onValueChange = {
                        nickname = it
                        nicknameEdited = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Enter group nickname") },
                    singleLine = true,
                    isError = nicknameError != null,
                    supportingText = {
                        if (nicknameError != null) {
                            Text(nicknameError)
                        }
                    }
                )
            }
            Text(
                text = "Study icon",
                style = MaterialTheme.typography.bodyMedium
            )
            Surface(
                modifier = Modifier.size(80.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Button(
            onClick = {
                onConfirm(nickname.trim())
            },
            enabled = hasChanged && nickname.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text("Confirm")
        }
    }
}

@Composable
private fun GroupNotificationSettingsPage(
    preferences: GroupNotificationPreferences,
    onPreferencesChange: (GroupNotificationPreferences) -> Unit,
    onBack: () -> Unit
) {
    val options = listOf("On", "Off while studying", "Off")

    Column(modifier = Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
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
                text = "Group notification settings",
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.titleLarge
            )
        }

        Column(modifier = Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    CreateGroupDropdownRow(
                        label = "Group chat",
                        selectedValue = preferences.groupChat,
                        options = options,
                        onValueSelected = {
                            onPreferencesChange(
                                preferences.copy(groupChat = it)
                            )
                        }
                    )
                    HorizontalDivider()
                    CreateGroupDropdownRow(
                        label = "New member",
                        selectedValue = preferences.newMember,
                        options = options,
                        onValueSelected = {
                            onPreferencesChange(
                                preferences.copy(newMember = it)
                            )
                        }
                    )
                }
            }
        }
    }
}

private fun formatRelativeTime(timestamp: Long): String {
    val currentTime = System.currentTimeMillis()
    val difference = (currentTime - timestamp).coerceAtLeast(0L)

    val minutes = difference / (1000 * 60)
    val hours = difference / (1000 * 60 * 60)
    val days = difference / (1000 * 60 * 60 * 24)

    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        else -> "${days}d ago"
    }
}

private fun formatMessageTime(timestamp: Long): String {
    val formatter = SimpleDateFormat(
        "h:mm:a",
        Locale.getDefault()
    )

    return formatter.format(Date(timestamp))
}
private fun formatMessageDate(timestamp: Long): String {
    val formatter = SimpleDateFormat(
        "EEE, MMM d,yyyy",
        Locale.getDefault()
    )

    return formatter.format(Date(timestamp))
}
private fun formatStudyDuration(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return "${hours}h ${minutes}m"
}
private fun formatStudyTime(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainingSeconds = seconds % 60
    return String.format(
        Locale.US,
        "%d:%02d:%02d",
        hours, minutes, remainingSeconds
    )
}
private fun formatGroupCreationDate(timestamp: Long): String {
    val dateFormat = SimpleDateFormat(
        "dd MMM yyyy",
        Locale.getDefault()
    )

    return dateFormat.format(Date(timestamp))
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
            myStudyDay = LocalDate.now().toString(),
            myNewStudySeconds = 0L
        )
    }
}