package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.NcertCatalog
import com.example.data.NcertChapter
import com.example.data.NcertProgress
import com.example.data.UiState
import com.example.ui.components.A4PaperPreview
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlowingCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.subjectColor
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxEmerald
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxNavyStroke
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary

@Composable
fun NcertExplorerScreen(
    progressState: UiState<List<NcertProgress>>,
    explainState: UiState<String>,
    onExplainChapter: (NcertChapter) -> Unit,
    onClearExplain: () -> Unit,
    onUpdateProgress: (NcertChapter, status: String, bookmarked: Boolean) -> Unit,
    onOpenQuestionMaker: (subject: String, chapter: String) -> Unit,
    onOpenNotesStudio: (subject: String, chapter: String) -> Unit
) {
    var selectedSubject by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var explainedChapter by remember { mutableStateOf<NcertChapter?>(null) }

    val progressMap = remember(progressState) {
        (progressState as? UiState.Success)?.data?.associateBy { it.chapter } ?: emptyMap()
    }

    val filteredChapters = remember(selectedSubject, searchQuery) {
        NcertCatalog.chaptersFor(selectedSubject).filter { ch ->
            searchQuery.isBlank() ||
                ch.title.contains(searchQuery, ignoreCase = true) ||
                ch.unit.contains(searchQuery, ignoreCase = true) ||
                ch.topics.any { it.contains(searchQuery, ignoreCase = true) }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(
                title = "NCERT Explorer",
                subtitle = "Class 11 & 12 PCB chapters • Track mastery & launch AI guides"
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search chapter, unit, or topic...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf("All") + NcertCatalog.subjects).forEach { s ->
                    FilterChip(
                        selected = selectedSubject == s,
                        onClick = { selectedSubject = s },
                        label = { Text(s) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        // Live AI Concept Guide Panel (when triggered)
        val activeChapter = explainedChapter
        if (activeChapter != null && explainState !is UiState.Idle) {
            item {
                val ch = activeChapter
                GlowingCard(glowColor = subjectColor(ch.subject)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AI NCERT Guide: ${ch.title}", style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
                            Text("Class ${ch.classLevel} ${ch.subject}", style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
                        }
                        IconButton(onClick = { explainedChapter = null; onClearExplain() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close guide", tint = MedxTextSecondary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    when (explainState) {
                        is UiState.Loading -> Text("Preparing concept guide...", color = MedxElectricBlue)
                        is UiState.Streaming -> A4PaperPreview(ch.title, ch.subject, explainState.partialText.lines(), 1, 1)
                        is UiState.Success -> A4PaperPreview(ch.title, ch.subject, explainState.data.lines(), 1, 1)
                        is UiState.Error -> ErrorBanner(explainState.message)
                        is UiState.Idle -> Unit
                    }
                }
            }
        }

        items(filteredChapters, key = { it.id }) { ch ->
            val prog = progressMap[ch.title]
            val currentStatus = prog?.status ?: "not_started"
            val bookmarked = prog?.bookmarked ?: false
            val accent = subjectColor(ch.subject)
            val statuses = listOf("not_started" to "New", "reading" to "Reading", "revised" to "Revised", "mastered" to "Mastered")

            GlowingCard(glowColor = accent) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(shape = RoundedCornerShape(6.dp), color = accent.copy(0.18f)) {
                                Text(
                                    "Class ${ch.classLevel} • ${ch.subject}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = MedxNavyElevated, border = BorderStroke(1.dp, MedxNavyStroke)) {
                                Text(
                                    "${ch.weightage} Yield",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MedxTextMuted,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Ch ${ch.chapterNumber}: ${ch.title}", style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
                        Text(ch.topics.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
                    }
                    IconButton(onClick = { onUpdateProgress(ch, currentStatus, !bookmarked) }) {
                        Icon(
                            if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Bookmark chapter",
                            tint = if (bookmarked) MedxElectricBlue else MedxTextMuted
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    statuses.forEach { (key, label) ->
                        val active = currentStatus == key
                        FilterChip(
                            selected = active,
                            onClick = { onUpdateProgress(ch, key, bookmarked) },
                            label = { Text(label, color = if (active && key == "mastered") MedxEmerald else MedxTextPrimary) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            explainedChapter = ch
                            onExplainChapter(ch)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("AI Guide")
                    }
                    OutlinedButton(
                        onClick = { onOpenQuestionMaker(ch.subject, ch.title) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("MCQs")
                    }
                    OutlinedButton(
                        onClick = { onOpenNotesStudio(ch.subject, ch.title) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Notes")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
