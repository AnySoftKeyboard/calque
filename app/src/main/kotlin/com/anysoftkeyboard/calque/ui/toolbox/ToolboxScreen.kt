package com.anysoftkeyboard.calque.ui.toolbox

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anysoftkeyboard.calque.R
import com.anysoftkeyboard.calque.toolbox.OmniBarResult
import com.anysoftkeyboard.calque.ui.theme.CalqueTheme

@Composable
internal fun ToolboxScreen(model: ToolboxViewModel) {
    val state by model.uiState.collectAsState()
    DisposableEffect(model) { onDispose { model.stopAudio() } }
    BackHandler(enabled = state.showOdometer) { model.onEvent(ToolboxEvent.Back) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.showOdometer) {
            NumberOdometer(state, model::onEvent)
        } else {
            OmniBar(state, model::onEvent)
            ToolboxGrid { model.onEvent(ToolboxEvent.OpenOdometer()) }
        }
    }
}

@Composable
private fun OmniBar(state: ToolboxUiState, onEvent: (ToolboxEvent) -> Unit) {
    OutlinedTextField(
        value = state.query,
        onValueChange = { onEvent(ToolboxEvent.Query(it)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.toolbox_search)) },
        placeholder = { Text(stringResource(R.string.toolbox_search_hint)) },
        singleLine = true,
    )
    when {
        state.searching -> Text(stringResource(R.string.toolbox_searching))
        state.lookupFailed -> Text(stringResource(R.string.toolbox_search_failed))
        else -> state.preview?.let { ToolboxPreview(it, onEvent) }
    }
}

@Composable
private fun ToolboxPreview(result: OmniBarResult, onEvent: (ToolboxEvent) -> Unit) {
    val text =
        when (result) {
            is OmniBarResult.NumberResult ->
                listOf(result.masculineWords, result.feminineWords).distinct().joinToString(" / ")
            is OmniBarResult.SuffixRuleResult ->
                "${result.rule.englishSuffix} → ${result.rule.spanishSuffix}\n${result.rule.spellingNote}"
            is OmniBarResult.FalseCognateResult ->
                "${result.card.surfaceForm} ≠ ${result.card.apparentEnglish}\n${result.card.actualEnglish}"
            is OmniBarResult.CliticResult ->
                result.surgery.blocks.joinToString(" + ") { it.text } +
                    " → ${result.surgery.procliticEquivalent}"
            is OmniBarResult.WordLookupResult ->
                "${result.word.lemma} (${result.word.pos})\n${result.word.englishGloss}"
            is OmniBarResult.None -> stringResource(R.string.toolbox_no_result)
        }
    Text(text, color = CalqueTheme.colors.textPrimary)
    if (result is OmniBarResult.NumberResult && ':' !in result.input) {
        TextButton(onClick = { onEvent(ToolboxEvent.OpenOdometer(result.number)) }) {
            Text(stringResource(R.string.toolbox_open_odometer))
        }
    }
}

@Composable
private fun ToolboxGrid(openOdometer: () -> Unit) {
    val tools =
        listOf(
            R.string.toolbox_odometer,
            R.string.toolbox_trap,
            R.string.toolbox_transformer,
            R.string.toolbox_tense,
            R.string.toolbox_clitic,
        )
    for (pair in tools.chunked(2)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (title in pair) {
                val available = title == R.string.toolbox_odometer
                Card(onClick = openOdometer, enabled = available, modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(stringResource(title), fontFamily = FontFamily.Serif, fontSize = 17.sp)
                        if (!available) Text(stringResource(R.string.toolbox_coming_soon))
                    }
                }
            }
        }
    }
}
