package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GeneratedQuestion
import com.example.data.NcertCatalog
import com.example.data.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlowingCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.subjectColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxEmerald
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxNavyStroke
import com.example.ui.theme.MedxRose
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionMakerScreen(
    prefillSubject: String,
    prefillChapter: String,
    questionsState: UiState<List<GeneratedQuestion>>,
    onGenerate: (subject: String, chapter: String, topic: String, difficulty: String, format: String, count: Int, focus: String) -> Unit,
    onSaveSet: (title: String, subject: String, chapter: String, difficulty: String, format: String, questions: List<GeneratedQuestion>) -> Unit,
    onLaunchAsMockTest: (title: String, subject: String, chapter: String, questions: List<GeneratedQuestion>) -> Unit
) {
    var subject by remember { mutableStateOf(prefillSubject.ifBlank { "Biology" }) }
    val chapters = remember(subject) { NcertCatalog.chaptersFor(subject) }
    var chapter by remember { mutableStateOf(prefillChapter.ifBlank { chapters.firstOrNull()?.title.orEmpty() }) }
    var topic by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf("NEET") }
    var format by remember { mutableStateOf("MCQ") }
    var countSlider by remember { mutableFloatStateOf(5f) }
    var customFocus by remember { mutableStateOf("") }
    var chapterMenuExpanded by remember { mutableStateOf(false) }

    val selectedAnswers = remember { mutableStateMapOf<String, String>() }
    val revealedSolutions = remember { mutableStateMapOf<String, Boolean>() }
    var showAnswerKey by remember { mutableStateOf(false) }

    LaunchedEffect(prefillSubject, prefillChapter) {
        if (prefillSubject in NcertCatalog.subjects) {
            subject = prefillSubject
        }
        val list = NcertCatalog.chaptersFor(subject)
        chapter = list.firstOrNull { it.title == prefillChapter }?.title ?: list.firstOrNull()?.title.orEmpty()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(
                title = "AI Question Maker",
                subtitle = "Original NCERT-aligned practice • Zero fabricated PYQ labels"
            )
        }

        // Configuration Card
        item {
            GlowingCard(glowColor = subjectColor(subject)) {
                Text("Subject", style = MaterialTheme.typography.labelLarge, color = MedxTextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NcertCatalog.subjects.forEach { s ->
                        val active = subject == s
                        FilterChip(
                            selected = active,
                            onClick = {
                                subject = s
                                chapter = NcertCatalog.chaptersFor(s).firstOrNull()?.title.orEmpty()
                                topic = ""
                            },
                            label = { Text(s) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = subjectColor(s).copy(alpha = 0.25f),
                                selectedLabelColor = subjectColor(s)
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                ExposedDropdownMenuBox(
                    expanded = chapterMenuExpanded,
                    onExpandedChange = { chapterMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = chapter,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Chapter") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(chapterMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = chapterMenuExpanded,
                        onDismissRequest = { chapterMenuExpanded = false }
                    ) {
                        chapters.forEach { ch ->
                            DropdownMenuItem(
                                text = { Text("Ch ${ch.chapterNumber}: ${ch.title} (Class ${ch.classLevel})") },
                                onClick = {
                                    chapter = ch.title
                                    topic = ""
                                    chapterMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                val topics = remember(subject, chapter) { NcertCatalog.topicsFor(subject, chapter) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    topics.forEach { t ->
                        FilterChip(
                            selected = topic == t,
                            onClick = { topic = if (topic == t) "" else t },
                            label = { Text(t, style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Difficulty", style = MaterialTheme.typography.labelLarge, color = MedxTextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NcertCatalog.difficulties.forEach { d ->
                        FilterChip(
                            selected = difficulty == d,
                            onClick = { difficulty = d },
                            label = { Text(d) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("Question Format", style = MaterialTheme.typography.labelLarge, color = MedxTextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NcertCatalog.questionFormats.forEach { f ->
                        FilterChip(
                            selected = format == f,
                            onClick = { format = f },
                            label = { Text(f) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Question Count", style = MaterialTheme.typography.labelLarge, color = MedxTextSecondary)
                    Text(
                        "${countSlider.toInt()} Questions",
                        style = MaterialTheme.typography.titleMedium,
                        color = MedxElectricBlue
                    )
                }
                Slider(
                    value = countSlider,
                    onValueChange = { countSlider = it },
                    valueRange = 3f..15f,
                    steps = 11,
                    colors = SliderDefaults.colors(
                        thumbColor = MedxElectricBlue,
                        activeTrackColor = MedxRoyalViolet
                    )
                )

                OutlinedTextField(
                    value = customFocus,
                    onValueChange = { customFocus = it },
                    label = { Text("Optional focus (e.g. numericals, exceptions, graphs)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(Modifier.height(14.dp))
                GradientActionButton(
                    text = if (questionsState is UiState.Loading) "Generating Questions..." else "Generate ${countSlider.toInt()} Questions",
                    icon = Icons.Rounded.AutoAwesome,
                    isLoading = questionsState is UiState.Loading,
                    testTag = "generate_questions_button",
                    onClick = {
                        selectedAnswers.clear()
                        revealedSolutions.clear()
                        showAnswerKey = false
                        onGenerate(subject, chapter, topic, difficulty, format, countSlider.toInt(), customFocus)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Results Section
        when (questionsState) {
            is UiState.Idle -> item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Quiz,
                    title = "Ready to Generate Practice Sets",
                    description = "Choose a subject, chapter, difficulty (NEET to Olympiad), and format above. Every question includes concept explanations and derivations without fabricated exam-year tags."
                )
            }
            is UiState.Loading -> item {
                GlowingCard(glowColor = MedxElectricBlue) {
                    Text("Crafting original $difficulty $format questions for $chapter...", color = MedxTextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("Verifying concepts, options, and step-by-step derivations.", style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
                }
            }
            is UiState.Streaming -> Unit
            is UiState.Error -> item {
                ErrorBanner(
                    message = questionsState.message,
                    onRetry = {
                        onGenerate(subject, chapter, topic, difficulty, format, countSlider.toInt(), customFocus)
                    }
                )
            }
            is UiState.Success -> {
                val list = questionsState.data
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAnswerKey = !showAnswerKey },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (showAnswerKey) "Hide Key" else "Answer Key")
                        }
                        OutlinedButton(
                            onClick = {
                                onSaveSet("$subject — $chapter ($difficulty)", subject, chapter, difficulty, format, list)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Set")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (format == "MCQ" || format == "Assertion-Reason" || format == "Match the Following") {
                        GradientActionButton(
                            text = "Practice as Timed Mock Test",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = { onLaunchAsMockTest("$chapter Practice Test", subject, chapter, list) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "launch_practice_mock_button"
                        )
                    }
                }

                if (showAnswerKey) {
                    item {
                        GlowingCard(glowColor = MedxEmerald) {
                            Text("Quick Answer Key", style = MaterialTheme.typography.titleMedium, color = MedxEmerald)
                            Spacer(Modifier.height(8.dp))
                            list.forEachIndexed { idx, q ->
                                Text(
                                    "Q${idx + 1}: ${q.correctAnswer}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MedxTextPrimary
                                )
                            }
                        }
                    }
                }

                itemsIndexed(list, key = { idx, q -> "${q.id}_$idx" }) { idx, q ->
                    QuestionItemCard(
                        index = idx + 1,
                        question = q,
                        selectedOption = selectedAnswers[q.id],
                        solutionVisible = revealedSolutions[q.id] == true,
                        onSelectOption = { pick -> selectedAnswers[q.id] = pick },
                        onToggleSolution = {
                            revealedSolutions[q.id] = !(revealedSolutions[q.id] ?: false)
                        }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun QuestionItemCard(
    index: Int,
    question: GeneratedQuestion,
    selectedOption: String?,
    solutionVisible: Boolean,
    onSelectOption: (String) -> Unit,
    onToggleSolution: () -> Unit
) {
    val expectedLetter = question.correctAnswer.trim().take(1).uppercase()
    GlowingCard(glowColor = MedxElectricBlue) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MedxRoyalViolet.copy(alpha = 0.22f)
            ) {
                Text(
                    "Q$index • ${question.format}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MedxElectricBlue,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Text(
                question.difficulty,
                style = MaterialTheme.typography.labelMedium,
                color = MedxTextMuted
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            question.stem,
            style = MaterialTheme.typography.bodyLarge,
            color = MedxTextPrimary
        )

        if (question.options.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            question.options.forEachIndexed { oIdx, opt ->
                val letter = ('A' + oIdx).toString()
                val picked = selectedOption == letter
                val isCorrect = letter == expectedLetter
                val showJudge = selectedOption != null
                val borderColor = when {
                    showJudge && picked && isCorrect -> MedxEmerald
                    showJudge && picked && !isCorrect -> MedxRose
                    showJudge && isCorrect -> MedxEmerald.copy(alpha = 0.6f)
                    picked -> MedxElectricBlue
                    else -> MedxNavyStroke
                }
                val bgColor = when {
                    showJudge && picked && isCorrect -> MedxEmerald.copy(alpha = 0.14f)
                    showJudge && picked && !isCorrect -> MedxRose.copy(alpha = 0.14f)
                    else -> MedxNavyElevated
                }
                Surface(
                    onClick = { onSelectOption(letter) },
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            opt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MedxTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (showJudge && isCorrect) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct", tint = MedxEmerald, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            onClick = onToggleSolution,
            shape = RoundedCornerShape(10.dp),
            color = Color.Transparent,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    if (solutionVisible) "Hide Detailed Solution" else "View Answer, Explanation & Derivation",
                    style = MaterialTheme.typography.labelLarge,
                    color = MedxElectricBlue
                )
                Icon(
                    if (solutionVisible) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MedxElectricBlue
                )
            }
        }

        AnimatedVisibility(visible = solutionVisible) {
            Column(modifier = Modifier.padding(top = 6.dp)) {
                Text(
                    "Answer: ${question.correctAnswer}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MedxEmerald
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    question.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MedxTextSecondary
                )
                if (question.derivation.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MedxNavyElevated,
                        border = BorderStroke(1.dp, MedxNavyStroke)
                    ) {
                        Text(
                            "Derivation:\n${question.derivation}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MedxTextPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}
