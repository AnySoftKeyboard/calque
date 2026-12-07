package com.anysoftkeyboard.calque.reader

import java.text.Normalizer
import java.util.Locale

/** A suggested Spanish reply choice inside a conversational prompt exercise. */
data class ReplyOption(
    val id: String,
    val spanish: String,
    val english: String,
    val isAppropriate: Boolean,
    val feedback: String,
)

/** Outcome of evaluating either a selected reply choice or a learner-typed Spanish reply. */
data class ReplyEvaluation(
    val accepted: Boolean,
    val replyText: String,
    val feedback: String,
)

/** Short offline reply exercise paired with an Everyday Conversations lesson. */
data class ConversationReplyExercise(
    val lessonId: String,
    val speakerPromptEs: String,
    val speakerPromptEn: String,
    val instruction: String,
    val options: List<ReplyOption>,
    val acceptedKeywords: Set<String>,
    val sampleReplyEs: String,
) {
    /** Evaluates a pre-defined option by [optionId], or returns null if not found. */
    fun selectOption(optionId: String): ReplyEvaluation? {
        val option = options.firstOrNull { it.id == optionId } ?: return null
        return ReplyEvaluation(
            accepted = option.isAppropriate,
            replyText = option.spanish,
            feedback = option.feedback,
        )
    }

    /** Evaluates a learner's typed Spanish reply against [acceptedKeywords]. */
    fun evaluateCustomReply(input: String): ReplyEvaluation {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return ReplyEvaluation(
                accepted = false,
                replyText = "",
                feedback =
                    "Write a short Spanish greeting or check-in, or pick one of the replies above.",
            )
        }
        val normalizedTokens = normalizeWords(trimmed)
        val normalizedKeywords = acceptedKeywords.mapTo(HashSet()) { stripAccents(it) }
        val matched = normalizedTokens.any { it in normalizedKeywords }
        return if (matched) {
            ReplyEvaluation(
                accepted = true,
                replyText = trimmed,
                feedback =
                    "Nice! \"$trimmed\" works naturally in a casual check-in. Sample: \"$sampleReplyEs\"",
            )
        } else {
            ReplyEvaluation(
                accepted = false,
                replyText = trimmed,
                feedback =
                    "Try including a greeting or check-in word like \"hola\", \"bien\", \"gracias\", or \"todo bien\".",
            )
        }
    }

    private fun normalizeWords(text: String): Set<String> =
        stripAccents(text).split(NON_LETTER_REGEX).filter { it.isNotEmpty() }.toSet()

    private fun stripAccents(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(decomposed, "")
    }

    private companion object {
        val NON_LETTER_REGEX = Regex("[^a-z]+")
        val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    }
}
