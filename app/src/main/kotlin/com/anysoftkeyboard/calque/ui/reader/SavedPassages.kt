package com.anysoftkeyboard.calque.ui.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.anysoftkeyboard.calque.R
import com.anysoftkeyboard.calque.ui.theme.CalqueTheme

@Composable
internal fun SavedPassages(state: ReaderUiState, onEvent: (ReaderUiEvent) -> Unit) {
    var pendingDelete by rememberSaveable { mutableStateOf<Long?>(null) }
    val enabled = !state.deletingPassage && !state.openingRawText
    val colors = CalqueTheme.colors
    Text(stringResource(R.string.passages_heading), color = colors.textPrimary)
    if (state.savedPassagesFailed) {
        Text(stringResource(R.string.passages_failed), color = colors.textSecondary)
        TextButton(onClick = { onEvent(ReaderUiEvent.RefreshSavedPassages) }, enabled = enabled) {
            Text(stringResource(R.string.vault_retry))
        }
    } else if (state.savedPassages.isEmpty()) {
        Text(stringResource(R.string.passages_empty), color = colors.textSecondary)
    }
    for (passage in state.savedPassages) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = { onEvent(ReaderUiEvent.OpenSavedPassage(passage)) },
                modifier = Modifier.weight(1f),
                enabled = enabled,
            ) {
                Column {
                    Text(passage.title, color = colors.textPrimary)
                    Text(
                        passage.originalSpanish,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = colors.textSecondary
                    )
                }
            }
            TextButton(onClick = { pendingDelete = passage.textId }, enabled = enabled) {
                Text(stringResource(R.string.passage_delete))
            }
        }
    }
    pendingDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            text = { Text(stringResource(R.string.passage_delete_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        onEvent(ReaderUiEvent.DeleteSavedPassage(id))
                    }
                ) {
                    Text(stringResource(R.string.passage_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.paste_text_cancel))
                }
            },
        )
    }
}
