package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.NcertCatalog
import com.example.data.QuestionSet
import com.example.data.UiState
import com.example.data.toGeneratedQuestions
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlowingCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MedxAmber
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxEmerald
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxNavyStroke
import com.example.ui.theme.MedxRose
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary
import com.example.viewmodel.ActiveMockTest
import kotlinx.coroutines.delay

@Composable
fun MockTestScreen(
    activeTest: ActiveMockTest?,
    generationState: UiState<Unit>,
    savedSetsState: UiState<List<QuestionSet>>,
    onGenerateAndStart: (subject: String, chapter: String, difficulty: String, count: Int, durationMinutes: Int) -> Unit,
    onStartFromSavedSet: (QuestionSet) -> Unit,
    onSelectAnswer: (Int, String) -> Unit,
    onToggleReview: (Int) -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onTickTimer: () -> Unit,
    onSubmitTest: () -> Unit,
    onCloseTest: () -> Unit
) {
    // Live countdown ticker
    LaunchedEffect(activeTest?.submitted, activeTest != null) {
        if (activeTest != null && !activeTest.submitted) {
            while (true) {
                delay(1000L)
                onTickTimer()
            }
        }
    }

    if (activeTest == null) {
        MockTestSetupView(
            generationState = generationState,
            savedSets = (savedSetsState as? UiState.Success)?.data.orEmpty(),
            onGenerateAndStart = onGenerateAndStart,
            onStartFromSavedSet = onStartFromSavedSet
        )
    } else if (!activeTest.submitted) {
        MockTestExamView(
            test = activeTest,
            onSelectAnswer = onSelectAnswer,
            onToggleReview = onToggleReview,
            onGoToQuestion = onGoToQuestion,
            onSubmitTest = onSubmitTest,
            onQuit = onCloseTest
        )
    } else {
        MockTestResultView(test = activeTest, onDone = onCloseTest)
    }
}

@Composable
private fun MockTestSetupView(
    generationState: UiState<Unit>,
    savedSets: List<QuestionSet>,
    onGenerateAndStart: (String, String, String, Int, Int) -> Unit,
    onStartFromSavedSet: (QuestionSet) -> Unit
) {
    var subject by remember { mutableStateOf("Full PCB") }
    var difficulty by remember { mutableStateOf("NEET") }
    var countSlider by remember { mutableFloatStateOf(5f) }
    var durationSlider by remember { mutableFloatStateOf(10f) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(
                title = "NEET Mock Test Engine",
                subtitle = "Standard +4 correct / −1 incorrect / 0 unattempted marking"
            )
        }

        item {
            GlowingCard(glowColor = MedxRoyalViolet) {
                Text("Test Configuration", style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
                Spacer(Modifier.height(10.dp))
                Text("Subject Scope", style = MaterialTheme.typography.labelLarge, color = MedxTextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("Full PCB") + NcertCatalog.subjects).forEach { s ->
                        FilterChip(
                            selected = subject == s,
                            onClick = { subject = s },
                            label = { Text(s) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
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

                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Questions", style = MaterialTheme.typography.labelLarge, color = MedxTextSecondary)
                    Text("${countSlider.toInt()} MCQs", color = MedxElectricBlue, style = MaterialTheme.typography.titleSmall)
                }
                Slider(
                    value = countSlider,
                    onValueChange = {
                        countSlider = it
                        durationSlider = (it * 1.5f).coerceIn(5f, 45f)
                    },
                    valueRange = 3f..15f,
                    steps = 11
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Timer Duration", style = MaterialTheme.typography.labelLarge, color = MedxTextSecondary)
                    Text("${durationSlider.toInt()} min", color = MedxElectricBlue, style = MaterialTheme.typography.titleSmall)
                }
                Slider(
                    value = durationSlider,
                    onValueChange = { durationSlider = it },
                    valueRange = 3f..45f
                )

                Spacer(Modifier.height(10.dp))
                GradientActionButton(
                    text = if (generationState is UiState.Loading) "Preparing Exam Paper..." else "Generate & Start Mock Test",
                    icon = Icons.Rounded.PlayArrow,
                    isLoading = generationState is UiState.Loading,
                    testTag = "start_mock_test_button",
                    onClick = {
                        onGenerateAndStart(subject, "", difficulty, countSlider.toInt(), durationSlider.toInt())
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (generationState is UiState.Error) {
            item { ErrorBanner(generationState.message) }
        }

        if (savedSets.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Launch Saved Question Set",
                    subtitle = "Take any practice set you saved from AI Question Maker"
                )
            }
            itemsIndexed(savedSets, key = { _, s -> s.id }) { _, set ->
                GlowingCard(glowColor = MedxElectricBlue, onClick = { onStartFromSavedSet(set) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(set.title, style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
                            Text(
                                "${set.subject} • ${set.difficulty} • ${set.questionCount} questions",
                                style = MaterialTheme.typography.bodySmall,
                                color = MedxTextSecondary
                            )
                        }
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Start saved test", tint = MedxElectricBlue)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun MockTestExamView(
    test: ActiveMockTest,
    onSelectAnswer: (Int, String) -> Unit,
    onToggleReview: (Int) -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onSubmitTest: () -> Unit,
    onQuit: () -> Unit
) {
    var showSubmitDialog by remember { mutableStateOf(false) }
    val q = test.questions.getOrNull(test.currentIndex) ?: return
    val mins = test.remainingSeconds / 60
    val secs = test.remainingSeconds % 60
    val timeStr = String.format("%02d:%02d", mins, secs)

    if (showSubmitDialog) {
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text("Submit Mock Test?") },
            text = {
                Text("Answered: ${test.answers.size} / ${test.questions.size}\nMarked for review: ${test.markedForReview.size}\n\nSubmit now to view your NEET scorecard and save analytics?")
            },
            confirmButton = {
                TextButton(onClick = { showSubmitDialog = false; onSubmitTest() }) { Text("Submit Test") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) { Text("Continue") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(test.title, style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
                Text("Q${test.currentIndex + 1} of ${test.questions.size}", style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (test.remainingSeconds < 60) MedxRose.copy(0.2f) else MedxElectricBlue.copy(0.16f),
                border = BorderStroke(1.dp, if (test.remainingSeconds < 60) MedxRose else MedxElectricBlue)
            ) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = if (test.remainingSeconds < 60) MedxRose else MedxElectricBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(timeStr, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = MedxTextPrimary)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        // Palette strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            test.questions.indices.forEach { idx ->
                val isCurrent = idx == test.currentIndex
                val answered = test.answers.containsKey(idx)
                val reviewed = idx in test.markedForReview
                val bg = when {
                    isCurrent -> MedxRoyalViolet
                    reviewed -> MedxAmber.copy(0.35f)
                    answered -> MedxEmerald.copy(0.35f)
                    else -> MedxNavyElevated
                }
                Surface(
                    onClick = { onGoToQuestion(idx) },
                    shape = RoundedCornerShape(10.dp),
                    color = bg,
                    border = BorderStroke(1.dp, if (isCurrent) MedxElectricBlue else MedxNavyStroke),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("${idx + 1}", style = MaterialTheme.typography.labelLarge, color = MedxTextPrimary)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                GlowingCard(glowColor = MedxElectricBlue) {
                    Text(q.stem, style = MaterialTheme.typography.bodyLarge, color = MedxTextPrimary)
                    Spacer(Modifier.height(12.dp))
                    val picked = test.answers[test.currentIndex]
                    q.options.forEachIndexed { oIdx, opt ->
                        val letter = ('A' + oIdx).toString()
                        val selected = picked == letter
                        Surface(
                            onClick = { onSelectAnswer(test.currentIndex, letter) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MedxElectricBlue.copy(0.22f) else MedxNavyElevated,
                            border = BorderStroke(1.5.dp, if (selected) MedxElectricBlue else MedxNavyStroke),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .heightIn(min = 50.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(opt, style = MaterialTheme.typography.bodyMedium, color = MedxTextPrimary, modifier = Modifier.weight(1f))
                                if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = MedxElectricBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onToggleReview(test.currentIndex) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    if (test.currentIndex in test.markedForReview) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Mark for review",
                    tint = MedxAmber
                )
            }
            OutlinedButton(
                onClick = { onGoToQuestion(test.currentIndex - 1) },
                enabled = test.currentIndex > 0,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Prev") }
            if (test.currentIndex < test.questions.lastIndex) {
                GradientActionButton(
                    text = "Next Question",
                    onClick = { onGoToQuestion(test.currentIndex + 1) },
                    modifier = Modifier.weight(1f)
                )
            } else {
                GradientActionButton(
                    text = "Submit Test",
                    onClick = { showSubmitDialog = true },
                    modifier = Modifier.weight(1f),
                    testTag = "submit_mock_test_button"
                )
            }
        }
        TextButton(onClick = onQuit, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Exit Test", color = MedxTextMuted)
        }
    }
}

@Composable
private fun MockTestResultView(test: ActiveMockTest, onDone: () -> Unit) {
    var correct = 0
    var incorrect = 0
    test.questions.forEachIndexed { idx, q ->
        val picked = test.answers[idx]?.trim()?.take(1)?.uppercase()
        val exp = q.correctAnswer.trim().take(1).uppercase()
        if (!picked.isNullOrBlank()) {
            if (picked == exp) correct++ else incorrect++
        }
    }
    val unattempted = test.questions.size - (correct + incorrect)
    val score = correct * 4 - incorrect
    val maxScore = test.questions.size * 4
    val accuracy = if (correct + incorrect > 0) (correct * 100) / (correct + incorrect) else 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(6.dp))
            GlowingCard(glowColor = MedxEmerald) {
                Text("NEET Scorecard", style = MaterialTheme.typography.headlineMedium, color = MedxTextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "$score / $maxScore",
                    style = MaterialTheme.typography.displayMedium,
                    color = MedxElectricBlue
                )
                Text("Accuracy: $accuracy% • Saved to Performance Tracker", style = MaterialTheme.typography.bodySmall, color = MedxEmerald)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Correct (+4): $correct", color = MedxEmerald, fontWeight = FontWeight.SemiBold)
                    Text("Wrong (−1): $incorrect", color = MedxRose, fontWeight = FontWeight.SemiBold)
                    Text("Skipped: $unattempted", color = MedxTextMuted)
                }
            }
        }

        itemsIndexed(test.questions) { idx, q ->
            val picked = test.answers[idx]?.trim()?.take(1)?.uppercase()
            val exp = q.correctAnswer.trim().take(1).uppercase()
            val statusColor = when {
                picked == null -> MedxTextMuted
                picked == exp -> MedxEmerald
                else -> MedxRose
            }
            GlowingCard(glowColor = statusColor) {
                Text(
                    "Q${idx + 1} • Your Answer: ${picked ?: "Skipped"} | Correct: $exp",
                    style = MaterialTheme.typography.labelLarge,
                    color = statusColor
                )
                Spacer(Modifier.height(6.dp))
                Text(q.stem, style = MaterialTheme.typography.bodyMedium, color = MedxTextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
            }
        }

        item {
            GradientActionButton(
                text = "Back to Mock Test Hub",
                onClick = onDone,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
