package com.anysoftkeyboard.calque.ui.toolbox

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anysoftkeyboard.calque.reader.PronunciationResult
import com.anysoftkeyboard.calque.reader.PronunciationService
import com.anysoftkeyboard.calque.reader.SpeechSpeed
import com.anysoftkeyboard.calque.toolbox.NumberOdometerEngine
import com.anysoftkeyboard.calque.toolbox.OmniBarEngine
import com.anysoftkeyboard.calque.toolbox.OmniBarResult
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val MAX_ODOMETER_NUMBER = 999_999L
private const val QUERY_DELAY_MS = 250L
private const val PREVIEW_LIMIT = 100
private const val MAX_DATE_YEAR = 9999

enum class OdometerMode {
    NUMBER,
    TIME,
    DATE
}

@Immutable
data class ToolboxUiState(
    val query: String = "",
    val preview: OmniBarResult? = null,
    val searching: Boolean = false,
    val lookupFailed: Boolean = false,
    val showOdometer: Boolean = false,
    val mode: OdometerMode = OdometerMode.NUMBER,
    val input: String = "0",
    val feminine: Boolean = false,
    val audioResult: PronunciationResult? = null,
)

sealed interface ToolboxEvent {
    data class Query(val text: String) : ToolboxEvent

    data class OpenOdometer(val number: Long? = null) : ToolboxEvent

    data object Back : ToolboxEvent

    data class Mode(val value: OdometerMode) : ToolboxEvent

    data class Input(val text: String) : ToolboxEvent

    data class Feminine(val enabled: Boolean) : ToolboxEvent

    data class Increment(val amount: Long) : ToolboxEvent

    data object Randomize : ToolboxEvent

    data object Listen : ToolboxEvent
}

fun ToolboxUiState.spokenText(): String? =
    when (mode) {
        OdometerMode.NUMBER ->
            input
                .toLongOrNull()
                ?.takeIf { it in 0..MAX_ODOMETER_NUMBER }
                ?.let {
                    val agreement = NumberOdometerEngine.formatNumberWithAgreement(it)
                    if (feminine) {
                        val noun = if (it == 1L) "página" else "páginas"
                        "${agreement.feminineText} $noun"
                    } else {
                        val noun = if (it == 1L) "libro" else "libros"
                        "${agreement.masculineText} $noun"
                    }
                }
        OdometerMode.TIME ->
            runCatching { LocalTime.parse(input) }
                .getOrNull()
                ?.let { NumberOdometerEngine.formatClockTime(it.hour, it.minute).phrase }
        OdometerMode.DATE ->
            runCatching { LocalDate.parse(input) }
                .getOrNull()
                ?.takeIf { it.year in 1..MAX_DATE_YEAR }
                ?.let {
                    NumberOdometerEngine.formatDate(it.dayOfMonth, it.monthValue, it.year).phrase
                }
    }

class ToolboxViewModel(
    private val omniBar: OmniBarEngine,
    private val pronunciation: PronunciationService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val state = MutableStateFlow(ToolboxUiState())
    val uiState = state.asStateFlow()
    private var searchJob: Job? = null
    private var speechJob: Job? = null

    fun onEvent(event: ToolboxEvent) {
        when (event) {
            is ToolboxEvent.Query -> search(event.text.take(PREVIEW_LIMIT))
            is ToolboxEvent.OpenOdometer -> openOdometer(event.number)
            ToolboxEvent.Back -> {
                stopAudio()
                state.update { it.copy(showOdometer = false) }
            }
            is ToolboxEvent.Mode -> setMode(event.value)
            is ToolboxEvent.Input -> updateInput(event.text)
            is ToolboxEvent.Feminine -> {
                stopAudio()
                state.update { it.copy(feminine = event.enabled) }
            }
            is ToolboxEvent.Increment -> increment(event.amount)
            ToolboxEvent.Randomize ->
                updateInput(Random.nextLong(MAX_ODOMETER_NUMBER + 1).toString())
            ToolboxEvent.Listen -> listen()
        }
    }

    private fun search(query: String) {
        searchJob?.cancel()
        state.update {
            it.copy(
                query = query,
                preview = null,
                searching = query.isNotBlank(),
                lookupFailed = false
            )
        }
        if (query.isBlank()) return
        searchJob =
            viewModelScope.launch {
                delay(QUERY_DELAY_MS)
                val result = withContext(ioDispatcher) { runCatching { omniBar.route(query) } }
                state.update {
                    it.copy(
                        preview = result.getOrNull(),
                        searching = false,
                        lookupFailed = result.isFailure
                    )
                }
            }
    }

    private fun openOdometer(number: Long?) {
        if (number != null) {
            setMode(OdometerMode.NUMBER)
            updateInput(number.coerceIn(0, MAX_ODOMETER_NUMBER).toString())
        }
        state.update { it.copy(showOdometer = true) }
    }

    private fun setMode(mode: OdometerMode) {
        stopAudio()
        val input =
            when (mode) {
                OdometerMode.NUMBER -> "0"
                OdometerMode.TIME -> "12:00"
                OdometerMode.DATE -> LocalDate.now().toString()
            }
        state.update { it.copy(mode = mode, input = input) }
    }

    private fun updateInput(text: String) {
        stopAudio()
        val input =
            when (state.value.mode) {
                OdometerMode.NUMBER ->
                    text.filter { it in '0'..'9' }.take(MAX_ODOMETER_NUMBER.toString().length)
                OdometerMode.TIME -> text.take("HH:mm".length)
                OdometerMode.DATE -> text.take("yyyy-MM-dd".length)
            }
        state.update { it.copy(input = input) }
    }

    private fun increment(amount: Long) {
        val number = state.value.input.toLongOrNull() ?: 0L
        updateInput((number + amount).coerceIn(0, MAX_ODOMETER_NUMBER).toString())
    }

    private fun listen() {
        val text = state.value.spokenText() ?: return
        stopAudio()
        speechJob =
            viewModelScope.launch {
                val result = pronunciation.speak(text, SpeechSpeed.NORMAL)
                state.update { it.copy(audioResult = result) }
            }
    }

    fun stopAudio() {
        speechJob?.cancel()
        pronunciation.stop()
        state.update { it.copy(audioResult = null) }
    }

    override fun onCleared() {
        pronunciation.close()
        super.onCleared()
    }
}
