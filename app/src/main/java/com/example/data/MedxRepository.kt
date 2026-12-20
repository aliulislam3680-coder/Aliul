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

class MedxRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync your study data.")

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "item" }

    // --- Documents (Notes Studio, Converter, Exact Handwritten Conversion) ---

    fun observeDocuments(): Flow<List<StudyDocument>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/documents"
        emitAll(
            db.collection("users").document(uid).collection("documents")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        StudyDocument::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowError(error, uid, OperationType.LIST, path); throw error }
        )
    }

    suspend fun saveDocument(doc: StudyDocument): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/documents"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("documents")
            val validSubject = if (doc.subject in listOf("Physics", "Chemistry", "Biology", "Mixed", "General")) {
                doc.subject
            } else "General"
            val validType = if (doc.docType in listOf("notes", "converted", "handwritten")) {
                doc.docType
            } else "notes"

            val titleClean = doc.title.trim().ifBlank { "Untitled Study Sheet" }.take(160)
            val contentClean = doc.content.take(180000)
            val pageCountClean = doc.pageCount.coerceIn(1L, 500L)

            if (doc.id.isBlank()) {
                val ref = col.document()
                docPath = ref.path
                val payload = mapOf(
                    "userId" to uid,
                    "title" to titleClean,
                    "subject" to validSubject,
                    "chapter" to doc.chapter.take(160),
                    "docType" to validType,
                    "content" to contentClean,
                    "accentHex" to doc.accentHex.take(16),
                    "sourceSummary" to doc.sourceSummary.take(8000),
                    "validationSummary" to doc.validationSummary.take(8000),
                    "pageCount" to pageCountClean,
                    "flaggedCount" to doc.flaggedCount.coerceIn(0L, 5000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                Result.success(ref.id)
            } else {
                val ref = col.document(doc.id)
                docPath = ref.path
                val updateMap = mapOf(
                    "title" to titleClean,
                    "subject" to validSubject,
                    "chapter" to doc.chapter.take(160),
                    "docType" to validType,
                    "content" to contentClean,
                    "accentHex" to doc.accentHex.take(16),
                    "sourceSummary" to doc.sourceSummary.take(8000),
                    "validationSummary" to doc.validationSummary.take(8000),
                    "pageCount" to pageCountClean,
                    "flaggedCount" to doc.flaggedCount.coerceIn(0L, 5000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updateMap).await()
                Result.success(doc.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (doc.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(docId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/documents/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "Document ID cannot be blank" }
            val ref = db.collection("users").document(uid).collection("documents").document(docId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Saved Prompts ---

    fun observePrompts(): Flow<List<SavedPrompt>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/prompts"
        emitAll(
            db.collection("users").document(uid).collection("prompts")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SavedPrompt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowError(error, uid, OperationType.LIST, path); throw error }
        )
    }

    suspend fun savePrompt(title: String, subject: String, promptText: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/prompts"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanPrompt = promptText.trim().take(4000)
            require(cleanTitle.isNotEmpty()) { "Prompt title is required." }
            require(cleanPrompt.isNotEmpty()) { "Prompt text is required." }
            val ref = db.collection("users").document(uid).collection("prompts").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "subject" to subject.take(40),
                    "promptText" to cleanPrompt,
                    "usageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementPromptUsage(promptId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/prompts/$promptId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("prompts").document(promptId)
            path = ref.path
            ref.update(
                mapOf(
                    "usageCount" to FieldValue.increment(1L),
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

    suspend fun deletePrompt(promptId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/prompts/$promptId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("prompts").document(promptId)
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

    // --- Saved Question Sets ---

    fun observeQuestionSets(): Flow<List<QuestionSet>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/questionSets"
        emitAll(
            db.collection("users").document(uid).collection("questionSets")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        QuestionSet::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowError(error, uid, OperationType.LIST, path); throw error }
        )
    }

    suspend fun saveQuestionSet(
        title: String,
        subject: String,
        chapter: String,
        difficulty: String,
        format: String,
        questions: List<GeneratedQuestion>
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/questionSets"
        return try {
            val uid = requireUserId()
            val bounded = questions.take(30)
            require(bounded.isNotEmpty()) { "Cannot save an empty question set." }
            val ref = db.collection("users").document(uid).collection("questionSets").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "$subject Practice Set" }.take(160),
                    "subject" to subject.take(40),
                    "chapter" to chapter.take(160),
                    "difficulty" to difficulty.take(40),
                    "format" to format.take(40),
                    "questionCount" to bounded.size.toLong(),
                    "questions" to bounded.map { it.toFirestoreMap() },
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

    // --- Test Results (Performance Tracker) ---

    fun observeTestResults(): Flow<List<TestResult>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/testResults"
        emitAll(
            db.collection("users").document(uid).collection("testResults")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        TestResult::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowError(error, uid, OperationType.LIST, path); throw error }
        )
    }

    suspend fun saveTestResult(result: TestResult): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/testResults"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("testResults").document()
            path = ref.path
            val total = result.totalQuestions.coerceIn(1L, 200L)
            val maxScore = (total * 4L).coerceIn(4L, 800L)
            val payload = mapOf(
                "userId" to uid,
                "title" to result.title.trim().ifBlank { "NEET Mock Test" }.take(160),
                "subject" to result.subject.take(40),
                "chapters" to result.chapters.take(20).map { it.take(160) },
                "totalQuestions" to total,
                "attempted" to result.attempted.coerceIn(0L, total),
                "correct" to result.correct.coerceIn(0L, total),
                "incorrect" to result.incorrect.coerceIn(0L, total),
                "score" to result.score.coerceIn(-200L, maxScore),
                "maxScore" to maxScore,
                "accuracyPercent" to result.accuracyPercent.coerceIn(0L, 100L),
                "durationSeconds" to result.durationSeconds.coerceIn(0L, 36000L),
                "weakTopics" to result.weakTopics.take(20).map { it.take(160) },
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- NCERT Chapter Progress ---

    fun observeNcertProgress(): Flow<List<NcertProgress>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/ncertProgress"
        emitAll(
            db.collection("users").document(uid).collection("ncertProgress")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        NcertProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowError(error, uid, OperationType.LIST, path); throw error }
        )
    }

    suspend fun upsertNcertProgress(
        chapter: NcertChapter,
        status: String,
        bookmarked: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ncertProgress"
        return try {
            val uid = requireUserId()
            val validStatus = if (status in listOf("not_started", "reading", "revised", "mastered")) {
                status
            } else "not_started"
            val docId = sanitizeId(chapter.id)
            val ref = db.collection("users").document(uid).collection("ncertProgress").document(docId)
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "status" to validStatus,
                        "bookmarked" to bookmarked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "subject" to chapter.subject.take(40),
                        "classLevel" to chapter.classLevel.take(10),
                        "chapter" to chapter.title.take(160),
                        "status" to validStatus,
                        "bookmarked" to bookmarked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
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
