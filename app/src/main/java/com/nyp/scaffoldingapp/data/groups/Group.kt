package com.nyp.scaffoldingapp.data.groups

data class Group(
    val groupID: String,
    val groupName: String,
    val yearOfStudy: String,
    val memberCount: Int,
    val capacity: Int,
    val ownerName: String,
    val privacyStatus: String,

    // discover group info
    val dailyGoalTime: Long = 0L,
    val totalStudyTime: Long = 0L,
    val description: String = "",
    val creationDate: Long = System.currentTimeMillis(),

    // join method: join now or join with password
    val joinMethod: String = "Join now",
    val password: String = "",
    val isOwnedByMe: Boolean = false,
    val isJoined: Boolean = false,
    val ownerID: String = ""
)

data class GroupNotification(
    val notificationID: String,
    val groupID: String,
    val message: String,
    val date: Long
)

data class ChatMessage(
    val messageID: String,
    val groupID: String,
    val senderName: String,
    val message: String,
    val timestamp: Long,
    val isMine: Boolean
)

data class GroupStudyRecord(
    val groupID: String,
    val memberID: String,
    val nickname: String,
    val yearOfStudy: String,
    val date: String,
    val studyTimeSeconds: Long,
    val dailyGoalSeconds: Long
)

data class GroupNotificationPreferences(
    val groupChat: String = "On",
    val newMember: String = "On"
)

data class GroupData(
    val groups: List<Group>,
    val messages: List<ChatMessage>,
    val notifications: List<GroupNotification>,
    val studyRecords: List<GroupStudyRecord>,
    val memberStatuses: List<GroupMemberStatus>
)

data class GroupMemberStatus(
    val groupID: String,
    val memberID: String,
    val isStudying: Boolean,
    val sessionStartedAtMillis: Long? = null
)