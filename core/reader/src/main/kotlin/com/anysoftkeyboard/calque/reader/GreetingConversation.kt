package com.anysoftkeyboard.calque.reader

import com.anysoftkeyboard.calque.data.models.CuratedLesson

/** Curated beginner conversation lesson and reply exercise for greeting and checking in. */
object GreetingConversation {
    const val LESSON_ID = "conv_01_say_hello"

    val lesson: CuratedLesson =
        CuratedLesson(
            lessonId = LESSON_ID,
            level = 0,
            sequenceOrder = 1,
            title = "Say hello and check in",
            targetConcept = "Everyday Conversations · Greet someone and ask how they’re doing.",
            contentJson =
                """
                {
                  "sentences": [
                    {
                      "sentence_es": "¡Hola, Sofía! ¿Cómo estás?",
                      "translation_en": "Hi, Sofía! How are you?",
                      "interlinear_gloss": [
                        {"es": "Hola", "en": "hello"},
                        {"es": "Sofía", "en": "Sofía"},
                        {"es": "Cómo", "en": "how"},
                        {"es": "estás", "en": "are you"}
                      ],
                      "grammar_callout": "Spanish opens exclamations with ¡ and questions with ¿. Use '¿Cómo estás?' for an informal check-in."
                    },
                    {
                      "sentence_es": "¡Hola, Diego! Muy bien, gracias. ¿Y tú?",
                      "translation_en": "Hi, Diego! Very well, thanks. And you?",
                      "interlinear_gloss": [
                        {"es": "Hola", "en": "hello"},
                        {"es": "Diego", "en": "Diego"},
                        {"es": "Muy", "en": "very"},
                        {"es": "bien", "en": "well"},
                        {"es": "gracias", "en": "thanks"},
                        {"es": "Y", "en": "and"},
                        {"es": "tú", "en": "you"}
                      ],
                      "grammar_callout": "'¿Y tú?' bounces the question back naturally without repeating the verb."
                    },
                    {
                      "sentence_es": "Todo bien, gracias. ¿Qué tal tu día?",
                      "translation_en": "All good, thanks. How is your day going?",
                      "interlinear_gloss": [
                        {"es": "Todo", "en": "everything"},
                        {"es": "bien", "en": "well"},
                        {"es": "gracias", "en": "thanks"},
                        {"es": "Qué", "en": "what"},
                        {"es": "tal", "en": "such"},
                        {"es": "tu", "en": "your"},
                        {"es": "día", "en": "day"}
                      ],
                      "grammar_callout": "'¿Qué tal...?' is a relaxed everyday way to ask 'How is ... going?'."
                    },
                    {
                      "sentence_es": "Bastante tranquilo. ¡Nos vemos luego!",
                      "translation_en": "Pretty calm. See you later!",
                      "interlinear_gloss": [
                        {"es": "Bastante", "en": "fairly"},
                        {"es": "tranquilo", "en": "calm"},
                        {"es": "Nos", "en": "each other"},
                        {"es": "vemos", "en": "we see"},
                        {"es": "luego", "en": "later"}
                      ],
                      "grammar_callout": "'Nos vemos' literally means 'we see each other' — the everyday equivalent of 'See you'."
                    }
                  ]
                }
                """
                    .trimIndent(),
        )

    val replyExercise: ConversationReplyExercise =
        ConversationReplyExercise(
            lessonId = LESSON_ID,
            speakerPromptEs = "¡Hola! ¿Cómo estás hoy?",
            speakerPromptEn = "Hi! How are you today?",
            instruction = "Pick a natural reply or write your own in Spanish:",
            options =
                listOf(
                    ReplyOption(
                        id = "bien_y_tu",
                        spanish = "¡Muy bien, gracias! ¿Y tú?",
                        english = "Very well, thanks! And you?",
                        isAppropriate = true,
                        feedback =
                            "Spot on — warm, natural, and bounces the check-in back with '¿Y tú?'.",
                    ),
                    ReplyOption(
                        id = "todo_bien",
                        spanish = "Todo bien por aquí, gracias.",
                        english = "All good over here, thanks.",
                        isAppropriate = true,
                        feedback = "Great — a relaxed, everyday way to say things are going well.",
                    ),
                    ReplyOption(
                        id = "la_cuenta",
                        spanish = "La cuenta, por favor.",
                        english = "The check, please.",
                        isAppropriate = false,
                        feedback =
                            "Careful — that means 'The check, please'. Save it for a restaurant, not a greeting!",
                    ),
                ),
            acceptedKeywords =
                setOf(
                    "hola",
                    "buenos",
                    "buenas",
                    "bien",
                    "muy",
                    "gracias",
                    "todo",
                    "genial",
                    "excelente",
                    "regular",
                    "tranquilo",
                    "tranquila",
                    "cansado",
                    "cansada",
                    "tal",
                    "estas",
                    "saludos",
                ),
            sampleReplyEs = "¡Hola! Muy bien, gracias. ¿Y tú?",
        )

    /** Returns the [ConversationReplyExercise] matching [lessonId], or null when none applies. */
    fun exerciseFor(lessonId: String): ConversationReplyExercise? =
        if (lessonId == LESSON_ID) replyExercise else null
}
