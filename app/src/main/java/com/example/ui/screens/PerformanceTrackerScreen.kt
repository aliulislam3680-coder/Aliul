package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.NcertCatalog
import com.example.data.NcertProgress
import com.example.data.TestResult
import com.example.data.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlowingCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.subjectColor
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxEmerald
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxNavyStroke
import com.example.ui.theme.MedxRose
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary

@Composable
fun PerformanceTrackerScreen(
    resultsState: UiState<List<TestResult>>,
    ncertProgressState: UiState<List<NcertProgress>>,
    onTakeMockTest: () -> Unit,
    onPracticeWeakTopic: (subject: String, topic: String) -> Unit
) {
    val results = (resultsState as? UiState.Success)?.data.orEmpty()
    val progress = (ncertProgressState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(
                title = "Performance Tracker",
                subtitle = "Live analytics from your completed tests & NCERT progress"
            )
        }

        if (results.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Insights,
                    title = "No Test History Yet",
                    description = "Complete your first Mock Test to unlock real accuracy trend graphs, subject breakdowns, and AI weak-topic recommendations.",
                    actionLabel = "Take First Mock Test",
                    onAction = onTakeMockTest
                )
            }
        } else {
            val avgAccuracy = results.map { it.accuracyPercent }.average().toInt()
            val bestScorePct = results.maxOfOrNull {
                if (it.maxScore > 0) ((it.score * 100) / it.maxScore).coerceIn(0, 100) else 0L
            } ?: 0L
            val totalCorrect = results.sumOf { it.correct }
            val totalAttempted = results.sumOf { it.attempted }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnalyticsTile("Tests", "${results.size}", MedxElectricBlue, Modifier.weight(1f))
                    AnalyticsTile("Avg Acc", "$avgAccuracy%", MedxEmerald, Modifier.weight(1f))
                    AnalyticsTile("Best %", "$bestScorePct%", MedxRoyalViolet, Modifier.weight(1f))
                    AnalyticsTile("Hits", "$totalCorrect/$totalAttempted", Color(0xFFF59E0B), Modifier.weight(1f))
                }
            }

            // Accuracy Trend Chart (Compose Canvas)
            item {
                GlowingCard(glowColor = MedxElectricBlue) {
                    Text("Accuracy Trend (%)", style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
                    Spacer(Modifier.height(10.dp))
                    val ordered = results.reversed().map { it.accuracyPercent.toFloat().coerceIn(0f, 100f) }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val pad = 18f

                        // Horizontal reference grid lines
                        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                            val yLine = h - pad - frac * (h - pad * 2)
                            drawLine(
                                color = Color(0xFF26345E),
                                start = Offset(0f, yLine),
                                end = Offset(w, yLine),
                                strokeWidth = 1.5f
                            )
                        }

                        if (ordered.size == 1) {
                            val yPt = h - pad - (ordered[0] / 100f) * (h - pad * 2)
                            drawCircle(color = MedxElectricBlue, radius = 9f, center = Offset(w / 2f, yPt))
                        } else if (ordered.size >= 2) {
                            val stepX = (w - pad * 2) / (ordered.size - 1)
                            val path = Path()
                            ordered.forEachIndexed { idx, value ->
                                val x = pad + idx * stepX
                                val y = h - pad - (value / 100f) * (h - pad * 2)
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(
                                path = path,
                                brush = Brush.horizontalGradient(listOf(MedxElectricBlue, MedxRoyalViolet)),
                                style = Stroke(width = 6f, cap = StrokeCap.Round)
                            )
                            ordered.forEachIndexed { idx, value ->
                                val x = pad + idx * stepX
                                val y = h - pad - (value / 100f) * (h - pad * 2)
                                drawCircle(color = Color(0xFF070B19), radius = 9f, center = Offset(x, y))
                                drawCircle(color = MedxElectricBlue, radius = 5.5f, center = Offset(x, y))
                            }
                        }
                    }
                }
            }

            // Subject Breakdown
            item {
                GlowingCard(glowColor = MedxRoyalViolet) {
                    Text("Subject Accuracy Breakdown", style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
                    Spacer(Modifier.height(10.dp))
                    NcertCatalog.subjects.forEach { subj ->
                        val matching = results.filter { it.subject.equals(subj, ignoreCase = true) }
                        val acc = if (matching.isNotEmpty()) matching.map { it.accuracyPercent }.average().toInt() else 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(subj, style = MaterialTheme.typography.bodyMedium, color = MedxTextPrimary)
                            Text(
                                if (matching.isEmpty()) "No attempts" else "$acc% (${matching.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = subjectColor(subj)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { acc / 100f },
                            color = subjectColor(subj),
                            trackColor = MedxNavyElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }

            // Weak Topics Action List
            val weakTopics = results.flatMap { r -> r.weakTopics.map { t -> r.subject to t } }.distinct().take(6)
            if (weakTopics.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Topics to Reinforce",
                        subtitle = "Tap any topic to generate targeted practice questions"
                    )
                }
                items(weakTopics) { (subj, topic) ->
                    GlowingCard(
                        glowColor = MedxRose,
                        onClick = {
                            onPracticeWeakTopic(
                                if (subj in NcertCatalog.subjects) subj else "Biology",
                                topic
                            )
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(topic, style = MaterialTheme.typography.titleSmall, color = MedxTextPrimary)
                                Text("Subject: $subj", style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MedxElectricBlue.copy(0.18f),
                                border = BorderStroke(1.dp, MedxElectricBlue.copy(0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    androidx.compose.material3.Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MedxElectricBlue, modifier = Modifier.width(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Drill", style = MaterialTheme.typography.labelLarge, color = MedxElectricBlue)
                                }
                            }
                        }
                    }
                }
            }

            // Recent Test History
            item {
                SectionHeader(title = "Recent Attempts")
            }
            items(results.take(10), key = { it.id }) { res ->
                GlowingCard(glowColor = subjectColor(res.subject)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(res.title, style = MaterialTheme.typography.titleSmall, color = MedxTextPrimary)
                            Text(
                                "${res.correct} correct • ${res.incorrect} wrong • ${res.accuracyPercent}% accuracy",
                                style = MaterialTheme.typography.bodySmall,
                                color = MedxTextSecondary
                            )
                        }
                        Text(
                            "${res.score}/${res.maxScore}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MedxElectricBlue
                        )
                    }
                }
            }
        }

        // NCERT Syllabus Mastery Summary (always real)
        item {
            val mastered = progress.count { it.status == "mastered" }
            val revised = progress.count { it.status == "revised" }
            val total = NcertCatalog.chapters.size
            GlowingCard(glowColor = MedxEmerald) {
                Text("NCERT Syllabus Completion", style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "$mastered Mastered • $revised Revised • $total Total Chapters",
                    style = MaterialTheme.typography.bodySmall,
                    color = MedxTextSecondary
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (mastered + revised * 0.5f) / total.coerceAtLeast(1) },
                    color = MedxEmerald,
                    trackColor = MedxNavyElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AnalyticsTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MedxNavyElevated,
        border = BorderStroke(1.dp, color.copy(0.4f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MedxTextMuted)
        }
    }
}
