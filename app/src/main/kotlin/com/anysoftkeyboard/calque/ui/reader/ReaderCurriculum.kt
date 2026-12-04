package com.anysoftkeyboard.calque.ui.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.anysoftkeyboard.calque.R

@Composable
internal fun ReaderCurriculum(
    state: ReaderUiState,
    onEvent: (ReaderUiEvent) -> Unit,
    modifier: Modifier
) {
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    CurriculumScreen(
        lessons = state.curriculumLessons,
        onSelectLesson = { onEvent(ReaderUiEvent.SelectLesson(it)) },
        onStartCustomText = { title, content ->
            onEvent(ReaderUiEvent.StartRawText(title, content))
        },
        onPasteText = {
            onEvent(ReaderUiEvent.ClearRawTextError)
            editorOpen = true
        },
        modifier = modifier,
    )
    if (editorOpen) {
        val title = stringResource(R.string.paste_text_title)
        PasteTextDialog(
            state = state,
            onDismiss = { editorOpen = false },
            onRead = { text -> onEvent(ReaderUiEvent.StartRawText(title, text)) },
        )
    } else if (state.rawTextOpenFailed) {
        AlertDialog(
            onDismissRequest = { onEvent(ReaderUiEvent.ClearRawTextError) },
            text = { Text(stringResource(R.string.paste_text_open_failed)) },
            confirmButton = {
                TextButton(onClick = { onEvent(ReaderUiEvent.ClearRawTextError) }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        )
    }
}

@Composable
private fun PasteTextDialog(state: ReaderUiState, onDismiss: () -> Unit, onRead: (String) -> Unit) {
    var passage by rememberSaveable { mutableStateOf("") }
    val opening = state.openingRawText
    AlertDialog(
        onDismissRequest = { if (!opening) onDismiss() },
        title = { Text(stringResource(R.string.paste_text)) },
        text = {
            Column {
                OutlinedTextField(
                    value = passage,
                    onValueChange = { passage = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.paste_text_input)) },
                    enabled = !opening,
                    minLines = 4,
                    maxLines = 8,
                )
                if (opening) {
                    Text(stringResource(R.string.paste_text_opening))
                } else if (state.rawTextOpenFailed) {
                    Text(stringResource(R.string.paste_text_open_failed))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onRead(passage) }, enabled = passage.isNotBlank() && !opening) {
                Text(stringResource(R.string.paste_text_read))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !opening) {
                Text(stringResource(R.string.paste_text_cancel))
            }
        },
    )
}
