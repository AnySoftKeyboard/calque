package com.anysoftkeyboard.calque.ui.vault

import androidx.lifecycle.ViewModelStore
import com.anysoftkeyboard.calque.data.user.UserWordStateRepository
import com.anysoftkeyboard.calque.di.InMemoryUserWordStateRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VaultViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()
    private val repository = InMemoryUserWordStateRepository()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    private fun viewModel(source: UserWordStateRepository = repository) =
        VaultViewModel(source, dispatcher).also { store.put("vault", it) }

    @Test
    fun refreshShowsOnlyStarredWordsWithTheirSavedSentence() =
        runTest(dispatcher) {
            repository.setStarred("libro", true, "Leo un libro.")
            repository.recordEncounter("leo")
            val model = viewModel()

            model.onEvent(VaultUiEvent.Refresh)
            advanceUntilIdle()

            val word = model.uiState.value.words.single()
            assertEquals("libro", word.lemma)
            assertEquals("Leo un libro.", word.savedContextSentence)
            assertFalse(model.uiState.value.isLoading)
        }

    @Test
    fun unstarRemovesWordFromVaultAndRetainsItsReadingHistory() =
        runTest(dispatcher) {
            repository.setStarred("libro", true, "Leo un libro.")
            val model = viewModel()
            model.onEvent(VaultUiEvent.Refresh)
            advanceUntilIdle()

            model.onEvent(VaultUiEvent.Unstar("libro"))
            advanceUntilIdle()

            assertTrue(model.uiState.value.words.isEmpty())
            val saved = checkNotNull(repository.getWordState("libro"))
            assertFalse(saved.starred)
            assertEquals("Leo un libro.", saved.savedContextSentence)
            assertEquals(1, saved.encounterCount)
        }

    @Test
    fun refreshRecoversAfterLoadFailure() =
        runTest(dispatcher) {
            var fail = true
            val source =
                object : UserWordStateRepository by repository {
                    override fun getStarredWords() =
                        if (fail) error("Read failed") else repository.getStarredWords()
                }
            val model = viewModel(source)
            model.onEvent(VaultUiEvent.Refresh)
            advanceUntilIdle()
            assertTrue(model.uiState.value.loadFailed)

            fail = false
            model.onEvent(VaultUiEvent.Refresh)
            advanceUntilIdle()

            assertFalse(model.uiState.value.loadFailed)
            assertFalse(model.uiState.value.isLoading)
        }
}
