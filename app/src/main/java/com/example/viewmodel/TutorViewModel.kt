package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.TutorAiService
import com.example.data.ChatMessageEntry
import com.example.data.ChatSession
import com.example.data.ImageGenUiState
import com.example.data.StudyPlan
import com.example.data.StudyPlanItem
import com.example.data.TextCorrectionResult
import com.example.data.TutorLanguage
import com.example.data.TutorRepository
import com.example.data.UiState
import com.example.data.WhiteboardJsonCodec
import com.example.data.WhiteboardLesson
import com.example.data.WhiteboardStep
import com.example.data.toMessageEntries
import com.example.data.toPlanItems
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "TutorViewModel"

class TutorViewModel(
    private val repository: TutorRepository,
    private val aiService: TutorAiService = TutorAiService()
) : ViewModel() {

    // --- Shared Tutor Language ---
    private val _language = MutableStateFlow(TutorLanguage.HINGLISH)
    val language: StateFlow<TutorLanguage> = _language.asStateFlow()
    fun setLanguage(lang: TutorLanguage) { _language.value = lang }

    // --- Snackbar Feedback ---
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()
    fun clearToast() { _toastMessage.value = null }
    fun postToast(msg: String) { _toastMessage.value = msg }

    // --- Firestore Live History Flows ---
    val chatSessionsState: StateFlow<UiState<List<ChatSession>>> =
        repository.observeChatSessions()
            .map<List<ChatSession>, UiState<List<ChatSession>>> { UiState.Success(it) }
            .catch { emit(unwrapFirestoreFlowError(it, "Failed to load chat history.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val studyPlansState: StateFlow<UiState<List<StudyPlan>>> =
        repository.observeStudyPlans()
            .map<List<StudyPlan>, UiState<List<StudyPlan>>> { UiState.Success(it) }
            .catch { emit(unwrapFirestoreFlowError(it, "Failed to load study plans.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val whiteboardLessonsState: StateFlow<UiState<List<WhiteboardLesson>>> =
        repository.observeWhiteboardLessons()
            .map<List<WhiteboardLesson>, UiState<List<WhiteboardLesson>>> { UiState.Success(it) }
            .catch { emit(unwrapFirestoreFlowError(it, "Failed to load whiteboard lessons.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // --- 1. AI Chat Assistant State ---
    private val _activeSessionId = MutableStateFlow("")
    val activeSessionId: StateFlow<String> = _activeSessionId.asStateFlow()

    private val _activeChatTitle = MutableStateFlow("New AI Tutor Chat")
    val activeChatTitle: StateFlow<String> = _activeChatTitle.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessageEntry>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessageEntry>> = _chatMessages.asStateFlow()

    private val _chatStreamState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val chatStreamState: StateFlow<UiState<String>> = _chatStreamState.asStateFlow()

    fun startNewChat() {
        _activeSessionId.value = ""
        _activeChatTitle.value = "New AI Tutor Chat"
        _chatMessages.value = emptyList()
        _chatStreamState.value = UiState.Idle
    }

    fun openChatSession(session: ChatSession) {
        _activeSessionId.value = session.id
        _activeChatTitle.value = session.title.ifBlank { "AI Tutor Chat" }
        _chatMessages.value = session.toMessageEntries()
        TutorLanguage.entries.firstOrNull { it.label.equals(session.language, true) }?.let {
            _language.value = it
        }
        _chatStreamState.value = UiState.Idle
    }

    fun deleteChatSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteChatSession(sessionId)
                .onSuccess {
                    if (_activeSessionId.value == sessionId) startNewChat()
                    _toastMessage.value = "Chat deleted."
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to delete chat." }
        }
    }

    fun sendChatMessage(
        text: String,
        attachedImage: Bitmap? = null,
        voiceMode: Boolean = false,
        onCompleteReply: ((String) -> Unit)? = null
    ) {
        val clean = text.trim()
        if (clean.isEmpty() && attachedImage == null) return

        val promptToSend = clean.ifBlank { "Explain this image clearly and solve any question shown." }
        val userEntry = ChatMessageEntry(role = "user", text = promptToSend, hasImage = attachedImage != null)
        val historyBefore = _chatMessages.value
        val updatedWithUser = historyBefore + userEntry
        _chatMessages.value = updatedWithUser

        val sessionTitle = if (_activeChatTitle.value == "New AI Tutor Chat" || historyBefore.isEmpty()) {
            promptToSend.replace("\n", " ").take(48)
        } else _activeChatTitle.value
        _activeChatTitle.value = sessionTitle

        viewModelScope.launch {
            _chatStreamState.value = UiState.Loading
            try {
                val reply = aiService.sendTutorChat(
                    history = historyBefore,
                    userMessage = promptToSend,
                    attachedImage = attachedImage,
                    language = _language.value,
                    voiceMode = voiceMode
                ) { partial ->
                    _chatStreamState.value = UiState.Streaming(partial)
                }
                val modelEntry = ChatMessageEntry(role = "model", text = reply)
                val finalMessages = updatedWithUser + modelEntry
                _chatMessages.value = finalMessages
                _chatStreamState.value = UiState.Success(reply)
                onCompleteReply?.invoke(reply)

                repository.saveChatSession(
                    sessionId = _activeSessionId.value,
                    title = sessionTitle,
                    language = _language.value,
                    messages = finalMessages
                ).onSuccess { savedId ->
                    _activeSessionId.value = savedId
                }.onFailure { err ->
                    Log.w(TAG, "Failed to persist chat session", err)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatStreamState.value = UiState.Error("AI Tutor timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat error", e)
                _chatStreamState.value = UiState.Error(e.localizedMessage ?: "Failed to get tutor reply.")
            }
        }
    }

    // --- 2. Smart Study Planner State ---
    private val _plannerGenState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val plannerGenState: StateFlow<UiState<Unit>> = _plannerGenState.asStateFlow()

    fun generateAndSaveStudyPlan(
        examGoal: String,
        subjectsFocus: String,
        scheduleType: String,
        hoursPerDay: Int,
        weakChapters: String
    ) {
        viewModelScope.launch {
            _plannerGenState.value = UiState.Loading
            try {
                val payload = aiService.generateStudyPlan(
                    examGoal = examGoal,
                    subjectsFocus = subjectsFocus,
                    scheduleType = scheduleType,
                    hoursPerDay = hoursPerDay.coerceIn(1, 18),
                    weakChapters = weakChapters,
                    language = _language.value
                )
                repository.createStudyPlan(
                    title = payload.title,
                    subject = subjectsFocus,
                    scheduleType = scheduleType,
                    examGoal = examGoal,
                    hoursPerDay = hoursPerDay,
                    revisionAdvice = payload.revisionAdvice,
                    practiceAdvice = payload.practiceAdvice,
                    items = payload.items
                ).onSuccess {
                    _plannerGenState.value = UiState.Success(Unit)
                    _toastMessage.value = "Study plan created & synced!"
                }.onFailure { err ->
                    _plannerGenState.value = UiState.Error(err.localizedMessage ?: "Plan generated but failed to save.")
                }
            } catch (e: TimeoutCancellationException) {
                _plannerGenState.value = UiState.Error("Study plan generation timed out. Try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Study plan failed", e)
                _plannerGenState.value = UiState.Error(e.localizedMessage ?: "Failed to create study plan.")
            }
        }
    }

    fun toggleStudyPlanItem(plan: StudyPlan, itemId: String) {
        val updatedItems = plan.toPlanItems().map { item ->
            if (item.id == itemId) item.copy(completed = !item.completed) else item
        }
        viewModelScope.launch {
            repository.updateStudyPlanItems(plan.id, updatedItems)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not update task status." }
        }
    }

    fun deleteStudyPlan(planId: String) {
        viewModelScope.launch {
            repository.deleteStudyPlan(planId)
                .onSuccess { _toastMessage.value = "Study plan deleted." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not delete plan." }
        }
    }

    // --- 3. AI Image Generation, Editing & Understanding State ---
    private val _imageGenState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val imageGenState: StateFlow<ImageGenUiState> = _imageGenState.asStateFlow()

    private val _imageUnderstandState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val imageUnderstandState: StateFlow<UiState<String>> = _imageUnderstandState.asStateFlow()

    fun generateImage(prompt: String) {
        if (prompt.isBlank()) {
            _toastMessage.value = "Enter a description for the educational visual."
            return
        }
        viewModelScope.launch {
            _imageGenState.value = ImageGenUiState.Loading
            try {
                val bmp = aiService.generateEducationalImage(prompt.trim())
                _imageGenState.value = ImageGenUiState.Success(bmp, prompt.trim(), isEdit = false)
            } catch (e: TimeoutCancellationException) {
                _imageGenState.value = ImageGenUiState.Error("Image generation timed out after 60 seconds. Please try again.")
            } catch (e: QuotaExceededException) {
                _imageGenState.value = ImageGenUiState.Error("Image generation quota exceeded. Verify your Firebase Blaze billing plan and rate limits.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageGenState.value = ImageGenUiState.Error(e.localizedMessage ?: "Image generation failed.")
            }
        }
    }

    fun editImage(sourceBitmap: Bitmap, instruction: String) {
        if (instruction.isBlank()) {
            _toastMessage.value = "Describe how to edit the image."
            return
        }
        viewModelScope.launch {
            _imageGenState.value = ImageGenUiState.Loading
            try {
                val bmp = aiService.editEducationalImage(sourceBitmap, instruction.trim())
                _imageGenState.value = ImageGenUiState.Success(bmp, instruction.trim(), isEdit = true)
            } catch (e: TimeoutCancellationException) {
                _imageGenState.value = ImageGenUiState.Error("Image editing timed out after 60 seconds.")
            } catch (e: QuotaExceededException) {
                _imageGenState.value = ImageGenUiState.Error("Image editing quota exceeded. Check Firebase Blaze plan.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image edit failed", e)
                _imageGenState.value = ImageGenUiState.Error(e.localizedMessage ?: "Image editing failed.")
            }
        }
    }

    fun analyzeImage(sourceBitmap: Bitmap, question: String) {
        viewModelScope.launch {
            _imageUnderstandState.value = UiState.Loading
            try {
                val full = aiService.understandImage(sourceBitmap, question, _language.value) { partial ->
                    _imageUnderstandState.value = UiState.Streaming(partial)
                }
                _imageUnderstandState.value = UiState.Success(full)
            } catch (e: TimeoutCancellationException) {
                _imageUnderstandState.value = UiState.Error("Image analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image analysis failed", e)
                _imageUnderstandState.value = UiState.Error(e.localizedMessage ?: "Failed to analyze image.")
            }
        }
    }

    // --- 4. AI Text Correction State ---
    private val _correctionState = MutableStateFlow<UiState<TextCorrectionResult>>(UiState.Idle)
    val correctionState: StateFlow<UiState<TextCorrectionResult>> = _correctionState.asStateFlow()

    fun correctText(input: String, mode: String) {
        if (input.isBlank()) {
            _toastMessage.value = "Paste or type text to correct."
            return
        }
        viewModelScope.launch {
            _correctionState.value = UiState.Loading
            try {
                val result = aiService.correctText(input, _language.value, mode)
                _correctionState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _correctionState.value = UiState.Error("Text correction timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Text correction failed", e)
                _correctionState.value = UiState.Error(e.localizedMessage ?: "Text correction failed.")
            }
        }
    }

    // --- 5. Live Interactive Whiteboard State ---
    private val _whiteboardGenState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val whiteboardGenState: StateFlow<UiState<Unit>> = _whiteboardGenState.asStateFlow()

    private val _whiteboardTitle = MutableStateFlow("Interactive Teaching Board")
    val whiteboardTitle: StateFlow<String> = _whiteboardTitle.asStateFlow()

    private val _whiteboardSubject = MutableStateFlow("Physics")
    val whiteboardSubject: StateFlow<String> = _whiteboardSubject.asStateFlow()

    private val _whiteboardPrompt = MutableStateFlow("")
    val whiteboardPrompt: StateFlow<String> = _whiteboardPrompt.asStateFlow()

    private val _whiteboardSteps = MutableStateFlow<List<WhiteboardStep>>(emptyList())
    val whiteboardSteps: StateFlow<List<WhiteboardStep>> = _whiteboardSteps.asStateFlow()

    private val _activeStepIndex = MutableStateFlow(0)
    val activeStepIndex: StateFlow<Int> = _activeStepIndex.asStateFlow()

    private val _whiteboardDoubtState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val whiteboardDoubtState: StateFlow<UiState<String>> = _whiteboardDoubtState.asStateFlow()

    fun generateWhiteboardLesson(
        subject: String,
        problemText: String,
        attachedImage: Bitmap?,
        onLessonReady: ((List<WhiteboardStep>) -> Unit)? = null
    ) {
        if (problemText.isBlank() && attachedImage == null) {
            _toastMessage.value = "Enter a problem, write on the board, or upload a question image."
            return
        }
        viewModelScope.launch {
            _whiteboardGenState.value = UiState.Loading
            _whiteboardDoubtState.value = UiState.Idle
            _whiteboardSubject.value = subject
            _whiteboardPrompt.value = problemText.ifBlank { "Image problem analysis" }
            try {
                val (title, steps) = aiService.generateWhiteboardLesson(
                    subject = subject,
                    problemText = problemText,
                    attachedImage = attachedImage,
                    language = _language.value
                )
                _whiteboardTitle.value = title
                _whiteboardSteps.value = steps
                _activeStepIndex.value = 0
                _whiteboardGenState.value = UiState.Success(Unit)
                onLessonReady?.invoke(steps)
            } catch (e: TimeoutCancellationException) {
                _whiteboardGenState.value = UiState.Error("Whiteboard lesson timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Whiteboard generation failed", e)
                _whiteboardGenState.value = UiState.Error(e.localizedMessage ?: "Failed to generate whiteboard lesson.")
            }
        }
    }

    fun setActiveStep(index: Int) {
        val steps = _whiteboardSteps.value
        if (steps.isEmpty()) return
        _activeStepIndex.value = index.coerceIn(0, steps.lastIndex)
    }

    fun saveCurrentWhiteboardLesson() {
        val steps = _whiteboardSteps.value
        if (steps.isEmpty()) {
            _toastMessage.value = "Generate a lesson first before saving."
            return
        }
        viewModelScope.launch {
            repository.saveWhiteboardLesson(
                title = _whiteboardTitle.value,
                subject = _whiteboardSubject.value,
                language = _language.value,
                problemPrompt = _whiteboardPrompt.value.ifBlank { _whiteboardTitle.value },
                steps = steps
            ).onSuccess {
                _toastMessage.value = "Whiteboard lesson saved to cloud!"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not save lesson."
            }
        }
    }

    fun openSavedWhiteboardLesson(lesson: WhiteboardLesson) {
        val decoded = WhiteboardJsonCodec.decodeSteps(lesson.stepsJson)
        if (decoded.isEmpty()) {
            _toastMessage.value = "Saved lesson data could not be loaded."
            return
        }
        _whiteboardTitle.value = lesson.title
        _whiteboardSubject.value = lesson.subject
        _whiteboardPrompt.value = lesson.problemPrompt
        _whiteboardSteps.value = decoded
        _activeStepIndex.value = 0
        _whiteboardGenState.value = UiState.Success(Unit)
        _whiteboardDoubtState.value = UiState.Idle
    }

    fun deleteWhiteboardLesson(lessonId: String) {
        viewModelScope.launch {
            repository.deleteWhiteboardLesson(lessonId)
                .onSuccess { _toastMessage.value = "Saved lesson deleted." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not delete lesson." }
        }
    }

    fun askWhiteboardQuestion(
        question: String,
        boardSnapshot: Bitmap?,
        onReplyReady: ((String) -> Unit)? = null
    ) {
        if (question.isBlank()) return
        val currentStep = _whiteboardSteps.value.getOrNull(_activeStepIndex.value)
        viewModelScope.launch {
            _whiteboardDoubtState.value = UiState.Loading
            try {
                val reply = aiService.askWhiteboardDoubt(
                    question = question,
                    currentStep = currentStep,
                    boardSnapshot = boardSnapshot,
                    language = _language.value
                )
                _whiteboardDoubtState.value = UiState.Success(reply)
                onReplyReady?.invoke(reply)
            } catch (e: TimeoutCancellationException) {
                _whiteboardDoubtState.value = UiState.Error("Tutor reply timed out. Try asking again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _whiteboardDoubtState.value = UiState.Error(e.localizedMessage ?: "Could not answer question.")
            }
        }
    }

    private fun unwrapFirestoreFlowError(error: Throwable, fallback: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        return UiState.Error(root.message ?: fallback)
    }
}
