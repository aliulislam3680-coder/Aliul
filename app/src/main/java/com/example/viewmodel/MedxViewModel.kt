package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MedxAiService
import com.example.data.ExactConversionReport
import com.example.data.GeneratedQuestion
import com.example.data.MedxRepository
import com.example.data.NcertChapter
import com.example.data.NcertProgress
import com.example.data.QuestionSet
import com.example.data.SavedPrompt
import com.example.data.StudyDocument
import com.example.data.TestResult
import com.example.data.UiState
import com.example.data.UploadedSourceFile
import com.example.export.DocumentExporter
import com.example.export.SourceFileHelper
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

private const val TAG = "MedxViewModel"

data class EditorDocumentState(
    val id: String = "",
    val title: String = "Untitled Study Sheet",
    val subject: String = "Biology",
    val chapter: String = "",
    val docType: String = "notes",
    val content: String = "# MEDXALIUL AI Study Sheet\n\n## Key Concepts\nStart writing or generate structured notes with AI.\n\n[FORMULA] E = mc²\n",
    val accentHex: String = "#2563EB",
    val sourceSummary: String = "",
    val validationSummary: String = "",
    val flaggedCount: Int = 0,
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList()
)

data class ActiveMockTest(
    val title: String,
    val subject: String,
    val chapters: List<String>,
    val questions: List<GeneratedQuestion>,
    val answers: Map<Int, String> = emptyMap(),
    val markedForReview: Set<Int> = emptySet(),
    val currentIndex: Int = 0,
    val remainingSeconds: Int = 600,
    val totalSeconds: Int = 600,
    val submitted: Boolean = false
)

class MedxViewModel(
    private val repository: MedxRepository,
    private val aiService: MedxAiService = MedxAiService()
) : ViewModel() {

    // --- Real-time Firestore StateFlows with Two-Tier Cancellation Unwrapping ---

    val documentsState: StateFlow<UiState<List<StudyDocument>>> =
        repository.observeDocuments()
            .map<List<StudyDocument>, UiState<List<StudyDocument>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreFlowError(error, "Failed to load saved documents.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val promptsState: StateFlow<UiState<List<SavedPrompt>>> =
        repository.observePrompts()
            .map<List<SavedPrompt>, UiState<List<SavedPrompt>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreFlowError(error, "Failed to load saved prompts.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val questionSetsState: StateFlow<UiState<List<QuestionSet>>> =
        repository.observeQuestionSets()
            .map<List<QuestionSet>, UiState<List<QuestionSet>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreFlowError(error, "Failed to load question sets.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val testResultsState: StateFlow<UiState<List<TestResult>>> =
        repository.observeTestResults()
            .map<List<TestResult>, UiState<List<TestResult>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreFlowError(error, "Failed to load test analytics.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ncertProgressState: StateFlow<UiState<List<NcertProgress>>> =
        repository.observeNcertProgress()
            .map<List<NcertProgress>, UiState<List<NcertProgress>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreFlowError(error, "Failed to load chapter progress.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // --- Feedback Banner ---
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()
    fun clearToast() { _toastMessage.value = null }
    fun postToast(message: String) { _toastMessage.value = message }

    // --- Cross-module prefill (e.g., from NCERT Explorer or Performance Tracker) ---
    private val _prefillSubject = MutableStateFlow("Biology")
    val prefillSubject: StateFlow<String> = _prefillSubject.asStateFlow()
    private val _prefillChapter = MutableStateFlow("Cell Cycle and Cell Division")
    val prefillChapter: StateFlow<String> = _prefillChapter.asStateFlow()

    fun setPrefill(subject: String, chapter: String) {
        _prefillSubject.value = subject
        _prefillChapter.value = chapter
    }

    // --- 1. AI Question Maker State ---
    private val _questionsState = MutableStateFlow<UiState<List<GeneratedQuestion>>>(UiState.Idle)
    val questionsState: StateFlow<UiState<List<GeneratedQuestion>>> = _questionsState.asStateFlow()

    fun generateQuestions(
        subject: String,
        chapter: String,
        topic: String,
        difficulty: String,
        format: String,
        count: Int,
        customFocus: String
    ) {
        viewModelScope.launch {
            _questionsState.value = UiState.Loading
            try {
                val list = aiService.generateQuestions(
                    subject = subject,
                    chapter = chapter,
                    topic = topic,
                    difficulty = difficulty,
                    format = format,
                    count = count.coerceIn(1, 20),
                    customFocus = customFocus
                )
                _questionsState.value = UiState.Success(list)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Question generation timed out", e)
                _questionsState.value = UiState.Error("Generation timed out. Try fewer questions or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Question generation failed", e)
                _questionsState.value = UiState.Error(e.localizedMessage ?: "Failed to generate questions.")
            }
        }
    }

    fun saveCurrentQuestionSet(
        title: String,
        subject: String,
        chapter: String,
        difficulty: String,
        format: String,
        questions: List<GeneratedQuestion>
    ) {
        viewModelScope.launch {
            repository.saveQuestionSet(title, subject, chapter, difficulty, format, questions)
                .onSuccess { _toastMessage.value = "Question set saved to your cloud library." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save question set." }
        }
    }

    // --- 2. AI Notes Studio State ---
    private val _notesState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val notesState: StateFlow<UiState<String>> = _notesState.asStateFlow()

    fun generateNotes(prompt: String, subject: String, chapter: String) {
        viewModelScope.launch {
            _notesState.value = UiState.Loading
            try {
                val full = aiService.streamNotes(prompt, subject, chapter) { partial ->
                    _notesState.value = UiState.Streaming(partial)
                }
                _notesState.value = UiState.Success(full)
                loadIntoEditor(
                    title = if (chapter.isNotBlank()) "$chapter Notes" else "$subject AI Notes",
                    subject = subject,
                    chapter = chapter,
                    docType = "notes",
                    content = full,
                    sourceSummary = prompt.take(400)
                )
            } catch (e: TimeoutCancellationException) {
                _notesState.value = UiState.Error("Notes generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Notes generation failed", e)
                _notesState.value = UiState.Error(e.localizedMessage ?: "Failed to generate notes.")
            }
        }
    }

    fun applyAiEditToNotes(currentContent: String, instruction: String) {
        viewModelScope.launch {
            _notesState.value = UiState.Loading
            try {
                val full = aiService.assistEditDocument(currentContent, instruction) { partial ->
                    _notesState.value = UiState.Streaming(partial)
                }
                _notesState.value = UiState.Success(full)
                updateEditorContent(full)
                _toastMessage.value = "AI edit applied."
            } catch (e: TimeoutCancellationException) {
                _notesState.value = UiState.Error("AI edit timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI edit failed", e)
                _notesState.value = UiState.Error(e.localizedMessage ?: "AI edit failed.")
            }
        }
    }

    fun savePrompt(title: String, subject: String, promptText: String) {
        viewModelScope.launch {
            repository.savePrompt(title, subject, promptText)
                .onSuccess { _toastMessage.value = "Prompt saved for quick reuse." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not save prompt." }
        }
    }

    fun deletePrompt(promptId: String) {
        viewModelScope.launch {
            repository.deletePrompt(promptId)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not delete prompt." }
        }
    }

    fun markPromptUsed(promptId: String) {
        viewModelScope.launch { repository.incrementPromptUsage(promptId) }
    }

    // --- 3. AI File Converter & Exact Handwritten Conversion State ---
    private val _uploadedFiles = MutableStateFlow<List<UploadedSourceFile>>(emptyList())
    val uploadedFiles: StateFlow<List<UploadedSourceFile>> = _uploadedFiles.asStateFlow()

    private val _converterState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val converterState: StateFlow<UiState<String>> = _converterState.asStateFlow()

    private val _converterProgressLabel = MutableStateFlow("")
    val converterProgressLabel: StateFlow<String> = _converterProgressLabel.asStateFlow()

    private val _exactSourcePdf = MutableStateFlow<UploadedSourceFile?>(null)
    val exactSourcePdf: StateFlow<UploadedSourceFile?> = _exactSourcePdf.asStateFlow()

    private val _exactReferenceImage = MutableStateFlow<UploadedSourceFile?>(null)
    val exactReferenceImage: StateFlow<UploadedSourceFile?> = _exactReferenceImage.asStateFlow()

    private val _exactReport = MutableStateFlow<ExactConversionReport?>(null)
    val exactReport: StateFlow<ExactConversionReport?> = _exactReport.asStateFlow()

    fun addSourceUris(context: Context, uris: List<Uri>) {
        viewModelScope.launch {
            val current = _uploadedFiles.value.toMutableList()
            var totalBytes = current.sumOf { it.sizeBytes }
            for (uri in uris) {
                SourceFileHelper.inspectUri(context, uri)
                    .onSuccess { file ->
                        if (totalBytes + file.sizeBytes > SourceFileHelper.MAX_TOTAL_BYTES) {
                            _toastMessage.value = "Combined payload exceeds 18 MB limit; skipped ${file.name}."
                        } else {
                            current.add(file)
                            totalBytes += file.sizeBytes
                        }
                    }
                    .onFailure { err ->
                        _toastMessage.value = err.localizedMessage ?: "Unsupported file selected."
                    }
            }
            _uploadedFiles.value = current
        }
    }

    fun removeSourceFile(fileId: String) {
        _uploadedFiles.value = _uploadedFiles.value.filterNot { it.id == fileId }
    }

    fun setExactSourcePdf(context: Context, uri: Uri) {
        viewModelScope.launch {
            SourceFileHelper.inspectUri(context, uri)
                .onSuccess { file ->
                    if (file.mimeType != "application/pdf") {
                        _toastMessage.value = "Please select a valid PDF file for Exact Conversion."
                    } else {
                        _exactSourcePdf.value = file
                    }
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to read PDF." }
        }
    }

    fun setExactReferenceImage(context: Context, uri: Uri) {
        viewModelScope.launch {
            SourceFileHelper.inspectUri(context, uri)
                .onSuccess { file ->
                    if (!file.mimeType.startsWith("image/")) {
                        _toastMessage.value = "Please select an image file for handwriting style reference."
                    } else {
                        _exactReferenceImage.value = file
                    }
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to read reference image." }
        }
    }

    fun runSmartConversion(context: Context, outputFormat: String, customPrompt: String) {
        val files = _uploadedFiles.value
        if (files.isEmpty()) {
            _toastMessage.value = "Upload at least one source file first."
            return
        }
        viewModelScope.launch {
            _converterState.value = UiState.Loading
            _converterProgressLabel.value = "Reading ${files.size} source file(s)..."
            try {
                val textSb = StringBuilder()
                val bitmaps = mutableListOf<Bitmap>()
                val inlineBlobs = mutableListOf<Triple<ByteArray, String, String>>()
                for (f in files) {
                    val uri = Uri.parse(f.uriString)
                    when {
                        f.mimeType.startsWith("image/") -> {
                            SourceFileHelper.loadBitmapScaled(context, uri)?.let { bitmaps.add(it) }
                        }
                        f.mimeType == "application/pdf" -> {
                            val bytes = SourceFileHelper.readBytesBounded(context, uri)
                            if (bytes != null && bytes.size <= 10 * 1024 * 1024) {
                                inlineBlobs.add(Triple(bytes, "application/pdf", f.name))
                            } else {
                                bitmaps.addAll(SourceFileHelper.renderPdfPages(context, uri, maxPages = 4))
                            }
                        }
                        else -> {
                            val txt = SourceFileHelper.readFullText(context, f)
                            if (txt.isNotBlank()) {
                                textSb.append("\n[${f.name}]\n$txt\n")
                            }
                        }
                    }
                }
                _converterProgressLabel.value = "Converting with MEDXALIUL AI..."
                val output = aiService.convertFiles(
                    outputFormat = outputFormat,
                    customPrompt = customPrompt,
                    textContext = textSb.toString(),
                    bitmaps = bitmaps,
                    inlineBlobs = inlineBlobs
                ) { partial ->
                    _converterState.value = UiState.Streaming(partial)
                }
                _converterState.value = UiState.Success(output)
                _converterProgressLabel.value = "Conversion complete."
                loadIntoEditor(
                    title = "${files.first().name.substringBeforeLast('.')} ($outputFormat)",
                    subject = "Mixed",
                    chapter = "",
                    docType = "converted",
                    content = output,
                    sourceSummary = files.joinToString(", ") { it.name }
                )
            } catch (e: TimeoutCancellationException) {
                _converterState.value = UiState.Error("File conversion timed out. Try fewer pages or smaller files.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart file conversion failed", e)
                _converterState.value = UiState.Error(e.localizedMessage ?: "Conversion failed.")
            }
        }
    }

    fun runExactHandwrittenConversion(context: Context, customInstruction: String) {
        val pdfFile = _exactSourcePdf.value
        if (pdfFile == null) {
            _toastMessage.value = "Upload an original source PDF first."
            return
        }
        viewModelScope.launch {
            _converterState.value = UiState.Loading
            _exactReport.value = null
            _converterProgressLabel.value = "Rendering source PDF pages..."
            try {
                val pages = SourceFileHelper.renderPdfPages(
                    context,
                    Uri.parse(pdfFile.uriString),
                    maxPages = 8,
                    maxWidth = 1180
                )
                if (pages.isEmpty()) {
                    throw IllegalStateException("Could not render any pages from the selected PDF.")
                }
                val refBmp = _exactReferenceImage.value?.let {
                    SourceFileHelper.loadBitmapScaled(context, Uri.parse(it.uriString), maxDimension = 1024)
                }
                val (markdown, report) = aiService.exactConvertPdfPages(
                    pageBitmaps = pages,
                    referenceBitmap = refBmp,
                    customInstruction = customInstruction
                ) { current, total, msg ->
                    _converterProgressLabel.value = if (total > 0) "($current/$total) $msg" else msg
                }
                _exactReport.value = report
                _converterState.value = UiState.Success(markdown)
                _converterProgressLabel.value = "Completed with ${report.flaggedForReview.size} review flag(s)."
                loadIntoEditor(
                    title = "${pdfFile.name.substringBeforeLast('.')} — Handwritten A4",
                    subject = "Mixed",
                    chapter = "",
                    docType = "handwritten",
                    content = markdown,
                    accentHex = report.detectedAccentHex,
                    sourceSummary = "Source PDF: ${pdfFile.name} (${report.totalPages}p)" +
                        (_exactReferenceImage.value?.let { " • Ref: ${it.name}" } ?: ""),
                    validationSummary = report.verificationNote,
                    flaggedCount = report.flaggedForReview.size
                )
            } catch (e: TimeoutCancellationException) {
                _converterState.value = UiState.Error("Exact conversion timed out. Try a shorter PDF section.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Exact handwritten conversion failed", e)
                _converterState.value = UiState.Error(e.localizedMessage ?: "Exact conversion failed.")
            }
        }
    }

    // --- 4. Document Editor State ---
    private val _editorState = MutableStateFlow(EditorDocumentState())
    val editorState: StateFlow<EditorDocumentState> = _editorState.asStateFlow()

    fun loadIntoEditor(
        id: String = "",
        title: String,
        subject: String,
        chapter: String,
        docType: String,
        content: String,
        accentHex: String = "#2563EB",
        sourceSummary: String = "",
        validationSummary: String = "",
        flaggedCount: Int = 0
    ) {
        _editorState.value = EditorDocumentState(
            id = id,
            title = title,
            subject = subject,
            chapter = chapter,
            docType = docType,
            content = content,
            accentHex = accentHex,
            sourceSummary = sourceSummary,
            validationSummary = validationSummary,
            flaggedCount = flaggedCount
        )
    }

    fun openSavedDocument(doc: StudyDocument) {
        loadIntoEditor(
            id = doc.id,
            title = doc.title,
            subject = doc.subject,
            chapter = doc.chapter,
            docType = doc.docType,
            content = doc.content,
            accentHex = doc.accentHex.ifBlank { "#2563EB" },
            sourceSummary = doc.sourceSummary,
            validationSummary = doc.validationSummary,
            flaggedCount = doc.flaggedCount.toInt()
        )
    }

    fun updateEditorMeta(title: String? = null, subject: String? = null, accentHex: String? = null) {
        val cur = _editorState.value
        _editorState.value = cur.copy(
            title = title ?: cur.title,
            subject = subject ?: cur.subject,
            accentHex = accentHex ?: cur.accentHex
        )
    }

    fun updateEditorContent(newContent: String, recordUndo: Boolean = true) {
        val cur = _editorState.value
        if (newContent == cur.content) return
        val newUndo = if (recordUndo) (cur.undoStack + cur.content).takeLast(25) else cur.undoStack
        _editorState.value = cur.copy(
            content = newContent,
            undoStack = newUndo,
            redoStack = if (recordUndo) emptyList() else cur.redoStack
        )
    }

    fun undoEditor() {
        val cur = _editorState.value
        val prev = cur.undoStack.lastOrNull() ?: return
        _editorState.value = cur.copy(
            content = prev,
            undoStack = cur.undoStack.dropLast(1),
            redoStack = (cur.redoStack + cur.content).takeLast(25)
        )
    }

    fun redoEditor() {
        val cur = _editorState.value
        val next = cur.redoStack.lastOrNull() ?: return
        _editorState.value = cur.copy(
            content = next,
            undoStack = (cur.undoStack + cur.content).takeLast(25),
            redoStack = cur.redoStack.dropLast(1)
        )
    }

    fun saveEditorDocument() {
        val cur = _editorState.value
        val pageCount = DocumentExporter.splitIntoA4Pages(cur.content).size.toLong().coerceAtLeast(1L)
        viewModelScope.launch {
            repository.saveDocument(
                StudyDocument(
                    id = cur.id,
                    title = cur.title,
                    subject = cur.subject,
                    chapter = cur.chapter,
                    docType = cur.docType,
                    content = cur.content,
                    accentHex = cur.accentHex,
                    sourceSummary = cur.sourceSummary,
                    validationSummary = cur.validationSummary,
                    pageCount = pageCount,
                    flaggedCount = cur.flaggedCount.toLong()
                )
            ).onSuccess { savedId ->
                _editorState.value = _editorState.value.copy(id = savedId)
                _toastMessage.value = "Document saved to your MEDXALIUL library."
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to save document."
            }
        }
    }

    fun deleteDocument(docId: String) {
        viewModelScope.launch {
            repository.deleteDocument(docId)
                .onSuccess { _toastMessage.value = "Document deleted." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    // --- 5. Mock Test Engine ---
    private val _mockTestState = MutableStateFlow<ActiveMockTest?>(null)
    val mockTestState: StateFlow<ActiveMockTest?> = _mockTestState.asStateFlow()

    private val _mockGenerationState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val mockGenerationState: StateFlow<UiState<Unit>> = _mockGenerationState.asStateFlow()

    fun startMockTestWithQuestions(
        title: String,
        subject: String,
        chapters: List<String>,
        questions: List<GeneratedQuestion>,
        durationMinutes: Int
    ) {
        val secs = (durationMinutes.coerceIn(1, 200)) * 60
        _mockTestState.value = ActiveMockTest(
            title = title,
            subject = subject,
            chapters = chapters,
            questions = questions,
            remainingSeconds = secs,
            totalSeconds = secs
        )
        _mockGenerationState.value = UiState.Idle
    }

    fun generateAndStartMockTest(
        subject: String,
        chapter: String,
        difficulty: String,
        count: Int,
        durationMinutes: Int
    ) {
        viewModelScope.launch {
            _mockGenerationState.value = UiState.Loading
            try {
                val qs = aiService.generateQuestions(
                    subject = if (subject == "Full PCB") "Biology, Physics and Chemistry mixed" else subject,
                    chapter = chapter.ifBlank { "High-Yield NEET Syllabus" },
                    topic = "Exam-level balanced mix",
                    difficulty = difficulty,
                    format = "MCQ",
                    count = count.coerceIn(3, 20),
                    customFocus = "Balanced conceptual and numerical test questions."
                )
                startMockTestWithQuestions(
                    title = "$subject Mock Test",
                    subject = if (subject == "Full PCB") "Mixed" else subject,
                    chapters = listOfNotNull(chapter.takeIf { it.isNotBlank() }),
                    questions = qs,
                    durationMinutes = durationMinutes
                )
                _mockGenerationState.value = UiState.Success(Unit)
            } catch (e: TimeoutCancellationException) {
                _mockGenerationState.value = UiState.Error("Mock test generation timed out. Retry with fewer questions.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _mockGenerationState.value = UiState.Error(e.localizedMessage ?: "Failed to create mock test.")
            }
        }
    }

    fun selectMockAnswer(index: Int, answerLetter: String) {
        val cur = _mockTestState.value ?: return
        if (cur.submitted) return
        _mockTestState.value = cur.copy(answers = cur.answers + (index to answerLetter))
    }

    fun toggleMockReview(index: Int) {
        val cur = _mockTestState.value ?: return
        val updated = if (index in cur.markedForReview) cur.markedForReview - index else cur.markedForReview + index
        _mockTestState.value = cur.copy(markedForReview = updated)
    }

    fun goToMockQuestion(index: Int) {
        val cur = _mockTestState.value ?: return
        _mockTestState.value = cur.copy(currentIndex = index.coerceIn(0, (cur.questions.size - 1).coerceAtLeast(0)))
    }

    fun tickMockTimer() {
        val cur = _mockTestState.value ?: return
        if (cur.submitted) return
        if (cur.remainingSeconds <= 1) {
            submitMockTest()
        } else {
            _mockTestState.value = cur.copy(remainingSeconds = cur.remainingSeconds - 1)
        }
    }

    fun submitMockTest() {
        val cur = _mockTestState.value ?: return
        if (cur.submitted) return
        val updated = cur.copy(submitted = true)
        _mockTestState.value = updated

        var correct = 0
        var incorrect = 0
        val weakTopics = mutableSetOf<String>()
        cur.questions.forEachIndexed { idx, q ->
            val picked = cur.answers[idx]?.trim()?.take(1)?.uppercase()
            val expected = q.correctAnswer.trim().take(1).uppercase()
            if (!picked.isNullOrBlank()) {
                if (picked == expected) {
                    correct++
                } else {
                    incorrect++
                    if (q.topic.isNotBlank()) weakTopics.add(q.topic)
                }
            }
        }
        val attempted = correct + incorrect
        val score = (correct * 4) - incorrect
        val maxScore = cur.questions.size * 4
        val accuracy = if (attempted > 0) ((correct * 100) / attempted) else 0
        val elapsed = (cur.totalSeconds - cur.remainingSeconds).coerceAtLeast(1)

        viewModelScope.launch {
            repository.saveTestResult(
                TestResult(
                    title = cur.title,
                    subject = cur.subject,
                    chapters = cur.chapters,
                    totalQuestions = cur.questions.size.toLong(),
                    attempted = attempted.toLong(),
                    correct = correct.toLong(),
                    incorrect = incorrect.toLong(),
                    score = score.toLong(),
                    maxScore = maxScore.toLong(),
                    accuracyPercent = accuracy.toLong(),
                    durationSeconds = elapsed.toLong(),
                    weakTopics = weakTopics.toList()
                )
            ).onSuccess {
                _toastMessage.value = "Mock test result saved to Performance Tracker."
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Result could not be saved."
            }
        }
    }

    fun closeMockTest() {
        _mockTestState.value = null
    }

    // --- 6. NCERT Explorer AI Guide & Progress ---
    private val _ncertExplainState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val ncertExplainState: StateFlow<UiState<String>> = _ncertExplainState.asStateFlow()

    fun explainNcertChapter(chapter: NcertChapter) {
        viewModelScope.launch {
            _ncertExplainState.value = UiState.Loading
            try {
                val guide = aiService.explainNcertChapter(
                    subject = chapter.subject,
                    classLevel = chapter.classLevel,
                    chapter = chapter.title,
                    topics = chapter.topics
                ) { partial -> _ncertExplainState.value = UiState.Streaming(partial) }
                _ncertExplainState.value = UiState.Success(guide)
            } catch (e: TimeoutCancellationException) {
                _ncertExplainState.value = UiState.Error("Explanation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ncertExplainState.value = UiState.Error(e.localizedMessage ?: "Failed to explain chapter.")
            }
        }
    }

    fun clearNcertExplain() {
        _ncertExplainState.value = UiState.Idle
    }

    fun updateChapterProgress(chapter: NcertChapter, status: String, bookmarked: Boolean) {
        viewModelScope.launch {
            repository.upsertNcertProgress(chapter, status, bookmarked)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not sync progress." }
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
