package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TutorRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to save your AI Tutor data.")

    // --- Chat Sessions ---

    fun observeChatSessions(): Flow<List<ChatSession>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/chatSessions"
        emitAll(
            db.collection("users").document(uid).collection("chatSessions")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowError(error, uid, OperationType.LIST, path); throw error }
        )
    }

    suspend fun saveChatSession(
        sessionId: String,
        title: String,
        language: TutorLanguage,
        messages: List<ChatMessageEntry>
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chatSessions"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("chatSessions")
            val bounded = messages.takeLast(80)
            val safeTitle = title.trim().ifBlank { "AI Tutor Chat" }.take(160)
            val preview = bounded.lastOrNull()?.text?.replace("\n", " ")?.take(240).orEmpty()
            val validLang = language.label

            if (sessionId.isBlank()) {
                val ref = col.document()
                path = ref.path
                val payload = mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "language" to validLang,
                    "messageCount" to bounded.size.toLong().coerceIn(0L, 200L),
                    "lastMessagePreview" to preview,
                    "messages" to bounded.map { it.toFirestoreMap() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                Result.success(ref.id)
            } else {
                val ref = col.document(sessionId)
                path = ref.path
                val update = mapOf(
                    "title" to safeTitle,
                    "language" to validLang,
                    "messageCount" to bounded.size.toLong().coerceIn(0L, 200L),
                    "lastMessagePreview" to preview,
                    "messages" to bounded.map { it.toFirestoreMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(update).await()
                Result.success(sessionId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (sessionId.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChatSession(sessionId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chatSessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank()) { "Session ID required" }
            val ref = db.collection("users").document(uid).collection("chatSessions").document(sessionId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Study Plans ---

    fun observeStudyPlans(): Flow<List<StudyPlan>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/studyPlans"
        emitAll(
            db.collection("users").document(uid).collection("studyPlans")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        StudyPlan::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowError(error, uid, OperationType.LIST, path); throw error }
        )
    }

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
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/studyPlans"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("studyPlans").document()
            path = ref.path
            val bounded = items.take(60)
            val validType = if (scheduleType == "weekly") "weekly" else "daily"
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Personalized Study Plan" }.take(160),
                "subject" to subject.trim().ifBlank { "All Subjects" }.take(80),
                "scheduleType" to validType,
                "examGoal" to examGoal.trim().ifBlank { "NEET" }.take(120),
                "hoursPerDay" to hoursPerDay.coerceIn(1, 18).toLong(),
                "revisionAdvice" to revisionAdvice.take(3000),
                "practiceAdvice" to practiceAdvice.take(3000),
                "items" to bounded.map { it.toFirestoreMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudyPlanItems(planId: String, items: List<StudyPlanItem>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/studyPlans/$planId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("studyPlans").document(planId)
            path = ref.path
            ref.update(
                mapOf(
                    "items" to items.take(60).map { it.toFirestoreMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudyPlan(planId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/studyPlans/$planId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("studyPlans").document(planId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Saved Whiteboard Lessons ---

    fun observeWhiteboardLessons(): Flow<List<WhiteboardLesson>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/whiteboardLessons"
        emitAll(
            db.collection("users").document(uid).collection("whiteboardLessons")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        WhiteboardLesson::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowError(error, uid, OperationType.LIST, path); throw error }
        )
    }

    suspend fun saveWhiteboardLesson(
        title: String,
        subject: String,
        language: TutorLanguage,
        problemPrompt: String,
        steps: List<WhiteboardStep>
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/whiteboardLessons"
        return try {
            val uid = requireUserId()
            val bounded = steps.take(25)
            require(bounded.isNotEmpty()) { "No teaching steps to save." }
            val ref = db.collection("users").document(uid).collection("whiteboardLessons").document()
            path = ref.path
            val encoded = WhiteboardJsonCodec.encodeSteps(bounded).take(180000)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "Whiteboard Lesson" }.take(160),
                    "subject" to subject.trim().ifBlank { "Physics" }.take(40),
                    "language" to language.label,
                    "problemPrompt" to problemPrompt.trim().take(3000),
                    "stepCount" to bounded.size.toLong().coerceIn(1L, 25L),
                    "stepsJson" to encoded,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWhiteboardLesson(lessonId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/whiteboardLessons/$lessonId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("whiteboardLessons").document(lessonId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun logFlowError(
        error: Throwable,
        uid: String,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
