package com.example.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class MedxRepository(private val dao: MedxStudyDao) {

    constructor(context: Context) : this(
        MedxLocalDatabase.getInstance(context).medxStudyDao()
    )

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "item" }

    // --- Documents (Notes Studio, Converter, Exact Handwritten Conversion) ---

    fun observeDocuments(): Flow<List<StudyDocument>> =
        dao.observeDocuments().map { list -> list.map { it.toDomain() } }

    suspend fun saveDocument(doc: StudyDocument): Result<String> {
        return try {
            val validSubject = if (doc.subject in listOf("Physics", "Chemistry", "Biology", "Mixed", "General")) {
                doc.subject
            } else "General"
            val validType = if (doc.docType in listOf("notes", "converted", "handwritten")) {
                doc.docType
            } else "notes"

            val titleClean = doc.title.trim().ifBlank { "Untitled Study Sheet" }.take(160)
            val contentClean = doc.content.take(180000)
            val pageCountClean = doc.pageCount.coerceIn(1L, 500L)
            val now = System.currentTimeMillis()
            val id = doc.id.ifBlank { UUID.randomUUID().toString() }
            val existingCreated = if (doc.id.isNotBlank()) dao.getDocumentById(doc.id)?.createdAtMs else null

            dao.upsertDocument(
                StudyDocumentEntity(
                    id = id,
                    title = titleClean,
                    subject = validSubject,
                    chapter = doc.chapter.take(160),
                    docType = validType,
                    content = contentClean,
                    accentHex = doc.accentHex.take(16),
                    sourceSummary = doc.sourceSummary.take(8000),
                    validationSummary = doc.validationSummary.take(8000),
                    pageCount = pageCountClean,
                    flaggedCount = doc.flaggedCount.coerceIn(0L, 5000L),
                    createdAtMs = existingCreated ?: now,
                    updatedAtMs = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(docId: String): Result<Unit> = runSuspendCatching {
        require(docId.isNotBlank()) { "Document ID cannot be blank" }
        dao.deleteDocument(docId)
    }

    // --- Saved Prompts ---

    fun observePrompts(): Flow<List<SavedPrompt>> =
        dao.observePrompts().map { list -> list.map { it.toDomain() } }

    suspend fun savePrompt(title: String, subject: String, promptText: String): Result<Unit> =
        runSuspendCatching {
            val cleanTitle = title.trim().take(120)
            val cleanPrompt = promptText.trim().take(4000)
            require(cleanTitle.isNotEmpty()) { "Prompt title is required." }
            require(cleanPrompt.isNotEmpty()) { "Prompt text is required." }
            val now = System.currentTimeMillis()
            dao.upsertPrompt(
                SavedPromptEntity(
                    id = UUID.randomUUID().toString(),
                    title = cleanTitle,
                    subject = subject.take(40),
                    promptText = cleanPrompt,
                    usageCount = 0L,
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
        }

    suspend fun incrementPromptUsage(promptId: String): Result<Unit> = runSuspendCatching {
        dao.incrementPromptUsage(promptId, System.currentTimeMillis())
    }

    suspend fun deletePrompt(promptId: String): Result<Unit> = runSuspendCatching {
        dao.deletePrompt(promptId)
    }

    // --- Saved Question Sets ---

    fun observeQuestionSets(): Flow<List<QuestionSet>> =
        dao.observeQuestionSets().map { list -> list.map { it.toDomain() } }

    suspend fun saveQuestionSet(
        title: String,
        subject: String,
        chapter: String,
        difficulty: String,
        format: String,
        questions: List<GeneratedQuestion>
    ): Result<String> {
        return try {
            val bounded = questions.take(30)
            require(bounded.isNotEmpty()) { "Cannot save an empty question set." }
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            dao.upsertQuestionSet(
                QuestionSetEntity(
                    id = id,
                    title = title.trim().ifBlank { "$subject Practice Set" }.take(160),
                    subject = subject.take(40),
                    chapter = chapter.take(160),
                    difficulty = difficulty.take(40),
                    format = format.take(40),
                    questionCount = bounded.size.toLong(),
                    questionsJson = LocalJsonCodec.encodeMapList(bounded.map { it.toMap() }),
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Test Results (Performance Tracker) ---

    fun observeTestResults(): Flow<List<TestResult>> =
        dao.observeTestResults().map { list -> list.map { it.toDomain() } }

    suspend fun saveTestResult(result: TestResult): Result<Unit> = runSuspendCatching {
        val total = result.totalQuestions.coerceIn(1L, 200L)
        val maxScore = (total * 4L).coerceIn(4L, 800L)
        dao.insertTestResult(
            TestResultEntity(
                id = UUID.randomUUID().toString(),
                title = result.title.trim().ifBlank { "NEET Mock Test" }.take(160),
                subject = result.subject.take(40),
                chaptersJson = LocalJsonCodec.encodeStringList(result.chapters.take(20).map { it.take(160) }),
                totalQuestions = total,
                attempted = result.attempted.coerceIn(0L, total),
                correct = result.correct.coerceIn(0L, total),
                incorrect = result.incorrect.coerceIn(0L, total),
                score = result.score.coerceIn(-200L, maxScore),
                maxScore = maxScore,
                accuracyPercent = result.accuracyPercent.coerceIn(0L, 100L),
                durationSeconds = result.durationSeconds.coerceIn(0L, 36000L),
                weakTopicsJson = LocalJsonCodec.encodeStringList(result.weakTopics.take(20).map { it.take(160) }),
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    // --- NCERT Chapter Progress ---

    fun observeNcertProgress(): Flow<List<NcertProgress>> =
        dao.observeNcertProgress().map { list -> list.map { it.toDomain() } }

    suspend fun upsertNcertProgress(
        chapter: NcertChapter,
        status: String,
        bookmarked: Boolean
    ): Result<Unit> = runSuspendCatching {
        val validStatus = if (status in listOf("not_started", "reading", "revised", "mastered")) {
            status
        } else "not_started"
        val docId = sanitizeId(chapter.id)
        dao.upsertNcertProgress(
            NcertProgressEntity(
                id = docId,
                subject = chapter.subject.take(40),
                classLevel = chapter.classLevel.take(10),
                chapter = chapter.title.take(160),
                status = validStatus,
                bookmarked = bookmarked,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    private suspend inline fun runSuspendCatching(block: () -> Unit): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    private fun StudyDocumentEntity.toDomain() = StudyDocument(
        id = id,
        userId = "local",
        title = title,
        subject = subject,
        chapter = chapter,
        docType = docType,
        content = content,
        accentHex = accentHex,
        sourceSummary = sourceSummary,
        validationSummary = validationSummary,
        pageCount = pageCount,
        flaggedCount = flaggedCount,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    private fun SavedPromptEntity.toDomain() = SavedPrompt(
        id = id,
        userId = "local",
        title = title,
        subject = subject,
        promptText = promptText,
        usageCount = usageCount,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    private fun QuestionSetEntity.toDomain() = QuestionSet(
        id = id,
        userId = "local",
        title = title,
        subject = subject,
        chapter = chapter,
        difficulty = difficulty,
        format = format,
        questionCount = questionCount,
        questions = LocalJsonCodec.decodeMapList(questionsJson),
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    private fun TestResultEntity.toDomain() = TestResult(
        id = id,
        userId = "local",
        title = title,
        subject = subject,
        chapters = LocalJsonCodec.decodeStringList(chaptersJson),
        totalQuestions = totalQuestions,
        attempted = attempted,
        correct = correct,
        incorrect = incorrect,
        score = score,
        maxScore = maxScore,
        accuracyPercent = accuracyPercent,
        durationSeconds = durationSeconds,
        weakTopics = LocalJsonCodec.decodeStringList(weakTopicsJson),
        createdAtMs = createdAtMs
    )

    private fun NcertProgressEntity.toDomain() = NcertProgress(
        id = id,
        userId = "local",
        subject = subject,
        classLevel = classLevel,
        chapter = chapter,
        status = status,
        bookmarked = bookmarked,
        updatedAtMs = updatedAtMs
    )
}
