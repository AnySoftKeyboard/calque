package com.anysoftkeyboard.calque.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.anysoftkeyboard.calque.reader.PronunciationResult
import com.anysoftkeyboard.calque.reader.PronunciationService
import com.anysoftkeyboard.calque.reader.SpanishVoicePreference
import com.anysoftkeyboard.calque.reader.SpeechSpeed
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/** Lazily opens Android TTS and selects only an installed, offline Spanish voice. */
class AndroidPronunciationService(context: Context) : PronunciationService {
    private val application = context.applicationContext
    private var engine: TextToSpeech? = null
    private var initialized = CompletableDeferred<Int>()

    override suspend fun speak(text: String, speed: SpeechSpeed): PronunciationResult {
        val tts = engine ?: TextToSpeech(application, initialized::complete).also { engine = it }
        val status = withTimeoutOrNull(INIT_TIMEOUT_MS) { initialized.await() }
        if (status != TextToSpeech.SUCCESS) {
            close()
            return PronunciationResult.FAILED
        }
        val voice = chooseVoice(tts.voices.orEmpty(), Locale.getDefault().toLanguageTag())
        if (voice == null || tts.setVoice(voice) != TextToSpeech.SUCCESS) {
            return PronunciationResult.VOICE_NOT_INSTALLED
        }
        return play(tts, text, speed)
    }

    private suspend fun play(
        tts: TextToSpeech,
        text: String,
        speed: SpeechSpeed
    ): PronunciationResult {
        val id = UUID.randomUUID().toString()
        val completion = CompletableDeferred<PronunciationResult>()
        val listener = PlaybackListener(id, completion)
        if (
            tts.setSpeechRate(speed.rate) != TextToSpeech.SUCCESS ||
                tts.setOnUtteranceProgressListener(listener) != TextToSpeech.SUCCESS ||
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS
        ) {
            return PronunciationResult.FAILED
        }
        return completion.await()
    }

    override fun stop() {
        engine?.stop()
    }

    override fun close() {
        engine?.stop()
        engine?.shutdown()
        engine = null
        initialized = CompletableDeferred()
    }

    private fun chooseVoice(voices: Set<Voice>, preferred: String): Voice? =
        voices
            .asSequence()
            .filter {
                !it.isNetworkConnectionRequired &&
                    TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
            }
            .mapNotNull { voice ->
                SpanishVoicePreference.rank(voice.locale.toLanguageTag(), preferred)?.let {
                    it to voice
                }
            }
            .sortedWith(
                compareBy<Pair<Int, Voice>> { it.first }
                    .thenByDescending { it.second.quality }
                    .thenBy { it.second.name }
            )
            .firstOrNull()
            ?.second

    private class PlaybackListener(
        private val id: String,
        private val completion: CompletableDeferred<PronunciationResult>,
    ) : UtteranceProgressListener() {
        override fun onStart(utteranceId: String) = Unit

        override fun onDone(utteranceId: String) =
            finish(utteranceId, PronunciationResult.COMPLETED)

        @Deprecated("Required by the Android TTS listener")
        override fun onError(utteranceId: String) = finish(utteranceId, PronunciationResult.FAILED)

        override fun onError(utteranceId: String, errorCode: Int) {
            val result =
                if (errorCode == TextToSpeech.ERROR_NOT_INSTALLED_YET) {
                    PronunciationResult.VOICE_NOT_INSTALLED
                } else {
                    PronunciationResult.FAILED
                }
            finish(utteranceId, result)
        }

        private fun finish(utteranceId: String, result: PronunciationResult) {
            if (utteranceId == id) completion.complete(result)
        }
    }

    private companion object {
        const val INIT_TIMEOUT_MS = 10_000L
    }
}
