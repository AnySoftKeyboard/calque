package com.anysoftkeyboard.calque.reader

import com.anysoftkeyboard.calque.data.models.CuratedLesson

/** Pure helpers for splitting curated lessons from generated sentence packs and naming sources. */
object CurriculumCatalog {
    const val SENTENCE_ZERO_TITLE = "Sentence Zero"
    const val SENTENCE_ZERO_CONTENT = "El hotel moderno es excelente y la música es fantástica."
    const val TATOEBA_LESSON_PREFIX = "tatoeba_"

    /** Curated milestone lessons and micro-stories (excludes generated Tatoeba sentence packs). */
    fun guidedLessons(lessons: List<CuratedLesson>): List<CuratedLesson> =
        lessons.filterNot { it.lessonId.startsWith(TATOEBA_LESSON_PREFIX) }

    /** Generated Tatoeba sentence packs. */
    fun practiceLessons(lessons: List<CuratedLesson>): List<CuratedLesson> =
        lessons.filter { it.lessonId.startsWith(TATOEBA_LESSON_PREFIX) }

    /** Generated sentence packs grouped by sorted difficulty level. */
    fun practiceLevels(lessons: List<CuratedLesson>): Map<Int, List<CuratedLesson>> =
        practiceLessons(lessons).groupBy { it.level }.toSortedMap()

    /**
     * Guided lessons grouped by sorted difficulty level, ordered by [CuratedLesson.sequenceOrder].
     */
    fun guidedLevels(lessons: List<CuratedLesson>): Map<Int, List<CuratedLesson>> =
        guidedLessons(lessons)
            .groupBy { it.level }
            .toSortedMap()
            .mapValues { (_, group) -> group.sortedBy { it.sequenceOrder } }

    /** Sentence packs for a specific [level], ordered by [CuratedLesson.sequenceOrder]. */
    fun packsForLevel(lessons: List<CuratedLesson>, level: Int): List<CuratedLesson> =
        practiceLessons(lessons).filter { it.level == level }.sortedBy { it.sequenceOrder }

    /** Human-readable title for a [ReadingSource], used on the Read Home resume card. */
    fun displayTitle(source: ReadingSource): String =
        when (source) {
            is ReadingSource.Curated -> source.lesson.title
            is ReadingSource.CustomText -> source.customText.title
            is ReadingSource.RawText -> source.title
        }
}
