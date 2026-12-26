package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.StudyAiRepository
import com.example.ai.StudyChatTurn
import com.example.data.Class10Formulas
import com.example.data.StudyChatRepository
import com.example.data.VaultRepository
import com.example.model.AppScreen
import com.example.model.ChatMessage
import com.example.model.FormulaSubject
import com.example.model.MediaSubTab
import com.example.model.StudyChatSession
import com.example.model.StudyFormula
import com.example.model.StudyHubView
import com.example.model.StudyTopic
import com.example.model.VaultConfig
import com.example.model.VaultLink
import com.example.model.VaultNote
import com.example.model.VaultPhoto
import com.example.model.VaultTab
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "StudyHubViewModel"

data class StudyHubUiState(
    val currentScreen: AppScreen = AppScreen.STUDY_HUB,
    val activeStudyView: StudyHubView = StudyHubView.CHAT,
    val selectedTopic: StudyTopic? = null,
    val chatInput: String = "",
    val isImageMode: Boolean = false,
    val previewImagePath: String? = null,
    val chatSessions: List<StudyChatSession> = emptyList(),
    val activeChatId: String = "",
    val findChatsQuery: String = "",
    val isGenerating: Boolean = false,
    val selectedFormulaSubject: FormulaSubject? = null,
    val formulaSearchQuery: String = "",
    val customFormulas: List<StudyFormula> = emptyList(),
    val findFormulaQuery: String = "",
    val findFormulaResult: String = "",
    val isFindingFormula: Boolean = false,
    val findFormulaError: String? = null,
    val vaultConfig: VaultConfig = VaultConfig(),
    val setupUsernameInput: String = "",
    val setupSecretCodeInput: String = VaultConfig.DEFAULT_SECRET_CODE,
    val setupYoutubeCodeInput: String = VaultConfig.DEFAULT_YOUTUBE_CODE,
    val setupError: String? = null,
    val gateUsernameInput: String = "",
    val gateError: String? = null,
    val activeVaultTab: VaultTab = VaultTab.STUDY_WEB,
    val isWebFullscreen: Boolean = false,
    val activeMediaSubTab: MediaSubTab = MediaSubTab.PHOTOS,
    val customLinks: List<VaultLink> = emptyList(),
    val activePreviewLink: VaultLink? = null,
    val photos: List<VaultPhoto> = emptyList(),
    val isImportingPhotos: Boolean = false,
    val lightboxPhoto: VaultPhoto? = null,
    val notes: List<VaultNote> = emptyList(),
    val showSettingsDialog: Boolean = false
) {
    val activeSession: StudyChatSession?
        get() = chatSessions.firstOrNull { it.id == activeChatId } ?: chatSessions.firstOrNull()

    val chatMessages: List<ChatMessage>
        get() = activeSession?.messages.orEmpty()

    val filteredChatSessions: List<StudyChatSession>
        get() {
            val query = findChatsQuery.trim()
            if (query.isEmpty()) return chatSessions
            return chatSessions.filter { session ->
                session.title.contains(query, ignoreCase = true) ||
                    (session.topic?.label?.contains(query, ignoreCase = true) == true) ||
                    session.messages.any { it.text.contains(query, ignoreCase = true) }
            }
        }

    val allFormulas: List<StudyFormula>
        get() = customFormulas + Class10Formulas.all

    val filteredFormulas: List<StudyFormula>
        get() {
            val bySubject = selectedFormulaSubject?.let { subj ->
                allFormulas.filter { it.subject == subj }
            } ?: allFormulas
            val q = formulaSearchQuery.trim()
            if (q.isEmpty()) return bySubject
            return bySubject.filter { formula ->
                formula.title.contains(q, ignoreCase = true) ||
                    formula.chapter.contains(q, ignoreCase = true) ||
                    formula.expression.contains(q, ignoreCase = true) ||
                    formula.notes.contains(q, ignoreCase = true)
            }
        }

    val allLinks: List<VaultLink>
        get() = listOf(PINNED_INSTAGRAM_LINK) + customLinks

    companion object {
        val PINNED_INSTAGRAM_LINK = VaultLink(
            id = "pinned_instagram",
            title = "Instagram",
            url = "https://www.instagram.com",
            subtitle = "Social feed & direct messages",
            isPinnedDefault = true
        )
    }
}

class StudyHubViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val vaultRepository by lazy { VaultRepository(appContext) }
    private val chatRepository by lazy { StudyChatRepository(appContext) }
    private val aiRepository by lazy { StudyAiRepository(appContext) }

    private val _uiState = MutableStateFlow(createFastPlaceholderState())
    val uiState: StateFlow<StudyHubUiState> = _uiState.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    private var activeGenerationJob: Job? = null
    private var activeFormulaJob: Job? = null
    private val persistenceMutex = Mutex()
    @Volatile
    private var hasLoadedVaultConfig = false

    init {
        loadPersistedDataAsync()
    }

    private fun createFastPlaceholderState(): StudyHubUiState {
        // Zero disk/SharedPreferences/JSON I/O on the main thread during startup for instant first frame.
        val starterSession = StudyChatSession(
            id = UUID.randomUUID().toString(),
            title = "New Study Chat",
            topic = null,
            messages = emptyList(),
            updatedAt = System.currentTimeMillis()
        )
        return StudyHubUiState(
            chatSessions = listOf(starterSession),
            activeChatId = starterSession.id
        )
    }

    private fun loadPersistedDataAsync() {
        viewModelScope.launch(Dispatchers.IO) {
            val loadedConfig = runCatching { vaultRepository.getVaultConfig() }.getOrDefault(VaultConfig())
            hasLoadedVaultConfig = true
            val (loadedSessions, loadedActiveId) = runCatching { chatRepository.loadSessions() }
                .getOrElse {
                    val fallback = chatRepository.createEmptySession()
                    listOf(fallback) to fallback.id
                }
            val loadedFormulas = runCatching { chatRepository.loadCustomFormulas() }.getOrDefault(emptyList())
            val loadedLinks = runCatching { vaultRepository.getCustomLinks() }.getOrDefault(emptyList())
            val loadedPhotos = runCatching { vaultRepository.getPhotos() }.getOrDefault(emptyList())
            val loadedNotes = runCatching { vaultRepository.getNotes() }.getOrDefault(emptyList())

            _uiState.update { current ->
                // Preserve any sessions/messages/config changes the user made in the first few milliseconds.
                val userAlreadyChatted = current.chatSessions.any { it.messages.isNotEmpty() } || current.isGenerating
                val mergedSessions = if (userAlreadyChatted) {
                    (current.chatSessions + loadedSessions.filter { s ->
                        s.messages.isNotEmpty() && current.chatSessions.none { it.id == s.id }
                    }).distinctBy { it.id }.sortedByDescending { it.updatedAt }
                } else {
                    loadedSessions
                }
                val mergedActiveId = if (userAlreadyChatted) {
                    current.activeChatId
                } else {
                    loadedActiveId
                }
                val activeSession = mergedSessions.firstOrNull { it.id == mergedActiveId }
                    ?: mergedSessions.firstOrNull()

                current.copy(
                    selectedTopic = current.selectedTopic ?: activeSession?.topic,
                    chatSessions = mergedSessions,
                    activeChatId = activeSession?.id ?: mergedActiveId,
                    customFormulas = if (current.customFormulas.isEmpty()) loadedFormulas else current.customFormulas,
                    vaultConfig = if (current.vaultConfig == VaultConfig()) loadedConfig else current.vaultConfig,
                    customLinks = if (current.customLinks.isEmpty()) loadedLinks else current.customLinks,
                    photos = if (current.photos.isEmpty()) loadedPhotos else current.photos,
                    notes = if (current.notes.isEmpty()) loadedNotes else current.notes
                )
            }
        }
    }

    private fun resolvedSecretCode(): String {
        val currentCode = _uiState.value.vaultConfig.secretCode.trim()
        if (hasLoadedVaultConfig) {
            return currentCode.ifBlank { VaultConfig.DEFAULT_SECRET_CODE }
        }
        val persisted = runCatching { vaultRepository.getVaultConfig() }.getOrNull()
        if (persisted != null) {
            hasLoadedVaultConfig = true
            _uiState.update { it.copy(vaultConfig = persisted) }
            return persisted.secretCode.trim().ifBlank { VaultConfig.DEFAULT_SECRET_CODE }
        }
        return currentCode.ifBlank { VaultConfig.DEFAULT_SECRET_CODE }
    }

    private fun resolvedYoutubeCode(): String {
        val currentCode = _uiState.value.vaultConfig.youtubeCode.trim()
        if (hasLoadedVaultConfig) {
            return currentCode.ifBlank { VaultConfig.DEFAULT_YOUTUBE_CODE }
        }
        val persisted = runCatching { vaultRepository.getVaultConfig() }.getOrNull()
        if (persisted != null) {
            hasLoadedVaultConfig = true
            _uiState.update { it.copy(vaultConfig = persisted) }
            return persisted.youtubeCode.trim().ifBlank { VaultConfig.DEFAULT_YOUTUBE_CODE }
        }
        return currentCode.ifBlank { VaultConfig.DEFAULT_YOUTUBE_CODE }
    }

    private fun persistSessionsAsync(sessions: List<StudyChatSession>, activeId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            persistenceMutex.withLock {
                runCatching { chatRepository.saveSessions(sessions, activeId) }
            }
        }
    }

    fun onChatInputChanged(value: String) {
        if (value.endsWith("\n")) {
            val trimmed = value.trim()
            val expectedMainCode = resolvedSecretCode()
            val expectedYoutubeCode = resolvedYoutubeCode()
            // If keyboard inserted a newline right after typing either secret trigger code, open it immediately.
            when {
                trimmed.equals(expectedMainCode, ignoreCase = true) -> {
                    triggerVaultGate()
                    return
                }
                trimmed.equals(expectedYoutubeCode, ignoreCase = true) -> {
                    triggerYoutubeOnly()
                    return
                }
            }
        }
        _uiState.update { it.copy(chatInput = value) }
    }

    fun onToggleImageMode() {
        _uiState.update { it.copy(isImageMode = !it.isImageMode) }
    }

    fun onPreviewGeneratedImage(imagePath: String?) {
        _uiState.update { it.copy(previewImagePath = imagePath) }
    }

    fun onExportGeneratedImage(imagePath: String) {
        viewModelScope.launch {
            val fileName = "study_ai_${System.currentTimeMillis()}.png"
            val result = vaultRepository.exportImageFileToDevice(imagePath, fileName)
            result.onSuccess { msg -> emitToast(msg) }
                .onFailure { err -> emitToast(err.localizedMessage ?: "Export failed") }
        }
    }

    fun onTopicSelected(topic: StudyTopic) {
        val isSame = _uiState.value.selectedTopic == topic
        _uiState.update { state ->
            val nextTopic = if (isSame) null else topic
            val nextInput = if (!isSame && state.chatInput.isBlank() && !state.isImageMode) {
                topic.starterPrompt
            } else {
                state.chatInput
            }
            state.copy(selectedTopic = nextTopic, chatInput = nextInput)
        }
    }

    fun onSelectStudyView(view: StudyHubView) {
        _uiState.update { it.copy(activeStudyView = view) }
    }

    fun onFindChatsQueryChanged(query: String) {
        _uiState.update { it.copy(findChatsQuery = query) }
    }

    fun onNewChat(topic: StudyTopic? = null) {
        activeGenerationJob?.cancel()
        val existingEmpty = _uiState.value.chatSessions.firstOrNull {
            it.messages.isEmpty() && it.topic == topic
        }
        if (existingEmpty != null) {
            _uiState.update {
                it.copy(
                    activeStudyView = StudyHubView.CHAT,
                    activeChatId = existingEmpty.id,
                    selectedTopic = existingEmpty.topic,
                    chatInput = "",
                    isGenerating = false,
                    findChatsQuery = ""
                )
            }
            persistSessionsAsync(_uiState.value.chatSessions, existingEmpty.id)
            return
        }

        val newSession = chatRepository.createEmptySession(topic)
        val updatedSessions = listOf(newSession) + _uiState.value.chatSessions
        persistSessionsAsync(updatedSessions, newSession.id)
        _uiState.update {
            it.copy(
                activeStudyView = StudyHubView.CHAT,
                chatSessions = updatedSessions,
                activeChatId = newSession.id,
                selectedTopic = topic,
                chatInput = "",
                isGenerating = false,
                findChatsQuery = ""
            )
        }
    }

    fun onSelectChat(chatId: String) {
        val target = _uiState.value.chatSessions.firstOrNull { it.id == chatId } ?: return
        activeGenerationJob?.cancel()
        persistSessionsAsync(_uiState.value.chatSessions, chatId)
        _uiState.update {
            it.copy(
                activeStudyView = StudyHubView.CHAT,
                activeChatId = chatId,
                selectedTopic = target.topic,
                isGenerating = false,
                findChatsQuery = ""
            )
        }
    }

    fun onDeleteChat(chatId: String) {
        val currentState = _uiState.value
        if (chatId == currentState.activeChatId) {
            activeGenerationJob?.cancel()
        }
        val remaining = currentState.chatSessions.filterNot { it.id == chatId }
        val finalSessions = remaining.ifEmpty { listOf(chatRepository.createEmptySession()) }
        val nextActiveId = if (currentState.activeChatId == chatId) {
            finalSessions.first().id
        } else {
            currentState.activeChatId
        }
        val nextActive = finalSessions.firstOrNull { it.id == nextActiveId }
        persistSessionsAsync(finalSessions, nextActiveId)
        _uiState.update {
            it.copy(
                chatSessions = finalSessions,
                activeChatId = nextActiveId,
                selectedTopic = nextActive?.topic,
                isGenerating = if (chatId == currentState.activeChatId) false else it.isGenerating
            )
        }
        emitToast("Study chat deleted")
    }

    fun onSendStudyMessage() {
        val state = _uiState.value
        val trimmed = state.chatInput.trim()
        if (trimmed.isEmpty()) return

        val expectedMainCode = resolvedSecretCode()
        val expectedYoutubeCode = resolvedYoutubeCode()

        // Secret Code Triggers in main chat input: intercept BEFORE adding to history or sending to AI.
        when {
            trimmed.equals(expectedMainCode, ignoreCase = true) -> {
                triggerVaultGate()
                return
            }
            trimmed.equals(expectedYoutubeCode, ignoreCase = true) -> {
                triggerYoutubeOnly()
                return
            }
        }

        sendPromptInternal(
            trimmed = trimmed,
            asImageGeneration = state.isImageMode
        )
    }

    private fun sendPromptInternal(
        trimmed: String,
        asImageGeneration: Boolean
    ) {
        val state = _uiState.value
        if (state.isGenerating) return

        val targetSession = state.activeSession ?: chatRepository.createEmptySession(state.selectedTopic)
        val targetChatId = targetSession.id
        val topicContext = if (asImageGeneration) "Image" else state.selectedTopic?.label
        val userMsgId = UUID.randomUUID().toString()
        val assistantMsgId = UUID.randomUUID().toString()

        val historyBeforeTurn = targetSession.messages
            .filter { !it.isError && !it.isStreaming && !it.isImageGeneration && it.text.isNotBlank() }
            .map { StudyChatTurn(isUser = it.isUser, text = it.text) }

        val promptForModel = if (!asImageGeneration && topicContext != null) {
            "[Study Topic: $topicContext]\n$trimmed"
        } else {
            trimmed
        }

        val newMessages = targetSession.messages + listOf(
            ChatMessage(
                id = userMsgId,
                isUser = true,
                text = trimmed,
                topicLabel = topicContext
            ),
            ChatMessage(
                id = assistantMsgId,
                isUser = false,
                text = "",
                isImageGeneration = asImageGeneration,
                isStreaming = true
            )
        )

        val autoTitle = if (targetSession.messages.isEmpty()) {
            trimmed.replace("\n", " ").take(42).let {
                if (trimmed.length > 42) "$it…" else it
            }
        } else {
            targetSession.title
        }

        val baseSessions = if (state.chatSessions.any { it.id == targetChatId }) {
            state.chatSessions
        } else {
            listOf(targetSession) + state.chatSessions
        }

        val updatedSessions = baseSessions.map { s ->
            if (s.id == targetChatId) {
                s.copy(
                    title = autoTitle,
                    topic = state.selectedTopic,
                    messages = newMessages,
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                s
            }
        }.sortedByDescending { it.updatedAt }

        _uiState.update { current ->
            current.copy(
                activeStudyView = StudyHubView.CHAT,
                chatInput = "",
                isGenerating = true,
                chatSessions = updatedSessions,
                activeChatId = targetChatId
            )
        }

        activeGenerationJob = viewModelScope.launch {
            try {
                if (asImageGeneration) {
                    val bitmap = aiRepository.generateStudyImage(promptForModel)
                    val savedPath = chatRepository.saveGeneratedChatImage(bitmap)
                    updateAssistantMessage(
                        chatId = targetChatId,
                        messageId = assistantMsgId,
                        text = trimmed,
                        imagePath = savedPath,
                        isImageGeneration = true,
                        isStreaming = false,
                        isError = false,
                        persist = true
                    )
                } else {
                    val finalText = aiRepository.streamReply(
                        historyTurns = historyBeforeTurn,
                        prompt = promptForModel,
                        onPartialText = { partial ->
                            updateAssistantMessage(
                                chatId = targetChatId,
                                messageId = assistantMsgId,
                                text = partial,
                                isStreaming = true,
                                isError = false,
                                persist = false
                            )
                        }
                    )
                    updateAssistantMessage(
                        chatId = targetChatId,
                        messageId = assistantMsgId,
                        text = finalText,
                        isStreaming = false,
                        isError = false,
                        persist = true
                    )
                }
                _uiState.update { it.copy(isGenerating = false) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Study assistant request timed out", e)
                updateAssistantMessage(
                    chatId = targetChatId,
                    messageId = assistantMsgId,
                    text = if (asImageGeneration) {
                        "Image generation timed out after 60 seconds. Please try again."
                    } else {
                        "Request timed out while waiting for a response. Please try again."
                    },
                    isImageGeneration = asImageGeneration,
                    isStreaming = false,
                    isError = true,
                    persist = true
                )
                _uiState.update { it.copy(isGenerating = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                if (t is VirtualMachineError) throw t
                Log.e(TAG, "Study assistant failed", t)
                updateAssistantMessage(
                    chatId = targetChatId,
                    messageId = assistantMsgId,
                    text = aiRepository.formatUserError(t, forImage = asImageGeneration),
                    isImageGeneration = asImageGeneration,
                    isStreaming = false,
                    isError = true,
                    persist = true
                )
                _uiState.update { it.copy(isGenerating = false) }
            }
        }
    }

    // --- Class 10th Formula Vault & AI Find Formula ---

    fun onSelectFormulaSubject(subject: FormulaSubject?) {
        _uiState.update { it.copy(selectedFormulaSubject = subject) }
    }

    fun onFormulaSearchQueryChanged(query: String) {
        _uiState.update { it.copy(formulaSearchQuery = query) }
    }

    fun onFindFormulaQueryChanged(query: String) {
        _uiState.update { it.copy(findFormulaQuery = query, findFormulaError = null) }
    }

    fun onFindFormulaWithAi() {
        val query = _uiState.value.findFormulaQuery.trim()
        if (query.isEmpty() || _uiState.value.isFindingFormula) return

        activeFormulaJob?.cancel()
        val subjectHint = _uiState.value.selectedFormulaSubject?.label

        _uiState.update {
            it.copy(
                isFindingFormula = true,
                findFormulaResult = "",
                findFormulaError = null
            )
        }

        activeFormulaJob = viewModelScope.launch {
            try {
                val finalText = aiRepository.streamFindFormula(
                    query = query,
                    subjectHint = subjectHint,
                    onPartialText = { partial ->
                        _uiState.update { it.copy(findFormulaResult = partial) }
                    }
                )
                _uiState.update {
                    it.copy(
                        findFormulaResult = finalText,
                        isFindingFormula = false
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _uiState.update {
                    it.copy(
                        isFindingFormula = false,
                        findFormulaError = "Timed out while asking AI for formula. Please try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                if (t is VirtualMachineError) throw t
                Log.e(TAG, "Find Formula AI failed", t)
                _uiState.update {
                    it.copy(
                        isFindingFormula = false,
                        findFormulaError = aiRepository.formatUserError(t, forImage = false)
                    )
                }
            }
        }
    }

    fun onClearFindFormula() {
        activeFormulaJob?.cancel()
        _uiState.update {
            it.copy(
                findFormulaQuery = "",
                findFormulaResult = "",
                findFormulaError = null,
                isFindingFormula = false
            )
        }
    }

    fun onSaveFoundFormulaToVault() {
        val state = _uiState.value
        val resultText = state.findFormulaResult.trim()
        if (resultText.isEmpty()) return

        val title = state.findFormulaQuery.trim().ifBlank { "AI Formula" }
        val subject = state.selectedFormulaSubject ?: FormulaSubject.MATH
        val newFormula = StudyFormula(
            id = "custom_${UUID.randomUUID()}",
            subject = subject,
            chapter = "Saved from AI",
            title = title,
            expression = resultText,
            notes = "Added via Find Formula with AI",
            isCustomSaved = true
        )
        val updated = listOf(newFormula) + state.customFormulas
        chatRepository.saveCustomFormulas(updated)
        _uiState.update { it.copy(customFormulas = updated) }
        emitToast("Formula saved to ${subject.shortLabel}")
    }

    fun onDeleteCustomFormula(id: String) {
        val updated = _uiState.value.customFormulas.filterNot { it.id == id }
        chatRepository.saveCustomFormulas(updated)
        _uiState.update { it.copy(customFormulas = updated) }
        emitToast("Saved formula removed")
    }

    fun onAskAiExampleForFormula(formula: StudyFormula) {
        if (_uiState.value.isGenerating) {
            activeGenerationJob?.cancel()
            _uiState.update { state ->
                val settled = state.chatSessions.map { s ->
                    s.copy(
                        messages = s.messages.map { m ->
                            if (m.isStreaming) m.copy(isStreaming = false) else m
                        }
                    )
                }
                state.copy(chatSessions = settled, isGenerating = false)
            }
        }
        val prompt = "Explain this Class 10th ${formula.subject.label} formula (${formula.title}) " +
            "with one solved step-by-step example:\n${formula.expression}"
        _uiState.update {
            it.copy(
                activeStudyView = StudyHubView.CHAT,
                isImageMode = false
            )
        }
        sendPromptInternal(trimmed = prompt, asImageGeneration = false)
    }

    private fun triggerVaultGate() {
        activeGenerationJob?.cancel()
        _uiState.update { current ->
            current.copy(
                chatInput = "",
                findChatsQuery = "",
                isImageMode = false,
                previewImagePath = null,
                isGenerating = false,
                isWebFullscreen = false,
                currentScreen = AppScreen.VAULT_GATE,
                setupUsernameInput = "",
                setupSecretCodeInput = current.vaultConfig.secretCode.ifBlank {
                    VaultConfig.DEFAULT_SECRET_CODE
                },
                setupYoutubeCodeInput = current.vaultConfig.youtubeCode.ifBlank {
                    VaultConfig.DEFAULT_YOUTUBE_CODE
                },
                setupError = null,
                gateUsernameInput = "",
                gateError = null
            )
        }
    }

    private fun triggerYoutubeOnly() {
        activeGenerationJob?.cancel()
        _uiState.update { current ->
            current.copy(
                chatInput = "",
                findChatsQuery = "",
                isImageMode = false,
                previewImagePath = null,
                isGenerating = false,
                isWebFullscreen = false,
                showSettingsDialog = false,
                lightboxPhoto = null,
                activePreviewLink = null,
                currentScreen = AppScreen.YOUTUBE_ONLY
            )
        }
    }

    private fun updateAssistantMessage(
        chatId: String,
        messageId: String,
        text: String,
        imagePath: String? = null,
        isImageGeneration: Boolean = false,
        isStreaming: Boolean,
        isError: Boolean,
        persist: Boolean
    ) {
        var snapshotSessions: List<StudyChatSession> = emptyList()
        _uiState.update { current ->
            val updated = current.chatSessions.map { session ->
                if (session.id == chatId) {
                    session.copy(
                        updatedAt = System.currentTimeMillis(),
                        messages = session.messages.map { msg ->
                            if (msg.id == messageId) {
                                msg.copy(
                                    text = text,
                                    imagePath = imagePath ?: msg.imagePath,
                                    isImageGeneration = isImageGeneration || msg.isImageGeneration,
                                    isStreaming = isStreaming,
                                    isError = isError
                                )
                            } else {
                                msg
                            }
                        }
                    )
                } else {
                    session
                }
            }
            snapshotSessions = updated
            current.copy(chatSessions = updated)
        }
        if (persist) {
            persistSessionsAsync(snapshotSessions, _uiState.value.activeChatId)
        }
    }

    // --- Vault Gate & Registration ---

    fun onSetupUsernameChanged(value: String) {
        _uiState.update { it.copy(setupUsernameInput = value, setupError = null) }
    }

    fun onSetupSecretCodeChanged(value: String) {
        _uiState.update { it.copy(setupSecretCodeInput = value, setupError = null) }
    }

    fun onSetupYoutubeCodeChanged(value: String) {
        _uiState.update { it.copy(setupYoutubeCodeInput = value, setupError = null) }
    }

    fun completeOneTimeSetup() {
        val state = _uiState.value
        val username = state.setupUsernameInput.trim()
        val secretCode = state.setupSecretCodeInput.trim()
        val youtubeCode = state.setupYoutubeCodeInput.trim()
            .ifBlank { VaultConfig.DEFAULT_YOUTUBE_CODE }

        when {
            username.isEmpty() -> {
                _uiState.update { it.copy(setupError = "Please enter a display username.") }
                return
            }
            secretCode.isEmpty() -> {
                _uiState.update { it.copy(setupError = "Main vault code cannot be blank.") }
                return
            }
            secretCode.equals(youtubeCode, ignoreCase = true) -> {
                _uiState.update { it.copy(setupError = "Main code and 2nd YouTube code must be different.") }
                return
            }
        }

        val updatedConfig = vaultRepository.registerVault(username, secretCode, youtubeCode)
        _uiState.update {
            it.copy(
                vaultConfig = updatedConfig,
                setupUsernameInput = "",
                setupError = null,
                currentScreen = AppScreen.VAULT_SPACE,
                activeVaultTab = VaultTab.STUDY_WEB,
                isWebFullscreen = false
            )
        }
        emitToast("Private space configured for $username")
    }

    fun onGateUsernameChanged(value: String) {
        _uiState.update { it.copy(gateUsernameInput = value, gateError = null) }
    }

    fun unlockWithUsername() {
        val state = _uiState.value
        val entered = state.gateUsernameInput.trim()
        if (entered.isEmpty()) {
            _uiState.update { it.copy(gateError = "Enter your saved username.") }
            return
        }
        if (entered.equals(state.vaultConfig.username.trim(), ignoreCase = true)) {
            _uiState.update {
                it.copy(
                    gateUsernameInput = "",
                    gateError = null,
                    currentScreen = AppScreen.VAULT_SPACE,
                    isWebFullscreen = false
                )
            }
        } else {
            _uiState.update {
                it.copy(gateError = "Username did not match. Please try again.")
            }
        }
    }

    fun lockAndReturnToStudy() {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.STUDY_HUB,
                activeStudyView = StudyHubView.CHAT,
                findChatsQuery = "",
                isWebFullscreen = false,
                gateUsernameInput = "",
                gateError = null,
                setupUsernameInput = "",
                setupError = null,
                lightboxPhoto = null,
                previewImagePath = null,
                showSettingsDialog = false,
                activePreviewLink = null
            )
        }
    }

    // --- Vault Tabs & Settings ---

    fun selectVaultTab(tab: VaultTab) {
        _uiState.update { it.copy(activeVaultTab = tab, isWebFullscreen = false) }
    }

    fun setWebFullscreen(fullscreen: Boolean) {
        _uiState.update { it.copy(isWebFullscreen = fullscreen) }
    }

    fun selectMediaSubTab(subTab: MediaSubTab) {
        _uiState.update { it.copy(activeMediaSubTab = subTab) }
    }

    fun setShowSettingsDialog(show: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = show) }
    }

    fun updateSecretCode(newCode: String) {
        val clean = newCode.trim()
        if (clean.isEmpty()) {
            emitToast("Main secret code cannot be empty")
            return
        }
        if (clean.equals(resolvedYoutubeCode(), ignoreCase = true)) {
            emitToast("Main code must be different from 2nd YouTube code")
            return
        }
        val updated = vaultRepository.updateSecretCode(clean)
        _uiState.update {
            it.copy(
                vaultConfig = updated,
                showSettingsDialog = false
            )
        }
        emitToast("Main vault code updated")
    }

    fun updateYoutubeCode(newCode: String) {
        val clean = newCode.trim()
        if (clean.isEmpty()) {
            emitToast("YouTube secret code cannot be empty")
            return
        }
        if (clean.equals(resolvedSecretCode(), ignoreCase = true)) {
            emitToast("2nd YouTube code must be different from Main vault code")
            return
        }
        val updated = vaultRepository.updateYoutubeCode(clean)
        _uiState.update {
            it.copy(
                vaultConfig = updated,
                showSettingsDialog = false
            )
        }
        emitToast("2nd YouTube code updated")
    }

    fun updateStudyWebUrl(newUrl: String) {
        val updated = vaultRepository.updateStudyWebUrl(newUrl)
        _uiState.update {
            it.copy(
                vaultConfig = updated,
                showSettingsDialog = false
            )
        }
        emitToast("Study Web URL updated")
    }

    fun resetDeviceRegistration() {
        val resetConfig = vaultRepository.resetRegistration()
        _uiState.update {
            it.copy(
                vaultConfig = resetConfig,
                showSettingsDialog = false,
                isWebFullscreen = false,
                currentScreen = AppScreen.STUDY_HUB,
                findChatsQuery = "",
                gateUsernameInput = "",
                gateError = null,
                setupUsernameInput = "",
                setupSecretCodeInput = VaultConfig.DEFAULT_SECRET_CODE,
                setupYoutubeCodeInput = VaultConfig.DEFAULT_YOUTUBE_CODE
            )
        }
        emitToast("Device registration reset")
    }

    // --- Links ---

    fun addCustomLink(title: String, rawUrl: String) {
        val cleanTitle = title.trim()
        var cleanUrl = rawUrl.trim()
        if (cleanTitle.isEmpty() || cleanUrl.isEmpty()) {
            emitToast("Enter both a title and a URL")
            return
        }
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            cleanUrl = "https://$cleanUrl"
        }
        val newLink = VaultLink(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            url = cleanUrl,
            subtitle = cleanUrl.removePrefix("https://").removePrefix("http://"),
            isPinnedDefault = false
        )
        val updated = _uiState.value.customLinks + newLink
        vaultRepository.saveCustomLinks(updated)
        _uiState.update { it.copy(customLinks = updated) }
        emitToast("Added link: $cleanTitle")
    }

    fun deleteCustomLink(linkId: String) {
        val updated = _uiState.value.customLinks.filterNot { it.id == linkId }
        vaultRepository.saveCustomLinks(updated)
        _uiState.update { state ->
            val clearedPreview = state.activePreviewLink?.id == linkId
            state.copy(
                customLinks = updated,
                activePreviewLink = if (clearedPreview) null else state.activePreviewLink,
                isWebFullscreen = if (clearedPreview) false else state.isWebFullscreen
            )
        }
        emitToast("Link removed")
    }

    fun openLinkPreview(link: VaultLink?) {
        _uiState.update {
            it.copy(
                activePreviewLink = link,
                isWebFullscreen = if (link == null) false else it.isWebFullscreen
            )
        }
    }

    // --- Photos ---

    fun importPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingPhotos = true) }
            var successCount = 0
            var lastError: String? = null
            uris.forEach { uri ->
                val result = vaultRepository.importCompressedPhoto(uri)
                result.onSuccess {
                    successCount++
                }.onFailure { err ->
                    Log.e(TAG, "Photo import failed for $uri", err)
                    lastError = err.localizedMessage
                }
            }
            val refreshed = vaultRepository.getPhotos()
            _uiState.update {
                it.copy(
                    photos = refreshed,
                    isImportingPhotos = false
                )
            }
            if (successCount > 0) {
                emitToast(
                    if (successCount == 1) "Photo saved to vault"
                    else "$successCount photos saved to vault"
                )
            } else {
                emitToast(lastError?.takeIf { it.isNotBlank() } ?: "Could not import selected photo")
            }
        }
    }

    fun openLightbox(photo: VaultPhoto?) {
        _uiState.update { it.copy(lightboxPhoto = photo) }
    }

    fun deletePhoto(photo: VaultPhoto) {
        viewModelScope.launch {
            val remaining = vaultRepository.deletePhoto(photo)
            _uiState.update { state ->
                state.copy(
                    photos = remaining,
                    lightboxPhoto = if (state.lightboxPhoto?.id == photo.id) null else state.lightboxPhoto
                )
            }
            emitToast("Photo deleted from vault")
        }
    }

    fun exportPhoto(photo: VaultPhoto) {
        viewModelScope.launch {
            val result = vaultRepository.exportPhotoToDevice(photo)
            result.onSuccess { msg -> emitToast(msg) }
                .onFailure { err -> emitToast(err.localizedMessage ?: "Export failed") }
        }
    }

    // --- Notes ---

    fun saveNote(existingId: String?, title: String, content: String) {
        val cleanTitle = title.trim().ifBlank { "Untitled Note" }
        val cleanContent = content.trim()
        if (cleanContent.isEmpty() && title.isBlank()) {
            emitToast("Write something before saving")
            return
        }
        val now = System.currentTimeMillis()
        val currentNotes = _uiState.value.notes
        val updated = if (existingId != null) {
            currentNotes.map { note ->
                if (note.id == existingId) {
                    note.copy(title = cleanTitle, content = cleanContent, updatedAt = now)
                } else {
                    note
                }
            }.sortedByDescending { it.updatedAt }
        } else {
            listOf(
                VaultNote(
                    id = UUID.randomUUID().toString(),
                    title = cleanTitle,
                    content = cleanContent,
                    updatedAt = now
                )
            ) + currentNotes
        }
        vaultRepository.saveNotes(updated)
        _uiState.update { it.copy(notes = updated) }
        emitToast("Note saved")
    }

    fun deleteNote(noteId: String) {
        val updated = _uiState.value.notes.filterNot { it.id == noteId }
        vaultRepository.saveNotes(updated)
        _uiState.update { it.copy(notes = updated) }
        emitToast("Note deleted")
    }

    fun emitToast(message: String) {
        _toastMessages.tryEmit(message)
    }
}
