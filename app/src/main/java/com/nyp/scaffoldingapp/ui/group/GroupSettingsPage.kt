package com.nyp.scaffoldingapp.ui.group

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.groups.Group
import com.nyp.scaffoldingapp.data.groups.GroupNotificationPreferences
import com.nyp.scaffoldingapp.data.groups.GroupStudyRecord

@Composable
internal fun GroupSettingsPage(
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
                            password = newPassword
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
                        Text("Acknowledge disband.")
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