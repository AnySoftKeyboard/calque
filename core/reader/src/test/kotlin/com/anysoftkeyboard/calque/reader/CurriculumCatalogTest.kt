package com.anysoftkeyboard.calque.reader

import com.anysoftkeyboard.calque.data.models.CuratedLesson
import com.anysoftkeyboard.calque.data.models.UserCustomText
import org.junit.Assert.assertEquals
import org.junit.Test

class CurriculumCatalogTest {

    private val lessons =
        listOf(
            lesson("lvl0_01", level = 0, order = 2),
            lesson("lvl0_00", level = 0, order = 1),
            lesson("lvl1_01", level = 1, order = 1),
            lesson("tatoeba_l1_002", level = 1, order = 4),
            lesson("tatoeba_l0_001", level = 0, order = 2),
            lesson("tatoeba_l1_001", level = 1, order = 3),
            lesson("tatoeba_l2_001", level = 2, order = 2),
        )

    @Test
    fun splitsGuidedLessonsAndPracticePacks() {
        val guided = CurriculumCatalog.guidedLessons(lessons)
        val practice = CurriculumCatalog.practiceLessons(lessons)

        assertEquals(listOf("lvl0_01", "lvl0_00", "lvl1_01"), guided.map { it.lessonId })
        assertEquals(
            listOf("tatoeba_l1_002", "tatoeba_l0_001", "tatoeba_l1_001", "tatoeba_l2_001"),
            practice.map { it.lessonId },
        )
    }

    @Test
    fun groupsAndSortsGuidedAndPracticeLevels() {
        val guidedByLevel = CurriculumCatalog.guidedLevels(lessons)
        assertEquals(listOf(0, 1), guidedByLevel.keys.toList())
        assertEquals(listOf("lvl0_00", "lvl0_01"), guidedByLevel[0]?.map { it.lessonId })

        val practiceByLevel = CurriculumCatalog.practiceLevels(lessons)
        assertEquals(listOf(0, 1, 2), practiceByLevel.keys.toList())
        assertEquals(2, practiceByLevel[1]?.size)

        val level1Packs = CurriculumCatalog.packsForLevel(lessons, 1)
        assertEquals(listOf("tatoeba_l1_001", "tatoeba_l1_002"), level1Packs.map { it.lessonId })
    }

    @Test
    fun displayTitleExtractsTitleAcrossReadingSources() {
        val curated = ReadingSource.Curated(GreetingConversation.lesson)
        val custom =
            ReadingSource.CustomText(
                UserCustomText(textId = 1L, title = "Mi nota", originalSpanish = "Hola.")
            )
        val raw = ReadingSource.RawText(title = "Sentence Zero", content = "Hola.")

        assertEquals("Say hello and check in", CurriculumCatalog.displayTitle(curated))
        assertEquals("Mi nota", CurriculumCatalog.displayTitle(custom))
        assertEquals("Sentence Zero", CurriculumCatalog.displayTitle(raw))
    }

    private fun lesson(id: String, level: Int, order: Int) =
        CuratedLesson(
            lessonId = id,
            level = level,
            sequenceOrder = order,
            title = id,
            targetConcept = "concept",
            contentJson = "[]",
        )
}
