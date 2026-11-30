package com.nyp.scaffoldingapp.ui.group
import com.nyp.scaffoldingapp.data.groups.Group

sealed interface GroupUIState {

    object Loading : GroupUIState

    data class Success(
        val groups: List<Group>,
        val discoverGroups: List<Group>
    ) : GroupUIState

    data class Error(val message: String) : GroupUIState
}