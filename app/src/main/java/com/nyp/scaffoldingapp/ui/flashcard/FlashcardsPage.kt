package com.nyp.scaffoldingapp.ui.flashcard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.remember
import com.nyp.scaffoldingapp.data.flashcards.CardType
import com.nyp.scaffoldingapp.data.flashcards.Flashcard
import com.nyp.scaffoldingapp.data.flashcards.FlashcardDeck
import com.nyp.scaffoldingapp.data.flashcards.FlashcardFolder
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import kotlin.math.roundToInt
import androidx.compose.animation.core.animate
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*

@Composable
fun FlashcardsPage(
    modifier: Modifier = Modifier,
    viewModel: FlashcardsViewModel,
    onBack: () -> Unit
) {
    val decks by viewModel.decks.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val flashcards by viewModel.flashcards.collectAsState()
    val memorisedCardIds by viewModel.memorisedCardIds.collectAsState()

    var newOptionsExpanded by rememberSaveable { mutableStateOf(false) }
    var showAddDeckDialog by rememberSaveable { mutableStateOf(false) }
    var editingDeckId by rememberSaveable { mutableStateOf<String?>(null) }
    val editingDeck = decks.firstOrNull { it.id == editingDeckId }
    var showAddFolderDialog by rememberSaveable { mutableStateOf(false) }
    var editingFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    val deletingFolder = folders.firstOrNull { it.id == deletingFolderId }
    val editingFolder = folders.firstOrNull { it.id == editingFolderId }
    var showCardEditor by rememberSaveable { mutableStateOf(false) }
    var editingFlashcardId by rememberSaveable { mutableStateOf<String?>(null) }
    var movingDeckId by rememberSaveable { mutableStateOf<String?>(null) }
    val movingDeck = decks.firstOrNull { it.id == movingDeckId }
    var selectedMoveFolderId by rememberSaveable { mutableStateOf<String?>(null) }

    var showMemoriseSetup by rememberSaveable { mutableStateOf(false) }
    var showMemorisePage by rememberSaveable { mutableStateOf(false) }
    var sessionCardIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }

    var selectedFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedFolder = folders.firstOrNull { it.id == selectedFolderId }
    var selectedDeckId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedDeck = decks.firstOrNull { it.id == selectedDeckId }
    val deckFlashcards = flashcards.filter { it.deckId == selectedDeckId }
    val editingFlashcard = deckFlashcards.firstOrNull { it.id == editingFlashcardId }
    var deletingDeckId by rememberSaveable { mutableStateOf<String?>(null) }
    val deletingDeck = decks.firstOrNull { it.id == deletingDeckId }

    val unmemorisedCardCount = deckFlashcards.count { flashcard ->
        flashcard.id !in memorisedCardIds
    }

    BackHandler {
        when {
            showMemorisePage -> {
                showMemorisePage = false
                sessionCardIds = arrayListOf()
            }
            showMemoriseSetup -> {
                showMemoriseSetup = false
            }
            showCardEditor -> {
                showCardEditor = false
                editingFlashcardId = null
            }
            selectedDeckId != null -> {
                selectedDeckId = null
            }
            selectedFolderId != null -> {
                selectedFolderId = null
            }

            else -> {
                onBack()
            }
        }
    }

    if (selectedDeck != null) {
        if (showMemorisePage) {
            // reconstruct memorisation session using saved card IDs
            // to preserve selected cards and their order
            val cardsToMemorise = remember(sessionCardIds, deckFlashcards
            ) {
                sessionCardIds.mapNotNull { cardId ->
                    deckFlashcards.firstOrNull {
                        it.id == cardId
                    }
                }
            }
            MemorisePage(
                flashcards = cardsToMemorise,
                onBack = {
                    showMemorisePage = false
                    sessionCardIds = arrayListOf()
                },
                onFinish = { results ->
                    // commit memorisation results to view model when session completed
                    results.forEach { (flashcardId, isMemorised) ->
                        viewModel.setCardMemorised(
                            flashcardId = flashcardId,
                            isMemorised = isMemorised
                        )
                    }
                    showMemorisePage = false
                    // save ordered card IDs so recomposition and rotation
                    // do not generate a different session order
                    sessionCardIds = arrayListOf()
                }
            )
        } else if (showCardEditor) {
            CardEditorPage(
                deck = selectedDeck,
                viewModel = viewModel,
                editingFlashcard = editingFlashcard,
                onBack = {
                    showCardEditor = false
                    editingFlashcardId = null
                }
            )
        } else {
            DeckDetailPage(
                deck = selectedDeck,
                flashcards = deckFlashcards,
                memorisedCardIds = memorisedCardIds,
                onBack = {
                    selectedDeckId = null
                    showCardEditor = false
                },
                onAddCard = {
                    editingFlashcardId = null
                    showCardEditor = true
                },
                onDeleteCard = { flashcardId ->
                    viewModel.deleteFlashcard(flashcardId)
                },
                onEditCard = { flashcardId ->
                    editingFlashcardId = flashcardId
                    showCardEditor = true
                },
                onMemorise = { showMemoriseSetup = true }
            )
        }
    } else if (selectedFolder != null) {
        val folderDecks = decks.filter { deck -> deck.folderId == selectedFolder.id }
        Column(modifier = modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxWidth()
                .height(64.dp)
            ) {
                IconButton(
                    onClick = {
                        selectedFolderId = null
                    },
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Back to flashcards"
                    )
                }
                Text(
                    text = selectedFolder.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Decks (${folderDecks.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(
                    horizontal = 16.dp,
                    vertical = 8.dp
                )
            )
            if (folderDecks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No decks in this folder.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth()
                    .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items = folderDecks, key = { it.id }) { deck ->
                        DeckRow(deck = deck,
                            onOpen = {
                                selectedDeckId = deck.id
                            },
                            onEdit = {
                                editingDeckId = deck.id
                                showAddDeckDialog = true
                            },
                            onMove = {
                                movingDeckId = deck.id
                                selectedMoveFolderId = deck.folderId
                            },
                            onDelete = {
                                deletingDeckId = deck.id
                            }
                        )
                    }
                }
            }
        }
    } else {
        Column(modifier = modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxWidth()
                .height(64.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Back"
                    )
                }
                Text(
                    text = "Flashcards",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    FilledTonalButton(
                        onClick = { newOptionsExpanded = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "New",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    DropdownMenu(
                        expanded = newOptionsExpanded,
                        onDismissRequest = {
                            newOptionsExpanded = false
                        }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Add deck") },
                            onClick = {
                                newOptionsExpanded = false
                                editingDeckId = null
                                showAddDeckDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add folder") },
                            onClick = {
                                newOptionsExpanded = false
                                editingFolderId = null
                                showAddFolderDialog = true
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            LazyColumn(modifier = Modifier.fillMaxWidth()
                .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "folders_header") {
                    Text(
                        text = "Folders",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(
                            horizontal = 16.dp,
                            vertical = 8.dp
                        )
                    )
                }
                if (folders.isEmpty()) {
                    item(key = "empty_folders") {
                        Text(
                            text = "No folders yet. Tap New to create a folder.",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(items = folders, key = {it.id}) { folder ->
                    var folderOptionsExpanded by rememberSaveable { mutableStateOf(false) }
                    Card(modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 16.dp),
                        onClick = {
                            selectedFolderId = folder.id
                        }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()
                            .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)
                            ) {
                                Text(folder.name)
                                Text(folder.author)
                            }
                            Box {
                                IconButton(
                                    onClick = { folderOptionsExpanded = true }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Folder options"
                                    )
                                }
                                DropdownMenu(
                                    expanded = folderOptionsExpanded,
                                    onDismissRequest = {
                                        folderOptionsExpanded = false
                                    }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Edit") },
                                        onClick = {
                                            folderOptionsExpanded = false
                                            editingFolderId = folder.id
                                            showAddFolderDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete") },
                                        onClick = {
                                            folderOptionsExpanded = false
                                            deletingFolderId = folder.id
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "decks_header") {
                    Text(
                        text = "Decks",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(
                            horizontal = 16.dp,
                            vertical = 8.dp
                        )
                    )
                }
                if (decks.none { it.folderId == null }) {
                    item(key = "empty_decks") {
                        Text(
                            text = if (decks.isEmpty()) {
                                "No decks yet. Tap New to create a deck."
                            } else {
                                "All your decks are organised into folders."
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(items = decks.filter { it.folderId == null }, key = { it.id }) { deck ->
                    DeckRow(deck = deck,
                        onOpen = {
                            selectedDeckId = deck.id
                        },
                        onEdit = {
                            editingDeckId = deck.id
                            showAddDeckDialog = true
                        },
                        onMove = {
                            movingDeckId = deck.id
                            selectedMoveFolderId = deck.folderId
                        },
                        onDelete = {
                            deletingDeckId = deck.id
                        }
                    )
                }
            }
        }
    }

    if (showAddFolderDialog) {
        AddFolderDialog(
            availableDecks = decks,
            editingFolder = editingFolder,
            onDismiss = {
                showAddFolderDialog = false
                editingFolderId = null
            },
            onSave = { name, author, selectedDeckIds ->

                val folderId = editingFolderId

                if (folderId == null) {
                    // create a new folder
                    val newFolderId = viewModel.addFolder(
                        name = name,
                        author = author
                    )
                    if (newFolderId != null) {
                        viewModel.moveDecksToFolder(
                            deckIds = selectedDeckIds,
                            folderId = newFolderId
                        )
                    }
                } else {
                    // edit the existing folder
                    viewModel.updateFolder(
                        folderId = folderId,
                        name = name,
                        author = author
                    )

                    viewModel.updateFolderDecks(
                        folderId = folderId,
                        selectedDeckIds = selectedDeckIds
                    )
                }

                showAddFolderDialog = false
                editingFolderId = null
            }
        )
    }
    if (showAddDeckDialog) {
        AddDeckDialog(
            editingDeck = editingDeck,

            onDismiss = {
                showAddDeckDialog = false
                editingDeckId = null
            },

            onSave = { title, author ->
                val deckId = editingDeckId

                if (deckId == null) {
                    // create a new deck
                    val newDeckId = viewModel.addDeck(
                        title = title,
                        author = author
                    )
                    if (newDeckId != null) {
                        selectedDeckId = newDeckId
                    }
                } else {
                    // edit an existing deck
                    viewModel.updateDeck(
                        deckId = deckId,
                        title = title,
                        author = author
                    )
                }

                showAddDeckDialog = false
                editingDeckId = null
            }
        )
    }
    if (showMemoriseSetup && selectedDeck != null) {
        MemoriseSetupDialog(
            cardCount = deckFlashcards.size,
            unmemorisedCardCount = unmemorisedCardCount,
            onDismiss = {
                showMemoriseSetup = false
            },
            onStart = { unmemorisedOnly, randomOrder ->
                val filteredCards = if (unmemorisedOnly) {
                    deckFlashcards.filter { flashcard ->
                        flashcard.id !in memorisedCardIds
                    }
                } else {
                    deckFlashcards
                }
                val orderedCards = if (randomOrder) {
                    filteredCards.shuffled()
                } else {
                    filteredCards
                }
                sessionCardIds = ArrayList(orderedCards.map { it.id })
                showMemoriseSetup = false
                showMemorisePage = true
            }
        )
    }
    if (deletingFolder != null) {
        AlertDialog(
            onDismissRequest = { deletingFolderId = null },
            title = { Text(deletingFolder.name) },
            text = { Text("Are you sure you want to delete this folder?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteFolder(deletingFolder.id)
                        deletingFolderId = null
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        deletingFolderId = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
    if (deletingDeck != null) {
        AlertDialog(
            onDismissRequest = {
                deletingDeckId = null
            },

            title = {
                Text(
                    text = deletingDeck.title,
                    style = MaterialTheme.typography.titleLarge
                )
            },

            text = {
                Text(
                    text = "Are you sure you want to delete this deck?"
                )
            },

            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteDeck(deletingDeck.id)
                        deletingDeckId = null
                    }
                ) {
                    Text("OK")
                }
            },

            dismissButton = {
                OutlinedButton(
                    onClick = {
                        deletingDeckId = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
    if (movingDeck != null) {
        AlertDialog(
            onDismissRequest = {
                movingDeckId = null
                selectedMoveFolderId = null
            },
            title = {
                Text(
                    text = "Move",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // option to move deck outside folders
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedMoveFolderId == null,
                            onClick = {
                                selectedMoveFolderId = null
                            }
                        )

                        Text(
                            text = "Main library",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    // available folders
                    folders.forEach { folder ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedMoveFolderId == folder.id,
                                onClick = {
                                    selectedMoveFolderId = folder.id
                                }
                            )
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val deckId = movingDeckId
                        val folderId = selectedMoveFolderId

                        if (deckId != null) {
                            viewModel.moveDeckToFolder(
                                deckId = deckId,
                                folderId = folderId
                            )
                        }

                        movingDeckId = null
                        selectedMoveFolderId = null
                    },
                    enabled = selectedMoveFolderId != movingDeck.folderId
                ) {
                    Text("OK")
                }
            },

            dismissButton = {
                OutlinedButton(
                    onClick = {
                        movingDeckId = null
                        selectedMoveFolderId = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DeckRow(
    deck: FlashcardDeck,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit
) {
    var deckOptionsExpanded by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = deck.title,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = deck.author,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box {
                IconButton(
                    onClick = {
                        deckOptionsExpanded = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Deck options"
                    )
                }

                DropdownMenu(
                    expanded = deckOptionsExpanded,
                    onDismissRequest = {
                        deckOptionsExpanded = false
                    }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        onClick = {
                            deckOptionsExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Move") },
                        onClick = {
                            deckOptionsExpanded = false
                            onMove()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        onClick = {
                            deckOptionsExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AddFolderDialog(
    availableDecks: List<FlashcardDeck>,
    editingFolder: FlashcardFolder? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, List<String>) -> Unit
) {
    var name by rememberSaveable(editingFolder?.id) {
        mutableStateOf(editingFolder?.name ?: "")
    }
    var author by rememberSaveable(editingFolder?.id) {
        mutableStateOf(editingFolder?.author ?: "")
    }

    var nameEdited by rememberSaveable(editingFolder?.id) {
        mutableStateOf(false)
    }
    var authorEdited by rememberSaveable(editingFolder?.id) {
        mutableStateOf(false)
    }

    val nameError = if (nameEdited && name.isBlank()) {
        "Enter a folder name."
    } else {
        null
    }
    val authorError = if (authorEdited && author.isBlank()) {
        "Enter an author name."
    } else {
        null
    }
    var selectedDeckIds by rememberSaveable(editingFolder?.id) {
        mutableStateOf(
            if (editingFolder != null) {
                availableDecks
                    .filter { deck ->
                        deck.folderId == editingFolder.id
                    }
                    .map { deck -> deck.id }
            } else {
                emptyList<String>()
            }
        )
    }

    Dialog(onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxWidth()
            .fillMaxHeight(0.95f),
            shape = RoundedCornerShape(
                topStart = 32.dp,
                topEnd = 32.dp,
                bottomStart = 24.dp,
                bottomEnd = 24.dp
            ),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(modifier = Modifier.fillMaxSize()
                .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close"
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (editingFolder == null) {
                            "New folder"
                        } else {
                            "Edit folder"
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            onSave(
                                name.trim(),
                                author.trim(),
                                selectedDeckIds
                            )
                        },
                        enabled = name.isNotBlank() && author.isNotBlank()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Save folder"
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameEdited = true
                    },
                    placeholder = { Text("Enter folder name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    isError = nameError != null,
                    supportingText = {
                        if (nameError != null) {
                            Text(nameError)
                        }
                    }
                )
                TextField(
                    value = author,
                    onValueChange = {
                        author = it
                        authorEdited = true
                    },
                    placeholder = { Text("Author") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    isError = authorError != null,
                    supportingText = {
                        if (authorError != null) {
                            Text(authorError)
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Select the decks to move to the folder.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                // existing decks
                LazyColumn(modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(availableDecks, key = { it.id }) { deck ->
                        Card(modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = selectedDeckIds.contains(deck.id),
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) {
                                            selectedDeckIds += deck.id
                                        } else {
                                            selectedDeckIds -= deck.id
                                        }
                                    }
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = deck.title,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = deck.author,
                                        style = MaterialTheme.typography.bodySmall,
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
private fun AddDeckDialog(
    editingDeck: FlashcardDeck? = null,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by rememberSaveable(editingDeck?.id) {
        mutableStateOf(editingDeck?.title ?: "")
    }
    var author by rememberSaveable(editingDeck?.id) {
        mutableStateOf(editingDeck?.author ?: "")
    }

    var titleEdited by rememberSaveable(editingDeck?.id) {
        mutableStateOf(false)
    }
    var authorEdited by rememberSaveable(editingDeck?.id) {
        mutableStateOf(false)
    }

    val titleError = if (titleEdited && title.isBlank()) {
        "Enter a deck title."
    } else {
        null
    }
    val authorError = if (authorEdited && author.isBlank()) {
        "Enter an author name."
    } else {
        null
    }

    Dialog(onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxWidth()
            .fillMaxHeight(0.95f),
            shape = RoundedCornerShape(
                topStart = 32.dp,
                topEnd = 32.dp,
                bottomStart = 24.dp,
                bottomEnd = 24.dp
            ),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(modifier = Modifier.fillMaxSize()
                .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close"
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (editingDeck == null) {
                            "Add deck"
                        } else {
                            "Edit deck"
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            onSave(title.trim(), author.trim())
                        },
                        enabled = title.isNotBlank() && author.isNotBlank()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Save folder"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleEdited = true
                    },
                    placeholder = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    isError = titleError != null,
                    supportingText = {
                        if (titleError != null) {
                            Text(titleError)
                        }
                    }
                )
                TextField(
                    value = author,
                    onValueChange = {
                        author = it
                        authorEdited = true
                    },
                    placeholder = { Text("Author") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    isError = authorError != null,
                    supportingText = {
                        if (authorError != null) {
                            Text(authorError)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DeckDetailPage(
    deck: FlashcardDeck,
    flashcards: List<Flashcard>,
    memorisedCardIds: Set<String>,
    onBack: () -> Unit,
    onAddCard: () -> Unit,
    onDeleteCard: (String) -> Unit,
    onEditCard: (String) -> Unit,
    onMemorise: () -> Unit
) {
    val memorisedCount = flashcards.count { flashcard ->
        flashcard.id in memorisedCardIds
    }
    val progress = if (flashcards.isNotEmpty()) {
        memorisedCount.toFloat() / flashcards.size
    } else {
        0f
    }
    val animatedProgress = remember(deck.id) { Animatable(0f) }

    LaunchedEffect(progress) {
        animatedProgress.animateTo(
            targetValue = progress,
            animationSpec = tween(
                durationMillis = 1200,
                easing = LinearEasing
            )
        )
    }

    val progressPercentage = (animatedProgress.value * 100).roundToInt()

    Box(modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                IconButton(onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Back"
                    )
                }
                Text(
                    text = deck.title,
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Surface(modifier = Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(20.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(modifier = Modifier.size(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    progress = { animatedProgress.value },
                                    modifier = Modifier.fillMaxSize(),
                                    strokeWidth = 12.dp,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                Text(
                                    text = "$progressPercentage%",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            FilledTonalButton(
                                onClick = onMemorise,
                                enabled = flashcards.isNotEmpty()
                            ) {
                                Text("Memorise")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Cards ${flashcards.size}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (flashcards.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth()
                    .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Tap the + button to add flashcards.")
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth()
                    .weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(items = flashcards, key = { _, flashcard -> flashcard.id }
                    ) { index, flashcard ->
                        FlashcardRow(
                            flashcard = flashcard,
                            cardNumber = index + 1,
                            onEdit = {
                                onEditCard(flashcard.id)
                            },
                            onDelete = {
                                onDeleteCard(flashcard.id)
                            }
                        )
                    }
                }
            }
        }
        FloatingActionButton(onClick = onAddCard,
            modifier = Modifier.align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add flashcard"
            )
        }
    }
}

@Composable
private fun CardEditorPage(
    deck: FlashcardDeck,
    viewModel: FlashcardsViewModel,
    onBack: () -> Unit,
    editingFlashcard: Flashcard? = null
) {
    var selectedCardType by rememberSaveable(editingFlashcard?.id) {
        mutableStateOf(editingFlashcard?.type ?: CardType.WORD)
    }
    var cardTypeExpanded by rememberSaveable { mutableStateOf(false) }
    val cardTypeLabel = when (selectedCardType) {
        CardType.WORD -> "Word"
        CardType.QUESTION_ANSWER -> "Q&A"
        CardType.TRUE_FALSE -> "True or False"
        CardType.FILL_IN_BLANK -> "Fill in the Blank"
    }
    var question by rememberSaveable(editingFlashcard?.id) {
        mutableStateOf(editingFlashcard?.question ?: "")
    }
    var answer by rememberSaveable(editingFlashcard?.id) {
        mutableStateOf(editingFlashcard?.answer ?: "")
    }

    var questionEdited by rememberSaveable(editingFlashcard?.id) {
        mutableStateOf(false)
    }
    var answerEdited by rememberSaveable(editingFlashcard?.id) {
        mutableStateOf(false)
    }

    val questionValidation = viewModel.validateQuestion(selectedCardType, question)
    val answerValidation = viewModel.validateAnswer(selectedCardType, answer)
    val questionError = if (questionEdited) {
        questionValidation
    } else {
        null
    }
    val answerError = if (answerEdited) {
        answerValidation
    } else {
        null
    }
    val canSave = questionValidation == null && answerValidation == null

    Column(modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxWidth()
            .padding(16.dp)
        ) {
            IconButton(onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Back"
                )
            }
            Text(
                text = if (editingFlashcard == null) "Add card" else "Edit card",
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Surface(modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(16.dp)
            ) {
                Box {
                    TextButton(
                        onClick = { cardTypeExpanded = true }
                    ) {
                        Text(cardTypeLabel)
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null
                        )
                    }
                    DropdownMenu(
                        expanded = cardTypeExpanded,
                        onDismissRequest = {
                            cardTypeExpanded = false
                        }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Word") },
                            onClick = {
                                selectedCardType = CardType.WORD
                                cardTypeExpanded = false
                                question = ""
                                answer = ""
                                questionEdited = false
                                answerEdited = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Q&A") },
                            onClick = {
                                selectedCardType = CardType.QUESTION_ANSWER
                                cardTypeExpanded = false
                                question = ""
                                answer = ""
                                questionEdited = false
                                answerEdited = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("True or False") },
                            onClick = {
                                selectedCardType = CardType.TRUE_FALSE
                                cardTypeExpanded = false
                                question = ""
                                answer = ""
                                questionEdited = false
                                answerEdited = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Fill in the blank") },
                            onClick = {
                                selectedCardType = CardType.FILL_IN_BLANK
                                cardTypeExpanded = false
                                question = ""
                                answer = ""
                                questionEdited = false
                                answerEdited = false
                            }
                        )
                    }
                }
                when (selectedCardType) {
                    CardType.WORD -> {
                        TextField(
                            value = question,
                            onValueChange = {
                                question = it
                                questionEdited = true
                            },
                            placeholder = { Text("Word") },
                            modifier = Modifier.fillMaxWidth(),
                            isError = questionError != null,
                            supportingText = {
                                if (questionError != null) {
                                    Text(questionError)
                                }
                            }
                        )
                        Spacer(Modifier.height(12.dp))
                        TextField(
                            value = answer,
                            onValueChange = {
                                answer = it
                                answerEdited = true
                            },
                            placeholder = { Text("Meaning") },
                            modifier = Modifier.fillMaxWidth(),
                            isError = answerError != null,
                            supportingText = {
                                if (answerError != null) {
                                    Text(answerError)
                                }
                            }
                        )
                    }

                    CardType.QUESTION_ANSWER -> {
                        TextField(
                            value = question,
                            onValueChange = {
                                question = it
                                questionEdited = true
                            },
                            placeholder = { Text("Question") },
                            modifier = Modifier.fillMaxWidth(),
                            isError = questionError != null,
                            supportingText = {
                                if (questionError != null) {
                                    Text(questionError)
                                }
                            }
                        )
                        Spacer(Modifier.height(12.dp))
                        TextField(
                            value = answer,
                            onValueChange = {
                                answer = it
                                answerEdited = true
                            },
                            placeholder = { Text("Answer") },
                            modifier = Modifier.fillMaxWidth(),
                            isError = answerError != null,
                            supportingText = {
                                if (answerError != null) {
                                    Text(answerError)
                                }
                            }
                        )
                    }

                    CardType.TRUE_FALSE -> {
                        TextField(
                            value = question,
                            onValueChange = {
                                question = it
                                questionEdited = true
                            },
                            placeholder = { Text("Enter a statement") },
                            modifier = Modifier.fillMaxWidth(),
                            isError = questionError != null,
                            supportingText = {
                                if (questionError != null) {
                                    Text(questionError)
                                }
                            }
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FilterChip(
                                selected = answer == "true",
                                onClick = {
                                    answer = "true"
                                    answerEdited = true
                                },
                                label = { Text("True") },
                                modifier = Modifier.weight(1f)
                            )

                            FilterChip(
                                selected = answer == "false",
                                onClick = {
                                    answer = "false"
                                    answerEdited = true
                                },
                                label = { Text("False") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (answerValidation != null) {
                            Text(
                                text = answerValidation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    CardType.FILL_IN_BLANK -> {
                        TextField(
                            value = question,
                            onValueChange = {
                                question = it
                                questionEdited = true
                            },
                            placeholder = {
                                Text("Enter a sentence with a blank to fill in")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            isError = questionError != null,
                            supportingText = {
                                if (questionError != null) {
                                    Text(questionError)
                                }
                            }
                        )
                        Spacer(Modifier.height(12.dp))
                        TextField(
                            value = answer,
                            onValueChange = {
                                answer = it
                                answerEdited = true
                            },
                            placeholder = {
                                Text("Enter the missing word or phrase")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            isError = answerError != null,
                            supportingText = {
                                if (answerError != null) {
                                    Text(answerError)
                                }
                            }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (editingFlashcard == null) {
                    val saved = viewModel.addFlashcard(
                        deckId = deck.id,
                        type = selectedCardType,
                        question = question,
                        answer = answer
                    )

                    if (saved) {
                        question = ""
                        answer = ""
                        questionEdited = false
                        answerEdited = false
                    }
                } else {
                    val saved = viewModel.updateFlashcard(
                        flashcardId = editingFlashcard.id,
                        type = selectedCardType,
                        question = question,
                        answer = answer
                    )

                    if (saved) {
                        onBack()
                    }
                }
            },
            enabled = canSave,
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                if (editingFlashcard == null) "Save card" else "Save changes"
            )
        }
    }
}

@Composable
private fun FlashcardRow(
    flashcard: Flashcard,
    cardNumber: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var optionsExpanded by rememberSaveable { mutableStateOf(false) }
    val typeLabel = when (flashcard.type) {
        CardType.WORD -> "Word"
        CardType.QUESTION_ANSWER -> "Q&A"
        CardType.TRUE_FALSE -> "True or False"
        CardType.FILL_IN_BLANK -> "Fill in the Blank"
    }

    Card(modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$cardNumber. $typeLabel",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box {
                    IconButton(
                        onClick = { optionsExpanded = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Flashcard options"
                        )
                    }
                    DropdownMenu(
                        expanded = optionsExpanded,
                        onDismissRequest = {
                            optionsExpanded = false
                        }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                optionsExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = {
                                optionsExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
            Text(
                text = flashcard.question,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = flashcard.answer,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MemoriseSetupDialog(
    cardCount: Int,
    unmemorisedCardCount: Int,
    onDismiss: () -> Unit,
    onStart: (
        unmemorisedOnly: Boolean,
        randomOrder: Boolean
    ) -> Unit
) {
    var unmemorisedOnly by rememberSaveable { mutableStateOf(true) }
    var randomOrder by rememberSaveable { mutableStateOf(false) }

    AlertDialog(onDismissRequest = onDismiss,
        title = { Text("Card range 1 ~ $cardCount") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = unmemorisedOnly,
                        onClick = { unmemorisedOnly = true }
                    )
                    Text("Unmemorised cards ($unmemorisedCardCount)")
                }
                Row(verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = !unmemorisedOnly,
                        onClick = { unmemorisedOnly = false }
                    )
                    Text("All cards")
                }
                if (unmemorisedOnly && unmemorisedCardCount == 0) {
                    Text(
                        text = "All cards have been memorised. Select All cards to practise again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Card order",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = randomOrder,
                        onClick = { randomOrder = true }
                    )
                    Text("Random")
                }
                Row(verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = !randomOrder,
                        onClick = { randomOrder = false }
                    )
                    Text("Original")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onStart(
                        unmemorisedOnly,
                        randomOrder
                    )
                },
                enabled = if (unmemorisedOnly) {
                    unmemorisedCardCount > 0
                } else {
                    cardCount > 0
                }
            ) {
                Text("Start")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun MemorisePage(
    flashcards: List<Flashcard>,
    onBack: () -> Unit,
    onFinish: (Map<String, Boolean>) -> Unit
){
    var showHelp by rememberSaveable { mutableStateOf(true) }
    var currentCardIndex by rememberSaveable { mutableIntStateOf(0) }
    var isAnswerRevealed by rememberSaveable { mutableStateOf(false) }
    var knownCount by rememberSaveable { mutableIntStateOf(0) }
    var unknownCount by rememberSaveable { mutableIntStateOf(0) }
    val swipeThreshold = with(LocalDensity.current) { 100.dp.toPx() }
    var swipeHistory by rememberSaveable { mutableStateOf(arrayListOf<Boolean>()) }
    var showResults by rememberSaveable { mutableStateOf(false) }

    val cardCount = flashcards.size
    val currentCard = flashcards.getOrNull(currentCardIndex)

    val scope = rememberCoroutineScope()

    var dragOffset by remember { mutableFloatStateOf(0f) }
    var cardWidth by remember { mutableIntStateOf(0) }
    var isAnimating by remember { mutableStateOf(false) }

    // record swipe result and advance to next flashcard
    fun handleSwipe(isKnown: Boolean) {
        if (showHelp || showResults || currentCard == null) return

        swipeHistory = ArrayList(swipeHistory + isKnown)

        if (isKnown) {
            knownCount++
        } else {
            unknownCount++
        }

        isAnswerRevealed = false
        currentCardIndex++

        if (currentCardIndex >= cardCount) {
            showResults = true
        }
    }
    // reverse most recent swipe and restore previous card
    fun undoSwipe() {
        if (swipeHistory.isEmpty()) return

        val lastSwipeWasKnown = swipeHistory.last()

        if (lastSwipeWasKnown) {
            knownCount--
        } else {
            unknownCount--
        }

        swipeHistory = ArrayList(swipeHistory.dropLast(1))

        currentCardIndex--
        isAnswerRevealed = false
        showHelp = false
        showResults = false
    }
    // check whether swipe exceeds required threshold & animate card
    // away or back to original pos
    fun finishDrag(cancelled: Boolean = false) {
        if (isAnimating) return

        val accepted = !cancelled &&
                (dragOffset <= -swipeThreshold || dragOffset >= swipeThreshold)
        val isKnown = dragOffset < 0f

        val targetOffset = if (accepted) {
            val distance = maxOf(
                cardWidth.toFloat() * 1.5f, abs(dragOffset)
            )
            if (isKnown) -distance else distance
        } else {
            0f
        }

        isAnimating = true
        scope.launch {
            try {
                animate(
                    initialValue = dragOffset,
                    targetValue = targetOffset,
                    animationSpec = tween(durationMillis = 250)
                ) { value, _ ->
                    dragOffset = value
                }

                // record the result only after the card slides away
                if (accepted) {
                    handleSwipe(isKnown)
                }
            } finally {
                dragOffset = 0f
                isAnimating = false
            }
        }
    }

    val cardTypeLabel = when (currentCard?.type) {
        CardType.WORD -> "Word"
        CardType.QUESTION_ANSWER -> "Q&A"
        CardType.TRUE_FALSE -> "True or False"
        CardType.FILL_IN_BLANK -> "Fill in the Blank"
        null -> ""
    }

    val flipRotation by key(currentCardIndex, showHelp) {
        animateFloatAsState(
            targetValue = if (isAnswerRevealed) 180f else 0f,
            animationSpec = tween(durationMillis =  450)
        )
    }
    val showingAnswer = flipRotation > 90f
    val isFlipping by rememberUpdatedState(
        flipRotation > 0f && flipRotation < 180f
    )
    val density = LocalDensity.current.density

    Column(modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxWidth()
            .height(64.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Back"
                )
            }
            Text(
                text = "$currentCardIndex/$cardCount",
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.titleLarge
            )
        }
        HorizontalDivider()
        Row(modifier = Modifier.fillMaxWidth()
            .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Known cards",
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "$knownCount",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = if (showHelp) "Help" else cardTypeLabel,
                style = MaterialTheme.typography.titleMedium
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$unknownCount",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.titleMedium
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                    contentDescription = "Unknown cards",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
        if (showResults) {
            MemoriseResultsCard(
                knownCount = knownCount,
                unknownCount = unknownCount,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                onDone = {
                    val results = flashcards
                        .take(swipeHistory.size)
                        .mapIndexed { index, flashcard ->
                            flashcard.id to swipeHistory[index]
                        }
                        .toMap()

                    onFinish(results)
                }
            )
        } else {
            // main card
            Card(
                onClick = {
                    if (!showHelp && !isAnimating && !isFlipping && currentCard != null) {
                        isAnswerRevealed = !isAnswerRevealed
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .onSizeChanged { size ->
                        cardWidth = size.width
                    }
                    .graphicsLayer {
                        translationX = dragOffset

                        rotationZ = if (cardWidth > 0) {
                            (dragOffset / cardWidth * -12f).coerceIn(-12f, 12f)
                        } else {
                            0f
                        }

                        rotationY = flipRotation
                        cameraDistance = 12f * density
                    }
                    .pointerInput(showHelp, currentCardIndex, swipeThreshold) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                if (!showHelp && !isAnimating && !isFlipping && currentCard != null) {
                                    change.consume()
                                    dragOffset += dragAmount
                                }
                            },
                            onDragEnd = {
                                if (!showHelp && !isAnimating && !isFlipping && currentCard != null) {
                                    finishDrag()
                                }
                            },
                            onDragCancel = {
                                if (!isAnimating) {
                                    finishDrag(cancelled = true)
                                }
                            }
                        )
                    },
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()
                    .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (showHelp) {
                        Text(
                            text = "Swipe known cards to the left and unknown cards to the right. " +
                                    "Tap the card to reveal the answer.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    } else if (currentCard != null) {
                        Text(
                            text = if (showingAnswer) {
                                currentCard.answer
                            } else {
                                currentCard.question
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.graphicsLayer {
                                rotationY = if (showingAnswer) 180f else 0f
                            }
                        )
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()
            .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!showResults) {
                TextButton(
                    onClick = {
                        showHelp = !showHelp
                        isAnswerRevealed = false
                    },
                    enabled = !isAnimating && !isFlipping
                ) {
                    Text(if (showHelp) "Continue" else "Help")
                }
            } else {
                Spacer(Modifier.weight(1f))
            }

            TextButton(
                onClick = { undoSwipe() },
                enabled = swipeHistory.isNotEmpty() && !isAnimating
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text("Undo")
            }
        }
    }
}

@Composable
private fun MemoriseResultsCard(
    knownCount: Int,
    unknownCount: Int,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalCards = knownCount + unknownCount

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))

            Text(
                text = "Memorised $totalCards cards",
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(Modifier.weight(1f))

            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(0.8f)
            )

            Spacer(Modifier.weight(1f))

            Text(
                text = "Known cards: $knownCount",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Still learning cards: $unknownCount",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error
            )

            Spacer(Modifier.weight(1f))

            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(0.8f)
            )

            Spacer(Modifier.weight(1f))

            FilledTonalButton(onClick = onDone) {
                Text("Done")
            }

            Spacer(Modifier.weight(0.5f))
        }
    }
}

// preview
@Preview
@Composable
private fun MockFlashcardsPagePreview() {
    MaterialTheme {
        FlashcardsPage(
            Modifier,
            FlashcardsViewModel(),
            onBack = {}
        )
    }
}