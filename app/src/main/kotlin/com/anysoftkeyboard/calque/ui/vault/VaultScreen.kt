package com.anysoftkeyboard.calque.ui.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anysoftkeyboard.calque.R
import com.anysoftkeyboard.calque.data.models.UserWordState
import com.anysoftkeyboard.calque.ui.theme.CalqueTheme

@Composable
fun VaultScreen(viewModel: VaultViewModel) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(viewModel) { viewModel.onEvent(VaultUiEvent.Refresh) }
    val colors = CalqueTheme.colors

    when {
        state.isLoading ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.slateBlueAccent)
            }
        state.loadFailed ->
            Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.vault_load_error), color = colors.textPrimary)
                    TextButton(onClick = { viewModel.onEvent(VaultUiEvent.Refresh) }) {
                        Text(stringResource(R.string.vault_retry))
                    }
                }
            }
        else -> VaultWords(state) { viewModel.onEvent(VaultUiEvent.Unstar(it)) }
    }
}

@Composable
private fun VaultWords(state: VaultUiState, onUnstar: (String) -> Unit) {
    val colors = CalqueTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.removalFailed) {
            item { Text(stringResource(R.string.vault_remove_error), color = colors.textPrimary) }
        }
        if (state.words.isEmpty()) {
            item { Text(stringResource(R.string.vault_empty), color = colors.textSecondary) }
        }
        items(state.words, key = { it.lemma }) { word ->
            SavedWordCard(
                word,
                enabled = word.lemma !in state.removing,
                onUnstar = { onUnstar(word.lemma) }
            )
        }
    }
}

@Composable
private fun SavedWordCard(word: UserWordState, enabled: Boolean, onUnstar: () -> Unit) {
    val colors = CalqueTheme.colors
    val actionLabel = stringResource(R.string.vault_unstar_word, word.lemma)
    Surface(color = colors.surface, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    word.lemma,
                    color = colors.textPrimary,
                    fontSize = 20.sp,
                    fontFamily = FontFamily.Serif
                )
                word.savedContextSentence?.let { sentence ->
                    Text(sentence, color = colors.textSecondary)
                }
            }
            TextButton(
                onClick = onUnstar,
                enabled = enabled,
                modifier = Modifier.semantics { contentDescription = actionLabel },
            ) {
                Text(stringResource(R.string.vault_unstar))
            }
        }
    }
}
