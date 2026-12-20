package com.example.data

import android.graphics.Bitmap
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class TutorLanguage(val label: String, val speechTag: String, val promptDirective: String) {
    ENGLISH("English", "en-IN", "Respond clearly in English."),
    HINDI("Hindi", "hi-IN", "Respond in clear, natural Hindi (Devanagari script), keeping standard scientific formulas/symbols accurate."),
    HINGLISH("Hinglish", "en-IN", "Respond in friendly, natural Hinglish (Hindi written in Roman script mixed with clear English scientific terms), just like a great Indian NEET/JEE teacher.")
}

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap, val prompt: String, val isEdit: Boolean) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

data class ChatMessageEntry(
    val id: String = UUID.randomUUID().toString(),
    val role: String = "user", // user | model
    val text: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
    val hasImage: Boolean = false
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "role" to if (role == "model") "model" else "user",
        "text" to text.take(8000),
        "timestampMs" to timestampMs,
        "hasImage" to hasImage
    )
}

@Keep
@IgnoreExtraProperties
data class ChatSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New Chat",
    val language: String = "English",
    val messageCount: Long = 0L,
    val lastMessagePreview: String = "",
    val messages: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun ChatSession.toMessageEntries(): List<ChatMessageEntry> =
    messages.mapIndexed { idx, raw ->
        ChatMessageEntry(
            id = "${id}_$idx",
            role = raw["role"]?.toString().orEmpty().ifBlank { "user" },
            text = raw["text"]?.toString().orEmpty(),
            timestampMs = (raw["timestampMs"] as? Number)?.toLong() ?: 0L,
            hasImage = raw["hasImage"] as? Boolean ?: false
        )
    }

data class StudyPlanItem(
    val id: String = UUID.randomUUID().toString(),
    val dayLabel: String = "Day 1",
    val subject: String = "Biology",
    val chapter: String = "",
    val topic: String = "",
    val durationMinutes: Int = 45,
    val taskType: String = "learn", // learn | revise | practice | mock
    val completed: Boolean = false,
    val notes: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id.take(64),
        "dayLabel" to dayLabel.take(40),
        "subject" to subject.take(40),
        "chapter" to chapter.take(140),
        "topic" to topic.take(180),
        "durationMinutes" to durationMinutes.coerceIn(10, 360),
        "taskType" to taskType.take(30),
        "completed" to completed,
        "notes" to notes.take(400)
    )
}

@Keep
@IgnoreExtraProperties
data class StudyPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "All Subjects",
    val scheduleType: String = "daily", // daily | weekly
    val examGoal: String = "NEET",
    val hoursPerDay: Long = 6L,
    val revisionAdvice: String = "",
    val practiceAdvice: String = "",
    val items: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun StudyPlan.toPlanItems(): List<StudyPlanItem> =
    items.mapIndexed { idx, raw ->
        StudyPlanItem(
            id = raw["id"]?.toString().orEmpty().ifBlank { "${id}_$idx" },
            dayLabel = raw["dayLabel"]?.toString().orEmpty().ifBlank { "Day 1" },
            subject = raw["subject"]?.toString().orEmpty().ifBlank { "Biology" },
            chapter = raw["chapter"]?.toString().orEmpty(),
            topic = raw["topic"]?.toString().orEmpty(),
            durationMinutes = (raw["durationMinutes"] as? Number)?.toInt() ?: 45,
            taskType = raw["taskType"]?.toString().orEmpty().ifBlank { "learn" },
            completed = raw["completed"] as? Boolean ?: false,
            notes = raw["notes"]?.toString().orEmpty()
        )
    }

data class TextCorrectionResult(
    val correctedText: String,
    val summary: String,
    val improvements: List<String>,
    val detectedLanguage: String
)

/**
 * Vector teaching primitive drawn onto the Live Interactive Whiteboard.
 * Coordinates are normalized in [0f..1f] relative to board width & height.
 */
data class BoardElement(
    val type: String, // line | arrow | circle | rect | text | axes | parabola | wave | vector_label
    val x1: Float = 0f,
    val y1: Float = 0f,
    val x2: Float = 0f,
    val y2: Float = 0f,
    val radius: Float = 0.08f,
    val label: String = "",
    val colorHex: String = "#38BDF8"
)

data class WhiteboardStep(
    val stepNumber: Int,
    val title: String,
    val equation: String,
    val calculation: String,
    val narration: String,
    val elements: List<BoardElement>
)

@Keep
@IgnoreExtraProperties
data class WhiteboardLesson(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "Physics",
    val language: String = "English",
    val problemPrompt: String = "",
    val stepCount: Long = 1L,
    val stepsJson: String = "[]",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object WhiteboardJsonCodec {
    fun encodeSteps(steps: List<WhiteboardStep>): String {
        val arr = JSONArray()
        steps.forEach { step ->
            val obj = JSONObject().apply {
                put("stepNumber", step.stepNumber)
                put("title", step.title)
                put("equation", step.equation)
                put("calculation", step.calculation)
                put("narration", step.narration)
                val elemArr = JSONArray()
                step.elements.forEach { el ->
                    elemArr.put(JSONObject().apply {
                        put("type", el.type)
                        put("x1", el.x1.toDouble())
                        put("y1", el.y1.toDouble())
                        put("x2", el.x2.toDouble())
                        put("y2", el.y2.toDouble())
                        put("radius", el.radius.toDouble())
                        put("label", el.label)
                        put("colorHex", el.colorHex)
                    })
                }
                put("elements", elemArr)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeSteps(rawJson: String): List<WhiteboardStep> {
        return try {
            val arr = JSONArray(rawJson)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val elemArr = obj.optJSONArray("elements") ?: JSONArray()
                val elements = (0 until elemArr.length()).mapNotNull { j ->
                    val eo = elemArr.optJSONObject(j) ?: return@mapNotNull null
                    BoardElement(
                        type = eo.optString("type", "text").lowercase(),
                        x1 = eo.optDouble("x1", 0.1).toFloat().coerceIn(0f, 1f),
                        y1 = eo.optDouble("y1", 0.1).toFloat().coerceIn(0f, 1f),
                        x2 = eo.optDouble("x2", 0.5).toFloat().coerceIn(0f, 1f),
                        y2 = eo.optDouble("y2", 0.5).toFloat().coerceIn(0f, 1f),
                        radius = eo.optDouble("radius", 0.08).toFloat().coerceIn(0.01f, 0.45f),
                        label = eo.optString("label", ""),
                        colorHex = eo.optString("colorHex", "#38BDF8").ifBlank { "#38BDF8" }
                    )
                }
                WhiteboardStep(
                    stepNumber = obj.optInt("stepNumber", i + 1),
                    title = obj.optString("title", "Step ${i + 1}"),
                    equation = obj.optString("equation", ""),
                    calculation = obj.optString("calculation", ""),
                    narration = obj.optString("narration", ""),
                    elements = elements
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
