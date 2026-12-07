package com.anysoftkeyboard.calque.ui.toolbox

import com.anysoftkeyboard.calque.di.DefaultAppContainer
import com.anysoftkeyboard.calque.reader.PronunciationResult
import com.anysoftkeyboard.calque.reader.PronunciationService
import com.anysoftkeyboard.calque.reader.SpeechSpeed
import com.anysoftkeyboard.calque.toolbox.OmniBarResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ToolboxViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val played = mutableListOf<String>()
    private val audio =
        object : PronunciationService {
            override suspend fun speak(text: String, speed: SpeechSpeed): PronunciationResult {
                played.add(text)
                return PronunciationResult.COMPLETED
            }

            override fun stop() = Unit

            override fun close() = Unit
        }

    @Before fun setUp() = Dispatchers.setMain(dispatcher)

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun newestQuerySeedsOdometerAndPlaysSelectedAgreement() =
        runTest(dispatcher) {
            val model = ToolboxViewModel(DefaultAppContainer().omniBarEngine, audio, dispatcher)
            model.onEvent(ToolboxEvent.Query("492"))
            model.onEvent(ToolboxEvent.Query("201"))
            advanceUntilIdle()
            val result = model.uiState.value.preview as OmniBarResult.NumberResult
            assertEquals(201L, result.number)

            model.onEvent(ToolboxEvent.OpenOdometer(result.number))
            assertTrue(model.uiState.value.showOdometer)
            assertEquals("doscientos un libros", model.uiState.value.spokenText())
            model.onEvent(ToolboxEvent.Feminine(true))
            model.onEvent(ToolboxEvent.Listen)
            advanceUntilIdle()
            assertEquals(listOf("doscientas una páginas"), played)
        }

    @Test
    fun incrementsClampAtMaximumAndBlankInputCannotPlay() =
        runTest(dispatcher) {
            val model = ToolboxViewModel(DefaultAppContainer().omniBarEngine, audio, dispatcher)
            model.onEvent(ToolboxEvent.OpenOdometer(999_998))
            model.onEvent(ToolboxEvent.Increment(10))
            assertEquals("999999", model.uiState.value.input)
            model.onEvent(ToolboxEvent.Input(""))
            model.onEvent(ToolboxEvent.Listen)
            advanceUntilIdle()
            assertTrue(played.isEmpty())
        }

    @Test
    fun oneUsesSingularNouns() {
        assertEquals("un libro", ToolboxUiState(input = "1").spokenText())
        assertEquals("una página", ToolboxUiState(input = "1", feminine = true).spokenText())
    }

    @Test
    fun timeAndDateRejectInvalidValues() {
        assertNull(ToolboxUiState(mode = OdometerMode.TIME, input = "25:00").spokenText())
        assertNull(ToolboxUiState(mode = OdometerMode.DATE, input = "2025-02-29").spokenText())
        assertEquals(
            "Es mediodía",
            ToolboxUiState(mode = OdometerMode.TIME, input = "12:00").spokenText()
        )
        assertEquals(
            "el 29 de febrero de 2024",
            ToolboxUiState(mode = OdometerMode.DATE, input = "2024-02-29").spokenText()
        )
    }
}
