package com.renqingshigu.app.feature.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.renqingshigu.app.core.data.LedgerRepository
import com.renqingshigu.app.core.model.Entry
import com.renqingshigu.app.core.model.Event
import com.renqingshigu.app.core.model.Person
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DuplicatePrompt(
    val personName: String,
    val amountCents: Long
)

data class SavedFlash(
    val entryId: String,
    val personName: String,
    val amountCents: Long
)

data class EntryUiState(
    val loading: Boolean = true,
    val event: Event? = null,
    val people: List<Person> = emptyList(),
    val name: String = "",
    val selectedPersonId: String? = null,
    val amountText: String = "",
    val amountCents: Long = 0,
    val item: String = "",
    val note: String = "",
    val eventTotalCents: Long = 0,
    val eventPersonCount: Int = 0,
    val saving: Boolean = false,
    val duplicatePrompt: DuplicatePrompt? = null,
    val lastSaved: SavedFlash? = null
) {
    val canSave: Boolean
        get() = event != null && name.isNotBlank() && amountCents > 0 && !saving
}

class EntryViewModel(
    private val repository: LedgerRepository,
    private val eventId: String,
    personId: String?
) : ViewModel() {

    private data class LastSave(
        val personId: String,
        val amountCents: Long,
        val at: Long
    )

    private val _uiState = MutableStateFlow(EntryUiState())
    val uiState: StateFlow<EntryUiState> = _uiState.asStateFlow()

    private var lastSave: LastSave? = null

    init {
        viewModelScope.launch {
            val event = repository.event(eventId)
            val person = personId?.let { repository.person(it) }
            _uiState.update {
                it.copy(
                    loading = false,
                    event = event,
                    name = person?.name ?: it.name,
                    selectedPersonId = person?.id ?: it.selectedPersonId
                )
            }
        }

        viewModelScope.launch {
            repository.observePeople().collect { people ->
                _uiState.update { current ->
                    current.copy(
                        people = people,
                        selectedPersonId = current.selectedPersonId?.takeIf { selectedId ->
                            people.any { it.id == selectedId }
                        }
                    )
                }
            }
        }

        viewModelScope.launch {
            repository.observeEventEntries(eventId).collect { entries ->
                _uiState.update {
                    it.copy(
                        eventTotalCents = entries.sumOf { item -> item.entry.amountCents },
                        eventPersonCount = entries
                            .map { item -> item.entry.personId }
                            .distinct()
                            .size
                    )
                }
            }
        }
    }

    fun setName(value: String) {
        _uiState.update { current ->
            val selectedName = current.selectedPersonId
                ?.let { id -> current.people.firstOrNull { it.id == id }?.name }
            current.copy(
                name = value,
                selectedPersonId = if (selectedName == value) current.selectedPersonId else null
            )
        }
    }

    fun selectPerson(person: Person) {
        _uiState.update {
            it.copy(name = person.name, selectedPersonId = person.id)
        }
    }

    fun pressKey(key: String) {
        _uiState.update { current ->
            val text = current.amountText
            val next = when (key) {
                "back" -> text.dropLast(1)
                "." -> when {
                    text.isEmpty() -> "0."
                    text.contains('.') -> text
                    else -> "$text."
                }

                else -> {
                    val fraction = text.substringAfter('.', "")
                    val digitCount = text.count { it.isDigit() }
                    when {
                        fraction.length >= 2 -> text
                        digitCount >= 8 -> text
                        text == "0" -> key
                        else -> text + key
                    }
                }
            }
            current.copy(
                amountText = next,
                amountCents = parseCents(next),
                duplicatePrompt = null
            )
        }
    }

    fun setAmountChip(yuan: Long) {
        _uiState.update {
            it.copy(
                amountText = yuan.toString(),
                amountCents = yuan * 100,
                duplicatePrompt = null
            )
        }
    }

    fun setItem(value: String) {
        _uiState.update { it.copy(item = value) }
    }

    fun setNote(value: String) {
        _uiState.update { it.copy(note = value) }
    }

    fun save(force: Boolean = false) {
        val current = _uiState.value
        val event = current.event ?: return
        val name = current.name.trim()
        val amountCents = parseCents(current.amountText)
        if (name.isEmpty() || amountCents <= 0 || current.saving) return

        val existing = current.selectedPersonId
            ?.let { id -> current.people.firstOrNull { it.id == id } }
            ?: current.people.firstOrNull { it.name == name }

        if (!force && existing != null) {
            val last = lastSave
            if (
                last != null &&
                last.personId == existing.id &&
                last.amountCents == amountCents &&
                System.currentTimeMillis() - last.at < DUPLICATE_WINDOW_MS
            ) {
                _uiState.update {
                    it.copy(duplicatePrompt = DuplicatePrompt(existing.name, amountCents))
                }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(saving = true) }
            val now = System.currentTimeMillis()
            val person = if (existing != null) {
                existing
            } else {
                val newPerson = Person(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    createdAt = now,
                    updatedAt = now
                )
                repository.savePerson(newPerson)
                newPerson
            }

            val entry = Entry(
                id = UUID.randomUUID().toString(),
                eventId = event.id,
                personId = person.id,
                direction = event.direction,
                amountCents = amountCents,
                item = current.item.trim().ifBlank { null },
                note = current.note.trim().ifBlank { null },
                occurredAt = now,
                createdAt = now,
                updatedAt = now
            )
            repository.saveEntry(entry)
            lastSave = LastSave(person.id, amountCents, now)

            _uiState.update {
                it.copy(
                    saving = false,
                    name = "",
                    selectedPersonId = null,
                    amountText = "",
                    amountCents = 0,
                    item = "",
                    note = "",
                    duplicatePrompt = null,
                    lastSaved = SavedFlash(entry.id, person.name, amountCents)
                )
            }
        }
    }

    fun dismissDuplicate() {
        _uiState.update { it.copy(duplicatePrompt = null) }
    }

    fun undo() {
        val flash = _uiState.value.lastSaved ?: return
        viewModelScope.launch {
            repository.softDeleteEntry(flash.entryId, System.currentTimeMillis())
            lastSave = null
            _uiState.update { current ->
                val person = current.people.firstOrNull { it.name == flash.personName }
                current.copy(
                    lastSaved = null,
                    name = flash.personName,
                    selectedPersonId = person?.id,
                    amountText = centsToInput(flash.amountCents),
                    amountCents = flash.amountCents
                )
            }
        }
    }

    fun dismissSaved() {
        _uiState.update { it.copy(lastSaved = null) }
    }

    private fun parseCents(text: String): Long {
        if (text.isBlank()) return 0
        val parts = text.split('.')
        val yuan = parts.getOrNull(0)?.toLongOrNull() ?: 0L
        val fraction = (parts.getOrNull(1) ?: "").padEnd(2, '0').take(2)
        val fen = fraction.toLongOrNull() ?: 0L
        return yuan * 100 + fen
    }

    private fun centsToInput(cents: Long): String {
        val yuan = cents / 100
        val fen = cents % 100
        return if (fen == 0L) {
            yuan.toString()
        } else {
            "$yuan.${fen.toString().padStart(2, '0')}"
        }
    }

    private companion object {
        const val DUPLICATE_WINDOW_MS = 30_000L
    }
}
