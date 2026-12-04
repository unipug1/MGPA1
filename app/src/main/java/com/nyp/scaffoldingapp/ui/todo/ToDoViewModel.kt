package com.nyp.scaffoldingapp.ui.todo

import java.time.LocalDateTime


import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.LocalDate

import androidx.lifecycle.ViewModel
import com.nyp.scaffoldingapp.data.home.Subject
import com.nyp.scaffoldingapp.ui.home.HomeUIState
import com.nyp.scaffoldingapp.ui.home.HomeViewModel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow


import java.time.DayOfWeek
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.time.temporal.TemporalAdjusters
import kotlin.time.Duration


enum class TaskType{
    DEFAULT,
    TIME_RANGE
}

enum class RoutineType{
    NONE,
    DAILY,
    WEEKLY
}

sealed interface Edit<out T>{
    data object Keep : Edit<Nothing>
    data class Change<T>(val value : T) : Edit<T>
}

fun <T> Edit<T>.ApplyChange(current : T): T {
    return when(this){
        Edit.Keep -> current
        is Edit.Change -> value
    }
}

enum class CompletionProgress{
    NOT_DONE,
    PARTIALLY_DONE,
    DONE
}

class Routine(
    var days: MutableList<DayOfWeek> = mutableListOf(),
    var routineType: RoutineType = RoutineType.NONE,
    var frequency : Int = 1,
    var startDate : LocalDate = LocalDate.now(),
    var endDate : LocalDate? = null
){
    fun OnDay(dateTime : LocalDate): Boolean{
        if (routineType == RoutineType.NONE)
            return true

        endDate?.let{if (dateTime.isAfter(it)) return false}
        if (dateTime.isBefore(startDate)) return false
        if (routineType == RoutineType.WEEKLY) {
            if (dateTime.dayOfWeek !in days && days.isNotEmpty())
                return false
            val monOfRoutineWk = startDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val monOfDate = dateTime.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weeksApart : Int = ChronoUnit.WEEKS.between(monOfRoutineWk, monOfDate).toInt()

            if (weeksApart % frequency != 0)
                return false

            return true
        }
        else if (routineType == RoutineType.DAILY){
            val daysApart : Int = ChronoUnit.DAYS.between(startDate, dateTime).toInt()

            if (daysApart % frequency.coerceAtLeast(1) == 0)
                return true
        }
        return false


    }
}


data class Task(
    val name : String,
    val id: String = UUID.randomUUID().toString(),
    val completionProgress: CompletionProgress = CompletionProgress.NOT_DONE,

    val duration: Duration? = null,
    val time: LocalDateTime? = null,
    val routine : Routine
) {

    fun Edit(name : Edit<String> = Edit.Keep,
             progress : Edit<CompletionProgress> = Edit.Keep,
             time : Edit<LocalDateTime?> = Edit.Keep,
             duration: Edit<Duration?> = Edit.Keep,
             routine: Edit<Routine> = Edit.Keep) : Task = copy(
        name = name.ApplyChange(this.name),
        completionProgress = progress.ApplyChange(this.completionProgress),
        time = time.ApplyChange(this.time),
        duration = duration.ApplyChange(this.duration),
        routine = routine.ApplyChange(this.routine)
    )



}




fun DateTimeFormat(dateTime: LocalDateTime) : String{
    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm", Locale.getDefault())
    return dateTime.format(formatter)
}

fun TimeFormat(time: LocalDateTime, format: String = "yyyy-MM-dd HH-mm") : String{
    val formatter = DateTimeFormatter.ofPattern(format, Locale.getDefault())
    return time.format(formatter)
}



class SubjectViewModel : ViewModel(){



    data class TaskSubj(
        var Task: Task,
        var subject: Subject
    )

    private lateinit var homeViewModel: HomeViewModel

    fun connectHomeViewModel(viewModel: HomeViewModel) {
        homeViewModel = viewModel
    }

    val uiState: StateFlow<HomeUIState>
        get() = homeViewModel.uiState


    fun DeleteTask(task: Task){
        homeViewModel.updateSubjects { subjects ->
            subjects.map { subject ->
                subject.copy(
                    tasks = subject.tasks.filterNot {
                        it.id == task.id
                    }
                )
            }
        }
    }

    fun SetTaskFinished(requirement: (Task)->Boolean, finished: CompletionProgress){
        homeViewModel.updateSubjects { subjects ->
            subjects.map { subject ->
                subject.copy(
                    tasks = subject.tasks.map { task ->
                        if (requirement(task)) {
                            task.copy(
                                completionProgress = finished
                            )
                        } else {
                            task
                        }
                    }
                )
            }
        }
    }

    fun EditTask(task: Task, name : Edit<String> = Edit.Keep,
                 progress : Edit<CompletionProgress> = Edit.Keep,
                 time : Edit<LocalDateTime?> = Edit.Keep,
                 duration: Edit<Duration?> = Edit.Keep,
                 routine: Edit<Routine> = Edit.Keep){
        homeViewModel.updateSubjects { subjects ->
            subjects.map { subject ->
                subject.copy(
                    tasks = subject.tasks.map { currentTask ->
                        if (currentTask.id == task.id) {
                            currentTask.Edit(
                                name = name,
                                time = time,
                                progress = progress,
                                duration = duration,
                                routine = routine
                            )
                        } else {
                            currentTask
                        }
                    }
                )
            }
        }
    }

    fun AddTask(subject: Subject, task: Task){

        if (task.name.isBlank()) return

        homeViewModel.updateSubjects { subjects ->
            subjects.map { currentSubject ->
                if (currentSubject.id == subject.id &&
                    !currentSubject.isArchived
                ) {
                    currentSubject.copy(
                        tasks = currentSubject.tasks + task
                    )
                } else {
                    currentSubject
                }
            }
        }
    }

    fun retrySubjects() {
        homeViewModel.fetchSubjectsFromNetwork()
    }

}

//class EventViewModel :