package com.nyp.scaffoldingapp.ui.group

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.groups.GroupStudyRecord

@Composable
internal fun ManageGroupMembersPage(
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