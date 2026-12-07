package com.anysoftkeyboard.calque.reader

import com.anysoftkeyboard.calque.linguistics.DictionaryEntry
import com.anysoftkeyboard.calque.linguistics.FalseCognateEntry
import com.anysoftkeyboard.calque.linguistics.UserWordStatus
import com.anysoftkeyboard.calque.linguistics.WordLookupProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GreetingConversationTest {

    @Test
    fun lessonParsesWithDialogueGlossesAndCallouts() {
        val sentences = GreetingConversation.lesson.parseSentences()
        assertEquals(4, sentences.size)
        for (sentence in sentences) {
            assertTrue(sentence.sentenceEs.isNotBlank())
            assertTrue(sentence.translationEn.isNotBlank())
            assertTrue(sentence.interlinearGloss.isNotEmpty())
            assertFalse(sentence.grammarCallout.isNullOrBlank())
        }
    }

    @Test
    fun lessonLoadsIntoReaderSessionEngine() {
        val engine =
            ReaderSessionEngine(
                source = ReadingSource.Curated(GreetingConversation.lesson),
                lookupProvider =
                    object : WordLookupProvider {
                        override fun batchLookupDictionary(
                            words: Set<String>
                        ): Map<String, DictionaryEntry> = emptyMap()

                        override fun batchLookupFalseCognates(
                            words: Set<String>
                        ): Map<String, FalseCognateEntry> = emptyMap()

                        override fun batchLookupUserState(
                            lemmas: Set<String>
                        ): Map<String, UserWordStatus> = emptyMap()

                        override fun lookupSingleWord(word: String): DictionaryEntry? = null
                    },
            )
        assertEquals("Say hello and check in", engine.state.title)
        assertEquals(4, engine.state.sentences.size)
        assertEquals("¡Hola, Sofía! ¿Cómo estás?", engine.state.currentSentence?.textEs)
    }

    @Test
    fun exerciseForMatchesOnlyGreetingLesson() {
        assertNotNull(GreetingConversation.exerciseFor(GreetingConversation.LESSON_ID))
        assertNull(GreetingConversation.exerciseFor("lvl0_00_cognate_unlock"))
    }

    @Test
    fun selectOptionEvaluatesAppropriateAndMismatchChoices() {
        val exercise = GreetingConversation.replyExercise

        val good = exercise.selectOption("bien_y_tu")
        assertNotNull(good)
        assertTrue(good!!.accepted)

        val mismatch = exercise.selectOption("la_cuenta")
        assertNotNull(mismatch)
        assertFalse(mismatch!!.accepted)

        assertNull(exercise.selectOption("nonexistent"))
    }

    @Test
    fun evaluateCustomReplyHandlesBlankValidAndUnrelatedInputs() {
        val exercise = GreetingConversation.replyExercise

        val blank = exercise.evaluateCustomReply("   ")
        assertFalse(blank.accepted)

        val accented = exercise.evaluateCustomReply("¡Hola! Muy bien, gracias.")
        assertTrue(accented.accepted)

        val unaccented = exercise.evaluateCustomReply("Buenos dias, todo bien")
        assertTrue(unaccented.accepted)

        val unrelated = exercise.evaluateCustomReply("El perro corre rápido")
        assertFalse(unrelated.accepted)
    }
}
