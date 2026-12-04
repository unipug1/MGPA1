package com.nyp.scaffoldingapp.ui.group

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.groups.Group
import com.nyp.scaffoldingapp.data.groups.GroupNotification
import com.nyp.scaffoldingapp.data.groups.GroupStudyRecord

@Composable
internal fun GroupRow(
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
internal fun NotificationRow(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GroupMemberDetailsSheet(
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