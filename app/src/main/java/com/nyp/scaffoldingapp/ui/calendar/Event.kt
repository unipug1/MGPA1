package com.nyp.scaffoldingapp.ui.calendar


import android.util.Log
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import java.time.LocalDateTime


import java.time.LocalTime
import java.time.LocalDate

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update


import java.util.UUID

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nyp.scaffoldingapp.ui.todo.Routine
import com.nyp.scaffoldingapp.ui.todo.Subject
import com.nyp.scaffoldingapp.ui.todo.ToDoSubjects
import kotlinx.coroutines.launch

data class Type(
    var name : String = "Default",
    var color: Color = Color.Red,
    val id : String = UUID.randomUUID().toString()
)

data object DefaultType {
    val type = Type()
}

class Event (
    var name : String,
    var wholeDay : Boolean,
    val routine : Routine = Routine(),

    var startTime: LocalTime,
    var endTime: LocalTime,
    var type : Type = DefaultType.type,
    val id : String = UUID.randomUUID().toString()
){
    init {
        routine.endDate?.let {
            if (it.atTime(endTime).isBefore(routine.startDate.atTime(startTime))) {
                routine.endDate = routine.startDate
                endTime = startTime
            }
        }
    }

    fun OnDay(dateTime: LocalDateTime) : Boolean{
        if (!dateTime.toLocalDate().isBefore(routine.startDate) && !dateTime.toLocalDate().isAfter(routine.endDate)){
            if (wholeDay)
                return true
            else {
                if (!dateTime.toLocalTime().isBefore(startTime) && !dateTime.toLocalTime().isAfter(endTime))
                    return true
            }

        }
        return false
    }
    fun OnDay(dateTime: LocalDate) : Boolean{
        return !dateTime.isBefore(routine.startDate) && !dateTime.isAfter(routine.endDate)
    }
}

fun SortEvents(eventList: List<Event>) : MutableList<Pair<Type, MutableList<Event>>>{
    val eventTypes = mutableListOf<Pair<Type, MutableList<Event>>>()
    val events = eventList
    events.forEach{ event->
        for (type in eventTypes){
            if (type.first.id == event.type.id){
                type.second.add(event)
                return@forEach
            }
        }
        eventTypes.add(Pair(event.type, mutableListOf(event)))
    }
    return eventTypes
}

data class EventList(
    val events : MutableList<Event> = mutableListOf<Event>()
)

class EventViewModel : ViewModel(){
    private val _events = MutableStateFlow(EventList())
    val events : StateFlow<EventList> = _events.asStateFlow()

    fun GetEventAPI(){
        viewModelScope.launch {

            try {
                val eventList = EventAPI.GetEvents()
                _events.update { it.copy(events = eventList) }
                Log.e("Events", "import success")
            } catch (e: Exception) {
                Log.e("Events", "load failed", e)
            }
        }
    }

    fun DeleteEvent(event : Event){
        _events.update{ currentState ->
            var eventToDelete: Event? = null
            val updatedEvents = currentState.events.toMutableList()
            for (i in 1..updatedEvents.size)
                if (event.id == updatedEvents[i - 1].id) {
                    eventToDelete = updatedEvents[i - 1]
                }

            eventToDelete?.let{updatedEvents.remove(eventToDelete)}

            EventList(updatedEvents)
        }
    }

    init{
        GetEventAPI()
    }

    fun GetEvents(requirement: (Event)-> Boolean = {true}): MutableList<Event>{
        val events = _events.value.events
        val returnEvents: MutableList<Event> = mutableListOf()
        for (i in 1..events.size){
            val event = events[i - 1]
            if (requirement(event)){
                returnEvents.add(event)
            }
        }
        return returnEvents
    }

    fun AddEvent(event: Event, onFail : ()->Unit){
        _events.update {
            it.copy(events = (it.events + event).toMutableList())
        }
        viewModelScope.launch {
            try {
                EventAPI.CreateEvent(event)
            }
            catch(e: Exception){
                onFail()
            }
        }
    }


}