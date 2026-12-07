package com.anysoftkeyboard.calque.ui.toolbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anysoftkeyboard.calque.R
import com.anysoftkeyboard.calque.reader.PronunciationResult
import com.anysoftkeyboard.calque.ui.theme.CalqueTheme

@Composable
internal fun NumberOdometer(state: ToolboxUiState, onEvent: (ToolboxEvent) -> Unit) {
    TextButton(onClick = { onEvent(ToolboxEvent.Back) }) {
        Text(stringResource(R.string.toolbox_back))
    }
    Text(stringResource(R.string.toolbox_odometer), fontSize = 24.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (mode in OdometerMode.entries) {
            FilterChip(
                selected = state.mode == mode,
                onClick = { onEvent(ToolboxEvent.Mode(mode)) },
                label = { Text(stringResource(mode.label())) },
            )
        }
    }
    OdometerInput(state, onEvent)
    if (state.mode == OdometerMode.NUMBER) NumberControls(state, onEvent)
    val phrase = state.spokenText()
    if (phrase != null) Text(phrase, color = CalqueTheme.colors.textPrimary, fontSize = 22.sp)
    TextButton(onClick = { onEvent(ToolboxEvent.Listen) }, enabled = phrase != null) {
        Text(stringResource(R.string.pronunciation_listen))
    }
    val audioMessage =
        when (state.audioResult) {
            PronunciationResult.VOICE_NOT_INSTALLED -> R.string.pronunciation_no_voice
            PronunciationResult.FAILED -> R.string.pronunciation_failed
            else -> null
        }
    if (audioMessage != null) Text(stringResource(audioMessage))
}

@Composable
private fun OdometerInput(state: ToolboxUiState, onEvent: (ToolboxEvent) -> Unit) {
    val label =
        when (state.mode) {
            OdometerMode.NUMBER -> R.string.toolbox_number_input
            OdometerMode.TIME -> R.string.toolbox_time_input
            OdometerMode.DATE -> R.string.toolbox_date_input
        }
    OutlinedTextField(
        value = state.input,
        onValueChange = { onEvent(ToolboxEvent.Input(it)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        singleLine = true,
        isError = state.input.isNotBlank() && state.spokenText() == null,
        keyboardOptions =
            KeyboardOptions(
                keyboardType =
                    if (state.mode == OdometerMode.NUMBER) KeyboardType.Number
                    else KeyboardType.Text,
            ),
    )
}

@Composable
private fun NumberControls(state: ToolboxUiState, onEvent: (ToolboxEvent) -> Unit) {
    Row {
        for (amount in listOf(1L, 10L, 100L)) {
            TextButton(onClick = { onEvent(ToolboxEvent.Increment(amount)) }) { Text("+$amount") }
        }
        TextButton(onClick = { onEvent(ToolboxEvent.Randomize) }) {
            Text(stringResource(R.string.toolbox_random))
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = !state.feminine,
            onClick = { onEvent(ToolboxEvent.Feminine(false)) },
            label = { Text(stringResource(R.string.toolbox_masculine)) },
        )
        FilterChip(
            selected = state.feminine,
            onClick = { onEvent(ToolboxEvent.Feminine(true)) },
            label = { Text(stringResource(R.string.toolbox_feminine)) },
        )
    }
}

private fun OdometerMode.label(): Int =
    when (this) {
        OdometerMode.NUMBER -> R.string.toolbox_number
        OdometerMode.TIME -> R.string.toolbox_time
        OdometerMode.DATE -> R.string.toolbox_date
    }
