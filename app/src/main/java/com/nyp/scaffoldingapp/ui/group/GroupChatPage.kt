package com.nyp.scaffoldingapp.ui.group

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.groups.ChatMessage
import com.nyp.scaffoldingapp.data.groups.Group

@Composable
internal fun GroupChatPage(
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

    // clear message input only after a newly sent message appears in message history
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