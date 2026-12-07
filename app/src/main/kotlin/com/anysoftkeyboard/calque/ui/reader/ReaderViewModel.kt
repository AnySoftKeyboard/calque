package com.anysoftkeyboard.calque.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anysoftkeyboard.calque.data.models.CuratedLesson
import com.anysoftkeyboard.calque.data.models.UserCustomText
import com.anysoftkeyboard.calque.di.AppContainer
import com.anysoftkeyboard.calque.linguistics.UserWordStatus
import com.anysoftkeyboard.calque.reader.GreetingConversation
import com.anysoftkeyboard.calque.reader.PronunciationService
import com.anysoftkeyboard.calque.reader.ReaderMode
import com.anysoftkeyboard.calque.reader.ReadingSource
import com.anysoftkeyboard.calque.reader.SpeechSpeed
import com.anysoftkeyboard.calque.reader.TokenInspector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * MVI ViewModel for the Reader feature screen.
 *
 * Coordinates asynchronous curriculum loading, token enrichment and sentence building on
 * [Dispatchers.Default], vault updates on [Dispatchers.IO], and exposes unidirectional [StateFlow]
 * state.
 */
class ReaderViewModel(
    private val appContainer: AppContainer,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val pronunciation: PronunciationService? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReaderUiState(isLoading = true))
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    /** In-flight token inspection; cancelled whenever the selection or sentence changes. */
    private var inspectionJob: Job? = null
    private var pronunciationJob: Job? = null
    private var passagesJob: Job? = null

    init {
        loadCurriculum()
    }

    fun onEvent(event: ReaderUiEvent) {
        when (event) {
            is ReaderUiEvent.SelectLesson -> startCuratedLesson(event.lesson)
            is ReaderUiEvent.SelectLessonById -> startCuratedLessonById(event.lessonId)
            ReaderUiEvent.ResumeLastSession -> resumeLastSession()
            is ReaderUiEvent.StartRawText -> startRawText(event.title, event.content, event.save)
            is ReaderUiEvent.OpenSavedPassage ->
                openPassage(ReadingSource.CustomText(event.passage), event.passage.title)
            is ReaderUiEvent.DeleteSavedPassage -> deletePassage(event.textId)
            ReaderUiEvent.RefreshSavedPassages -> refreshSavedPassages()
            ReaderUiEvent.ClearRawTextError ->
                _uiState.update { it.copy(rawTextOpenFailed = false) }
            is ReaderUiEvent.NextSentence -> nextSentence()
            is ReaderUiEvent.PreviousSentence -> previousSentence()
            is ReaderUiEvent.JumpToSentence -> jumpToSentence(event.index)
            is ReaderUiEvent.SetReaderMode -> setReaderMode(event.mode)
            is ReaderUiEvent.SelectToken -> selectToken(event.tokenIndex)
            is ReaderUiEvent.ClearSelection -> clearSelection()
            is ReaderUiEvent.ListenToWord ->
                listen(uiState.value.activeSession?.activeInspection?.tokenSpan?.text, event.speed)
            is ReaderUiEvent.ListenToSentence ->
                listen(
                    uiState.value.activeSession
                        ?.takeUnless { it.isCompleted }
                        ?.currentSentence
                        ?.textEs,
                    event.speed
                )
            is ReaderUiEvent.ListenToText -> listen(event.text, event.speed)
            is ReaderUiEvent.SelectReplyOption -> selectReplyOption(event.optionId)
            is ReaderUiEvent.UpdateCustomReply -> updateCustomReply(event.text)
            ReaderUiEvent.SubmitCustomReply -> submitCustomReply()
            is ReaderUiEvent.ToggleInterlinear -> toggleInterlinear()
            is ReaderUiEvent.ToggleTranslation -> toggleTranslation()
            is ReaderUiEvent.SetMirrorHeld -> setMirrorHeld(event.held)
            is ReaderUiEvent.ToggleStarred -> toggleStarred(event.lemma)
            is ReaderUiEvent.UpdateWordStatus -> updateWordStatus(event.lemma, event.status)
            is ReaderUiEvent.CloseSession -> closeSession()
            is ReaderUiEvent.RefreshCurriculum -> loadCurriculum()
        }
    }

    private fun listen(text: String?, speed: SpeechSpeed) {
        if (text.isNullOrBlank()) return
        val service = pronunciation ?: return
        stopPronunciation()
        pronunciationJob =
            viewModelScope.launch {
                val result = service.speak(text, speed)
                _uiState.update { it.copy(pronunciationResult = result) }
            }
    }

    fun stopPronunciation() {
        pronunciationJob?.cancel()
        pronunciationJob = null
        pronunciation?.stop()
        _uiState.update { it.copy(pronunciationResult = null) }
    }

    override fun onCleared() {
        pronunciation?.close()
        super.onCleared()
    }

    fun loadCurriculum() {
        refreshSavedPassages()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val lessons =
                withContext(ioDispatcher) { appContainer.curatedLessonsRepository.getAll() }
            _uiState.update {
                it.copy(
                    curriculumLessons = lessons,
                    isLoading = false,
                    errorMessage = null,
                )
            }
        }
    }

    fun startCuratedLesson(lesson: CuratedLesson) {
        if (_uiState.value.openingRawText) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val source = ReadingSource.Curated(lesson)
            val session =
                withContext(defaultDispatcher) { appContainer.createReaderSession(source) }
            val sessionState = session.state
            _uiState.update {
                it.copy(
                    currentTab = ReaderTab.ACTIVE_SESSION,
                    activeSession =
                        ActiveSessionUiState(
                            title = sessionState.title,
                            source = source,
                            sentences = sessionState.sentences,
                            replyExercise = GreetingConversation.exerciseFor(lesson.lessonId),
                        ),
                    isLoading = false,
                    errorMessage = null,
                    lastReadingSource = source,
                )
            }
        }
    }

    fun startCuratedLessonById(lessonId: String) {
        viewModelScope.launch {
            val lesson =
                withContext(ioDispatcher) {
                    appContainer.curatedLessonsRepository.getById(lessonId)
                }
            if (lesson != null) {
                startCuratedLesson(lesson)
            } else {
                _uiState.update { it.copy(errorMessage = "Lesson '$lessonId' not found.") }
            }
        }
    }

    fun startRawText(title: String, content: String, save: Boolean = false) {
        val text = content.trim()
        if (text.isEmpty()) return
        val source =
            if (save) {
                ReadingSource.CustomText(
                    UserCustomText(
                        title = title,
                        originalSpanish = text,
                        createdTimestamp = System.currentTimeMillis()
                    )
                )
            } else {
                ReadingSource.RawText(title = title, content = text)
            }
        openPassage(source, title)
    }

    private fun openPassage(source: ReadingSource, title: String) {
        if (_uiState.value.openingRawText || _uiState.value.deletingPassage) return
        _uiState.update { it.copy(openingRawText = true, rawTextOpenFailed = false) }
        viewModelScope.launch {
            try {
                val session =
                    withContext(defaultDispatcher) { appContainer.createReaderSession(source) }
                val sentences = session.state.sentences
                check(sentences.isNotEmpty()) { "Passage yielded no sentences" }
                val readingSource = persistNewPassage(source)
                _uiState.update {
                    it.copy(
                        currentTab = ReaderTab.ACTIVE_SESSION,
                        activeSession =
                            ActiveSessionUiState(
                                title = title,
                                source = readingSource,
                                sentences = sentences
                            ),
                        openingRawText = false,
                        errorMessage = null,
                        lastReadingSource = readingSource,
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _uiState.update { it.copy(openingRawText = false, rawTextOpenFailed = true) }
            }
        }
    }

    private suspend fun persistNewPassage(source: ReadingSource): ReadingSource {
        val text = (source as? ReadingSource.CustomText)?.customText ?: return source
        if (text.textId != 0L) return source
        val id = withContext(ioDispatcher) { appContainer.userCustomTextRepository.insert(text) }
        check(id > 0L) { "Passage insert did not return an ID" }
        return ReadingSource.CustomText(text.copy(textId = id))
    }

    private fun refreshSavedPassages() {
        if (_uiState.value.deletingPassage) return
        passagesJob?.cancel()
        passagesJob =
            viewModelScope.launch {
                try {
                    val passages =
                        withContext(ioDispatcher) { appContainer.userCustomTextRepository.getAll() }
                    _uiState.update {
                        it.copy(savedPassages = passages, savedPassagesFailed = false)
                    }
                } catch (exception: CancellationException) {
                    throw exception
                } catch (_: Exception) {
                    _uiState.update { it.copy(savedPassagesFailed = true) }
                }
            }
    }

    private fun deletePassage(textId: Long) {
        if (_uiState.value.deletingPassage || _uiState.value.openingRawText) return
        passagesJob?.cancel()
        _uiState.update { it.copy(deletingPassage = true, savedPassagesFailed = false) }
        viewModelScope.launch {
            try {
                withContext(ioDispatcher) { appContainer.userCustomTextRepository.delete(textId) }
                _uiState.update { state ->
                    state.copy(
                        savedPassages = state.savedPassages.filterNot { it.textId == textId }
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _uiState.update { it.copy(savedPassagesFailed = true) }
            } finally {
                _uiState.update { it.copy(deletingPassage = false) }
            }
        }
    }

    fun closeSession() {
        stopPronunciation()
        inspectionJob?.cancel()
        _uiState.update {
            it.copy(currentTab = ReaderTab.CURRICULUM, activeSession = null, errorMessage = null)
        }
        loadCurriculum()
    }

    fun nextSentence() {
        stopPronunciation()
        inspectionJob?.cancel()
        _uiState.update { state ->
            val active = state.activeSession ?: return@update state
            val nextIdx = active.currentSentenceIndex + 1
            val updated =
                if (nextIdx < active.sentences.size) {
                    active.copy(
                        currentSentenceIndex = nextIdx,
                        selectedTokenIndex = null,
                        activeInspection = null,
                        showTranslation = false,
                    )
                } else {
                    active.copy(
                        isCompleted = true,
                        selectedTokenIndex = null,
                        activeInspection = null,
                    )
                }
            state.copy(activeSession = updated)
        }
    }

    fun previousSentence() {
        stopPronunciation()
        inspectionJob?.cancel()
        _uiState.update { state ->
            val active = state.activeSession ?: return@update state
            if (active.currentSentenceIndex > 0) {
                state.copy(
                    activeSession =
                        active.copy(
                            currentSentenceIndex = active.currentSentenceIndex - 1,
                            selectedTokenIndex = null,
                            activeInspection = null,
                            showTranslation = false,
                        ),
                )
            } else {
                state
            }
        }
    }

    fun jumpToSentence(index: Int) {
        stopPronunciation()
        inspectionJob?.cancel()
        _uiState.update { state ->
            val active = state.activeSession ?: return@update state
            if (index in active.sentences.indices) {
                state.copy(
                    activeSession =
                        active.copy(
                            currentSentenceIndex = index,
                            selectedTokenIndex = null,
                            activeInspection = null,
                            showTranslation = false,
                        ),
                )
            } else {
                state
            }
        }
    }

    fun setReaderMode(mode: ReaderMode) {
        _uiState.update { state ->
            val active = state.activeSession ?: return@update state
            state.copy(activeSession = active.copy(readerMode = mode))
        }
    }

    fun toggleInterlinear() {
        _uiState.update { state ->
            val active = state.activeSession ?: return@update state
            state.copy(activeSession = active.copy(showInterlinear = !active.showInterlinear))
        }
    }

    fun toggleTranslation() {
        _uiState.update { state ->
            val active = state.activeSession ?: return@update state
            state.copy(activeSession = active.copy(showTranslation = !active.showTranslation))
        }
    }

    fun setMirrorHeld(held: Boolean) {
        _uiState.update { state ->
            val active = state.activeSession ?: return@update state
            if (active.isMirrorHeld == held) return@update state
            state.copy(activeSession = active.copy(isMirrorHeld = held))
        }
    }

    fun selectToken(tokenIndex: Int) {
        stopPronunciation()
        val active = _uiState.value.activeSession ?: return
        if (active.selectedTokenIndex == tokenIndex) {
            clearSelection()
            return
        }
        val sentence = active.currentSentence ?: return
        val token = sentence.tokens.getOrNull(tokenIndex) ?: return

        inspectionJob?.cancel()
        inspectionJob =
            viewModelScope.launch {
                val inspection =
                    withContext(defaultDispatcher) {
                        TokenInspector.inspectToken(
                            tokenSpan = token,
                            lookupProvider = appContainer.wordLookupProvider,
                            cognateRulesRepository = appContainer.cognateRulesRepository,
                            userWordStateRepository = appContainer.userWordStateRepository,
                        )
                    }
                _uiState.update { state ->
                    val curr = state.activeSession ?: return@update state
                    state.copy(
                        activeSession =
                            curr.copy(
                                selectedTokenIndex = tokenIndex,
                                activeInspection = inspection,
                            ),
                    )
                }
            }
    }

    fun clearSelection() {
        stopPronunciation()
        inspectionJob?.cancel()
        _uiState.update { state ->
            val active = state.activeSession ?: return@update state
            state.copy(
                activeSession =
                    active.copy(
                        selectedTokenIndex = null,
                        activeInspection = null,
                    ),
            )
        }
    }

    fun updateWordStatus(lemma: String, status: UserWordStatus) {
        viewModelScope.launch {
            withContext(ioDispatcher) {
                appContainer.userWordStateRepository.setWordStatus(lemma, status)
            }
            _uiState.update { state ->
                val active = state.activeSession ?: return@update state
                val insp = active.activeInspection
                val updatedInsp =
                    if (insp != null && insp.lemma == lemma) {
                        insp.copy(userStatus = status)
                    } else {
                        insp
                    }
                state.copy(activeSession = active.copy(activeInspection = updatedInsp))
            }
        }
    }

    fun toggleStarred(lemma: String) {
        val active = _uiState.value.activeSession ?: return
        val contextSentence = active.currentSentence?.textEs

        viewModelScope.launch {
            val newStarred =
                withContext(ioDispatcher) {
                    val current = appContainer.userWordStateRepository.getWordState(lemma)
                    val nextStarred = !(current?.starred ?: false)
                    appContainer.userWordStateRepository.setStarred(
                        lemma,
                        nextStarred,
                        contextSentence
                    )
                    nextStarred
                }
            _uiState.update { state ->
                val curr = state.activeSession ?: return@update state
                val insp = curr.activeInspection
                val updatedInsp =
                    if (insp != null && insp.lemma == lemma) {
                        insp.copy(isStarred = newStarred)
                    } else {
                        insp
                    }
                state.copy(activeSession = curr.copy(activeInspection = updatedInsp))
            }
        }
    }

    private fun resumeLastSession() {
        when (val source = _uiState.value.lastReadingSource) {
            is ReadingSource.Curated -> startCuratedLesson(source.lesson)
            is ReadingSource.CustomText -> openPassage(source, source.customText.title)
            is ReadingSource.RawText -> openPassage(source, source.title)
            null -> Unit
        }
    }

    private fun selectReplyOption(optionId: String) {
        _uiState.update { state ->
            val active = state.activeSession ?: return@update state
            val evaluation = active.replyExercise?.selectOption(optionId) ?: return@update state
            state.copy(
                activeSession =
                    active.copy(
                        selectedReplyId = optionId,
                        replyEvaluation = evaluation,
                    ),
            )
        }
    }

    private fun updateCustomReply(text: String) {
        _uiState.update { state ->
            val active = state.activeSession ?: return@update state
            state.copy(
                activeSession =
                    active.copy(
                        customReplyText = text,
                        selectedReplyId = null,
                        replyEvaluation = null,
                    ),
            )
        }
    }

    private fun submitCustomReply() {
        _uiState.update { state ->
            val active = state.activeSession ?: return@update state
            val evaluation =
                active.replyExercise?.evaluateCustomReply(active.customReplyText)
                    ?: return@update state
            state.copy(
                activeSession =
                    active.copy(
                        selectedReplyId = null,
                        replyEvaluation = evaluation,
                    ),
            )
        }
    }
}
