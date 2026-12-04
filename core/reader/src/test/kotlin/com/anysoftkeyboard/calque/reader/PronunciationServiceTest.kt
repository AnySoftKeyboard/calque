package com.anysoftkeyboard.calque.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PronunciationServiceTest {
    @Test
    fun prefersMexicanSpanishOnMexicanSpanishDevices() {
        assertEquals(0, SpanishVoicePreference.rank("es-MX", "es-MX"))
        assertEquals(1, SpanishVoicePreference.rank("es-ES", "es-MX"))
    }

    @Test
    fun defaultsToSpainSpanishWithMexicanSpanishAsFallback() {
        assertEquals(0, SpanishVoicePreference.rank("es-ES", "en-US"))
        assertEquals(1, SpanishVoicePreference.rank("es-MX", "en-US"))
    }

    @Test
    fun excludesUnsupportedLocales() {
        for (tag in listOf("en-US", "es-US", "es", "")) {
            assertNull(SpanishVoicePreference.rank(tag, "es-MX"))
        }
    }
}
