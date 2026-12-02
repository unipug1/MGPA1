package com.nyp.scaffoldingapp.ui.group
import com.nyp.scaffoldingapp.data.groups.Group

sealed interface GroupUIState {

    object Loading : GroupUIState

    data class Success(
        val groups: List<Group>,
        val discoverGroups: List<Group>,
        val isCreatingGroup: Boolean = false,
        val createGroupError: String? = null,
        val joiningGroupID: String? = null,
        val joinGroupError: String? = null,
        val sendingMessageGroupID: String? = null,
        val sendMessageError: String? = null,
        val lastSentMessageID: String? = null,
        val kickingMemberID: String? = null,
        val kickError: String? = null,
        val kickFeedback: String? = null,

        val nudgingMemberID: String? = null,
        val nudgeError: String? = null,
        val nudgeFeedback: String? = null
    ) : GroupUIState

    data class Error(val message: String) : GroupUIState
}