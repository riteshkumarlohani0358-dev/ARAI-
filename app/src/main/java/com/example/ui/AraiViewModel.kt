package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AraiIdentity
import com.example.data.ai.AraiIntelligenceEngine
import com.example.data.local.AraiDatabase
import com.example.data.local.BookmarkWithChat
import com.example.data.local.ChatRepository
import com.example.data.local.ConversationSummary
import com.example.data.local.MessageEntity
import com.example.data.local.PreferencesRepository
import com.example.data.model.AppSettings
import com.example.data.model.AraiMode
import com.example.data.model.MainTab
import com.example.data.model.QuizQuestion
import com.example.data.model.ResponseStyle
import com.example.data.model.ToolType
import com.example.ui.theme.ThemePreference
import com.example.util.ImageHelper
import com.example.util.SpeechHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "AraiViewModel"

data class ChatStats(
    val conversations: Int = 0,
    val messages: Int = 0,
    val bookmarks: Int = 0
)

data class ToolUiState(
    val selectedTool: ToolType? = null,
    val isLoading: Boolean = false,
    val outputText: String = "",
    val errorMessage: String? = null,
    val lastPromptSummary: String = "",
    val quizQuestions: List<QuizQuestion> = emptyList(),
    val quizSelections: Map<Int, Int> = emptyMap(),
    val quizSubmitted: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class AraiViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AraiDatabase.getInstance(application)
    private val chatRepo = ChatRepository(database.araiDao())
    private val prefsRepo = PreferencesRepository(application)
    private val aiEngine = AraiIntelligenceEngine()
    val speechHelper = SpeechHelper(application)

    val settings: StateFlow<AppSettings> = prefsRepo.settings

    private val _currentTab = MutableStateFlow(MainTab.CHAT)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _activeConversationId = MutableStateFlow<Long?>(null)
    val activeConversationId: StateFlow<Long?> = _activeConversationId.asStateFlow()

    private val _activeMode = MutableStateFlow(prefsRepo.settings.value.defaultMode)
    val activeMode: StateFlow<AraiMode> = _activeMode.asStateFlow()

    private val _pendingImagePath = MutableStateFlow<String?>(null)
    val pendingImagePath: StateFlow<String?> = _pendingImagePath.asStateFlow()

    private val _isAttachingImage = MutableStateFlow(false)
    val isAttachingImage: StateFlow<Boolean> = _isAttachingImage.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _streamingText = MutableStateFlow("")
    val streamingText: StateFlow<String> = _streamingText.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _toolState = MutableStateFlow(ToolUiState())
    val toolState: StateFlow<ToolUiState> = _toolState.asStateFlow()

    private var chatJob: Job? = null
    private var toolJob: Job? = null

    val messages: StateFlow<List<MessageEntity>> = _activeConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else chatRepo.observeMessages(id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val conversations: StateFlow<List<ConversationSummary>> = chatRepo.conversations
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val bookmarks: StateFlow<List<BookmarkWithChat>> = chatRepo.bookmarks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val stats: StateFlow<ChatStats> = combine(
        chatRepo.conversationCount,
        chatRepo.messageCount,
        chatRepo.bookmarkCount
    ) { chats, msgs, saved ->
        ChatStats(conversations = chats, messages = msgs, bookmarks = saved)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ChatStats()
    )

    val speakingKey: StateFlow<String?> = speechHelper.speakingKey

    fun selectTab(tab: MainTab) {
        _currentTab.value = tab
    }

    fun selectMode(mode: AraiMode) {
        _activeMode.value = mode
        val convoId = _activeConversationId.value
        if (convoId != null) {
            viewModelScope.launch {
                chatRepo.updateConversationMode(convoId, mode)
            }
        }
    }

    fun startNewChat(mode: AraiMode = settings.value.defaultMode) {
        stopChatGeneration()
        speechHelper.stop()
        _activeConversationId.value = null
        _activeMode.value = mode
        _chatError.value = null
        _streamingText.value = ""
        clearPendingImage()
        _currentTab.value = MainTab.CHAT
    }

    fun openConversation(conversationId: Long, modeId: String) {
        stopChatGeneration()
        speechHelper.stop()
        _activeConversationId.value = conversationId
        _activeMode.value = AraiMode.fromId(modeId)
        _chatError.value = null
        _streamingText.value = ""
        clearPendingImage()
        _currentTab.value = MainTab.CHAT
    }

    fun dismissChatError() {
        _chatError.value = null
    }

    fun attachImage(uri: Uri) {
        viewModelScope.launch {
            _isAttachingImage.value = true
            val oldPath = _pendingImagePath.value
            val savedPath = ImageHelper.saveAndCompressImage(getApplication(), uri)
            if (savedPath != null) {
                if (oldPath != null) ImageHelper.deleteImageFile(oldPath)
                _pendingImagePath.value = savedPath
            } else {
                _chatError.value = "Could not load that image. Please try another photo."
            }
            _isAttachingImage.value = false
        }
    }

    fun clearPendingImage() {
        val current = _pendingImagePath.value
        if (current != null) {
            ImageHelper.deleteImageFile(current)
            _pendingImagePath.value = null
        }
    }

    fun sendMessage(rawText: String, overrideMode: AraiMode? = null) {
        val trimmed = rawText.trim()
        val imagePath = _pendingImagePath.value
        if (trimmed.isEmpty() && imagePath == null) return
        if (_isGenerating.value) return

        val mode = overrideMode ?: _activeMode.value
        _activeMode.value = mode
        _pendingImagePath.value = null
        _chatError.value = null
        _currentTab.value = MainTab.CHAT

        chatJob = viewModelScope.launch {
            var targetConversationId = _activeConversationId.value
            try {
                _isGenerating.value = true
                _streamingText.value = ""

                val displayUserText = trimmed.ifBlank { "Analyze this image" }

                if (targetConversationId == null) {
                    val title = generateTitleFromPrompt(displayUserText)
                    targetConversationId = chatRepo.createConversation(title, mode)
                    _activeConversationId.value = targetConversationId
                }

                val historyBefore = chatRepo.getMessagesOnce(targetConversationId)
                chatRepo.addMessage(
                    conversationId = targetConversationId,
                    role = "user",
                    content = displayUserText,
                    mode = mode,
                    imagePath = imagePath
                )

                val bitmap = imagePath?.let { ImageHelper.loadBitmap(it) }
                val finalReply = aiEngine.streamChatReply(
                    historyMessages = historyBefore,
                    userPrompt = trimmed.ifBlank { "Please describe and analyze this image clearly." },
                    attachedBitmap = bitmap,
                    mode = mode,
                    responseStyle = settings.value.responseStyle,
                    userName = settings.value.userName,
                    onPartialText = { partial ->
                        _streamingText.value = partial
                    }
                )
                bitmap?.recycle()

                if (finalReply.isNotBlank()) {
                    chatRepo.addMessage(
                        conversationId = targetConversationId,
                        role = "assistant",
                        content = finalReply,
                        mode = mode
                    )
                } else {
                    _chatError.value = "ARAI++ returned an empty reply. Please try asking again."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat reply timed out", e)
                _chatError.value = AraiIdentity.mapErrorMessage(e)
            } catch (e: CancellationException) {
                val partial = _streamingText.value.trim()
                if (partial.isNotBlank() && targetConversationId != null) {
                    chatRepo.addMessage(
                        conversationId = targetConversationId,
                        role = "assistant",
                        content = partial,
                        mode = mode
                    )
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _chatError.value = AraiIdentity.mapErrorMessage(e)
            } finally {
                _isGenerating.value = false
                _streamingText.value = ""
            }
        }
    }

    fun regenerateLastReply() {
        val convoId = _activeConversationId.value ?: return
        if (_isGenerating.value) return
        val currentMsgs = messages.value
        val lastUserIdx = currentMsgs.indexOfLast { it.role == "user" }
        if (lastUserIdx == -1) return
        val lastUser = currentMsgs[lastUserIdx]
        val trailingAssistant = currentMsgs.drop(lastUserIdx + 1).filter { it.role == "assistant" }

        chatJob = viewModelScope.launch {
            try {
                _chatError.value = null
                _isGenerating.value = true
                _streamingText.value = ""

                trailingAssistant.forEach { chatRepo.deleteMessage(it.id) }
                val historyBefore = currentMsgs.take(lastUserIdx)
                val bitmap = lastUser.imagePath?.let { ImageHelper.loadBitmap(it) }
                val mode = _activeMode.value

                val finalReply = aiEngine.streamChatReply(
                    historyMessages = historyBefore,
                    userPrompt = lastUser.content,
                    attachedBitmap = bitmap,
                    mode = mode,
                    responseStyle = settings.value.responseStyle,
                    userName = settings.value.userName,
                    onPartialText = { partial ->
                        _streamingText.value = partial
                    }
                )
                bitmap?.recycle()

                if (finalReply.isNotBlank()) {
                    chatRepo.addMessage(
                        conversationId = convoId,
                        role = "assistant",
                        content = finalReply,
                        mode = mode
                    )
                } else {
                    _chatError.value = "ARAI++ returned an empty reply. Please try again."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Regenerate timed out", e)
                _chatError.value = AraiIdentity.mapErrorMessage(e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Regenerate failed", e)
                _chatError.value = AraiIdentity.mapErrorMessage(e)
            } finally {
                _isGenerating.value = false
                _streamingText.value = ""
            }
        }
    }

    fun stopChatGeneration() {
        chatJob?.cancel()
        chatJob = null
    }

    fun toggleBookmark(message: MessageEntity) {
        viewModelScope.launch {
            chatRepo.toggleBookmark(message.id, message.isBookmarked)
        }
    }

    fun removeBookmarkById(messageId: Long) {
        viewModelScope.launch {
            chatRepo.toggleBookmark(messageId, true)
        }
    }

    fun renameConversation(id: Long, newTitle: String) {
        viewModelScope.launch {
            chatRepo.renameConversation(id, newTitle)
        }
    }

    fun deleteConversation(id: Long) {
        viewModelScope.launch {
            val msgs = chatRepo.getMessagesOnce(id)
            msgs.forEach { ImageHelper.deleteImageFile(it.imagePath) }
            chatRepo.deleteConversation(id)
            if (_activeConversationId.value == id) {
                _activeConversationId.value = null
            }
        }
    }

    fun clearAllHistory() {
        stopChatGeneration()
        speechHelper.stop()
        viewModelScope.launch {
            ImageHelper.clearAllImages(getApplication())
            chatRepo.clearAll()
            _activeConversationId.value = null
        }
    }

    // ---- Studio Tools ----
    fun openTool(tool: ToolType) {
        toolJob?.cancel()
        _toolState.value = ToolUiState(selectedTool = tool)
    }

    fun closeTool() {
        toolJob?.cancel()
        speechHelper.stop()
        _toolState.value = ToolUiState()
    }

    fun runTextTool(tool: ToolType, prompt: String, summaryLabel: String, mode: AraiMode) {
        if (prompt.isBlank()) return
        toolJob?.cancel()
        toolJob = viewModelScope.launch {
            _toolState.value = _toolState.value.copy(
                selectedTool = tool,
                isLoading = true,
                outputText = "",
                errorMessage = null,
                lastPromptSummary = summaryLabel
            )
            try {
                val finalOutput = aiEngine.streamToolOutput(
                    prompt = prompt,
                    mode = mode,
                    responseStyle = settings.value.responseStyle,
                    onPartialText = { partial ->
                        _toolState.value = _toolState.value.copy(outputText = partial)
                    }
                )
                if (finalOutput.isBlank()) {
                    _toolState.value = _toolState.value.copy(
                        errorMessage = "ARAI++ returned an empty result. Please try again."
                    )
                } else {
                    _toolState.value = _toolState.value.copy(outputText = finalOutput)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Tool timed out", e)
                _toolState.value = _toolState.value.copy(
                    errorMessage = AraiIdentity.mapErrorMessage(e)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tool execution failed", e)
                _toolState.value = _toolState.value.copy(
                    errorMessage = AraiIdentity.mapErrorMessage(e)
                )
            } finally {
                _toolState.value = _toolState.value.copy(isLoading = false)
            }
        }
    }

    fun runQuizTool(topic: String, difficulty: String, count: Int) {
        if (topic.isBlank()) return
        toolJob?.cancel()
        toolJob = viewModelScope.launch {
            _toolState.value = _toolState.value.copy(
                selectedTool = ToolType.QUIZ_MAKER,
                isLoading = true,
                errorMessage = null,
                quizQuestions = emptyList(),
                quizSelections = emptyMap(),
                quizSubmitted = false,
                lastPromptSummary = "Quiz: $topic ($difficulty)"
            )
            try {
                val questions = aiEngine.generateQuiz(topic, difficulty, count)
                if (questions.isEmpty()) {
                    _toolState.value = _toolState.value.copy(
                        errorMessage = "Couldn't generate quiz questions for that topic."
                    )
                } else {
                    _toolState.value = _toolState.value.copy(quizQuestions = questions)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz timed out", e)
                _toolState.value = _toolState.value.copy(
                    errorMessage = AraiIdentity.mapErrorMessage(e)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _toolState.value = _toolState.value.copy(
                    errorMessage = AraiIdentity.mapErrorMessage(e)
                )
            } finally {
                _toolState.value = _toolState.value.copy(isLoading = false)
            }
        }
    }

    fun selectQuizAnswer(questionIndex: Int, optionIndex: Int) {
        if (_toolState.value.quizSubmitted) return
        val updated = _toolState.value.quizSelections.toMutableMap()
        updated[questionIndex] = optionIndex
        _toolState.value = _toolState.value.copy(quizSelections = updated)
    }

    fun submitQuiz() {
        _toolState.value = _toolState.value.copy(quizSubmitted = true)
    }

    fun resetQuizAnswers() {
        _toolState.value = _toolState.value.copy(quizSelections = emptyMap(), quizSubmitted = false)
    }

    fun saveToolOutputToChat(title: String, userSummary: String, assistantOutput: String, mode: AraiMode) {
        if (assistantOutput.isBlank()) return
        viewModelScope.launch {
            val newId = chatRepo.createConversation(title.take(60), mode)
            chatRepo.addMessage(newId, "user", userSummary, mode)
            chatRepo.addMessage(newId, "assistant", assistantOutput, mode)
            _activeConversationId.value = newId
            _activeMode.value = mode
            _toolState.value = ToolUiState()
            _currentTab.value = MainTab.CHAT
        }
    }

    fun toggleSpeech(key: String, text: String) {
        speechHelper.toggleSpeak(key, text, settings.value.speechRate)
    }

    fun stopSpeech() {
        speechHelper.stop()
    }

    // ---- Preferences ----
    fun updateTheme(theme: ThemePreference) = prefsRepo.setTheme(theme)
    fun updateDefaultMode(mode: AraiMode) = prefsRepo.setDefaultMode(mode)
    fun updateResponseStyle(style: ResponseStyle) = prefsRepo.setResponseStyle(style)
    fun updateSpeechRate(rate: Float) = prefsRepo.setSpeechRate(rate)
    fun updateUserName(name: String) = prefsRepo.setUserName(name)

    fun askAboutMaker() {
        startNewChat(AraiMode.CLASSIC)
        sendMessage("Who is your maker? Tell me about him and his interests!", AraiMode.CLASSIC)
    }

    private fun generateTitleFromPrompt(prompt: String): String {
        val cleaned = prompt
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (cleaned.length <= 42) cleaned else cleaned.take(40).trimEnd() + "…"
    }

    override fun onCleared() {
        speechHelper.release()
        super.onCleared()
    }
}
