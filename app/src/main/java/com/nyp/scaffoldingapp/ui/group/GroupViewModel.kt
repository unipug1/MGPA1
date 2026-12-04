package com.nyp.scaffoldingapp.ui.group

import com.nyp.scaffoldingapp.data.groups.IncorrectGroupPasswordException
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
import com.nyp.scaffoldingapp.data.groups.GroupMemberStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import org.json.JSONException
import java.io.IOException
import java.net.SocketTimeoutException
import java.time.LocalDate
import com.nyp.scaffoldingapp.utils.getPeriodStart
import com.nyp.scaffoldingapp.utils.getPeriodEnd
import com.nyp.scaffoldingapp.data.groups.GroupNotificationPreferences

class GroupViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<GroupUIState>(GroupUIState.Loading)
    val uiState = _uiState.asStateFlow() // read only

    private var fetchGroupsJob: Job? = null
    private var createGroupJob: Job? = null
    private var joinGroupJob: Job? = null
    private var sendMessageJob: Job? = null
    private var kickMemberJob: Job? = null
    private var nudgeMemberJob: Job? = null

    fun fetchGroups() {
        if (_uiState.value is GroupUIState.Success) return
        fetchGroupsJob?.cancel()

        fetchGroupsJob = viewModelScope.launch {
            _uiState.value = GroupUIState.Loading

            try {
                val data = GroupAPI.fetchGroups()
                currentCoroutineContext().ensureActive()
                _notifications.value = data.notifications
                _messages.value = data.messages
                _studyRecords.value = data.studyRecords
                _memberStatuses.value = data.memberStatuses

                _uiState.value = GroupUIState.Success(
                    groups = data.groups.filter { it.isJoined },
                    discoverGroups = data.groups.filter { !it.isJoined }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: SocketTimeoutException) {
                currentCoroutineContext().ensureActive()
                _uiState.value = GroupUIState.Error(
                    "Loading groups took too long. Please try again."
                )
            } catch (e: IOException) {
                currentCoroutineContext().ensureActive()
                _uiState.value = GroupUIState.Error(
                    "Could not load groups. Check your Internet connection and try again."
                )
            } catch (e: JSONException) {
                currentCoroutineContext().ensureActive()
                _uiState.value = GroupUIState.Error(
                    "The group information couldn't be read. Please try again."
                )
            }
        }
    }

    fun cancelFetchGroups() {
        fetchGroupsJob?.cancel()
        fetchGroupsJob = null
    }

    fun requestJoinGroup(
        group: Group,
        password: String = "",
        currentUserID: String,
        currentUserName: String,
        userYearOfStudy: String
    ) {
        // prevent duplicate join req & validate group availability,
        // capacity & password before submitting request
        val currentState = _uiState.value as? GroupUIState.Success ?: return

        if (currentState.joiningGroupID != null) return
        if (currentState.groups.any { it.groupID == group.groupID }) return

        val discoverGroup = currentState.discoverGroups.firstOrNull {
            it.groupID == group.groupID
        } ?: return

        if (discoverGroup.memberCount >= discoverGroup.capacity) {
            _uiState.value = currentState.copy(
                joinGroupError = "This group is full."
            )
            return
        }

        if (discoverGroup.joinMethod == "Join with password") {
            if (discoverGroup.password.isBlank()) {
                _uiState.value = currentState.copy(
                    joinGroupError = "Group password is unavailable."
                )
                return
            }
            if (password != discoverGroup.password) {
                _uiState.value = currentState.copy(
                    joinGroupError = "Incorrect password, please try again."
                )
                return
            }
        }

        _uiState.value = currentState.copy(
            joiningGroupID = group.groupID,
            joinGroupError = null
        )

        joinGroupJob = viewModelScope.launch {
            val errorMessage = try {
                GroupAPI.joinGroup(group.groupID, password)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: IncorrectGroupPasswordException) {
                "Incorrect password. Please try again."
            } catch (e: SocketTimeoutException) {
                "Joining the group took too long. Please try again."
            } catch (e: IOException) {
                "Could not join the group. Check your Internet connection and try again."
            } catch (e: JSONException) {
                "Could not prepare the join request. Please try again."
            }
            currentCoroutineContext().ensureActive()
            // retrieve latest UI state after request
            // to avoid overwriting changes made while waiting for response
            val latestState = _uiState.value as? GroupUIState.Success

            if (latestState != null) {
                if (errorMessage != null) {
                    _uiState.value = latestState.copy(
                        joiningGroupID = null,
                        joinGroupError = errorMessage
                    )
                } else {
                    val latestGroup = latestState.discoverGroups.firstOrNull {
                        it.groupID == group.groupID
                    }

                    if (latestGroup == null) {
                        _uiState.value = latestState.copy(
                            joiningGroupID = null,
                            joinGroupError = "This group is no longer available."
                        )
                    } else {
                        val joinedGroup = latestGroup.copy(
                            memberCount = latestGroup.memberCount + 1,
                            isJoined = true
                        )
                        initialiseMemberStudyRecord(
                            group = joinedGroup,
                            memberID = currentUserID,
                            nickname = currentUserName,
                            yearOfStudy = userYearOfStudy
                        )
                        _uiState.value = latestState.copy(
                            groups = latestState.groups + joinedGroup,
                            discoverGroups = latestState.discoverGroups.filterNot {
                                it.groupID == group.groupID
                            },
                            joiningGroupID = null,
                            joinGroupError = null
                        )
                    }
                }
            }
        }
    }

    fun cancelJoinGroup() {
        joinGroupJob?.cancel()
        joinGroupJob = null

        val currentState = _uiState.value as? GroupUIState.Success ?: return

        _uiState.value = currentState.copy(
            joiningGroupID = null,
            joinGroupError = null
        )
    }

    fun kickMember(groupID: String, memberID: String, currentUserID: String) {
        val state = _uiState.value as? GroupUIState.Success ?: return

        if (state.kickingMemberID != null) return

        val group = state.groups.firstOrNull {
            it.groupID == groupID
        } ?: return

        if (!group.isOwnedByMe) return
        if (memberID == currentUserID) return
        if (memberID == group.ownerID) return

        val memberExists = _studyRecords.value.any {
            it.groupID == groupID && it.memberID == memberID
        }
        if (!memberExists) return

        _uiState.value = state.copy(
            kickingMemberID = memberID,
            kickError = null,
            kickFeedback = null
        )

        kickMemberJob = viewModelScope.launch {
            try {
                GroupAPI.kickMember(groupID, memberID)
                currentCoroutineContext().ensureActive()

                val latest = _uiState.value as? GroupUIState.Success

                if (latest != null) {
                    // remove member's study records
                    _studyRecords.value = _studyRecords.value.filterNot {
                        it.groupID == groupID && it.memberID == memberID
                    }
                    // remove member's studying status
                    _memberStatuses.value = _memberStatuses.value.filterNot {
                        it.groupID == groupID && it.memberID == memberID
                    }
                    // update group member count
                    val updatedGroups = latest.groups.map { group ->
                        if (group.groupID == groupID) {
                            group.copy(
                                memberCount = (group.memberCount - 1).coerceAtLeast(0)
                            )
                        } else {
                            group
                        }
                    }

                    _uiState.value = latest.copy(
                        groups = updatedGroups,
                        kickingMemberID = null,
                        kickFeedback = "Member removed successfully"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                currentCoroutineContext().ensureActive()

                val message = if (e is SocketTimeoutException) {
                    "The request took too long. Please try again."
                } else {
                    "Could not submit the request. Check your connection and try again."
                }

                val latest = _uiState.value as? GroupUIState.Success

                if (latest != null) {
                    _uiState.value = latest.copy(
                        kickingMemberID = null,
                        kickError = message
                    )
                }
            }
        }
    }

    fun cancelKickMember() {
        kickMemberJob?.cancel()
        kickMemberJob = null

        val state = _uiState.value as? GroupUIState.Success ?: return

        _uiState.value = state.copy(
            kickingMemberID = null,
            kickError = null,
            kickFeedback = null
        )
    }

    private val _notifications = MutableStateFlow<List<GroupNotification>>(emptyList())

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())

    private val _studyRecords = MutableStateFlow<List<GroupStudyRecord>>(emptyList())

    private val _groupChatEnabled = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    private val _memberStatuses = MutableStateFlow<List<GroupMemberStatus>>(emptyList())

    private val _groupNicknames = MutableStateFlow<Map<String, String>>(emptyMap())
    private val _notificationPreferencesByGroup = MutableStateFlow<Map<String, GroupNotificationPreferences>>(emptyMap())

    val notifications = _notifications.asStateFlow() // read only
    val messages = _messages.asStateFlow() // read only
    val studyRecords = _studyRecords.asStateFlow() // read only
    val groupChatEnabled = _groupChatEnabled.asStateFlow() // read only
    val memberStatuses = _memberStatuses.asStateFlow() // read only
    val groupNicknames = _groupNicknames.asStateFlow() // read only
    val notificationPreferencesByGroup = _notificationPreferencesByGroup.asStateFlow() // read only

    fun clearNotifications() {
        _notifications.value = emptyList()
    }

    fun sendMessage(groupID: String, messageText: String) {
        val currentState = _uiState.value as? GroupUIState.Success ?: return

        if (messageText.isBlank()) return
        if (currentState.sendingMessageGroupID != null) return
        if (currentState.groups.none { it.groupID == groupID }) return
        if (_groupChatEnabled.value[groupID] == false) return

        val newMessage = ChatMessage(
            messageID = UUID.randomUUID().toString(),
            groupID = groupID,
            senderName = "Me",
            message = messageText.trim(),
            timestamp = System.currentTimeMillis(),
            isMine = true
        )

        _uiState.value = currentState.copy(
            sendingMessageGroupID = groupID,
            sendMessageError = null
        )

        sendMessageJob = viewModelScope.launch {
            val errorMessage = try {
                GroupAPI.sendMessage(groupID, newMessage.message)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: SocketTimeoutException) {
                "Sending took too long. Please try again."
            } catch (e: IOException) {
                "Could not send the message. Check your connection and try again."
            } catch (e: JSONException) {
                "Could not prepare the message. Please try again."
            }

            currentCoroutineContext().ensureActive()

            val latestState = _uiState.value as? GroupUIState.Success

            if (latestState != null) {
                if (errorMessage == null) {
                    _messages.value += newMessage
                }
                _uiState.value = latestState.copy(
                    sendingMessageGroupID = null,
                    sendMessageError = errorMessage,
                    lastSentMessageID = if (errorMessage == null) {
                        newMessage.messageID
                    } else {
                        latestState.lastSentMessageID
                    }
                )
            }
        }
    }

    fun cancelSendMessage() {
        sendMessageJob?.cancel()
        sendMessageJob = null

        val currentState = _uiState.value as? GroupUIState.Success ?: return

        _uiState.value = currentState.copy(
            sendingMessageGroupID = null,
            sendMessageError = null
        )
    }

    fun createGroup(
        group: Group,
        currentUserID: String,
        currentUserName: String,
        userYearOfStudy: String
    ) {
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
                "Could not create the group. Check your Internet connection and try again."
            } catch (e: JSONException) {
                "Could not prepare the group information. Please try again."
            }
            currentCoroutineContext().ensureActive()
            val latestState = _uiState.value as? GroupUIState.Success

            if (latestState != null) {
                if (errorMessage == null) {
                    val ownedGroup = group.copy(
                        isOwnedByMe = true,
                        isJoined = true
                    )
                    initialiseMemberStudyRecord(
                        group = ownedGroup,
                        memberID = currentUserID,
                        nickname = currentUserName,
                        yearOfStudy = userYearOfStudy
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
    }

    fun cancelCreateGroup() {
        // cancels coroutine and resets creation status while keeping group lists
        createGroupJob?.cancel()
        createGroupJob = null

        val currentState = _uiState.value as? GroupUIState.Success ?: return

        _uiState.value = currentState.copy(
            isCreatingGroup = false,
            createGroupError = null
        )
    }
    fun updateGroup(updatedGroup: Group) {
        val state = _uiState.value as? GroupUIState.Success ?: return

        val original = state.groups.firstOrNull {
            it.groupID == updatedGroup.groupID
        } ?: return

        if (!original.isOwnedByMe) return
        if (updatedGroup.groupName.isBlank()) return
        if (updatedGroup.capacity < original.memberCount) return
        if (updatedGroup.dailyGoalTime < 0L) return

        val validatedGroup = updatedGroup.copy(
            groupName = updatedGroup.groupName.trim(),
            description = updatedGroup.description.trim(),
            memberCount = original.memberCount,
            ownerName = original.ownerName,
            isOwnedByMe = original.isOwnedByMe,
            isJoined = original.isJoined
        )

        _uiState.value = state.copy(
            groups = state.groups.map {
                if (it.groupID == validatedGroup.groupID) {
                    validatedGroup
                } else {
                    it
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
        _messages.value = _messages.value.filterNot {
            it.groupID == groupID
        }

        _notifications.value = _notifications.value.filterNot {
            it.groupID == groupID
        }

        _studyRecords.value = _studyRecords.value.filterNot {
            it.groupID == groupID
        }

        _memberStatuses.value = _memberStatuses.value.filterNot {
            it.groupID == groupID
        }

        _groupChatEnabled.value -= groupID
    }

    fun leaveGroup(groupID: String, currentUserID: String) {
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

        // remove leaving member's study records
        _studyRecords.value = _studyRecords.value.filterNot {
            it.groupID == groupID && it.memberID == currentUserID
        }

        // remove leaving member's studying status
        _memberStatuses.value = _memberStatuses.value.filterNot {
            it.groupID == groupID && it.memberID == currentUserID
        }
    }

    fun updateGroupChatEnabled(groupID: String, enabled: Boolean) {
        _groupChatEnabled.value += (groupID to enabled)
    }

    fun nudgeMember(groupID: String, memberID: String, currentUserID: String) {
        val state = _uiState.value as? GroupUIState.Success ?: return

        if (state.nudgingMemberID != null) return
        if (memberID == currentUserID) return

        val groupExists = state.groups.any {
            it.groupID == groupID
        }

        val memberExists = _studyRecords.value.any {
            it.groupID == groupID && it.memberID == memberID
        }

        if (!groupExists || !memberExists) return

        _uiState.value = state.copy(
            nudgingMemberID = memberID,
            nudgeError = null,
            nudgeFeedback = null
        )

        nudgeMemberJob = viewModelScope.launch {
            val errorMessage = try {
                GroupAPI.nudgeMember(groupID, memberID)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: SocketTimeoutException) {
                "The nudge request took too long. Please try again."
            } catch (e: IOException) {
                "Could not submit the nudge. Check your connection."
            } catch (e: JSONException) {
                "Could not prepare the nudge request."
            }

            currentCoroutineContext().ensureActive()

            val latest = _uiState.value as? GroupUIState.Success

            if (latest != null) {
                _uiState.value = latest.copy(
                    nudgingMemberID = null,
                    nudgeError = errorMessage,
                    nudgeFeedback = if (errorMessage == null) {
                        "Nudge sent."
                    } else {
                        null
                    }
                )
            }
        }
    }

    fun clearNudgeFeedback() {
        val state = _uiState.value as? GroupUIState.Success ?: return

        _uiState.value = state.copy(
            nudgeError = null,
            nudgeFeedback = null
        )
    }

    fun cancelNudgeMember() {
        nudgeMemberJob?.cancel()
        nudgeMemberJob = null

        val state = _uiState.value as? GroupUIState.Success ?: return

        _uiState.value = state.copy(
            nudgingMemberID = null,
            nudgeError = null,
            nudgeFeedback = null
        )
    }

    fun updateNickname(groupID: String, currentUserID: String, nickname: String) {
        val state = _uiState.value as? GroupUIState.Success ?: return
        val trimmed = nickname.trim()

        if (trimmed.isBlank()) return

        val group = state.groups.firstOrNull {
            it.groupID == groupID
        } ?: return

        _groupNicknames.value += (groupID to trimmed)

        _studyRecords.value = _studyRecords.value.map { record ->
            if (record.groupID == groupID && record.memberID == currentUserID) {
                record.copy(nickname = trimmed)
            } else {
                record
            }
        }

        // update displayed owner name if current user owns group
        if (group.isOwnedByMe) {
            _uiState.value = state.copy(groups = state.groups.map {
                if (it.groupID == groupID) {
                    it.copy(ownerName = trimmed)
                } else {
                    it
                }
            })
        }
    }

    fun combineStudyRecords(
        groups: List<Group>,
        apiStudyRecords: List<GroupStudyRecord>,
        groupNicknames: Map<String, String>,
        localStudyTimeByDate: Map<String, Long>,
        currentUserID: String,
        currentUserName: String,
        userYearOfStudy: String
    ): List<GroupStudyRecord> {

        val updatedApiRecords = apiStudyRecords.map { record ->
            if (record.memberID == currentUserID) {
                record.copy(
                    nickname = groupNicknames[record.groupID] ?: record.nickname,
                    yearOfStudy = userYearOfStudy
                )
            } else {
                record
            }
        }

        // flatmap: produce single flattened list
        val localRecords = groups.flatMap { group ->
            val existingRecord = apiStudyRecords.firstOrNull {
                it.groupID == group.groupID && it.memberID == currentUserID
            }

            localStudyTimeByDate.map { (date, seconds) ->
                GroupStudyRecord(
                    groupID = group.groupID,
                    memberID = currentUserID,

                    nickname = groupNicknames[group.groupID]
                        ?: existingRecord?.nickname
                        ?: currentUserName,

                    yearOfStudy = userYearOfStudy,
                    date = date,
                    studyTimeSeconds = seconds,
                    dailyGoalSeconds = group.dailyGoalTime
                )
            }
        }

        return updatedApiRecords + localRecords
    }

    fun calculateGroupRankings(
        studyRecords: List<GroupStudyRecord>,
        groupID: String,
        selectedDate: String,
        selectedPeriod: String
    ): List<GroupStudyRecord> {

        val date = LocalDate.parse(selectedDate)
        val periodStart = getPeriodStart(date, selectedPeriod)
        val periodEnd = getPeriodEnd(date, selectedPeriod)

        val filteredRecords = studyRecords.filter { record ->
            val recordDate = LocalDate.parse(record.date)

            record.groupID == groupID &&
                    !recordDate.isBefore(periodStart) &&
                    !recordDate.isAfter(periodEnd)
        }

        return filteredRecords.groupBy { it.memberID }.map { (_, records) ->
                val member = records.first()
                member.copy(
                    studyTimeSeconds = records.sumOf {
                        it.studyTimeSeconds
                    }
                )
            }
            .sortedByDescending { it.studyTimeSeconds }
    }

    fun getGroupMembers(
        studyRecords: List<GroupStudyRecord>,
        groupID: String
    ): List<GroupStudyRecord> {
        // retrieve 1 record per member using latest study record
        // then sort members alphabetically by nickname
        return studyRecords
            .filter { it.groupID == groupID }
            .groupBy { it.memberID }
            .values
            .mapNotNull { records ->
                records.maxByOrNull { it.date }
            }
            .sortedBy { it.nickname.lowercase() }
    }

    fun getDailyMemberStudyTimes(
        studyRecords: List<GroupStudyRecord>,
        groupID: String,
        date: String
    ): Map<String, Long> {

        return studyRecords
            .filter {
                it.groupID == groupID && it.date == date
            }
            .groupBy { it.memberID }
            .mapValues { (_, records) ->
                records.sumOf { it.studyTimeSeconds }
            }
    }

    fun updateNotificationPreferences(groupID: String, preferences: GroupNotificationPreferences) {
        _notificationPreferencesByGroup.value += (groupID to preferences)
    }

    // initialise study record for member who has not studied yet
    private fun initialiseMemberStudyRecord(
        group: Group,
        memberID: String,
        nickname: String,
        yearOfStudy: String
    ) {
        val recordExists = _studyRecords.value.any {
            it.groupID == group.groupID && it.memberID == memberID
        }

        if (recordExists) return

        val newRecord = GroupStudyRecord(
            groupID = group.groupID,
            memberID = memberID,
            nickname = nickname,
            yearOfStudy = yearOfStudy,
            date = LocalDate.now().toString(),
            studyTimeSeconds = 0L,
            dailyGoalSeconds = group.dailyGoalTime
        )

        _studyRecords.value += newRecord
    }
}