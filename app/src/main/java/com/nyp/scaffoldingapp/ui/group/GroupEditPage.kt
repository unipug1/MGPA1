package com.nyp.scaffoldingapp.ui.group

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.groups.Group

@Composable
internal fun EditGroupTextPage(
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
internal fun ChangeJoinMethodPage(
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
internal fun GroupDropdownSettingsPage(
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
internal fun GroupProfilePage(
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