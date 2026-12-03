package com.nyp.scaffoldingapp.ui.calendar


import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalTime
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.DayOfWeek

import kotlin.collections.listOf

import com.nyp.scaffoldingapp.ui.calendar.Event
import com.nyp.scaffoldingapp.ui.calendar.EventViewModel
import com.nyp.scaffoldingapp.ui.calendar.SortEvents
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import com.nyp.scaffoldingapp.ui.todo.Routine
import com.nyp.scaffoldingapp.ui.todo.TimeFormat
import com.nyp.scaffoldingapp.ui.todo.DateRangeString
import com.nyp.scaffoldingapp.ui.todo.GetIntStrPair
import com.nyp.scaffoldingapp.ui.todo.RoutineDialog
import com.nyp.scaffoldingapp.ui.todo.RoutineType
import com.nyp.scaffoldingapp.ui.todo.StringObjPair
import com.nyp.scaffoldingapp.ui.todo.WheelPicker
import kotlin.math.absoluteValue
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween

@Composable
fun CalendarDateCell(date: LocalDate, events :List<Event>, onClick : (LocalDate)->Unit){
    Button(onClick = {onClick(date)}, colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent), modifier = Modifier.padding(5.dp), shape = RoundedCornerShape(15.dp), contentPadding = PaddingValues(2.dp)){
        LazyColumn(Modifier.fillMaxHeight(), userScrollEnabled = true){
            item(){
                Box(Modifier.clip(shape = CircleShape).background(color = if (date.dayOfMonth == LocalDate.now().dayOfMonth) Color.White else Color.Transparent)) {
                    Text(date.dayOfMonth.toString(), color = Color.Black)
                }
            }

            items(events){ event->
                Box(Modifier.fillMaxWidth().background(Color.LightGray).clip(RoundedCornerShape(5.dp))){
                    Text(event.name, color = Color.Black)
                }
                Spacer(Modifier.height(3.dp))
            }
        }
    }
}

@Composable
fun CalendarEventDisplay(
    month: YearMonth,
    viewModel : EventViewModel,
    onSelect : (LocalDate)->Unit
){
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    when (val currentState = uiState) {
        is CalendarUIState.Loading -> {
            CircularProgressIndicator()
            return
        }

        is CalendarUIState.Error -> {
            Column {
                Text(currentState.message)

                Button(onClick = {
                    currentState.retryFunction()
                }) {
                    Text("Retry")
                }
            }
            return
        }

        is CalendarUIState.Success -> Unit
    }


    var numWeeks = month.lengthOfMonth() / 7
    var dayNum = 0

    val offset = month.atDay(1).dayOfWeek
    val totalDays = month.lengthOfMonth()
    val events = (uiState as? CalendarUIState.Success)
        ?.event?.events ?: emptyList()

    val dayEvents = remember(month, events){
        val returnEvents = HashMap<LocalDate, MutableList<Event>>()
        returnEvents.clear()


        if (month.atDay(1).dayOfWeek != DayOfWeek.MONDAY)
            numWeeks += 2

        for (day in 1..month.lengthOfMonth()) {
            val date = month.atDay(day)
            events.forEach { event ->
                if (event.OnDay(date)) {
                    returnEvents.getOrPut(date) {
                        mutableListOf()
                    }.add(event)
                }
            }
        }
        returnEvents
    }
    Column() {
        Row(Modifier.fillMaxWidth()) {
            for (day in DayOfWeek.entries) {
                Text(text = day.name[0].toString(), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            }
        }
        for (week in 1..numWeeks) {
            Row(Modifier.fillMaxWidth().weight(1f)) {
                for (day in DayOfWeek.entries) {
                    val dayNum = (week - 1) * 7 + day.value - offset.value + 1


                    if (dayNum in 1..totalDays) {
                        val date = month.atDay(dayNum)
                        Box(Modifier.weight(1f)) {
                            Column() {
                                HorizontalDivider(Modifier.fillMaxWidth())
                                CalendarDateCell(
                                    date,
                                    dayEvents[date]?.toList() ?: listOf(),
                                    { onSelect(it) })
                            }
                        }
                    }
                    else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

}





fun DateRangeStrPair(startDate : LocalDate, endDate : LocalDate, format : String = "EEE, MM-dd-yyyy") : MutableList<StringObjPair<LocalDate>>{
    val dateList = mutableListOf<StringObjPair<LocalDate>>()
    var currentDate = startDate
    while (!currentDate.isAfter(endDate)){
        val formattedStr = TimeFormat(currentDate.atTime(0, 0), format)
        dateList.add(StringObjPair(formattedStr, currentDate))
        currentDate = currentDate.plusDays(1)
    }
    return dateList
}

@Composable
fun TimeWheel(maxDayDiff : Int, date: LocalDate, onDismiss: () -> Unit, onConfirm: (LocalDateTime) -> Unit, currDay : LocalDate){
    val dates =  DateRangeStrPair(date.minusDays(maxDayDiff.toLong()), date.plusDays(maxDayDiff.toLong()))

    val hours = GetIntStrPair(0, 23)
    val minutes = GetIntStrPair(0, 59)

    var dateTimeSelected by remember { mutableStateOf(currDay.atTime(0, 0)) }

    Dialog(
        onDismissRequest = { onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.4f),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column() {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    WheelPicker(
                        dates, onSelect = { date, index ->
                            dateTimeSelected.withDayOfYear(date.dayOfYear)
                        },
                        onPressed = { date, index ->
                            dateTimeSelected.withDayOfYear(date.dayOfYear)
                        },
                        itemSize = Size(200f, 40f),
                        initialObj = dateTimeSelected.toLocalDate()
                    )
                    WheelPicker(
                        hours, onSelect = { time, index ->
                            dateTimeSelected.withHour(time)
                        },
                        onPressed = { time, index ->
                            dateTimeSelected.withHour(time)
                        },
                        itemSize = Size(70f, 40f),
                        initialObj = dateTimeSelected.hour
                    )
                    WheelPicker(
                        minutes, onSelect = { time, index ->
                            dateTimeSelected.withMinute(time)
                        },
                        onPressed = { time, index ->
                            dateTimeSelected.withMinute(time)
                        },
                        itemSize = Size(70f, 40f),
                        initialObj = dateTimeSelected.minute
                    )
                }
                Spacer(Modifier.height(15.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.weight(1f))
                    Button(onClick = {
                        onConfirm(dateTimeSelected)
                        onDismiss()
                    }) {
                        Text("Confirm")
                    }

                    Button(onClick = {
                        onDismiss()
                    }) {
                        Text("Cancel")
                    }

                }
            }
        }
    }
}

@Composable
fun EditEventDialog(event : Event? = null, date: LocalDate, onDismiss: ()->Unit,
                    onConfirm: (Event)->Unit){


    var routine by remember { mutableStateOf(event?.routine?:Routine()) }
    var name by remember { mutableStateOf(event?.name?:"") }
    var allDay by remember { mutableStateOf(event?.wholeDay?:false) }

    var displayStartTimeWheel by remember { mutableStateOf(false) }
    var displayEndTimeWheel by remember { mutableStateOf(false) }
    var displayRoutineSelector by remember { mutableStateOf(false) }

    var startTime by remember { mutableStateOf(event?.let{it.routine.startDate.atTime(it.startTime)}?: date.atTime(0,0)) }
    var endTime by remember { mutableStateOf(event?.let{it.routine.endDate?.atTime(it.endTime)}?:date.atTime(0,0)) }

    BackHandler(
        enabled = displayStartTimeWheel ||
                displayEndTimeWheel ||
                displayRoutineSelector
    ) {
        when {
            displayStartTimeWheel -> displayStartTimeWheel = false
            displayEndTimeWheel -> displayEndTimeWheel = false
            displayRoutineSelector -> displayRoutineSelector = false
        }
    }

    Dialog(
        onDismissRequest = { onDismiss() }
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.6f),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFAEAEBD))
        ) {
            if (displayStartTimeWheel)
                TimeWheel(
                    365,
                    date,
                    { displayStartTimeWheel = false },
                    { startTime = it },
                    date)
            if (displayEndTimeWheel)
                TimeWheel(
                    365,
                    date,
                    { displayEndTimeWheel = false },
                    { endTime = it },
                    date)

            if (displayRoutineSelector)
                RoutineDialog({routine = it}, {displayRoutineSelector = false}, {routine = Routine()}, routine)
            val nameError = if (name.isBlank()) {
                "Event title is required"
            } else {
                null
            }
            Scaffold(
                topBar = {
                    val confirmColor = if (name != "") Color.Unspecified else Color.Gray

                    Row(verticalAlignment = Alignment.CenterVertically){
                        IconButton(
                            onClick = {
                                if (name != "") {
                                    onDismiss()
                                }
                            }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                tint = Color.Black,
                                contentDescription = "Cancel"
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text("New Event")
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = {
                                if (name != "") {
                                    onDismiss()
                                    onConfirm(
                                        Event(
                                            name = name, wholeDay = allDay,
                                            startTime = startTime.toLocalTime(),
                                            endTime = endTime.toLocalTime(),
                                            routine = Routine(
                                                startDate = startTime.toLocalDate(),
                                                endDate = endTime.toLocalDate()
                                            )
                                        )
                                    )
                                }
                            },
                            enabled = nameError == null) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                tint = confirmColor,
                                contentDescription = "Confirm",

                            )
                        }
                    }
                }
            ) { paddingValues ->

                Column(
                    Modifier.fillMaxWidth()
                        .padding(start = 15.dp, end = 15.dp)
                        .padding(paddingValues),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Title") },
                        singleLine = true,
                        isError = nameError != null,
                        supportingText = { nameError?.let { Text(it) }
                        }
                    )
                    Spacer(Modifier.height(20.dp))
                    HorizontalDivider(Modifier.fillMaxWidth(0.95f))
                    Spacer(Modifier.height(20.dp))
                    Box(Modifier.fillMaxWidth().background(Color.White).padding(top = 15.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(Modifier.padding(start = 15.dp, end = 15.dp).height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("All day")
                                Spacer(Modifier.weight(1f))
                                Switch(
                                    checked = allDay,
                                    onCheckedChange = { allDay = it })
                            }
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(Modifier.fillMaxWidth(0.95f))
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { displayStartTimeWheel = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.Black)
                            ) {
                                Text("Start")
                                Spacer(Modifier.weight(1f))
                                if (allDay)
                                    Text(
                                        TimeFormat(
                                            startTime.withHour(0).withMinute(0),
                                            "EEE, MM/dd HH-mm"
                                        )
                                    )
                                else
                                    Text(TimeFormat(startTime, "EEE, MM/dd HH-mm"))
                            }
                            Spacer(Modifier.height(15.dp))
                            Spacer(Modifier.height(15.dp))
                            Button(onClick = { displayEndTimeWheel = true }, colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.Black)) {
                                Text("End")
                                Spacer(Modifier.weight(1f))
                                if (allDay)
                                    Text(
                                        TimeFormat(
                                            startTime.withHour(0).withMinute(0),
                                            "EEE, MM/dd HH-mm"
                                        )
                                    )
                                else if (endTime.isAfter(startTime))
                                    Text(TimeFormat(endTime, "EEE, MM/dd HH-mm"))
                                else Text(TimeFormat(startTime, "EEE, MM/dd HH-mm"))
                            }
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(Modifier.fillMaxWidth(0.95f))
                            Spacer(Modifier.height(10.dp))
                            Button(onClick = { displayRoutineSelector = true }, colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.Black), modifier = Modifier.fillMaxWidth()) {
                                Text("Repeat")
                                Spacer(Modifier.weight(1f))
                                if (routine.routineType == RoutineType.WEEKLY){
                                    Text("Every ${routine.frequency} weeks")
                                }
                                else if (routine.routineType == RoutineType.DAILY){
                                    Text("Every ${routine.frequency} days")
                                }
                                else{
                                    Text("Not Set")
                                }
                            }
                        }

                    }
                }
            }
        }
    }
}

@Composable
fun EventDetailDialog(event : Event, onDismiss: ()->Unit){
    val startTime = event.routine.startDate.atTime(event.startTime)
    val endTime = event.routine.endDate?.atTime(event.endTime)
    val dateRange = DateRangeString(startTime, endTime, "MMM-dd-yyyy")
    val timeRange = DateRangeString(startTime, endTime, "HH:mm")


    Dialog(
        onDismissRequest = { onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.6f),
            shape = RoundedCornerShape(20.dp)
        ) {
            Scaffold(
                topBar = {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center){
                        Spacer(Modifier.weight(1f))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(event.name, style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.height(10.dp))
                            if (event.startTime.isAfter(LocalTime.now())){
                                Text("In ${ChronoUnit.DAYS.between(LocalDate.now(), event.routine.startDate)} days")
                            }
                            else if (event.endTime.isBefore(LocalTime.now())){
                                Text("${ChronoUnit.DAYS.between(event.routine.endDate, LocalDate.now()).absoluteValue} days ago")
                            }
                        }
                        Spacer(Modifier.weight(1f))
                    }
                },
                bottomBar = {
                    Row(Modifier.fillMaxWidth()) {
                        Spacer(Modifier.weight(1f))
                        Button(onClick = { onDismiss() }) {
                            Text("Close")
                        }
                    }
                }
            ) { paddingValues ->


                Column(Modifier.fillMaxWidth().padding(paddingValues).padding(10.dp).clip(RoundedCornerShape(15.dp)).background(Color.LightGray)) {

                    Text("Date", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(10.dp))
                    Text(dateRange, modifier = Modifier.padding(10.dp))
                    Spacer(Modifier.height(15.dp))
                    HorizontalDivider(Modifier.fillMaxWidth(), color = Color.Black)
                    Spacer(Modifier.height(15.dp))
                    Text("Duration", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(10.dp))

                    Text(timeRange, modifier = Modifier.padding(10.dp))

                }
            }
        }
    }
}

@Composable
fun ViewEventDialog(eventList: List<Event>, onDismiss: () -> Unit, onAddEvent : ()->Unit){
    var selectedEvent by remember { mutableStateOf<Event?>(null) }
    val sortedEvents = SortEvents(eventList)

    BackHandler(enabled = selectedEvent != null) {
        selectedEvent = null
    }

    Dialog(
        onDismissRequest = { onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.6f)
                .padding(30.dp),
            shape = RoundedCornerShape(20.dp)
        ) {
            Scaffold(
                modifier = Modifier.padding(15.dp),
                topBar = {
                    Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        Box(Modifier.fillMaxWidth()) {
                            IconButton(
                                onClick = { onDismiss() }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Back",
                                    tint = Color.Black
                                )
                            }


                            Text(
                                "Events",
                                color = Color.Black,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
            ) { paddingValues ->
                LazyColumn(Modifier.padding(paddingValues).padding(start = 20.dp, end = 20.dp), userScrollEnabled = true) {
                    item(){
                        Row() {
                            Button(
                                onClick = { onAddEvent() },
                                modifier = Modifier
                                    .size(30.dp),
                                shape = RoundedCornerShape(3.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = Color.Black
                                ),
                                border = BorderStroke(color = Color.Black, width = 2.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) { Text(text = "+", fontSize = 24.sp) }
                            Spacer(Modifier.width(10.dp))
                            Text("Add Event");
                        }
                    }
                    sortedEvents.forEach { eventTypes ->
                        val type = eventTypes.first
                        val events = eventTypes.second

                        items(items = events, key = { it.id }) { event ->
                            Button(
                                onClick = { selectedEvent = event },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(15.dp),
                            ) {
                                Text(event.name)
                            }
                        }
                    }
                }
            }
        }

    }
    selectedEvent?.let {
        EventDetailDialog(it, {selectedEvent = null})
        }
}


@OptIn(ExperimentalMaterial3Api::class)
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun CalendarPage(viewModel: EventViewModel, modifier: Modifier, onDismiss: () -> Unit){



    var displayedMonth by remember {mutableStateOf(YearMonth.now())}


    var pickedDate by remember { mutableStateOf("") }
  //  datePickerState.selectedDateMillis?.let{ pickedDate = ConvertMilisToDate(it)}

    var selectViewPopup by remember { mutableStateOf(false) }


    var selectedDate by remember { mutableStateOf<LocalDate>(LocalDate.now()) }

    var addEventsScreen by remember { mutableStateOf(false) }

    var monthDropdown by remember {mutableStateOf(false)}

    val monthOffset = 36

    var monthDirection by remember { mutableIntStateOf(1) }

    val monthList = remember(displayedMonth){
        val months = mutableListOf<StringObjPair<YearMonth>>()
        var currMonth = displayedMonth.minusMonths(monthOffset.toLong())
        for (i in 1..monthOffset * 2){
            currMonth = currMonth.plusMonths(1)
            months.add(StringObjPair(currMonth.toString(), currMonth))
        }
        months

    }
    BackHandler(
    ) {
        when {
            addEventsScreen -> addEventsScreen = false
            selectViewPopup -> selectViewPopup = false
            monthDropdown -> monthDropdown = false
            else -> onDismiss()
        }
    }
   // var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    Scaffold(
        topBar = {
            Row(Modifier.fillMaxWidth()){
                Button(onClick = {monthDropdown = !monthDropdown}, colors = ButtonDefaults.buttonColors(
                    Color.White, contentColor = Color.Black)){
                    Text(displayedMonth.toString(), style = MaterialTheme.typography.headlineMedium)

                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = { displayedMonth = displayedMonth.minusMonths(1)
                        monthDirection = -1}
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = Color.Black
                    )
                }
                IconButton(
                    onClick = { displayedMonth = displayedMonth.plusMonths(1)
                        monthDirection = 1}
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Front",
                        tint = Color.Black
                    )
                }
            }
        },
        bottomBar = {Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
        }}
    ) { paddingValues ->
        Column(Modifier.padding(paddingValues)) {
            if (monthDropdown){

                Popup(properties = PopupProperties()) {
                    Surface(
                        color = Color.White
                    ) {
                        WheelPicker(
                            monthList,
                            { month: YearMonth, index: Int ->
                                displayedMonth = month

                            },
                            { month: YearMonth, index: Int ->
                                displayedMonth = month
                                monthDropdown = false
                            },
                            Size(144f, 64f),
                            initialObj = displayedMonth
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = displayedMonth,
                transitionSpec = {
                    if (monthDirection == 1) {
                        slideInHorizontally(
                            animationSpec = tween(300),
                            initialOffsetX = { it }
                        ) togetherWith slideOutHorizontally(
                            animationSpec = tween(300),
                            targetOffsetX = { -it }
                        )
                    } else {
                        slideInHorizontally(
                            animationSpec = tween(300),
                            initialOffsetX = { -it }
                        ) togetherWith slideOutHorizontally(
                            animationSpec = tween(300),
                            targetOffsetX = { it }
                        )
                    }
                },
                label = "CalendarMonthTransition"
            ) { month ->
                CalendarEventDisplay(month, viewModel) {
                    selectedDate = it
                    pickedDate = TimeFormat(selectedDate.atTime(0,0), "yyyy-MM-dd")
                    selectViewPopup = true
                }
            }
//        DatePicker(
//            state = datePickerState,
//            modifier = Modifier.fillMaxWidth(),
//            title = { Text("Select Date Range") })
            Spacer(Modifier.height(15.dp))
            HorizontalDivider(Modifier.fillMaxWidth())
            Spacer(Modifier.height(15.dp))



        }
    }
    if (selectViewPopup){
        ViewEventDialog(viewModel.GetEvents({it.OnDay(selectedDate)}),
            {selectViewPopup = false}, onAddEvent = {addEventsScreen = true})
    }

    if (addEventsScreen){
        EditEventDialog(onDismiss = {addEventsScreen = false}, onConfirm = {viewModel.AddEvent(it, {viewModel.DeleteEvent(it)})}, date = selectedDate)
    }
}