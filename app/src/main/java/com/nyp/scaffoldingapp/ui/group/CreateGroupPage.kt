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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.groups.Group
import com.nyp.scaffoldingapp.utils.getStudyCategories
import java.util.UUID
import kotlin.text.ifEmpty

@Composable
internal fun CreateGroupPage(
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
                                options = getStudyCategories(),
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
internal fun CreateGroupDropdownRow(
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