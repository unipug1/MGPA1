package com.nyp.scaffoldingapp.ui.home

import com.nyp.scaffoldingapp.data.home.Subject
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.remember
import androidx.compose.ui.window.DialogProperties
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import java.text.SimpleDateFormat
import java.util.Date
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.clickable
import com.nyp.scaffoldingapp.ui.group.GroupViewModel
import com.nyp.scaffoldingapp.ui.group.GroupUIState
import com.nyp.scaffoldingapp.data.groups.GroupStudyRecord
import androidx.compose.runtime.LaunchedEffect
import java.time.LocalDate
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.nyp.scaffoldingapp.utils.formatStudyTime
import com.nyp.scaffoldingapp.utils.formatRestTime
import com.nyp.scaffoldingapp.utils.formatFullDuration

@Composable
fun HomePage(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel,
    groupViewModel: GroupViewModel,
    onOpenFlashcards: (() -> Unit)? = null,
    onOpenStatistics: (() -> Unit)? = null,
    onOpenRankings: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    onOpenMusic: (() -> Unit)? = null,
    currentUserID: String,
    currentUserName: String,
    userYearOfStudy: String,
    localStudyTimeByDate: Map<String, Long>
) {
    val uiState by viewModel.uiState.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    // observe lifecycle events to refresh Home when resumed
    // & cancel pending network requests when stopped
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.onHomeResumed()
                }

                Lifecycle.Event.ON_STOP -> {
                    viewModel.cancelSubjectFetch()
                }

                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.cancelSubjectFetch()
        }
    }

    var showEditor by rememberSaveable { mutableStateOf(false) }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var editId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        when (val state = uiState) {
            HomeUIState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            is HomeUIState.Error -> {
                HomeErrorMessage(
                    message = state.message,
                    onRetry = viewModel::fetchSubjectsFromNetwork
                )
            }

            is HomeUIState.Success -> {
                val activeSubject = state.activeSubject

                when {
                    activeSubject != null -> {
                        StudyScreen(
                            state = state,
                            subject = activeSubject,
                            onPause = viewModel::stopForBreak,
                            onOpenFlashcards = onOpenFlashcards,
                            onOpenSettings = onOpenSettings,
                            onOpenMusic = onOpenMusic,
                            groupViewModel = groupViewModel,
                            currentUserID = currentUserID,
                            currentUserName = currentUserName,
                            userYearOfStudy = userYearOfStudy,
                            localStudyTimeByDate = localStudyTimeByDate
                        )
                    }

                    showEditor -> {
                        BackHandler { showEditor = false }

                        EditSubjectsScreen(
                            subjects = state.subjects,
                            onBack = { showEditor = false },
                            onAdd = { showAdd = true },
                            onEdit = { editId = it.id },
                            onDelete = { deleteId = it.id },
                            onArchive = {
                                viewModel.setSubjectArchived(it.id, !it.isArchived)
                            }
                        )
                    }

                    else -> TimerHome(
                        state = state,
                        onStart = viewModel::startTimer,
                        onOpenEditor = { showEditor = true },
                        onOpenFlashcards = onOpenFlashcards,
                        onOpenStatistics = onOpenStatistics,
                        onOpenRankings = onOpenRankings,
                        onOpenSettings = onOpenSettings,
                        onOpenMusic = onOpenMusic,
                        onEdit = { editId = it.id },
                        onDelete = { deleteId = it.id },
                        onArchive = { viewModel.setSubjectArchived(it.id, true) }
                    )
                }

                if (showAdd) {
                    SubjectEditorDialog (
                        onDismiss = { showAdd = false },
                        onSave = { name, color ->
                            viewModel.addSubject(name, color)
                            showAdd = false
                        }
                    )
                }

                state.subjects.firstOrNull { it.id == editId }?.let { subject ->
                    SubjectEditorDialog (
                        initialSubject = subject,
                        onDismiss = { editId = null },
                        onSave = { name, color ->
                            viewModel.updateSubject(subject.id, name, color)
                            editId = null
                        }
                    )
                }

                state.subjects.firstOrNull { it.id == deleteId }?.let { subject ->
                    DeleteSubjectDialog(
                        subject = subject,
                        onDismiss = { deleteId = null },
                        onConfirm = {
                            viewModel.deleteSubject(subject.id)
                            deleteId = null
                        }
                    )
                }

                state.pendingBreakSeconds?.let { seconds ->
                    BreakLogDialog(
                        seconds = seconds,
                        onTagSelected = { tag -> viewModel.dismissBreakLog(tag) },
                        onDismiss = { viewModel.dismissBreakLog() }
                    )
                }
            }
        }
    }
}

@Composable
private fun TimerHome(
    state: HomeUIState.Success,
    onStart: (Subject) -> Unit,
    onOpenEditor: () -> Unit,
    onOpenFlashcards: (() -> Unit)?,
    onOpenStatistics: (() -> Unit)?,
    onOpenRankings: (() -> Unit)?,
    onOpenSettings: (() -> Unit)?,
    onOpenMusic: (() -> Unit)?,
    onEdit: (Subject) -> Unit,
    onDelete: (Subject) -> Unit,
    onArchive: (Subject) -> Unit
) {
    val today = state.todayStudySeconds
    val locale = LocalConfiguration.current.locales[0]
    val dateText = SimpleDateFormat("EEE, M/d", locale).format(Date())

    val studyingSubjects = state.subjects.filterNot { it.isArchived }

    Column(modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()
                .height(56.dp)
            ) {
                Text(
                    dateText,
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.bodyLarge
                )
                MoreFeaturesMenu(
                    onOpenFlashcards = onOpenFlashcards,
                    onOpenStatistics = onOpenStatistics,
                    onOpenRankings = onOpenRankings,
                    onOpenMusic = onOpenMusic,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = formatStudyTime(today),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = formatRestTime(
                    state.currentRestTime + state.currentBreakSeconds
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(18.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Timer",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        HorizontalDivider()

        LazyColumn(modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            if (studyingSubjects.isEmpty()) {
                item {
                    Text(
                        text = "No subjects added. Use Edit subject to add or restore one.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(studyingSubjects, key = { it.id }) { subject ->
                SubjectRow(
                    modifier = Modifier.animateItem(),
                    subject = subject,
                    onPlay = { onStart(subject) },
                    onEdit = { onEdit(subject) },
                    onDelete = { onDelete(subject) },
                    onArchive = { onArchive(subject) },
                )
            }

            item {
                FilledTonalButton(
                    onClick = onOpenEditor,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(
                        text = "Edit subject",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun EditSubjectsScreen(
    subjects: List<Subject>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Subject) -> Unit,
    onDelete: (Subject) -> Unit,
    onArchive: (Subject) -> Unit
) {
    val studying = subjects.filterNot { it.isArchived }
    val archived = subjects.filter { it.isArchived }

    Column(modifier = Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .padding(horizontal = 18.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()
            .height(56.dp)
        ) {
            VectorIconButton(
                imageVector = Icons.Default.ChevronLeft,
                label = "Back",
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart)
            )
            Text(
                "Edit subject",
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.titleMedium
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp)
        ) {
            item {
                Text(
                    "Studying subjects ${studying.size}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            items(items = studying, key = { it.id }) { subject ->
                val isFirst = subject.id == studying.first().id

                Surface(
                    modifier = Modifier.animateItem(),
                    shape = RoundedCornerShape(
                        topStart = if (isFirst) 10.dp else 0.dp,
                        topEnd = if (isFirst) 10.dp else 0.dp
                    ),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    SubjectRow(
                        subject = subject,
                        onEdit = { onEdit(subject) },
                        onDelete = { onDelete(subject) },
                        onArchive = { onArchive(subject) }
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = if (studying.isEmpty()) 10.dp else 0.dp,
                        topEnd = if (studying.isEmpty()) 10.dp else 0.dp,
                        bottomStart = 10.dp,
                        bottomEnd = 10.dp
                    ),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Column {
                        HorizontalDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clickable(onClick = onAdd)
                                .padding(start = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = "Add subject",
                                modifier = Modifier.padding(start = 6.dp),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "Archived ${archived.size}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))
            }

            items(items = archived, key = { it.id }) { subject ->
                val isFirst = subject.id == archived.first().id
                val isLast = subject.id == archived.last().id

                Surface(
                    modifier = Modifier.animateItem(),
                    shape = RoundedCornerShape(
                        topStart = if (isFirst) 10.dp else 0.dp,
                        topEnd = if (isFirst) 10.dp else 0.dp,
                        bottomStart = if (isLast) 10.dp else 0.dp,
                        bottomEnd = if (isLast) 10.dp else 0.dp
                    ),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    SubjectRow(
                        subject = subject,
                        onEdit = { onEdit(subject) },
                        onDelete = { onDelete(subject) },
                        onArchive = { onArchive(subject) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectRow(
    modifier: Modifier = Modifier,
    subject: Subject,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onArchive: () -> Unit,
    onPlay: (() -> Unit)? = null,
    rowHeight: Dp = 64.dp
) {
    var menuOpen by remember { mutableStateOf(false) }
    val color = subjectColor(subject.colorHex)

    Row(modifier = modifier.fillMaxWidth()
        .heightIn(min = rowHeight)
        .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onPlay != null) {
            IconButton(
                onClick = onPlay,
            ) {
                Box(modifier = Modifier.size(30.dp)
                    .background(color, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Start studying ${subject.name}",
                        tint = contrastingColor(color),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else {
            Box(modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(13.dp)
                    .background(color, CircleShape)
                )
            }
        }

        Text(
            subject.name,
            modifier = Modifier.weight(1f)
                .padding(start = 6.dp, end = 8.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge
        )

        if (onPlay != null) {
            Text(
                formatStudyTime(subject.timeSpentSeconds),
                style = MaterialTheme.typography.bodyLarge
            )
        }

        Box {
            VectorIconButton(
                imageVector = Icons.Default.MoreVert,
                label = "Options for ${subject.name}",
                onClick = { menuOpen = true }
            )
            DropdownMenu(expanded = menuOpen,
                onDismissRequest = { menuOpen = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Edit") },
                    onClick = {
                        menuOpen = false
                        onEdit()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete") },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (subject.isArchived) "Restore" else "Archive") },
                    onClick = {
                        menuOpen = false
                        onArchive()
                    }
                )
            }
        }
    }
}

@Composable
private fun VectorIconButton(
    imageVector: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = label
        )
    }
}

@Composable
private fun SubjectEditorDialog(
    initialSubject: Subject? = null,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by rememberSaveable(initialSubject?.id) {
        mutableStateOf(initialSubject?.name.orEmpty())
    }
    var colorHex by rememberSaveable(initialSubject?.id) {
        mutableStateOf(initialSubject?.colorHex ?: "#9E9E9E")
    }
    var showColors by rememberSaveable { mutableStateOf(false) }

    var nameEdited by rememberSaveable(initialSubject?.id) {
        mutableStateOf(false)
    }

    val nameError = if (nameEdited && name.isBlank()) {
        "Enter a subject name."
    } else {
        null
    }

    val canSave = name.isNotBlank()

    val save = {
        if (canSave) {
            onSave(name.trim(), colorHex)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val focusManager = LocalFocusManager.current

        Box(modifier = Modifier.fillMaxSize()
            .padding(top = 24.dp)
        ) {
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxSize(),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())
                    .padding(18.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()
                        .height(48.dp)
                    ) {
                        FilledIconButton(
                            onClick = onDismiss,
                            modifier = Modifier.align(Alignment.CenterStart),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close"
                            )
                        }

                        Text(
                            if (initialSubject == null) {
                                "Subject name"
                            }
                            else {
                                "Edit subject"
                            },
                            modifier = Modifier.align(Alignment.Center),
                            style = MaterialTheme.typography.titleMedium
                        )

                        FilledIconButton(
                            onClick = save,
                            enabled = canSave,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Save subject"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    TextField(
                        value = name,
                        onValueChange = {
                            name = it
                            nameEdited = true
                        },
                        isError = nameError != null,
                        supportingText = if (nameError != null) {
                            { Text(nameError) }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge,
                        placeholder = {
                            Text(
                                text = "e.g. math, English, science, history…",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        },
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Surface(
                        onClick = {
                            focusManager.clearFocus()
                            showColors = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(modifier = Modifier.heightIn(min = 52.dp)
                            .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Subject color",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Box(modifier = Modifier.size(36.dp)
                                .background(subjectColor(colorHex), CircleShape)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showColors) {
        SubjectColorDialog(
            initialColor = colorHex,
            onDismiss = { showColors = false },
            onConfirm = {
                colorHex = it
                showColors = false
            }
        )
    }
}

@Composable
private fun DeleteSubjectDialog(
    subject: Subject,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text("Delete subject", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "Are you sure you want to delete '${subject.name}'?",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Your study time logs won’t be deleted.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("OK", color = MaterialTheme.colorScheme.onSurface)
            }
        }
    )
}

@Composable
private fun StudyScreen(
    state: HomeUIState.Success,
    subject: Subject,
    onPause: () -> Unit,
    onOpenFlashcards: (() -> Unit)?,
    onOpenMusic: (() -> Unit)?,
    onOpenSettings: (() -> Unit)?,
    groupViewModel: GroupViewModel,
    currentUserID: String,
    currentUserName: String,
    userYearOfStudy: String,
    localStudyTimeByDate: Map<String, Long>
) {
    var showGroupView by rememberSaveable(subject.id) {
        mutableStateOf(true)
    }
    val displayGroupView = showGroupView

    LaunchedEffect(groupViewModel) {
        if (groupViewModel.uiState.value is GroupUIState.Loading) {
            groupViewModel.fetchGroups()
        }
    }
    DisposableEffect(groupViewModel) {
        onDispose {
            groupViewModel.cancelFetchGroups()
        }
    }

    val sessionTime = formatStudyTime(state.currentFocusTime)
    val subjectTime = formatStudyTime(
        subject.timeSpentSeconds + state.currentFocusTime
    )
    val todayTime = formatStudyTime(
        state.todayStudySeconds + state.currentSessionTodaySeconds
    )

    BackHandler(onBack = onPause)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 18.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (displayGroupView) {
                Text(
                    text = "${subject.name}  $subjectTime",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            VectorIconButton(
                imageVector = Icons.Default.SwapHoriz,
                label = "Switch study view",
                onClick = { showGroupView = !showGroupView }
            )

            MoreFeaturesMenu(
                onOpenFlashcards = onOpenFlashcards,
                onOpenStatistics = null,
                onOpenRankings = null,
                onOpenSettings = onOpenSettings,
                onOpenMusic = onOpenMusic
            )
        }

        if (displayGroupView) {
            GroupStudyContent(
                sessionTime = sessionTime,
                running = state.isTimerRunning,
                onToggleTimer = onPause,
                groupViewModel = groupViewModel,
                currentUserID = currentUserID,
                currentUserName = currentUserName,
                userYearOfStudy = userYearOfStudy,
                localStudyTimeByDate = localStudyTimeByDate
            )
        } else {
            SoloStudyContent(
                subjectName = subject.name,
                sessionTime = sessionTime,
                subjectTime = subjectTime,
                todayTime = todayTime,
                running = state.isTimerRunning,
                onToggleTimer = onPause
            )
        }
    }
}

@Composable
private fun GroupStudyContent(
    sessionTime: String,
    running: Boolean,
    onToggleTimer: () -> Unit,
    groupViewModel: GroupViewModel,
    currentUserID: String,
    currentUserName: String,
    userYearOfStudy: String,
    localStudyTimeByDate: Map<String, Long>
) {
    val groupState by groupViewModel.uiState.collectAsState()
    val apiStudyRecords by groupViewModel.studyRecords.collectAsState()
    val memberStatuses by groupViewModel.memberStatuses.collectAsState()
    val groupNicknames by groupViewModel.groupNicknames.collectAsState()
    val groups = (groupState as? GroupUIState.Success)?.groups.orEmpty()
    val studyRecords = remember(
        groups,
        apiStudyRecords,
        groupNicknames,
        localStudyTimeByDate,
        currentUserID,
        currentUserName,
        userYearOfStudy
    ) {
        groupViewModel.combineStudyRecords(
            groups = groups,
            apiStudyRecords = apiStudyRecords,
            groupNicknames = groupNicknames,
            localStudyTimeByDate = localStudyTimeByDate,
            currentUserID = currentUserID,
            currentUserName = currentUserName,
            userYearOfStudy = userYearOfStudy
        )
    }

    val pagerState = rememberPagerState(
        pageCount = { groups.size }
    )

    val coroutineScope = rememberCoroutineScope()

    Column(modifier = Modifier.padding(horizontal = 10.dp)
    ) {
        Surface(shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            Row(modifier = Modifier.fillMaxWidth()
                .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Current focus time",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sessionTime,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        PauseButton(running, onToggleTimer)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DeskPlaceholder()
                    Text(
                        sessionTime,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Surface(modifier = Modifier.fillMaxWidth()
            .weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            when (val state = groupState) {
                GroupUIState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is GroupUIState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(state.message)
                        TextButton(
                            onClick = groupViewModel::fetchGroups
                        ) {
                            Text("Retry")
                        }
                    }
                }
                is GroupUIState.Success -> {
                    if (groups.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No groups joined."
                            )
                        }
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            key = { page -> groups[page].groupID },
                            verticalAlignment = Alignment.Top
                        ) { page ->
                            val selectedGroup = groups[page]
                            val otherStudyingCount = memberStatuses
                                .filter {
                                    it.groupID == selectedGroup.groupID &&
                                            it.memberID != currentUserID
                                }
                                .distinctBy { it.memberID }
                                .count { it.isStudying }

                            val studyingCount = otherStudyingCount +
                                    if (running) 1 else 0

                            val today = LocalDate.now().toString()

                            val members = remember(
                                studyRecords,
                                selectedGroup.groupID
                            ) {
                                groupViewModel.getGroupMembers(
                                    studyRecords = studyRecords,
                                    groupID = selectedGroup.groupID
                                )
                            }

                            val todayTotals = remember(
                                studyRecords,
                                selectedGroup.groupID,
                                today
                            ) {
                                groupViewModel.getDailyMemberStudyTimes(
                                    studyRecords = studyRecords,
                                    groupID = selectedGroup.groupID,
                                    date = today
                                )
                            }

                            Column(modifier = Modifier.fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp).padding(bottom = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = selectedGroup.groupName,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        groups.forEachIndexed { index, _ ->
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 16.dp, height = 48.dp)
                                                    .clickable {
                                                        coroutineScope.launch {
                                                            pagerState.animateScrollToPage(index)
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.dp)
                                                        .background(
                                                            color = if (pagerState.currentPage == index) {
                                                                MaterialTheme.colorScheme.onSurface
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                                    .copy(alpha = 0.4f)
                                                            },
                                                            shape = CircleShape
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (studyingCount == 1) {
                                        "1 member Studying"
                                    } else {
                                        "$studyingCount members Studying"
                                    }
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                if (members.isEmpty()) {
                                    Text("No member study records available.")
                                } else {
                                    members.chunked(4).forEach { memberRow ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            memberRow.forEach { member ->
                                                GroupStudyMemberItem(
                                                    member = member,
                                                    todaySeconds = todayTotals[member.memberID],
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }

                                            repeat(4 - memberRow.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))
                                    }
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
private fun GroupStudyMemberItem(
    member: GroupStudyRecord,
    todaySeconds: Long?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(2.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        DeskPlaceholder()

        Text(
            text = member.nickname,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = todaySeconds?.let { formatStudyTime(it) }
                ?: "No record",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1
        )
    }
}

@Composable
private fun SoloStudyContent(
    subjectName: String,
    sessionTime: String,
    subjectTime: String,
    todayTime: String,
    running: Boolean,
    onToggleTimer: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()
        .padding(bottom = 24.dp)
    ) {
        Box(modifier = Modifier.weight(1f)
            .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (running) "Focusing" else "Paused",
                    style = MaterialTheme.typography.bodyLarge
                )

                Text(
                    text = sessionTime,
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(0.66f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StudyTotal(
                        label = subjectName,
                        subjectTime,
                        modifier = Modifier.weight(1f)
                    )
                    StudyTotal(
                        label ="Today",
                        todayTime,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(0.85f)
            .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            DeskPlaceholder(modifier = Modifier.size(80.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
        PauseButton(
            running = running,
            onClick = onToggleTimer,
            modifier = Modifier.align(Alignment.CenterHorizontally),
            diameter = 48.dp
        )
    }
}

@Composable
private fun StudyTotal(
    label: String,
    time: String,
    modifier: Modifier = Modifier
) {
    Column(modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            time,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PauseButton(
    running: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    diameter: Dp = 40.dp
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
    ) {
        Box(modifier.size(diameter)
                .background(
                    MaterialTheme.colorScheme.primary,
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (running) {
                    Icons.Default.Pause
                } else {
                    Icons.Default.PlayArrow
                },
                contentDescription = if (running) {
                    "Pause timer"
                } else {
                    "Resume timer"
                },
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Composable
private fun DeskPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = "Study icon",
            modifier = modifier,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BreakLogDialog(
    seconds: Long,
    onTagSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val duration = formatFullDuration(seconds)
    
    val tags = listOf(
        listOf("meals", "bathroom"),
        listOf("rest", "other")
    )

    Dialog(
        onDismissRequest = onDismiss
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Break log $duration",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )

                tags.forEach { rowTags ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowTags.forEach { tag ->
                            Surface(
                                onClick = { onTagSelected(tag) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
private fun MoreFeaturesMenu(
    modifier: Modifier = Modifier,
    onOpenFlashcards: (() -> Unit)?,
    onOpenStatistics: (() -> Unit)?,
    onOpenRankings: (() -> Unit)?,
    onOpenMusic: (() -> Unit)?,
    onOpenSettings: (() -> Unit)?
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier) {
        VectorIconButton(
            imageVector = Icons.Default.Apps,
            label = "More features",
            onClick = { expanded = true }
        )

        DropdownMenu(expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Flashcards") },
                enabled = onOpenFlashcards != null,
                onClick = {
                    expanded = false
                    onOpenFlashcards?.invoke()
                }
            )
            DropdownMenuItem(
                text = { Text("Statistics") },
                enabled = onOpenStatistics != null,
                onClick = {
                    expanded = false
                    onOpenStatistics?.invoke()
                }
            )
            DropdownMenuItem(
                text = { Text("Rankings") },
                enabled = onOpenRankings != null,
                onClick = {
                    expanded = false
                    onOpenRankings?.invoke()
                }
            )
            DropdownMenuItem(
                text = { Text("Settings") },
                enabled = onOpenSettings != null,
                onClick = {
                    expanded = false
                    onOpenSettings?.invoke()
                }
            )
            DropdownMenuItem(
                text = { Text("Music") },
                enabled = onOpenMusic != null,
                onClick = {
                    expanded = false
                    onOpenMusic?.invoke()
                }
            )
        }
    }
}

private val subjectPalette = listOf(
    "#F44336", "#E91E63", "#9C27B0", "#673AB7", "#3F51B5",
    "#2196F3", "#03A9F4", "#00BCD4", "#009688", "#4CAF50",
    "#8BC34A", "#CDDC39", "#FFEB3B", "#FFC107", "#FF9800",
    "#FF5722", "#795548", "#9E9E9E", "#607D8B"
)

@Composable
private fun SubjectColorDialog(
    initialColor: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var selectedColor by rememberSaveable(initialColor) { mutableStateOf(initialColor) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(modifier = Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
            ) {
                Text(
                    "Select color",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                subjectPalette.chunked(5).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth()
                        .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        row.forEach { hex ->
                            val selected = hex.equals(selectedColor, ignoreCase = true)

                            Surface(onClick = { selectedColor = hex },
                                modifier = Modifier.weight(1f)
                                    .aspectRatio(1f),
                                shape = CircleShape,
                                color = subjectColor(hex),
                                shadowElevation = 3.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected color",
                                            tint = contrastingColor(subjectColor(hex))
                                        )
                                    }
                                }
                            }
                        }

                        repeat(5 - row.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(onClick = { onConfirm(selectedColor) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text("OK")
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeErrorMessage(
    message: String,
    onRetry: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()
        .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(16.dp))

        Button(onClick = onRetry) {
            Text("Retry")
        }
    }
}

@Composable
private fun subjectColor(hex: String): Color {
    return try {
        Color(hex.toColorInt())
    } catch (_: IllegalArgumentException) {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
}

private fun contrastingColor(color: Color): Color {
    return if (color.luminance() > 0.179f) {
        Color.Black
    } else {
        Color.White
    }
}

// preview
@Preview(showBackground = true)
@Composable
private fun MockPage1Preview() {
    val viewModel = HomeViewModel()
    MaterialTheme {
        HomePage(
            Modifier,
            viewModel,
            GroupViewModel(),
            currentUserID = "2",
            currentUserName = "Kai",
            userYearOfStudy = "Poly & ITE",
            localStudyTimeByDate = emptyMap()
        )
    }
}