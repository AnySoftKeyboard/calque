package com.anysoftkeyboard.calque.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anysoftkeyboard.calque.R
import com.anysoftkeyboard.calque.reader.ConversationReplyExercise
import com.anysoftkeyboard.calque.reader.ReplyOption
import com.anysoftkeyboard.calque.ui.theme.CalqueTheme

/** Offline conversational reply practice shown at the end of an Everyday Conversations lesson. */
@Composable
internal fun ReplyExerciseCard(
    activeSession: ActiveSessionUiState,
    exercise: ConversationReplyExercise,
    onEvent: (ReaderUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CalqueTheme.colors
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PromptBanner(exercise = exercise, onListen = { onEvent(ReaderUiEvent.ListenToText(it)) })
        Text(
            text = exercise.instruction,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        for (option in exercise.options) {
            ReplyOptionCard(
                option = option,
                selected = activeSession.selectedReplyId == option.id,
                onClick = { onEvent(ReaderUiEvent.SelectReplyOption(option.id)) },
            )
        }
        CustomReplyInput(
            value = activeSession.customReplyText,
            onValueChange = { onEvent(ReaderUiEvent.UpdateCustomReply(it)) },
            onSubmit = { onEvent(ReaderUiEvent.SubmitCustomReply) },
        )
        activeSession.replyEvaluation?.let { evaluation ->
            val containerColor =
                if (evaluation.accepted) colors.cognateEmeraldFill else colors.falseCognateAmberFill
            val accentColor =
                if (evaluation.accepted) colors.cognateEmerald else colors.falseCognateAmber
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = containerColor),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = evaluation.feedback,
                        style = MaterialTheme.typography.bodyMedium,
                        color = accentColor,
                    )
                    if (evaluation.accepted && evaluation.replyText.isNotBlank()) {
                        TextButton(
                            onClick = { onEvent(ReaderUiEvent.ListenToText(evaluation.replyText)) }
                        ) {
                            Text(
                                text = stringResource(R.string.pronunciation_listen),
                                color = colors.slateBlueAccent,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromptBanner(
    exercise: ConversationReplyExercise,
    onListen: (String) -> Unit,
) {
    val colors = CalqueTheme.colors
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.reply_exercise_eyebrow),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.slateBlueAccent,
                )
                TextButton(onClick = { onListen(exercise.speakerPromptEs) }) {
                    Text(
                        text = stringResource(R.string.pronunciation_listen),
                        color = colors.slateBlueAccent,
                    )
                }
            }
            Text(
                text = exercise.speakerPromptEs,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Serif,
                color = colors.textPrimary,
            )
            Text(
                text = exercise.speakerPromptEn,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun ReplyOptionCard(
    option: ReplyOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = CalqueTheme.colors
    val containerColor =
        when {
            !selected -> colors.surface
            option.isAppropriate -> colors.cognateEmeraldFill
            else -> colors.falseCognateAmberFill
        }
    val borderColor =
        when {
            !selected -> colors.border
            option.isAppropriate -> colors.cognateEmerald
            else -> colors.falseCognateAmber
        }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = option.spanish,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Serif,
                color = colors.textPrimary,
            )
            Text(
                text = option.english,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun CustomReplyInput(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.reply_custom_label)) },
            placeholder = { Text(stringResource(R.string.reply_custom_hint)) },
            singleLine = true,
        )
        Button(onClick = onSubmit, enabled = value.isNotBlank()) {
            Text(stringResource(R.string.reply_check))
        }
    }
}
