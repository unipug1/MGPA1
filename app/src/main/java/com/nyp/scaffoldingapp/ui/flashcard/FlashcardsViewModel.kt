package com.nyp.scaffoldingapp.ui.flashcard

import androidx.lifecycle.ViewModel
import com.nyp.scaffoldingapp.data.flashcards.CardType
import com.nyp.scaffoldingapp.data.flashcards.Flashcard
import com.nyp.scaffoldingapp.data.flashcards.FlashcardDeck
import com.nyp.scaffoldingapp.data.flashcards.FlashcardFolder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class FlashcardsViewModel : ViewModel() {
    private val _decks = MutableStateFlow<List<FlashcardDeck>>(emptyList())
    private val _folders = MutableStateFlow<List<FlashcardFolder>>(emptyList())
    private val _flashcards = MutableStateFlow<List<Flashcard>>(emptyList())
    private val _memorisedCardIds = MutableStateFlow<Set<String>>(emptySet())

    // read only:
    val decks = _decks.asStateFlow()
    val folders = _folders.asStateFlow()
    val flashcards = _flashcards.asStateFlow()
    val memorisedCardIds = _memorisedCardIds.asStateFlow()

    fun addDeck(title: String, author: String): String? {
        // returns newly created deck id or null if validation fails
        if (title.isBlank() || author.isBlank()) return null

        val newDeck = FlashcardDeck(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            author = author.trim()
        )
        _decks.value += newDeck

        return newDeck.id
    }

    fun updateDeck(deckId: String, title: String, author: String) {
        if (title.isBlank() || author.isBlank()) return
        _decks.value = _decks.value.map { deck ->
            if (deck.id == deckId) {
                deck.copy(
                    title = title.trim(),
                    author = author.trim()
                )
            } else {
                deck
            }
        }
    }

    fun deleteDeck(deckId: String) {
        // get IDs of flashcards belonging to this deck
        val flashcardIds = _flashcards.value
            .filter { flashcard ->
                flashcard.deckId == deckId
            }
            .map { flashcard ->
                flashcard.id
            }
            .toSet()

        // delete the deck
        _decks.value = _decks.value.filter { deck ->
            deck.id != deckId
        }

        // delete its flashcards
        _flashcards.value = _flashcards.value.filter { flashcard ->
            flashcard.deckId != deckId
        }

        // remove memorisation progress for deleted flashcards
        _memorisedCardIds.value -= flashcardIds
    }

    fun addFolder(name: String, author: String): String? {
        if (name.isBlank() || author.isBlank()) return null
        val newFolder = FlashcardFolder(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            author = author.trim()
        )
        _folders.value += newFolder

        return newFolder.id
    }

    fun updateFolder(folderId: String, name: String, author: String) {
        if (name.isBlank() || author.isBlank()) return
        _folders.value = _folders.value.map { folder ->
            if (folder.id == folderId) {
                folder.copy(
                    name = name.trim(),
                    author = author.trim()
                )
            } else {
                folder
            }
        }
    }

    fun updateFolderDecks(folderId: String, selectedDeckIds: List<String>) {
        // sync folder membership with selected decks
        // deselected decks in folder moved back to main library
        if (_folders.value.none { it.id == folderId }) return
        _decks.value = _decks.value.map { deck ->
            when {
                deck.id in selectedDeckIds -> {
                    deck.copy(folderId = folderId)
                }

                deck.folderId == folderId -> {
                    deck.copy(folderId = null)
                }

                else -> deck
            }
        }
    }

    fun moveDecksToFolder(deckIds: List<String>, folderId: String) {
        if (_folders.value.none { it.id == folderId }) return
        _decks.value = _decks.value.map { deck ->
            if (deck.id in deckIds) {
                deck.copy(folderId = folderId)
            } else {
                deck
            }
        }
    }

    fun moveDeckToFolder(deckId: String, folderId: String?) {
        if (folderId != null &&
            _folders.value.none { it.id == folderId} ) return
        _decks.value = _decks.value.map { deck ->
            if (deck.id == deckId) {
                deck.copy(folderId = folderId)
            } else {
                deck
            }
        }
    }

    fun deleteFolder(folderId: String) {
        // remove the folder
        _folders.value = _folders.value.filter { folder ->
            folder.id != folderId
        }

        // move its decks back to the main library
        _decks.value = _decks.value.map { deck ->
            if (deck.folderId == folderId) {
                deck.copy(folderId = null)
            } else {
                deck
            }
        }
    }

    fun validateQuestion(type: CardType, question: String): String? {
        if (question.isNotBlank()) return null

        return when (type) {
            CardType.WORD -> "Enter a word."
            CardType.QUESTION_ANSWER -> "Enter a question."
            CardType.TRUE_FALSE -> "Enter a statement."
            CardType.FILL_IN_BLANK -> "Enter a sentence."
        }
    }

    fun validateAnswer(type: CardType, answer: String): String? {
        if (answer.isBlank()) {
            return when (type) {
                CardType.WORD -> "Enter the meaning."
                CardType.QUESTION_ANSWER -> "Enter an answer."
                CardType.TRUE_FALSE -> "Select True or False."
                CardType.FILL_IN_BLANK -> "Enter the missing word or phrase."
            }
        }

        if (type == CardType.TRUE_FALSE &&
            answer != "true" && answer != "false"
        ) {
            return "Select True or False."
        }

        return null
    }

    fun addFlashcard(deckId: String, type: CardType, question: String, answer: String): Boolean {
        if (_decks.value.none { it.id == deckId }) return false
        if (validateQuestion(type, question) != null) return false
        if (validateAnswer(type, answer) != null) return false

        val newFlashcard = Flashcard(
            id = UUID.randomUUID().toString(),
            deckId = deckId,
            type = type,
            question = question.trim(),
            answer = answer.trim()
        )
        _flashcards.value += newFlashcard
        return true
    }

    fun deleteFlashcard(flashcardId: String) {
        _flashcards.value = _flashcards.value.filter { flashcard ->
            flashcard.id != flashcardId
        }

        _memorisedCardIds.value -= flashcardId
    }

    fun updateFlashcard(flashcardId: String, type: CardType, question: String, answer: String): Boolean {
        if (_flashcards.value.none { it.id == flashcardId }) return false
        if (validateQuestion(type, question) != null) return false
        if (validateAnswer(type, answer) != null) return false

        _flashcards.value = _flashcards.value.map { flashcard ->
            if (flashcard.id == flashcardId) {
                flashcard.copy(
                    type = type,
                    question = question.trim(),
                    answer = answer.trim()
                )
            } else {
                flashcard
            }
        }
        return true
    }

    fun setCardMemorised(flashcardId: String, isMemorised: Boolean) {
        // track memorised flashcards using set of IDs to prevent duplicates
        if (_flashcards.value.none { it.id == flashcardId }) return
        _memorisedCardIds.value = if (isMemorised) {
            _memorisedCardIds.value + flashcardId
        } else {
            _memorisedCardIds.value - flashcardId
        }
    }
}