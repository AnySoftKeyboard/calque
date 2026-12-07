package com.anysoftkeyboard.calque.ui.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.anysoftkeyboard.calque.R
import com.anysoftkeyboard.calque.reader.PronunciationResult
import com.anysoftkeyboard.calque.reader.SpeechSpeed
import com.anysoftkeyboard.calque.ui.theme.CalqueTheme

@Composable
internal fun PronunciationControls(
    word: Boolean,
    result: PronunciationResult?,
    onSpeak: (SpeechSpeed) -> Unit
) {
    Column {
        Row {
            val normal = if (word) R.string.pronunciation_word else R.string.pronunciation_sentence
            val slow =
                if (word) R.string.pronunciation_word_slow else R.string.pronunciation_sentence_slow
            PlaybackButton(R.string.pronunciation_listen, normal) { onSpeak(SpeechSpeed.NORMAL) }
            PlaybackButton(R.string.pronunciation_slow, slow) { onSpeak(SpeechSpeed.SLOW) }
        }
        val message =
            when (result) {
                PronunciationResult.VOICE_NOT_INSTALLED -> R.string.pronunciation_no_voice
                PronunciationResult.FAILED -> R.string.pronunciation_failed
                else -> null
            }
        if (message != null) Text(stringResource(message), color = CalqueTheme.colors.textSecondary)
    }
}

@Composable
private fun PlaybackButton(label: Int, description: Int, onClick: () -> Unit) {
    val spokenLabel = stringResource(description)
    TextButton(
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = spokenLabel }
    ) {
        Text(stringResource(label), color = CalqueTheme.colors.slateBlueAccent)
    }
}
