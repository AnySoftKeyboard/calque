package com.anysoftkeyboard.calque.ui.vault

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anysoftkeyboard.calque.data.models.UserWordState
import com.anysoftkeyboard.calque.data.room.repositories.RoomUserWordStateRepository
import com.anysoftkeyboard.calque.data.user.UserWordStateRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class VaultUiState(
    val words: List<UserWordState> = emptyList(),
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val removalFailed: Boolean = false,
    val removing: Set<String> = emptySet(),
)

sealed interface VaultUiEvent {
    data object Refresh : VaultUiEvent

    data class Unstar(val lemma: String) : VaultUiEvent
}

/** Keeps the saved list in sync with Room and handles removal through the shared repository. */
class VaultViewModel(
    private val repository: UserWordStateRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val state = MutableStateFlow(VaultUiState())
    val uiState = state.asStateFlow()
    private var loadJob: Job? = null

    fun onEvent(event: VaultUiEvent) {
        when (event) {
            VaultUiEvent.Refresh -> refresh()
            is VaultUiEvent.Unstar -> unstar(event.lemma)
        }
    }

    private fun refresh() {
        loadJob?.cancel()
        state.update { it.copy(isLoading = true, loadFailed = false) }
        loadJob =
            viewModelScope.launch {
                try {
                    val room = repository as? RoomUserWordStateRepository
                    if (room != null) {
                        room.observeStarredWords().collect(::showWords)
                    } else {
                        showWords(withContext(ioDispatcher) { repository.getStarredWords() })
                    }
                } catch (exception: CancellationException) {
                    throw exception
                } catch (_: Exception) {
                    state.update { it.copy(isLoading = false, loadFailed = true) }
                }
            }
    }

    private fun showWords(words: List<UserWordState>) {
        state.update { it.copy(words = words, isLoading = false) }
    }

    private fun unstar(lemma: String) {
        val current = state.value
        if (lemma in current.removing || current.words.none { it.lemma == lemma }) return
        state.update { it.copy(removing = it.removing + lemma, removalFailed = false) }
        viewModelScope.launch {
            try {
                withContext(ioDispatcher) { repository.setStarred(lemma, starred = false) }
                if (repository !is RoomUserWordStateRepository) refresh()
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                state.update { it.copy(removalFailed = true) }
            } finally {
                state.update { it.copy(removing = it.removing - lemma) }
            }
        }
    }
}
