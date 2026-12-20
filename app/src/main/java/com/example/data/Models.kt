package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Streaming(val partialText: String) : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class StudyDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "Biology",
    val chapter: String = "",
    val docType: String = "notes", // notes | converted | handwritten
    val content: String = "",
    val accentHex: String = "#38BDF8",
    val sourceSummary: String = "",
    val validationSummary: String = "",
    val pageCount: Long = 1L,
    val flaggedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedPrompt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "General",
    val promptText: String = "",
    val usageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GeneratedQuestion(
    val id: String = "",
    val stem: String = "",
    val options: List<String> = emptyList(),
    val correctAnswer: String = "",
    val explanation: String = "",
    val derivation: String = "",
    val topic: String = "",
    val format: String = "MCQ",
    val difficulty: String = "NEET"
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "stem" to stem.take(2000),
        "options" to options.take(6).map { it.take(500) },
        "correctAnswer" to correctAnswer.take(300),
        "explanation" to explanation.take(3000),
        "derivation" to derivation.take(2000),
        "topic" to topic.take(160),
        "format" to format.take(40)
    )
}

@Keep
@IgnoreExtraProperties
data class QuestionSet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "Biology",
    val chapter: String = "",
    val difficulty: String = "NEET",
    val format: String = "MCQ",
    val questionCount: Long = 0L,
    val questions: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun QuestionSet.toGeneratedQuestions(): List<GeneratedQuestion> =
    questions.mapIndexed { idx, raw ->
        val rawOptions = (raw["options"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
        GeneratedQuestion(
            id = "${id}_$idx",
            stem = raw["stem"]?.toString().orEmpty(),
            options = rawOptions,
            correctAnswer = raw["correctAnswer"]?.toString().orEmpty(),
            explanation = raw["explanation"]?.toString().orEmpty(),
            derivation = raw["derivation"]?.toString().orEmpty(),
            topic = raw["topic"]?.toString().orEmpty(),
            format = raw["format"]?.toString().orEmpty().ifBlank { format },
            difficulty = difficulty
        )
    }

@Keep
@IgnoreExtraProperties
data class TestResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "Mixed",
    val chapters: List<String> = emptyList(),
    val totalQuestions: Long = 0L,
    val attempted: Long = 0L,
    val correct: Long = 0L,
    val incorrect: Long = 0L,
    val score: Long = 0L,
    val maxScore: Long = 0L,
    val accuracyPercent: Long = 0L,
    val durationSeconds: Long = 0L,
    val weakTopics: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NcertProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val classLevel: String = "11",
    val chapter: String = "",
    val status: String = "not_started", // not_started | reading | revised | mastered
    val bookmarked: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PageExtractionRecord(
    val pageNumber: Int,
    val extractedText: String,
    val wordCount: Int,
    val paragraphCount: Int,
    val mcqCount: Int,
    val validMcqOptionCount: Int,
    val formulaCount: Int,
    val diagramCount: Int,
    val overflowRisk: Boolean,
    val flaggedItems: List<String>
)

data class ExactConversionReport(
    val totalPages: Int,
    val totalWords: Int,
    val totalParagraphs: Int,
    val mcqsDetected: Int,
    val mcqsWithAllOptions: Int,
    val formulasDetected: Int,
    val diagramsDetected: Int,
    val overflowWarnings: Int,
    val detectedAccentHex: String,
    val styleNotes: String,
    val flaggedForReview: List<String>,
    val pageRecords: List<PageExtractionRecord>,
    val verificationNote: String
)

data class UploadedSourceFile(
    val id: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val uriString: String,
    val pageCount: Int = 1,
    val extractedPreview: String = ""
)
