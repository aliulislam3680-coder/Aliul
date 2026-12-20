package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ExactConversionReport
import com.example.data.GeneratedQuestion
import com.example.data.PageExtractionRecord
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "MedxAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class MedxAiService {

    private val questionSystemInstruction = content {
        text(
            "You are MEDXALIUL AI, a rigorous medical and science educator for NEET/JEE/Olympiad preparation. " +
                "Generate original, scientifically accurate questions strictly aligned to NCERT and standard exam syllabi. " +
                "CRITICAL: NEVER fabricate PYQ labels, exam years, or source exam tags (e.g., never write 'NEET 2021', 'AIPMT', etc.). " +
                "Use crisp Unicode scientific notation (e.g. α, β, Δ, λ, μ, π, Ω, ∫, ∑, √, →, ⇌, °, m², cm⁻³). " +
                "Always provide complete explanations and step-by-step derivations where applicable."
        )
    }

    private val questionsResponseSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "stem" to Schema.string(description = "Full question prompt including assertion/reason or match lists if applicable."),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer choices labeled A, B, C, D (or empty array for Numerical)."
                        ),
                        "correctAnswer" to Schema.string(description = "Option letter (A/B/C/D) or exact numerical value with units."),
                        "explanation" to Schema.string(description = "Detailed concept-based explanation."),
                        "derivation" to Schema.string(description = "Step-by-step mathematical or logical derivation."),
                        "topic" to Schema.string(description = "Specific NCERT sub-topic tested."),
                        "format" to Schema.string(description = "Question format.")
                    )
                ),
                description = "List of generated original practice questions."
            )
        )
    )

    private val styleResponseSchema = Schema.obj(
        properties = mapOf(
            "accentHex" to Schema.string(description = "Primary ink/highlight hex color like #38BDF8 or #2563EB or #7C3AED."),
            "styleNotes" to Schema.string(description = "Concise visual description of heading style, spacing, bullet markers, and color usage.")
        )
    )

    private fun textModel(modelName: String, level: ThinkingLevel, systemPrompt: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPrompt) },
            generationConfig = generationConfig {
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryNotesModel by lazy {
        textModel(
            PRIMARY_MODEL, ThinkingLevel.LOW,
            "You are MEDXALIUL AI Notes Studio, an expert medical educator. " +
                "Produce crisp, structured, A4-ready study notes using clean markdown: " +
                "'# ' for main title, '## ' for section headers, '### ' for subheaders, " +
                "'[FORMULA] ...' for equations/formulas using Unicode symbols (α, β, Δ, λ, μ, Ω, →, ⇌, √, ∫), " +
                "'[DIAGRAM] Title | Description of visual/labeled flowchart/graph' for diagrams, " +
                "'[TABLE] col1 | col2 | col3' for comparison rows, and '[CALLOUT] ...' for high-yield NEET tips. " +
                "Never fabricate PYQ tags or examination years."
        )
    }

    private val fallbackNotesModel by lazy {
        textModel(
            FALLBACK_MODEL, ThinkingLevel.MINIMAL,
            "You are MEDXALIUL AI Notes Studio, an expert medical educator. " +
                "Produce crisp, structured, A4-ready study notes using clean markdown: " +
                "'# ' for main title, '## ' for section headers, '### ' for subheaders, " +
                "'[FORMULA] ...' for equations/formulas using Unicode symbols, " +
                "'[DIAGRAM] Title | Description' for diagrams, " +
                "'[TABLE] col1 | col2 | col3' for comparison rows, and '[CALLOUT] ...' for high-yield NEET tips. " +
                "Never fabricate PYQ tags or examination years."
        )
    }

    private val primaryQuestionsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            systemInstruction = questionSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = questionsResponseSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackQuestionsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            systemInstruction = questionSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = questionsResponseSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val primaryExactModel by lazy {
        textModel(
            PRIMARY_MODEL, ThinkingLevel.LOW,
            "You are the MEDXALIUL Exact Handwritten Notes Conversion Engine. " +
                "STRICT FIDELITY RULES:\n" +
                "1. Extract ALL educational content page-by-page preserving exact original wording and sequence.\n" +
                "2. Preserve EVERY MCQ stem and ALL options (A, B, C, D) verbatim.\n" +
                "3. Preserve formulas, symbols, units, chemical equations using exact Unicode.\n" +
                "4. Represent diagrams, tables, and graphs using '[DIAGRAM] Title | Detailed labeled description' and '[TABLE] ...'.\n" +
                "5. NEVER invent, paraphrase away, or silently omit original educational content.\n" +
                "6. If ANY text, symbol, equation, option, or diagram is illegible, blurred, cropped, or uncertain, " +
                "emit '[FLAG] Reason & approximate location' instead of guessing.\n" +
                "7. Never claim 100% accuracy."
        )
    }

    private val fallbackExactModel by lazy {
        textModel(
            FALLBACK_MODEL, ThinkingLevel.MINIMAL,
            "You are the MEDXALIUL Exact Handwritten Notes Conversion Engine. " +
                "Extract ALL educational content verbatim preserving order, MCQs & options, formulas, and diagrams ('[DIAGRAM] Title | Description'). " +
                "Mark unreadable/uncertain segments with '[FLAG] Reason & location'. Never invent content or claim 100% accuracy."
        )
    }

    private val primaryStyleModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = styleResponseSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackStyleModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = styleResponseSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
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
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    // 1. AI Question Maker (strict JSON schema, no fabricated PYQ labels)
    suspend fun generateQuestions(
        subject: String,
        chapter: String,
        topic: String,
        difficulty: String,
        format: String,
        count: Int,
        customFocus: String
    ): List<GeneratedQuestion> {
        val prompt = buildString {
            append("Generate exactly $count original practice questions.\n")
            append("Subject: $subject\n")
            append("Chapter: $chapter\n")
            if (topic.isNotBlank()) append("Topic Focus: $topic\n")
            append("Difficulty Level: $difficulty\n")
            append("Required Format: $format\n")
            if (format == "Assertion-Reason") {
                append("Include Assertion (A) and Reason (R) clearly inside 'stem', and provide standard 4 A/R options.\n")
            } else if (format == "Match the Following") {
                append("Include Column I and Column II cleanly inside 'stem', and 4 matching code options (A-D).\n")
            } else if (format == "Numerical") {
                append("Leave 'options' empty and give the exact numerical answer with units in 'correctAnswer'.\n")
            } else {
                append("Provide exactly 4 distinct options labeled 'A. ...', 'B. ...', 'C. ...', 'D. ...'.\n")
            }
            if (customFocus.isNotBlank()) append("Additional Guidance: $customFocus\n")
            append("Do NOT include fabricated exam years or PYQ labels.")
        }

        val rawJson = runWithFallback(primaryQuestionsModel, fallbackQuestionsModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty question set.")
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("questions") ?: JSONArray()
        val parsed = mutableListOf<GeneratedQuestion>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val optsArr = obj.optJSONArray("options") ?: JSONArray()
            val opts = (0 until optsArr.length()).mapNotNull { idx ->
                optsArr.optString(idx).takeIf { it.isNotBlank() }
            }
            parsed.add(
                GeneratedQuestion(
                    id = UUID.randomUUID().toString(),
                    stem = obj.optString("stem").trim(),
                    options = opts,
                    correctAnswer = obj.optString("correctAnswer").trim(),
                    explanation = obj.optString("explanation").trim(),
                    derivation = obj.optString("derivation").trim(),
                    topic = obj.optString("topic").ifBlank { chapter }.trim(),
                    format = obj.optString("format").ifBlank { format }.trim(),
                    difficulty = difficulty
                )
            )
        }
        if (parsed.isEmpty()) throw IllegalStateException("Could not parse any valid questions from AI response.")
        return parsed
    }

    // 2. AI Notes Studio (streaming)
    suspend fun streamNotes(
        prompt: String,
        subject: String,
        chapter: String,
        onChunk: (String) -> Unit
    ): String {
        val fullPrompt = buildString {
            append("Subject: $subject | Chapter: $chapter\n")
            append("Task: $prompt\n")
            append("Structure the output for clean A4 educational PDF pages with formulas, key comparison tables, labeled diagram placeholders, and high-yield exam takeaways.")
        }
        return streamWithFallback(primaryNotesModel, fallbackNotesModel, content { text(fullPrompt) }, onChunk)
    }

    // 3. AI-assisted Edit (Document Editor / Notes Studio)
    suspend fun assistEditDocument(
        currentContent: String,
        instruction: String,
        onChunk: (String) -> Unit
    ): String {
        val prompt = buildString {
            append("Instruction: $instruction\n")
            append("Keep all scientific symbols accurate and preserve the structured tags ('# ', '## ', '[FORMULA]', '[DIAGRAM]', '[TABLE]', '[CALLOUT]', '[FLAG]').\n\n")
            append("--- CURRENT DOCUMENT ---\n")
            append(currentContent.take(30000))
        }
        return streamWithFallback(primaryNotesModel, fallbackNotesModel, content { text(prompt) }, onChunk)
    }

    // 4. NCERT Chapter Concept Explainer (streaming)
    suspend fun explainNcertChapter(
        subject: String,
        classLevel: String,
        chapter: String,
        topics: List<String>,
        onChunk: (String) -> Unit
    ): String {
        val prompt = buildString {
            append("Create a crisp NCERT-aligned chapter mastery guide for Class $classLevel $subject — '$chapter'.\n")
            append("Must cover: ${topics.joinToString(", ")}.\n")
            append("Include: (1) Big-picture intuition, (2) Essential formulas/reactions/pathways, (3) Common NEET conceptual traps, and (4) Rapid revision checklist.")
        }
        return streamWithFallback(primaryNotesModel, fallbackNotesModel, content { text(prompt) }, onChunk)
    }

    // 5. Smart File Converter (multimodal with images/text/PDF bytes)
    suspend fun convertFiles(
        outputFormat: String,
        customPrompt: String,
        textContext: String,
        bitmaps: List<Bitmap>,
        inlineBlobs: List<Triple<ByteArray, String, String>>,
        onChunk: (String) -> Unit
    ): String {
        val multimodalPrompt = content {
            text(
                "Convert the provided source study file(s) into: $outputFormat.\n" +
                    (if (customPrompt.isNotBlank()) "User instructions: $customPrompt\n" else "") +
                    "Preserve scientific accuracy, formulas, diagrams (describe clearly with '[DIAGRAM] Title | Description'), and structured A4 formatting.\n" +
                    "Flag any unreadable sections with '[FLAG] ...' instead of inventing content."
            )
            if (textContext.isNotBlank()) {
                text("\n--- EXTRACTED TEXT SOURCES ---\n${textContext.take(40000)}")
            }
            bitmaps.take(6).forEach { bmp -> image(bmp) }
            inlineBlobs.take(3).forEach { (bytes, mime, label) ->
                text("\nAttached file: $label")
                inlineData(bytes, mime)
            }
        }
        return streamWithFallback(primaryNotesModel, fallbackNotesModel, multimodalPrompt, onChunk)
    }

    // 6. Reference Handwriting Style Analysis
    suspend fun analyzeReferenceStyle(referenceBitmap: Bitmap): Pair<String, String> {
        val prompt = content {
            text(
                "Inspect this handwritten reference note image and identify:\n" +
                    "1. 'accentHex': the dominant ink/highlight accent color in #RRGGBB format (readable on white A4 paper, e.g. #1D4ED8, #7C3AED, #0F766E).\n" +
                    "2. 'styleNotes': concise description of heading underline style, bullet markers, color coding, and spacing rhythm."
            )
            image(referenceBitmap)
        }
        return try {
            val raw = runWithFallback(primaryStyleModel, fallbackStyleModel) { model ->
                val buf = StringBuilder()
                model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
                buf.toString()
            }
            val obj = JSONObject(raw)
            val hex = obj.optString("accentHex").takeIf { Regex("^#[0-9A-Fa-f]{6}$").matches(it) } ?: "#2563EB"
            val notes = obj.optString("styleNotes").ifBlank { "Clean structured handwritten hierarchy with accent headings." }
            hex to notes
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Reference style analysis fallback", e)
            "#2563EB" to "Clean handwritten hierarchy with electric-blue headings (style auto-fallback)."
        }
    }

    // 7. Exact Handwritten Notes Conversion (Page-by-page + real programmatic verification report)
    suspend fun exactConvertPdfPages(
        pageBitmaps: List<Bitmap>,
        referenceBitmap: Bitmap?,
        customInstruction: String,
        onProgress: (Int, Int, String) -> Unit
    ): Pair<String, ExactConversionReport> {
        onProgress(0, pageBitmaps.size, "Analyzing reference handwriting style...")
        val (accentHex, styleNotes) = if (referenceBitmap != null) {
            analyzeReferenceStyle(referenceBitmap)
        } else {
            "#2563EB" to "Default clean MEDXALIUL blue-ink academic note style."
        }

        val combinedBuilder = StringBuilder()
        combinedBuilder.append("# MEDXALIUL Exact Converted Study Notes\n")
        combinedBuilder.append("[CALLOUT] Style Profile ($accentHex): $styleNotes\n")

        val pageRecords = mutableListOf<PageExtractionRecord>()
        val allFlags = mutableListOf<String>()
        var totalWords = 0
        var totalParagraphs = 0
        var totalMcqs = 0
        var totalValidMcqs = 0
        var totalFormulas = 0
        var totalDiagrams = 0
        var overflowWarnings = 0

        pageBitmaps.forEachIndexed { index, pageBmp ->
            val pageNum = index + 1
            onProgress(pageNum, pageBitmaps.size, "Extracting page $pageNum of ${pageBitmaps.size} verbatim...")

            val prompt = content {
                text(
                    "EXACT CONVERSION — PAGE $pageNum of ${pageBitmaps.size}.\n" +
                        "Extract ALL visible educational content from this page verbatim in exact reading order.\n" +
                        "Preserve every MCQ and all options (A/B/C/D), formulas/symbols/equations, tables, and diagrams.\n" +
                        "Mark uncertain/illegible content with '[FLAG] Page $pageNum: <reason>'.\n" +
                        (if (customInstruction.isNotBlank()) "Additional instruction: $customInstruction\n" else "") +
                        "Use heading/formula/diagram/table markers. Do NOT summarize or omit any paragraph."
                )
                image(pageBmp)
                if (referenceBitmap != null && index == 0) {
                    text("Reference handwriting style image (match visual hierarchy and section emphasis ONLY — do NOT copy its text):")
                    image(referenceBitmap)
                }
            }

            val pageText = runWithFallback(primaryExactModel, fallbackExactModel) { model ->
                val buf = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buf.append(chunk.text.orEmpty())
                }
                buf.toString()
            }.trim()

            // Programmatic Verification Checks on this page
            val lines = pageText.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val wordCount = pageText.split(Regex("\\s+")).count { it.isNotBlank() }
            val paragraphCount = pageText.split(Regex("\n\\s*\n")).count { it.isNotBlank() }
            val mcqMatches = Regex("(?i)(?:^|\\n)\\s*(?:Q\\.?\\s*\\d+|\\d+[\\.)]\\s+[^\\n]{8,})").findAll(pageText).count()
            val optionMatches = Regex("(?m)^\\s*\\(?[A-Da-d][\\)\\.]\\s+").findAll(pageText).count()
            val validMcqEstimate = (optionMatches / 4).coerceAtMost(mcqMatches)
            val formulaCount = lines.count { it.startsWith("[FORMULA]") } +
                Regex("[αβγδΔλμΩ∫∑√⇌→±≤≥≠]|=").findAll(pageText).count().coerceAtMost(25)
            val diagramCount = lines.count { it.startsWith("[DIAGRAM]") || it.startsWith("[TABLE]") }
            val pageFlags = lines.filter { it.startsWith("[FLAG]") }.toMutableList()
            val overflowRisk = wordCount > 520 || lines.any { it.length > 180 }

            if (mcqMatches > validMcqEstimate && mcqMatches > 0) {
                pageFlags.add("Page $pageNum: Detected $mcqMatches question(s) with $optionMatches option marker(s); verify A–D completeness.")
            }
            if (wordCount < 15) {
                pageFlags.add("Page $pageNum: Very low extracted text ($wordCount words) — verify image clarity or diagram-only page.")
            }
            if (overflowRisk) {
                overflowWarnings++
                pageFlags.add("Page $pageNum: Dense content ($wordCount words) — review A4 pagination for overflow/clipping.")
            }

            allFlags.addAll(pageFlags)
            totalWords += wordCount
            totalParagraphs += paragraphCount
            totalMcqs += mcqMatches
            totalValidMcqs += validMcqEstimate
            totalFormulas += formulaCount
            totalDiagrams += diagramCount

            pageRecords.add(
                PageExtractionRecord(
                    pageNumber = pageNum,
                    extractedText = pageText,
                    wordCount = wordCount,
                    paragraphCount = paragraphCount,
                    mcqCount = mcqMatches,
                    validMcqOptionCount = validMcqEstimate,
                    formulaCount = formulaCount,
                    diagramCount = diagramCount,
                    overflowRisk = overflowRisk,
                    flaggedItems = pageFlags
                )
            )

            combinedBuilder.append("\n[PAGE_BREAK]\n")
            combinedBuilder.append("## Page $pageNum (Extracted Record)\n")
            combinedBuilder.append(pageText)
            combinedBuilder.append("\n")
        }

        val verificationNote = if (allFlags.isEmpty()) {
            "Automated structural checks found no missing MCQ options or overflow flags. Manual spot-check against original source PDF is still recommended before exam use (never assumed 100% error-free)."
        } else {
            "${allFlags.size} item(s) flagged for manual review. Automated checks cannot guarantee 100% fidelity — inspect flagged pages side-by-side in the Document Editor."
        }

        val report = ExactConversionReport(
            totalPages = pageBitmaps.size,
            totalWords = totalWords,
            totalParagraphs = totalParagraphs,
            mcqsDetected = totalMcqs,
            mcqsWithAllOptions = totalValidMcqs,
            formulasDetected = totalFormulas,
            diagramsDetected = totalDiagrams,
            overflowWarnings = overflowWarnings,
            detectedAccentHex = accentHex,
            styleNotes = styleNotes,
            flaggedForReview = allFlags,
            pageRecords = pageRecords,
            verificationNote = verificationNote
        )

        return combinedBuilder.toString().trim() to report
    }

    private suspend fun streamWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptContent: Content,
        onChunk: (String) -> Unit
    ): String {
        val result = runWithFallback(primary, fallback) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
        if (result.isBlank()) throw IllegalStateException("AI returned an empty response.")
        return result
    }
}
