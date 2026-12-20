package com.example.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class TutorRepository(private val dao: TutorLocalDao) {

    constructor(context: Context) : this(
        MedxLocalDatabase.getInstance(context).tutorLocalDao()
    )

    // --- Chat Sessions ---

    fun observeChatSessions(): Flow<List<ChatSession>> =
        dao.observeChatSessions().map { list -> list.map { it.toDomain() } }

    suspend fun saveChatSession(
        sessionId: String,
        title: String,
        language: TutorLanguage,
        messages: List<ChatMessageEntry>
    ): Result<String> {
        return try {
            val bounded = messages.takeLast(80)
            val safeTitle = title.trim().ifBlank { "AI Tutor Chat" }.take(160)
            val preview = bounded.lastOrNull()?.text?.replace("\n", " ")?.take(240).orEmpty()
            val validLang = language.label
            val now = System.currentTimeMillis()
            val id = sessionId.ifBlank { UUID.randomUUID().toString() }
            val existingCreated = if (sessionId.isNotBlank()) dao.getChatSession(sessionId)?.createdAtMs else null

            dao.upsertChatSession(
                ChatSessionEntity(
                    id = id,
                    title = safeTitle,
                    language = validLang,
                    messageCount = bounded.size.toLong().coerceIn(0L, 200L),
                    lastMessagePreview = preview,
                    messagesJson = LocalJsonCodec.encodeMapList(bounded.map { it.toMap() }),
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

    suspend fun deleteChatSession(sessionId: String): Result<Unit> = runSuspendCatching {
        require(sessionId.isNotBlank()) { "Session ID required" }
        dao.deleteChatSession(sessionId)
    }

    // --- Study Plans ---

    fun observeStudyPlans(): Flow<List<StudyPlan>> =
        dao.observeStudyPlans().map { list -> list.map { it.toDomain() } }

    suspend fun createStudyPlan(
        title: String,
        subject: String,
        scheduleType: String,
        examGoal: String,
        hoursPerDay: Int,
        revisionAdvice: String,
        practiceAdvice: String,
        items: List<StudyPlanItem>
    ): Result<String> {
        return try {
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val bounded = items.take(60)
            val validType = if (scheduleType == "weekly") "weekly" else "daily"
            dao.upsertStudyPlan(
                StudyPlanEntity(
                    id = id,
                    title = title.trim().ifBlank { "Personalized Study Plan" }.take(160),
                    subject = subject.trim().ifBlank { "All Subjects" }.take(80),
                    scheduleType = validType,
                    examGoal = examGoal.trim().ifBlank { "NEET" }.take(120),
                    hoursPerDay = hoursPerDay.coerceIn(1, 18).toLong(),
                    revisionAdvice = revisionAdvice.take(3000),
                    practiceAdvice = practiceAdvice.take(3000),
                    itemsJson = LocalJsonCodec.encodeMapList(bounded.map { it.toMap() }),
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

    suspend fun updateStudyPlanItems(planId: String, items: List<StudyPlanItem>): Result<Unit> =
        runSuspendCatching {
            val existing = dao.getStudyPlan(planId)
                ?: throw IllegalStateException("Study plan not found.")
            dao.upsertStudyPlan(
                existing.copy(
                    itemsJson = LocalJsonCodec.encodeMapList(items.take(60).map { it.toMap() }),
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }

    suspend fun deleteStudyPlan(planId: String): Result<Unit> = runSuspendCatching {
        dao.deleteStudyPlan(planId)
    }

    // --- Saved Whiteboard Lessons ---

    fun observeWhiteboardLessons(): Flow<List<WhiteboardLesson>> =
        dao.observeWhiteboardLessons().map { list -> list.map { it.toDomain() } }

    suspend fun saveWhiteboardLesson(
        title: String,
        subject: String,
        language: TutorLanguage,
        problemPrompt: String,
        steps: List<WhiteboardStep>
    ): Result<String> {
        return try {
            val bounded = steps.take(25)
            require(bounded.isNotEmpty()) { "No teaching steps to save." }
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val encoded = WhiteboardJsonCodec.encodeSteps(bounded).take(180000)
            dao.upsertWhiteboardLesson(
                WhiteboardLessonEntity(
                    id = id,
                    title = title.trim().ifBlank { "Whiteboard Lesson" }.take(160),
                    subject = subject.trim().ifBlank { "Physics" }.take(40),
                    language = language.label,
                    problemPrompt = problemPrompt.trim().take(3000),
                    stepCount = bounded.size.toLong().coerceIn(1L, 25L),
                    stepsJson = encoded,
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

    suspend fun deleteWhiteboardLesson(lessonId: String): Result<Unit> = runSuspendCatching {
        dao.deleteWhiteboardLesson(lessonId)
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

    private fun ChatSessionEntity.toDomain() = ChatSession(
        id = id,
        userId = "local",
        title = title,
        language = language,
        messageCount = messageCount,
        lastMessagePreview = lastMessagePreview,
        messages = LocalJsonCodec.decodeMapList(messagesJson),
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    private fun StudyPlanEntity.toDomain() = StudyPlan(
        id = id,
        userId = "local",
        title = title,
        subject = subject,
        scheduleType = scheduleType,
        examGoal = examGoal,
        hoursPerDay = hoursPerDay,
        revisionAdvice = revisionAdvice,
        practiceAdvice = practiceAdvice,
        items = LocalJsonCodec.decodeMapList(itemsJson),
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    private fun WhiteboardLessonEntity.toDomain() = WhiteboardLesson(
        id = id,
        userId = "local",
        title = title,
        subject = subject,
        language = language,
        problemPrompt = problemPrompt,
        stepCount = stepCount,
        stepsJson = stepsJson,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )
}
