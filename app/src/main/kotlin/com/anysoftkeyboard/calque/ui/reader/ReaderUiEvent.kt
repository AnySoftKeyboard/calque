package com.anysoftkeyboard.calque.ui.reader

import com.anysoftkeyboard.calque.data.models.CuratedLesson
import com.anysoftkeyboard.calque.data.models.UserCustomText
import com.anysoftkeyboard.calque.linguistics.UserWordStatus
import com.anysoftkeyboard.calque.reader.ReaderMode
import com.anysoftkeyboard.calque.reader.SpeechSpeed

/** Sealed interface representing user intents for the Reader screen. */
sealed interface ReaderUiEvent {
    /** Selects and starts a curated curriculum lesson. */
    data class SelectLesson(val lesson: CuratedLesson) : ReaderUiEvent

    /** Selects and starts a curated lesson by its identifier. */
    data class SelectLessonById(val lessonId: String) : ReaderUiEvent

    /** Resumes the most recently opened reading source. */
    data object ResumeLastSession : ReaderUiEvent

    /** Starts an ad-hoc reading session from pasted/raw text. */
    data class StartRawText(val title: String, val content: String, val save: Boolean = false) :
        ReaderUiEvent

    data class OpenSavedPassage(val passage: UserCustomText) : ReaderUiEvent

    data class DeleteSavedPassage(val textId: Long) : ReaderUiEvent

    data object RefreshSavedPassages : ReaderUiEvent

    data object ClearRawTextError : ReaderUiEvent

    /** Advances to the next sentence in the active session. */
    data object NextSentence : ReaderUiEvent

    /** Moves back to the preceding sentence in the active session. */
    data object PreviousSentence : ReaderUiEvent

    /** Jumps to a specific sentence index. */
    data class JumpToSentence(val index: Int) : ReaderUiEvent

    /** Sets the reading layout mode. */
    data class SetReaderMode(val mode: ReaderMode) : ReaderUiEvent

    /** Selects a word token to open its contextual peek sheet. */
    data class SelectToken(val tokenIndex: Int) : ReaderUiEvent

    /** Dismisses the active word peek sheet. */
    data object ClearSelection : ReaderUiEvent

    data class ListenToWord(val speed: SpeechSpeed) : ReaderUiEvent

    data class ListenToSentence(val speed: SpeechSpeed) : ReaderUiEvent

    data class ListenToText(val text: String, val speed: SpeechSpeed = SpeechSpeed.NORMAL) :
        ReaderUiEvent

    data class SelectReplyOption(val optionId: String) : ReaderUiEvent

    data class UpdateCustomReply(val text: String) : ReaderUiEvent

    data object SubmitCustomReply : ReaderUiEvent

    /** Toggles the interlinear literal gloss scaffolding. */
    data object ToggleInterlinear : ReaderUiEvent

    /**
     * Press-and-hold "Hold for Calque" mirror: while [held] is true the interlinear glosses and the
     * natural translation are revealed; releasing hides them immediately.
     */
    data class SetMirrorHeld(val held: Boolean) : ReaderUiEvent

    /** Toggles visibility of the natural English translation. */
    data object ToggleTranslation : ReaderUiEvent

    /** Stars or unstars a vocabulary lemma in the learner's vault. */
    data class ToggleStarred(val lemma: String) : ReaderUiEvent

    /** Updates the mastery status of a vocabulary lemma. */
    data class UpdateWordStatus(val lemma: String, val status: UserWordStatus) : ReaderUiEvent

    /** Closes the active reading session and returns to the curriculum. */
    data object CloseSession : ReaderUiEvent

    /** Refreshes curriculum lessons from storage. */
    data object RefreshCurriculum : ReaderUiEvent
}
