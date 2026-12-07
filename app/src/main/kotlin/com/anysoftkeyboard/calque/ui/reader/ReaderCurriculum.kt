package com.anysoftkeyboard.calque.ui.reader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.anysoftkeyboard.calque.R
import com.anysoftkeyboard.calque.reader.CurriculumCatalog
import com.anysoftkeyboard.calque.reader.GreetingConversation
import com.anysoftkeyboard.calque.ui.theme.CalqueTheme

@Composable
internal fun ReaderCurriculum(
    state: ReaderUiState,
    onEvent: (ReaderUiEvent) -> Unit,
    modifier: Modifier
) {
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf(ReadPage.HOME) }
    var practiceLevel by rememberSaveable { mutableStateOf<Int?>(null) }
    val onBack = { page = if (page == ReadPage.PACKS) ReadPage.PRACTICE else ReadPage.HOME }
    BackHandler(enabled = page != ReadPage.HOME && !editorOpen, onBack = onBack)
    when (page) {
        ReadPage.HOME ->
            ReadHome(
                state = state,
                onStart = {
                    if (state.lastReadingSource == null) {
                        onEvent(
                            ReaderUiEvent.StartRawText(
                                CurriculumCatalog.SENTENCE_ZERO_TITLE,
                                CurriculumCatalog.SENTENCE_ZERO_CONTENT,
                            )
                        )
                    } else {
                        onEvent(ReaderUiEvent.ResumeLastSession)
                    }
                },
                onConversation = {
                    onEvent(ReaderUiEvent.SelectLesson(GreetingConversation.lesson))
                },
                onPaste = {
                    onEvent(ReaderUiEvent.ClearRawTextError)
                    editorOpen = true
                },
                onBrowse = { page = it },
                modifier = modifier,
            )
        ReadPage.SAVED ->
            Column(
                modifier
                    .fillMaxSize()
                    .background(CalqueTheme.colors.background)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                TextButton(onClick = onBack) {
                    Text(
                        stringResource(R.string.read_back),
                        color = CalqueTheme.colors.slateBlueAccent,
                    )
                }
                SavedPassages(state, onEvent)
            }
        else ->
            ReadCatalog(
                state = state,
                page = page,
                level = practiceLevel,
                onLevel = {
                    practiceLevel = it
                    page = ReadPage.PACKS
                },
                onLesson = { onEvent(ReaderUiEvent.SelectLesson(it)) },
                onBack = onBack,
                modifier = modifier,
            )
    }
    if (editorOpen) {
        val title = stringResource(R.string.paste_text_title)
        PasteTextDialog(
            state = state,
            onDismiss = {
                onEvent(ReaderUiEvent.ClearRawTextError)
                editorOpen = false
            },
            onRead = { text, save -> onEvent(ReaderUiEvent.StartRawText(title, text, save)) },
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
private fun PasteTextDialog(
    state: ReaderUiState,
    onDismiss: () -> Unit,
    onRead: (String, Boolean) -> Unit
) {
    var passage by rememberSaveable { mutableStateOf("") }
    var save by rememberSaveable { mutableStateOf(false) }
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
                Row(
                    modifier =
                        Modifier.fillMaxWidth().toggleable(
                            save,
                            enabled = !opening,
                            role = Role.Checkbox
                        ) {
                            save = it
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = save, onCheckedChange = null, enabled = !opening)
                    Text(stringResource(R.string.passage_save))
                }
                if (opening) {
                    Text(stringResource(R.string.paste_text_opening))
                } else if (state.rawTextOpenFailed) {
                    Text(stringResource(R.string.paste_text_open_failed))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onRead(passage, save) },
                enabled = passage.isNotBlank() && !opening
            ) {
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
