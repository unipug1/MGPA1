package com.nyp.scaffoldingapp.ui.group

import androidx.lifecycle.ViewModel
import com.nyp.scaffoldingapp.data.groups.ChatMessage
import com.nyp.scaffoldingapp.data.groups.Group
import com.nyp.scaffoldingapp.data.groups.GroupNotification
import com.nyp.scaffoldingapp.data.groups.GroupStudyRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import androidx.lifecycle.viewModelScope
import com.nyp.scaffoldingapp.data.groups.GroupAPI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONException
import java.io.IOException
import java.net.SocketTimeoutException

class GroupViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<GroupUIState>(GroupUIState.Loading)

    // read only
    val uiState = _uiState.asStateFlow()

    private var fetchGroupsJob: Job? = null
    private var createGroupJob: Job? = null

    fun fetchGroups() {
        fetchGroupsJob?.cancel()

        fetchGroupsJob = viewModelScope.launch {
            _uiState.value = GroupUIState.Loading

            try {
                val allGroups = GroupAPI.fetchGroups()

                _uiState.value = GroupUIState.Success(
                    groups = allGroups.filter { it.isJoined },
                    discoverGroups = allGroups.filter { !it.isJoined }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: SocketTimeoutException) {
                _uiState.value = GroupUIState.Error(
                    "Loading groups took too long. Please try again."
                )
            } catch (e: IOException) {
                _uiState.value = GroupUIState.Error(
                    "Couldn't load groups. Check your Internet connection and try again."
                )
            } catch (e: JSONException) {
                _uiState.value = GroupUIState.Error(
                    "The group information couldn't be read. Please try again."
                )
            }
        }
    }

    fun cancelFetchGroups() {
        fetchGroupsJob?.cancel()
    }

    private val _notifications = MutableStateFlow(
        listOf(
            GroupNotification(
                notificationID = UUID.randomUUID().toString(),
                groupID = "group1",
                message = "_1ucky nudged sze:(",
                date = System.currentTimeMillis()
            ),
            GroupNotification(
                notificationID = UUID.randomUUID().toString(),
                groupID = "group1",
                message = "sze:( nudged kar",
                date = System.currentTimeMillis()
            )
        )
    )

    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(
                messageID = "msg1",
                groupID = "group1",
                senderName = "_1ucky",
                message = "Hello everyone!",
                timestamp = System.currentTimeMillis(),
                isMine = false
            ),
            ChatMessage(
                messageID = "msg2",
                groupID = "group1",
                senderName = "Me",
                message = "Hi!",
                timestamp = System.currentTimeMillis(),
                isMine = true
            ),
            ChatMessage(
                messageID = "msg3",
                groupID = "group2",
                senderName = "_sze:(",
                message = "Lock in",
                timestamp = System.currentTimeMillis(),
                isMine = false
            )
        )
    )

    private val _studyRecords = MutableStateFlow(
        listOf(
            GroupStudyRecord(
                groupID = "group1",
                memberID = "member1",
                nickname = "sze:(",
                yearOfStudy = "JC Year 2",
                date = "2026-11-16",
                studyTimeSeconds = 588L,
                dailyGoalSeconds = 10800L
            ),
            GroupStudyRecord(
                groupID = "group1",
                memberID = "member1",
                nickname = "sze:(",
                yearOfStudy = "JC Year 2",
                date = "2026-11-17",
                studyTimeSeconds = 7200L,
                dailyGoalSeconds = 10800L
            ),
        )
    )

    private val _groupChatEnabled = MutableStateFlow<Map<String, Boolean>>(
        emptyMap()
    )

    // read only:
    val notifications = _notifications.asStateFlow()
    val messages = _messages.asStateFlow()
    val studyRecords = _studyRecords.asStateFlow()
    val groupChatEnabled = _groupChatEnabled.asStateFlow()

    fun clearNotifications() {
        _notifications.value = emptyList()
    }

    fun sendMessage(groupID: String, messageText: String) {
        if (messageText.isBlank()) return

        val newMessage = ChatMessage(
            messageID = UUID.randomUUID().toString(),
            groupID = groupID,
            senderName = "Me",
            message = messageText.trim(),
            timestamp = System.currentTimeMillis(),
            isMine = true
        )

        _messages.value += newMessage
    }

    fun createGroup(group: Group) {
        val currentState = _uiState.value as? GroupUIState.Success ?: return

        if (currentState.isCreatingGroup) return

        _uiState.value = currentState.copy(
            isCreatingGroup = true,
            createGroupError = null
        )

        createGroupJob = viewModelScope.launch {
            val errorMessage = try {
                GroupAPI.createGroup(group)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: SocketTimeoutException) {
                "Creating the group took too long. Please try again."
            } catch (e: IOException) {
                "Couldn't create the group. Check your Internet connection and try again."
            } catch (e: JSONException) {
                "Couldn't prepare the group information. Please try again."
            }

            val latestState = _uiState.value as? GroupUIState.Success ?: return@launch

            if (errorMessage == null) {
                val ownedGroup = group.copy(
                    isOwnedByMe = true,
                    isJoined = true
                )

                _uiState.value = latestState.copy(
                    groups = latestState.groups + ownedGroup,
                    isCreatingGroup = false,
                    createGroupError = null
                )
            } else {
                _uiState.value = latestState.copy(
                    isCreatingGroup = false,
                    createGroupError = errorMessage
                )
            }
        }
    }

    fun cancelCreateGroup() {
        // cancels coroutine and resets creation status while keeping group lists
        createGroupJob?.cancel()
        createGroupJob = null

        val currentState =
            _uiState.value as? GroupUIState.Success ?: return

        _uiState.value = currentState.copy(
            isCreatingGroup = false,
            createGroupError = null
        )
    }

    fun joinGroup(group: Group): Boolean {
        val currentState = _uiState.value as? GroupUIState.Success ?: return false

        if (currentState.groups.any { it.groupID == group.groupID} ) {
            return false
        }

        val discoverGroup = currentState.discoverGroups.firstOrNull {
            it.groupID == group.groupID
        } ?: return false

        if (discoverGroup.memberCount >= discoverGroup.capacity) {
            return false
        }

        val joinedGroup = discoverGroup.copy(
            memberCount = discoverGroup.memberCount + 1,
            isJoined = true
        )

        _uiState.value = currentState.copy(
            groups = currentState.groups + joinedGroup,
            discoverGroups = currentState.discoverGroups.filterNot {
                it.groupID == joinedGroup.groupID
            }
        )

        return true
    }

    fun updateGroup(updatedGroup: Group) {
        val currentState = _uiState.value as? GroupUIState.Success ?: return

        _uiState.value = currentState.copy(
            groups = currentState.groups.map { group ->
                if (group.groupID == updatedGroup.groupID) {
                    updatedGroup
                } else {
                    group
                }
            },
            discoverGroups = currentState.discoverGroups.map { group ->
                if (group.groupID == updatedGroup.groupID) {
                    updatedGroup
                } else {
                    group
                }
            }
        )
    }

    fun disbandGroup(groupID: String) {
        val currentState = _uiState.value as? GroupUIState.Success ?: return

        val group = currentState.groups.firstOrNull {
            it.groupID == groupID
        } ?: return

        if (!group.isOwnedByMe) return

        _uiState.value = currentState.copy(
            groups = currentState.groups.filterNot {
                it.groupID == groupID
            },
            discoverGroups = currentState.discoverGroups.filterNot {
                it.groupID == groupID
            }
        )
    }

    fun leaveGroup(groupID: String) {
        val currentState = _uiState.value as? GroupUIState.Success ?: return

        val group = currentState.groups.firstOrNull {
            it.groupID == groupID
        } ?: return

        if (group.isOwnedByMe) return

        val leftGroup = group.copy(
            memberCount = (group.memberCount - 1).coerceAtLeast(0),
            isJoined = false
        )

        _uiState.value = currentState.copy(
            groups = currentState.groups.filterNot {
                it.groupID == groupID
            },
            discoverGroups = currentState.discoverGroups.filterNot {
                it.groupID == groupID
            } + leftGroup
        )
    }

    fun addStudyRecord(studyRecord: GroupStudyRecord) {
        _studyRecords.value += studyRecord
    }

    fun updateGroupChatEnabled(groupID: String, enabled: Boolean) {
        _groupChatEnabled.value += (groupID to enabled)
    }
}