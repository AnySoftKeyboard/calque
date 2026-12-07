package com.anysoftkeyboard.calque.ui.reader

import com.anysoftkeyboard.calque.data.models.CognateRule
import com.anysoftkeyboard.calque.data.models.CuratedLesson
import com.anysoftkeyboard.calque.di.AppContainer
import com.anysoftkeyboard.calque.di.DefaultAppContainer
import com.anysoftkeyboard.calque.di.InMemoryCognateRulesRepository
import com.anysoftkeyboard.calque.di.InMemoryCuratedLessonsRepository
import com.anysoftkeyboard.calque.di.InMemoryDictionaryRepository
import com.anysoftkeyboard.calque.di.InMemoryFalseCognatesRepository
import com.anysoftkeyboard.calque.di.InMemoryUserWordStateRepository
import com.anysoftkeyboard.calque.linguistics.DictionaryEntry
import com.anysoftkeyboard.calque.linguistics.UserWordStatus
import com.anysoftkeyboard.calque.reader.CurriculumCatalog
import com.anysoftkeyboard.calque.reader.GreetingConversation
import com.anysoftkeyboard.calque.reader.PronunciationResult
import com.anysoftkeyboard.calque.reader.PronunciationService
import com.anysoftkeyboard.calque.reader.ReaderMode
import com.anysoftkeyboard.calque.reader.ReadingSource
import com.anysoftkeyboard.calque.reader.SpeechSpeed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModelTest {

    private lateinit var testDispatcher: TestDispatcher

    private val sampleLesson =
        CuratedLesson(
            lessonId = "lvl0_01_svo",
            level = 0,
            sequenceOrder = 1,
            title = "Basic SVO",
            targetConcept = "Subject Verb Object",
            contentJson =
                """
                [
                  {
                    "sentenceEs": "El hotel es excelente.",
                    "translationEn": "The hotel is excellent.",
                    "interlinearGloss": [
                      {"es": "El", "en": "The"},
                      {"es": "hotel", "en": "hotel"},
                      {"es": "es", "en": "is"},
                      {"es": "excelente", "en": "excellent"}
                    ],
                    "grammarCallout": "Zero-translation cognates"
                  },
                  {
                    "sentenceEs": "La música es fantástica.",
                    "translationEn": "The music is fantastic.",
                    "interlinearGloss": [
                      {"es": "La", "en": "The"},
                      {"es": "música", "en": "music"},
                      {"es": "es", "en": "is"},
                      {"es": "fantástica", "en": "fantastic"}
                    ]
                  }
                ]
                """
                    .trimIndent(),
        )

    private val dictionaryEntries =
        listOf(
            DictionaryEntry(
                surfaceForm = "hotel",
                lemma = "hotel",
                pos = "noun",
                grammarInfo = "masculine",
                englishGloss = "hotel",
                isCognate = true,
                frequencyRank = 50,
            ),
            DictionaryEntry(
                surfaceForm = "excelente",
                lemma = "excelente",
                pos = "adj",
                grammarInfo = null,
                englishGloss = "excellent",
                isCognate = true,
                frequencyRank = 100,
            ),
        )

    private val cognateRules =
        listOf(
            CognateRule(
                ruleId = "tion_to_cion",
                englishSuffix = "-tion",
                spanishSuffix = "-ción",
                genderRule = "feminine",
                spellingNote = "Accent on o",
                examplesJson = "[]",
            ),
        )

    private fun createContainer(
        lessons: List<CuratedLesson> = listOf(sampleLesson),
    ): DefaultAppContainer {
        return DefaultAppContainer(
            curatedLessons = InMemoryCuratedLessonsRepository(lessons),
            dictionary = InMemoryDictionaryRepository(dictionaryEntries),
            falseCognates = InMemoryFalseCognatesRepository(emptyList()),
            cognateRules = InMemoryCognateRulesRepository(cognateRules),
            userWordState = InMemoryUserWordStateRepository(),
        )
    }

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun listenReadsTheCurrentSentenceAndReportsMissingVoice() =
        runTest(testDispatcher) {
            val calls = mutableListOf<Pair<String, SpeechSpeed>>()
            val service =
                object : PronunciationService {
                    override suspend fun speak(
                        text: String,
                        speed: SpeechSpeed
                    ): PronunciationResult {
                        calls.add(text to speed)
                        return PronunciationResult.VOICE_NOT_INSTALLED
                    }

                    override fun stop() = Unit

                    override fun close() = Unit
                }
            val model = ReaderViewModel(createContainer(), testDispatcher, testDispatcher, service)
            model.onEvent(ReaderUiEvent.SelectLesson(sampleLesson))
            advanceUntilIdle()

            model.onEvent(ReaderUiEvent.ListenToSentence(SpeechSpeed.SLOW))
            advanceUntilIdle()

            assertEquals(listOf("El hotel es excelente." to SpeechSpeed.SLOW), calls)
            assertEquals(
                PronunciationResult.VOICE_NOT_INSTALLED,
                model.uiState.value.pronunciationResult
            )
        }

    @Test
    fun initialState_loadsCurriculumSuccessfully() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)

            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isLoading)
            assertEquals(ReaderTab.CURRICULUM, state.currentTab)
            assertEquals(1, state.curriculumLessons.size)
            assertEquals("lvl0_01_svo", state.curriculumLessons.first().lessonId)
            assertNull(state.errorMessage)
        }

    @Test
    fun onEvent_selectLesson_startsActiveSession() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()

            viewModel.onEvent(ReaderUiEvent.SelectLesson(sampleLesson))
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(ReaderTab.ACTIVE_SESSION, state.currentTab)
            assertNotNull(state.activeSession)

            val active = state.activeSession!!
            assertEquals("Basic SVO", active.title)
            assertEquals(2, active.sentences.size)
            assertEquals(0, active.currentSentenceIndex)
            assertEquals("El hotel es excelente.", active.currentSentence?.textEs)
        }

    @Test
    fun onEvent_selectLessonById_successAndFailure() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()

            viewModel.onEvent(ReaderUiEvent.SelectLessonById("lvl0_01_svo"))
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(ReaderTab.ACTIVE_SESSION, state.currentTab)
            assertEquals("Basic SVO", state.activeSession?.title)

            viewModel.onEvent(ReaderUiEvent.SelectLessonById("non_existent_id"))
            advanceUntilIdle()

            val errorState = viewModel.uiState.value
            assertNotNull(errorState.errorMessage)
            assertTrue(errorState.errorMessage!!.contains("non_existent_id"))
        }

    @Test
    fun onEvent_startRawText_buildsEnrichedSentences() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()

            viewModel.onEvent(
                ReaderUiEvent.StartRawText(
                    title = "Raw Spanish Snippet",
                    content = "El hotel es excelente. La música es buena.",
                )
            )
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(ReaderTab.ACTIVE_SESSION, state.currentTab)
            val active = state.activeSession
            assertNotNull(active)
            assertEquals("Raw Spanish Snippet", active!!.title)
            assertEquals(2, active.sentences.size)
            assertTrue(container.userCustomTextRepository.getAll().isEmpty())
        }

    @Test
    fun savedPassageCanBeReopenedAndDeletedAfterReaderRecreation() =
        runTest(testDispatcher) {
            val container = createContainer()
            val first = ReaderViewModel(container, testDispatcher, testDispatcher)
            val text = "¡Hola! Leo en casa."
            first.onEvent(ReaderUiEvent.StartRawText("Pasted text", "  $text  ", save = true))
            advanceUntilIdle()
            assertTrue(first.uiState.value.activeSession?.source is ReadingSource.CustomText)

            val reopened = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()
            val saved = reopened.uiState.value.savedPassages.single()
            assertEquals(text, saved.originalSpanish)
            reopened.onEvent(ReaderUiEvent.OpenSavedPassage(saved))
            advanceUntilIdle()
            assertEquals("¡Hola!", reopened.uiState.value.activeSession?.currentSentence?.textEs)
            assertEquals(listOf(saved), container.userCustomTextRepository.getAll())

            reopened.onEvent(ReaderUiEvent.CloseSession)
            advanceUntilIdle()
            reopened.onEvent(ReaderUiEvent.DeleteSavedPassage(saved.textId))
            advanceUntilIdle()
            assertTrue(reopened.uiState.value.savedPassages.isEmpty())
            assertTrue(container.userCustomTextRepository.getAll().isEmpty())
        }

    @Test
    fun blankPassageDoesNotStartASession() =
        runTest(testDispatcher) {
            val model = ReaderViewModel(createContainer(), testDispatcher, testDispatcher)
            advanceUntilIdle()

            model.onEvent(ReaderUiEvent.StartRawText("Pasted text", " \n\t"))
            advanceUntilIdle()

            assertEquals(ReaderTab.CURRICULUM, model.uiState.value.currentTab)
            assertFalse(model.uiState.value.openingRawText)
            assertNull(model.uiState.value.activeSession)
        }

    @Test
    fun passageCanBeRetriedAfterSessionCreationFails() =
        runTest(testDispatcher) {
            val container = createContainer()
            var fail = true
            val source =
                object : AppContainer by container {
                    override fun createReaderSession(source: ReadingSource) =
                        if (fail) error("Dictionary unavailable")
                        else container.createReaderSession(source)
                }
            val model = ReaderViewModel(source, testDispatcher, testDispatcher)
            val event = ReaderUiEvent.StartRawText("Pasted text", "  ¡Hola! Leo en casa.  ")
            advanceUntilIdle()

            model.onEvent(event)
            assertTrue(model.uiState.value.openingRawText)
            advanceUntilIdle()
            assertTrue(model.uiState.value.rawTextOpenFailed)
            assertFalse(model.uiState.value.openingRawText)
            assertEquals(ReaderTab.CURRICULUM, model.uiState.value.currentTab)

            fail = false
            model.onEvent(event)
            advanceUntilIdle()
            val state = model.uiState.value
            assertFalse(state.rawTextOpenFailed)
            assertEquals(ReaderTab.ACTIVE_SESSION, state.currentTab)
            assertEquals(
                listOf("¡Hola!", "Leo en casa."),
                state.activeSession?.sentences?.map { it.textEs }
            )
        }

    @Test
    fun onEvent_sentenceNavigation_progressionAndBounds() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()
            viewModel.onEvent(ReaderUiEvent.SelectLesson(sampleLesson))
            advanceUntilIdle()

            // Jump to sentence 1
            viewModel.onEvent(ReaderUiEvent.JumpToSentence(1))
            assertEquals(1, viewModel.uiState.value.activeSession?.currentSentenceIndex)

            // Previous sentence
            viewModel.onEvent(ReaderUiEvent.PreviousSentence)
            assertEquals(0, viewModel.uiState.value.activeSession?.currentSentenceIndex)

            // Previous sentence when at 0 does nothing
            viewModel.onEvent(ReaderUiEvent.PreviousSentence)
            assertEquals(0, viewModel.uiState.value.activeSession?.currentSentenceIndex)

            // Next sentence advances to 1
            viewModel.onEvent(ReaderUiEvent.NextSentence)
            assertEquals(1, viewModel.uiState.value.activeSession?.currentSentenceIndex)
            assertFalse(viewModel.uiState.value.activeSession?.isCompleted == true)

            // Next sentence when at end marks completed
            viewModel.onEvent(ReaderUiEvent.NextSentence)
            assertTrue(viewModel.uiState.value.activeSession?.isCompleted == true)
        }

    @Test
    fun onEvent_togglesAndModes() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()
            viewModel.onEvent(ReaderUiEvent.SelectLesson(sampleLesson))
            advanceUntilIdle()

            val activeInitial = viewModel.uiState.value.activeSession!!
            assertFalse(activeInitial.showInterlinear)
            assertFalse(activeInitial.showTranslation)

            viewModel.onEvent(ReaderUiEvent.ToggleInterlinear)
            assertTrue(viewModel.uiState.value.activeSession!!.showInterlinear)

            viewModel.onEvent(ReaderUiEvent.ToggleTranslation)
            assertTrue(viewModel.uiState.value.activeSession!!.showTranslation)

            viewModel.onEvent(ReaderUiEvent.SetReaderMode(ReaderMode.PARAGRAPH))
            assertEquals(ReaderMode.PARAGRAPH, viewModel.uiState.value.activeSession!!.readerMode)
        }

    @Test
    fun onEvent_setMirrorHeld_revealsGlossAndTranslationOnlyWhileHeld() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()
            viewModel.onEvent(ReaderUiEvent.SelectLesson(sampleLesson))
            advanceUntilIdle()

            val initial = viewModel.uiState.value.activeSession!!
            assertFalse(initial.isGlossVisible)
            assertFalse(initial.isTranslationVisible)

            viewModel.onEvent(ReaderUiEvent.SetMirrorHeld(true))
            val held = viewModel.uiState.value.activeSession!!
            assertTrue(held.isMirrorHeld)
            assertTrue(held.isGlossVisible)
            assertTrue(held.isTranslationVisible)
            // Holding must not flip the pinned toggles.
            assertFalse(held.showInterlinear)
            assertFalse(held.showTranslation)

            viewModel.onEvent(ReaderUiEvent.SetMirrorHeld(false))
            val released = viewModel.uiState.value.activeSession!!
            assertFalse(released.isMirrorHeld)
            assertFalse(released.isGlossVisible)
            assertFalse(released.isTranslationVisible)
        }

    @Test
    fun onEvent_setMirrorHeld_keepsPinnedGlossVisibleAfterRelease() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()
            viewModel.onEvent(ReaderUiEvent.SelectLesson(sampleLesson))
            advanceUntilIdle()
            viewModel.onEvent(ReaderUiEvent.ToggleInterlinear)

            viewModel.onEvent(ReaderUiEvent.SetMirrorHeld(true))
            viewModel.onEvent(ReaderUiEvent.SetMirrorHeld(false))

            assertTrue(viewModel.uiState.value.activeSession!!.isGlossVisible)
        }

    @Test
    fun onEvent_setMirrorHeld_withoutSessionIsIgnored() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()

            viewModel.onEvent(ReaderUiEvent.SetMirrorHeld(true))

            assertNull(viewModel.uiState.value.activeSession)
        }

    @Test
    fun onEvent_tokenSelectionAndInspection() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()
            viewModel.onEvent(ReaderUiEvent.SelectLesson(sampleLesson))
            advanceUntilIdle()

            val active = viewModel.uiState.value.activeSession!!
            val hotelIndex =
                active.currentSentence!!.tokens.indexOfFirst { it.text.trim() == "hotel" }
            assertTrue("hotel token should exist", hotelIndex >= 0)

            // Select "hotel" token
            viewModel.onEvent(ReaderUiEvent.SelectToken(hotelIndex))
            advanceUntilIdle()

            val activeWithToken = viewModel.uiState.value.activeSession!!
            assertEquals(hotelIndex, activeWithToken.selectedTokenIndex)
            assertNotNull(activeWithToken.activeInspection)
            assertEquals("hotel", activeWithToken.activeInspection?.lemma)

            // Clicking the same token toggles it off
            viewModel.onEvent(ReaderUiEvent.SelectToken(hotelIndex))
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.activeSession!!.selectedTokenIndex)
            assertNull(viewModel.uiState.value.activeSession!!.activeInspection)

            // Select again and clear
            viewModel.onEvent(ReaderUiEvent.SelectToken(hotelIndex))
            advanceUntilIdle()
            viewModel.onEvent(ReaderUiEvent.ClearSelection)
            assertNull(viewModel.uiState.value.activeSession!!.selectedTokenIndex)
        }

    @Test
    fun onEvent_starredAndWordStatusUpdates() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()
            viewModel.onEvent(ReaderUiEvent.SelectLesson(sampleLesson))
            advanceUntilIdle()

            val active = viewModel.uiState.value.activeSession!!
            val hotelIndex =
                active.currentSentence!!.tokens.indexOfFirst { it.text.trim() == "hotel" }
            assertTrue("hotel token should exist", hotelIndex >= 0)

            // Inspect token "hotel"
            viewModel.onEvent(ReaderUiEvent.SelectToken(hotelIndex))
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.activeSession!!.activeInspection?.isStarred == true)

            // Toggle starred
            viewModel.onEvent(ReaderUiEvent.ToggleStarred("hotel"))
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.activeSession!!.activeInspection?.isStarred == true)
            val savedState = container.userWordStateRepository.getWordState("hotel")
            assertNotNull(savedState)
            assertTrue(savedState?.starred == true)

            // Update word status to MASTERED
            viewModel.onEvent(ReaderUiEvent.UpdateWordStatus("hotel", UserWordStatus.MASTERED))
            advanceUntilIdle()

            assertEquals(
                UserWordStatus.MASTERED,
                viewModel.uiState.value.activeSession!!.activeInspection?.userStatus
            )
            assertEquals(
                UserWordStatus.MASTERED,
                container.userWordStateRepository.getWordState("hotel")?.status
            )
        }

    @Test
    fun onEvent_closeSession_returnsToCurriculum() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()
            viewModel.onEvent(ReaderUiEvent.SelectLesson(sampleLesson))
            advanceUntilIdle()

            assertEquals(ReaderTab.ACTIVE_SESSION, viewModel.uiState.value.currentTab)

            viewModel.onEvent(ReaderUiEvent.CloseSession)
            advanceUntilIdle()

            assertEquals(ReaderTab.CURRICULUM, viewModel.uiState.value.currentTab)
            assertNull(viewModel.uiState.value.activeSession)
        }

    @Test
    fun onEvent_refreshCurriculum_doesNotLeaveActiveSession() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()
            viewModel.onEvent(ReaderUiEvent.SelectLesson(sampleLesson))
            advanceUntilIdle()

            viewModel.onEvent(ReaderUiEvent.RefreshCurriculum)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(ReaderTab.ACTIVE_SESSION, state.currentTab)
            assertNotNull(state.activeSession)
            assertEquals(1, state.curriculumLessons.size)
        }

    @Test
    fun onEvent_sentenceChangeWhileInspecting_dropsStaleInspection() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()
            viewModel.onEvent(ReaderUiEvent.SelectLesson(sampleLesson))
            advanceUntilIdle()
            val hotelIndex =
                viewModel.uiState.value.activeSession!!.currentSentence!!.tokens.indexOfFirst {
                    it.text.trim() == "hotel"
                }

            // The inspection coroutine has been queued but not run yet.
            viewModel.onEvent(ReaderUiEvent.SelectToken(hotelIndex))
            viewModel.onEvent(ReaderUiEvent.NextSentence)
            advanceUntilIdle()

            val active = viewModel.uiState.value.activeSession!!
            assertEquals(1, active.currentSentenceIndex)
            assertNull(active.selectedTokenIndex)
            assertNull(active.activeInspection)
        }

    @Test
    fun conversationLesson_attachesReplyExerciseEvaluatesAndSpeaks() =
        runTest(testDispatcher) {
            val spoken = mutableListOf<String>()
            val service =
                object : PronunciationService {
                    override suspend fun speak(
                        text: String,
                        speed: SpeechSpeed,
                    ): PronunciationResult {
                        spoken.add(text)
                        return PronunciationResult.COMPLETED
                    }

                    override fun stop() = Unit

                    override fun close() = Unit
                }
            val container = createContainer()
            val viewModel =
                ReaderViewModel(container, testDispatcher, testDispatcher, pronunciation = service)
            advanceUntilIdle()

            viewModel.onEvent(ReaderUiEvent.SelectLesson(GreetingConversation.lesson))
            advanceUntilIdle()

            val active = viewModel.uiState.value.activeSession!!
            assertNotNull(active.replyExercise)

            viewModel.onEvent(ReaderUiEvent.SelectReplyOption("bien_y_tu"))
            val afterOption = viewModel.uiState.value.activeSession!!
            assertEquals("bien_y_tu", afterOption.selectedReplyId)
            assertTrue(afterOption.replyEvaluation?.accepted == true)

            viewModel.onEvent(ReaderUiEvent.UpdateCustomReply("¡Hola! Todo bien."))
            viewModel.onEvent(ReaderUiEvent.SubmitCustomReply)
            val afterCustom = viewModel.uiState.value.activeSession!!
            assertNull(afterCustom.selectedReplyId)
            assertTrue(afterCustom.replyEvaluation?.accepted == true)

            viewModel.onEvent(ReaderUiEvent.ListenToText("¡Hola! Todo bien."))
            advanceUntilIdle()
            assertEquals(listOf("¡Hola! Todo bien."), spoken)
        }

    @Test
    fun closeSession_preservesLastReadingSourceForResume() =
        runTest(testDispatcher) {
            val container = createContainer()
            val viewModel = ReaderViewModel(container, testDispatcher, testDispatcher)
            advanceUntilIdle()

            assertNull(viewModel.uiState.value.lastReadingSource)

            viewModel.onEvent(ReaderUiEvent.SelectLesson(GreetingConversation.lesson))
            advanceUntilIdle()
            viewModel.onEvent(ReaderUiEvent.CloseSession)
            advanceUntilIdle()

            val lastSource = viewModel.uiState.value.lastReadingSource
            assertNotNull(lastSource)
            assertEquals("Say hello and check in", CurriculumCatalog.displayTitle(lastSource!!))

            viewModel.onEvent(ReaderUiEvent.ResumeLastSession)
            advanceUntilIdle()
            assertEquals(ReaderTab.ACTIVE_SESSION, viewModel.uiState.value.currentTab)
            assertEquals(
                "Say hello and check in",
                viewModel.uiState.value.activeSession?.title,
            )
        }
}
