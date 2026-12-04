package com.anysoftkeyboard.calque.reader

/** Reader-owned playback. Calls are serialized by the reader and made on its UI dispatcher. */
interface PronunciationService : AutoCloseable {
    suspend fun speak(text: String, speed: SpeechSpeed): PronunciationResult

    fun stop()
}

private const val SLOW_SPEECH_RATE = 0.75f

enum class SpeechSpeed(val rate: Float) {
    NORMAL(1.0f),
    SLOW(SLOW_SPEECH_RATE),
}

enum class PronunciationResult {
    COMPLETED,
    VOICE_NOT_INSTALLED,
    FAILED,
}

/** An offline voice must match one of the supported Spanish locales exactly. */
object SpanishVoicePreference {
    fun rank(languageTag: String, preferredLanguageTag: String): Int? {
        val preferred =
            if (preferredLanguageTag.equals("es-MX", ignoreCase = true)) "es-MX" else "es-ES"
        return when {
            languageTag.equals(preferred, ignoreCase = true) -> 0
            languageTag.equals("es-ES", ignoreCase = true) ||
                languageTag.equals("es-MX", ignoreCase = true) -> 1
            else -> null
        }
    }
}
