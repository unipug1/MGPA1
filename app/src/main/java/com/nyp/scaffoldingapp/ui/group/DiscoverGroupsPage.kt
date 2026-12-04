package com.nyp.scaffoldingapp.ui.group

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.groups.Group
import com.nyp.scaffoldingapp.utils.formatStudyDuration

@Composable
internal fun DiscoverGroupsPage(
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