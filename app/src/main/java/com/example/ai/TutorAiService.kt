package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.BoardElement
import com.example.data.ChatMessageEntry
import com.example.data.StudyPlanItem
import com.example.data.TextCorrectionResult
import com.example.data.TutorLanguage
import com.example.data.WhiteboardStep
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "TutorAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_GEN_MODEL = "gemini-nano-banana-2.1"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class TutorAiService {

    private fun tutorChatModel(modelName: String, level: ThinkingLevel, systemPrompt: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPrompt) },
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val chatSystemPrompt =
        "You are MedXAliul AI Tutor — a warm, deeply knowledgeable personal tutor for NEET, JEE, and school students (Class 9–12). " +
            "Explain step by step with intuition, clear examples, Unicode scientific notation (α, β, Δ, λ, μ, Ω, √, ∫, →, ⇌, °, m², cm⁻³), and exam tips. " +
            "Always match the requested language (English, Hindi, or Hinglish) naturally. " +
            "When a student sends an image (handwriting, question, diagram, textbook page), analyze it accurately and mention clearly if anything is hard to read."

    private val primaryChatModel by lazy { tutorChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, chatSystemPrompt) }
    private val fallbackChatModel by lazy { tutorChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, chatSystemPrompt) }

    private val voiceSystemPrompt =
        "You are MedXAliul Voice AI Tutor in a real-time spoken conversation. " +
            "Keep answers concise, conversational, crystal clear, and easy to listen to aloud (2–5 short sentences unless the student asks for full detail). " +
            "Avoid markdown symbols, asterisks, or heavy LaTeX so Text-to-Speech reads naturally. " +
            "Always reply in the requested language (English, Hindi, or Hinglish)."

    private val primaryVoiceModel by lazy { tutorChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, voiceSystemPrompt) }
    private val fallbackVoiceModel by lazy { tutorChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, voiceSystemPrompt) }

    private val studyPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Motivating concise plan title."),
            "revisionAdvice" to Schema.string(description = "Actionable spaced-repetition revision advice."),
            "practiceAdvice" to Schema.string(description = "Daily MCQ, PYQ-style practice and mock test advice without fabricating years."),
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "dayLabel" to Schema.string(description = "e.g. 'Morning', 'Afternoon', 'Evening' for daily OR 'Day 1 - Mon' for weekly."),
                        "subject" to Schema.string(description = "Physics, Chemistry, Biology, or Maths."),
                        "chapter" to Schema.string(description = "Specific chapter name."),
                        "topic" to Schema.string(description = "Specific topic or task."),
                        "durationMinutes" to Schema.integer(description = "Minutes allocated (20 to 120)."),
                        "taskType" to Schema.enumeration(listOf("learn", "revise", "practice", "mock")),
                        "notes" to Schema.string(description = "Short actionable tip for this block.")
                    )
                ),
                description = "Ordered list of scheduled study blocks (6–10 for daily, 14–21 for weekly)."
            )
        )
    )

    private val primaryPlannerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = studyPlanSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackPlannerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = studyPlanSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val correctionSchema = Schema.obj(
        properties = mapOf(
            "correctedText" to Schema.string(description = "Clean, corrected, natural rewritten text preserving original meaning."),
            "summary" to Schema.string(description = "Short explanation of what was improved."),
            "detectedLanguage" to Schema.string(description = "English, Hindi, or Hinglish."),
            "improvements" to Schema.array(
                items = Schema.string(),
                description = "Concise bullet list of key grammar, spelling, or phrasing fixes."
            )
        )
    )

    private val primaryCorrectionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = correctionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackCorrectionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = correctionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val whiteboardSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short title of the lesson."),
            "steps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "stepNumber" to Schema.integer(),
                        "title" to Schema.string(description = "Short step heading."),
                        "equation" to Schema.string(description = "Main formula or chemical equation with Unicode symbols."),
                        "calculation" to Schema.string(description = "Worked calculation or derivation lines."),
                        "narration" to Schema.string(description = "Natural teacher voice explanation for this step (2-4 sentences, no markdown)."),
                        "elements" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "type" to Schema.enumeration(
                                        listOf("line", "arrow", "circle", "rect", "text", "axes", "parabola", "wave")
                                    ),
                                    "x1" to Schema.double(description = "Normalized start X from 0.05 to 0.95."),
                                    "y1" to Schema.double(description = "Normalized start Y from 0.05 to 0.95."),
                                    "x2" to Schema.double(description = "Normalized end X from 0.05 to 0.95."),
                                    "y2" to Schema.double(description = "Normalized end Y from 0.05 to 0.95."),
                                    "radius" to Schema.double(description = "Normalized radius for circle (0.03 to 0.25)."),
                                    "label" to Schema.string(description = "Short diagram label text (1-5 words)."),
                                    "colorHex" to Schema.string(description = "Bright chalk color hex: #38BDF8, #A855F7, #10B981, #F59E0B, #F43F5E, #FFFFFF.")
                                )
                            ),
                            description = "0 to 6 clean vector diagram primitives to draw cumulatively for this step."
                        )
                    )
                ),
                description = "4 to 7 sequential teaching steps solving the problem completely."
            )
        )
    )

    private val primaryWhiteboardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            systemInstruction = content {
                text(
                    "You are MedXAliul Live Whiteboard AI Teacher for Maths, Physics, and Chemistry. " +
                        "Break every problem into 4 to 7 crystal-clear sequential teaching steps. " +
                        "Include Unicode equations, exact worked calculations, voice-friendly narration, AND clean normalized vector diagram primitives (0.05..0.95 coordinate space) so the Android canvas draws graphs, forces, vectors, circuits, geometric shapes, or molecule sketches step by step. " +
                        "Never overcrowd labels."
                )
            },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = whiteboardSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackWhiteboardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            systemInstruction = content {
                text(
                    "You are MedXAliul Live Whiteboard AI Teacher for Maths, Physics, and Chemistry. " +
                        "Break every problem into 4 to 6 sequential steps with Unicode equations, calculations, narration, and clean normalized vector elements (0.05..0.95)."
                )
            },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = whiteboardSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val imageGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_GEN_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary transient failure; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    // 1. Conversational AI Tutor (multi-turn context + optional image + Hindi/English/Hinglish)
    suspend fun sendTutorChat(
        history: List<ChatMessageEntry>,
        userMessage: String,
        attachedImage: Bitmap?,
        language: TutorLanguage,
        voiceMode: Boolean = false,
        onChunk: (String) -> Unit
    ): String {
        val chatHistory = history.takeLast(20).map { msg ->
            content(if (msg.role == "model") "model" else "user") {
                text(msg.text.ifBlank { "[image attached]" })
            }
        }
        val promptContent = content("user") {
            text("[Language: ${language.label}. ${language.promptDirective}]\n$userMessage")
            if (attachedImage != null) {
                image(attachedImage)
            }
        }
        val primary = if (voiceMode) primaryVoiceModel else primaryChatModel
        val fallback = if (voiceMode) fallbackVoiceModel else fallbackChatModel

        val reply = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onChunk(sb.toString())
                }
            }
            sb.toString()
        }
        if (reply.isBlank()) throw IllegalStateException("AI Tutor returned an empty response.")
        return reply
    }

    // 2. Smart Study Planner (structured JSON)
    data class GeneratedStudyPlanPayload(
        val title: String,
        val revisionAdvice: String,
        val practiceAdvice: String,
        val items: List<StudyPlanItem>
    )

    suspend fun generateStudyPlan(
        examGoal: String,
        subjectsFocus: String,
        scheduleType: String,
        hoursPerDay: Int,
        weakChapters: String,
        language: TutorLanguage
    ): GeneratedStudyPlanPayload {
        val prompt = buildString {
            append("Create a personalized $scheduleType study plan.\n")
            append("Exam Goal: $examGoal\n")
            append("Subjects Focus: $subjectsFocus\n")
            append("Daily Study Hours: $hoursPerDay hours/day\n")
            if (weakChapters.isNotBlank()) append("Weak / Priority Chapters: $weakChapters\n")
            append("Language note: ${language.promptDirective}\n")
            append(
                if (scheduleType == "daily")
                    "Produce 6 to 9 time-balanced study blocks labeled like 'Morning (6:00 AM)', 'Late Morning', 'Afternoon', 'Evening', 'Night Revision'."
                else
                    "Produce 14 to 21 chapter-wise & topic-wise blocks across 'Day 1' through 'Day 7' covering learning, revision, and MCQ practice."
            )
        }
        val raw = runWithFallback(primaryPlannerModel, fallbackPlannerModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val obj = JSONObject(raw)
        val arr = obj.optJSONArray("items") ?: JSONArray()
        val items = (0 until arr.length()).mapNotNull { idx ->
            val itemObj = arr.optJSONObject(idx) ?: return@mapNotNull null
            StudyPlanItem(
                id = UUID.randomUUID().toString(),
                dayLabel = itemObj.optString("dayLabel", "Day 1"),
                subject = itemObj.optString("subject", "Biology"),
                chapter = itemObj.optString("chapter", ""),
                topic = itemObj.optString("topic", ""),
                durationMinutes = itemObj.optInt("durationMinutes", 45).coerceIn(15, 180),
                taskType = itemObj.optString("taskType", "learn"),
                completed = false,
                notes = itemObj.optString("notes", "")
            )
        }
        if (items.isEmpty()) throw IllegalStateException("AI did not return any study plan blocks.")
        return GeneratedStudyPlanPayload(
            title = obj.optString("title", "${scheduleType.replaceFirstChar { it.uppercase() }} Study Plan"),
            revisionAdvice = obj.optString("revisionAdvice", ""),
            practiceAdvice = obj.optString("practiceAdvice", ""),
            items = items
        )
    }

    // 3. AI Image Generation & Editing (Nano Banana 2.1 — real 60s timeout, zero mock fallback)
    suspend fun generateEducationalImage(prompt: String): Bitmap {
        return withTimeout(IMAGE_GEN_TIMEOUT_MS) {
            val response = imageGenModel.generateContent(prompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image
                ?: throw IllegalStateException(
                    "No image was returned. Image generation requires a Firebase Blaze billing plan and valid App Check attestation."
                )
        }
    }

    suspend fun editEducationalImage(inputBitmap: Bitmap, instruction: String): Bitmap {
        return withTimeout(IMAGE_GEN_TIMEOUT_MS) {
            val response = imageGenModel.generateContent(
                content {
                    image(inputBitmap)
                    text(instruction)
                }
            )
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image
                ?: throw IllegalStateException(
                    "No edited image was returned. Please check your Firebase Blaze plan or try a different prompt."
                )
        }
    }

    // 3b. AI Image Understanding (multimodal vision analysis)
    suspend fun understandImage(
        inputBitmap: Bitmap,
        question: String,
        language: TutorLanguage,
        onChunk: (String) -> Unit
    ): String {
        val prompt = content {
            text(
                "${language.promptDirective}\n" +
                    question.ifBlank { "Explain every concept, label, formula, and detail shown in this educational image clearly." }
            )
            image(inputBitmap)
        }
        val result = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val d = chunk.text
                if (!d.isNullOrEmpty()) {
                    sb.append(d)
                    onChunk(sb.toString())
                }
            }
            sb.toString()
        }
        if (result.isBlank()) throw IllegalStateException("AI returned an empty analysis.")
        return result
    }

    // 4. AI Text Correction (Hindi, English, Hinglish)
    suspend fun correctText(
        inputText: String,
        language: TutorLanguage,
        mode: String // Grammar Fix | Rewrite Clearly | Academic Tone | Exam Answer Polish
    ): TextCorrectionResult {
        val prompt = buildString {
            append("Mode: $mode\n")
            append("Target Language: ${language.label} (preserve Hindi Devanagari if input is Hindi, English if English, or Hinglish if Hinglish unless clearly requested).\n")
            append("Correct spelling, grammar, punctuation, and sentence flow. Keep exact factual meaning.\n\n")
            append("--- TEXT TO CORRECT ---\n")
            append(inputText.take(12000))
        }
        val raw = runWithFallback(primaryCorrectionModel, fallbackCorrectionModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val obj = JSONObject(raw)
        val arr = obj.optJSONArray("improvements") ?: JSONArray()
        val improvements = (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        val corrected = obj.optString("correctedText").trim()
        if (corrected.isBlank()) throw IllegalStateException("AI returned an empty correction.")
        return TextCorrectionResult(
            correctedText = corrected,
            summary = obj.optString("summary", "Text refined for clarity and accuracy."),
            improvements = improvements,
            detectedLanguage = obj.optString("detectedLanguage", language.label)
        )
    }

    // 5. Live Interactive Whiteboard Lesson Generation (step-by-step equations + vector diagrams)
    suspend fun generateWhiteboardLesson(
        subject: String,
        problemText: String,
        attachedImage: Bitmap?,
        language: TutorLanguage
    ): Pair<String, List<WhiteboardStep>> {
        val promptContent = content {
            text(
                "Subject: $subject\n" +
                    "Language for narration & explanations: ${language.label}. ${language.promptDirective}\n" +
                    "Solve and teach this problem step by step on a live interactive whiteboard:\n" +
                    problemText.ifBlank { "Solve the problem shown in the attached image carefully step by step." } +
                    "\nMake sure each step builds visually with equations, exact calculations, and simple normalized (0.05..0.95) diagram shapes/arrows/axes/parabola/wave elements."
            )
            if (attachedImage != null) {
                image(attachedImage)
            }
        }
        val raw = runWithFallback(primaryWhiteboardModel, fallbackWhiteboardModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val obj = JSONObject(raw)
        val title = obj.optString("title", "$subject Problem Breakdown")
        val stepsArr = obj.optJSONArray("steps") ?: JSONArray()
        val steps = (0 until stepsArr.length()).mapNotNull { idx ->
            val so = stepsArr.optJSONObject(idx) ?: return@mapNotNull null
            val elemsArr = so.optJSONArray("elements") ?: JSONArray()
            val elems = (0 until elemsArr.length()).mapNotNull { j ->
                val eo = elemsArr.optJSONObject(j) ?: return@mapNotNull null
                BoardElement(
                    type = eo.optString("type", "text").lowercase(),
                    x1 = eo.optDouble("x1", 0.1).toFloat().coerceIn(0.03f, 0.97f),
                    y1 = eo.optDouble("y1", 0.15).toFloat().coerceIn(0.03f, 0.97f),
                    x2 = eo.optDouble("x2", 0.6).toFloat().coerceIn(0.03f, 0.97f),
                    y2 = eo.optDouble("y2", 0.5).toFloat().coerceIn(0.03f, 0.97f),
                    radius = eo.optDouble("radius", 0.08).toFloat().coerceIn(0.02f, 0.4f),
                    label = eo.optString("label", ""),
                    colorHex = eo.optString("colorHex", "#38BDF8")
                        .takeIf { Regex("^#[0-9A-Fa-f]{6}$").matches(it) } ?: "#38BDF8"
                )
            }
            WhiteboardStep(
                stepNumber = so.optInt("stepNumber", idx + 1),
                title = so.optString("title", "Step ${idx + 1}"),
                equation = so.optString("equation", ""),
                calculation = so.optString("calculation", ""),
                narration = so.optString("narration", ""),
                elements = elems
            )
        }
        if (steps.isEmpty()) throw IllegalStateException("AI could not generate whiteboard teaching steps.")
        return title to steps
    }

    // 5b. Live Whiteboard Follow-up Question (sees board snapshot + step context)
    suspend fun askWhiteboardDoubt(
        question: String,
        currentStep: WhiteboardStep?,
        boardSnapshot: Bitmap?,
        language: TutorLanguage
    ): String {
        val promptContent = content {
            text(
                "You are teaching on a live interactive whiteboard. ${language.promptDirective}\n" +
                    (if (currentStep != null) {
                        "Current Step ${currentStep.stepNumber}: ${currentStep.title}\n" +
                            "Equation: ${currentStep.equation}\n" +
                            "Calculation: ${currentStep.calculation}\n"
                    } else "") +
                    "Student's live question: $question\n" +
                    "Answer clearly, concisely (2–5 sentences), and reference any handwriting or diagram visible on the board snapshot if present."
            )
            if (boardSnapshot != null) {
                image(boardSnapshot)
            }
        }
        val reply = runWithFallback(primaryVoiceModel, fallbackVoiceModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (reply.isBlank()) throw IllegalStateException("Empty tutor reply.")
        return reply
    }
}
