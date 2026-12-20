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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.NcertCatalog
import com.example.data.SavedPrompt
import com.example.data.UiState
import com.example.export.DocumentExporter
import com.example.ui.components.A4PaperPreview
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlowingCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.subjectColor
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesStudioScreen(
    prefillSubject: String,
    prefillChapter: String,
    notesState: UiState<String>,
    savedPromptsState: UiState<List<SavedPrompt>>,
    onGenerateNotes: (prompt: String, subject: String, chapter: String) -> Unit,
    onAiEdit: (currentContent: String, instruction: String) -> Unit,
    onSavePrompt: (title: String, subject: String, promptText: String) -> Unit,
    onDeletePrompt: (String) -> Unit,
    onMarkPromptUsed: (String) -> Unit,
    onOpenInEditor: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var subject by remember { mutableStateOf(prefillSubject.ifBlank { "Biology" }) }
    val chapters = remember(subject) { NcertCatalog.chaptersFor(subject) }
    var chapter by remember { mutableStateOf(prefillChapter.ifBlank { chapters.firstOrNull()?.title.orEmpty() }) }
    var chapterExpanded by remember { mutableStateOf(false) }
    var promptText by remember {
        mutableStateOf("Create high-yield A4 revision notes with key formulas, comparison tables, labeled diagram descriptions, and common NEET mistakes.")
    }
    var showSavePromptDialog by remember { mutableStateOf(false) }
    var newPromptTitle by remember { mutableStateOf("") }

    LaunchedEffect(prefillSubject, prefillChapter) {
        if (prefillSubject in NcertCatalog.subjects) subject = prefillSubject
        val list = NcertCatalog.chaptersFor(subject)
        chapter = list.firstOrNull { it.title == prefillChapter }?.title ?: list.firstOrNull()?.title.orEmpty()
    }

    val liveContent = when (notesState) {
        is UiState.Streaming -> notesState.partialText
        is UiState.Success -> notesState.data
        else -> ""
    }
    val prompts = (savedPromptsState as? UiState.Success)?.data.orEmpty()

    if (showSavePromptDialog) {
        AlertDialog(
            onDismissRequest = { showSavePromptDialog = false },
            title = { Text("Save Reusable Prompt") },
            text = {
                OutlinedTextField(
                    value = newPromptTitle,
                    onValueChange = { newPromptTitle = it },
                    label = { Text("Prompt Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPromptTitle.isNotBlank() && promptText.isNotBlank()) {
                            onSavePrompt(newPromptTitle, subject, promptText)
                            newPromptTitle = ""
                            showSavePromptDialog = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSavePromptDialog = false }) { Text("Cancel") }
            }
        )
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
                title = "AI Notes Studio",
                subtitle = "Gemini Canvas A4 workspace • Save & reuse prompts"
            )
        }

        // Saved Prompts Carousel
        if (prompts.isNotEmpty()) {
            item {
                Text("Saved Prompts", style = MaterialTheme.typography.labelLarge, color = MedxTextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    prompts.forEach { sp ->
                        Surface(
                            onClick = {
                                promptText = sp.promptText
                                onMarkPromptUsed(sp.id)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MedxNavyElevated,
                            border = BorderStroke(1.dp, MedxRoyalViolet.copy(0.45f)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(sp.title, style = MaterialTheme.typography.labelLarge, color = MedxTextPrimary)
                                IconButton(onClick = { onDeletePrompt(sp.id) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Delete prompt", tint = MedxTextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer Card
        item {
            GlowingCard(glowColor = subjectColor(subject)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NcertCatalog.subjects.forEach { s ->
                        FilterChip(
                            selected = subject == s,
                            onClick = {
                                subject = s
                                chapter = NcertCatalog.chaptersFor(s).firstOrNull()?.title.orEmpty()
                            },
                            label = { Text(s) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                ExposedDropdownMenuBox(
                    expanded = chapterExpanded,
                    onExpandedChange = { chapterExpanded = it }
                ) {
                    OutlinedTextField(
                        value = chapter,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Chapter") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(chapterExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = chapterExpanded,
                        onDismissRequest = { chapterExpanded = false }
                    ) {
                        chapters.forEach { ch ->
                            DropdownMenuItem(
                                text = { Text("Ch ${ch.chapterNumber}: ${ch.title}") },
                                onClick = {
                                    chapter = ch.title
                                    chapterExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text("Custom Prompt") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            newPromptTitle = "$subject Note Template"
                            showSavePromptDialog = true
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Prompt")
                    }
                    GradientActionButton(
                        text = if (notesState is UiState.Loading || notesState is UiState.Streaming) "Generating..." else "Generate A4 Notes",
                        icon = Icons.Rounded.AutoAwesome,
                        isLoading = notesState is UiState.Loading,
                        testTag = "generate_notes_button",
                        onClick = { onGenerateNotes(promptText, subject, chapter) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (notesState is UiState.Error) {
            item {
                ErrorBanner(
                    message = notesState.message,
                    onRetry = { onGenerateNotes(promptText, subject, chapter) }
                )
            }
        }

        if (liveContent.isBlank() && notesState !is UiState.Loading) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Description,
                    title = "Live A4 Canvas Preview",
                    description = "Generate structured educational notes with formulas, diagrams, and tables. Once generated, edit with AI or export as PDF & DOCX."
                )
            }
        } else if (liveContent.isNotBlank()) {
            // AI-Assisted Quick Edit Bar
            item {
                Text("AI-Assisted Editing", style = MaterialTheme.typography.labelLarge, color = MedxTextSecondary)
                Spacer(Modifier.height(6.dp))
                val quickEdits = listOf(
                    "Simplify language",
                    "Add derivations",
                    "Add comparison table",
                    "Condense to 1-page sheet",
                    "Add 3 practice MCQs"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickEdits.forEach { cmd ->
                        Surface(
                            onClick = { onAiEdit(liveContent, cmd) },
                            shape = RoundedCornerShape(12.dp),
                            color = MedxElectricBlue.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MedxElectricBlue.copy(0.4f)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MedxElectricBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(cmd, style = MaterialTheme.typography.labelLarge, color = MedxTextPrimary)
                            }
                        }
                    }
                }
            }

            // Export & Edit Action Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GradientActionButton(
                        text = "Open in Editor",
                        icon = Icons.Rounded.EditNote,
                        onClick = onOpenInEditor,
                        modifier = Modifier.weight(1f),
                        testTag = "notes_open_editor_button"
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                DocumentExporter.exportPdfToCache(context, "$chapter Notes", subject, liveContent)
                                    .onSuccess { file -> DocumentExporter.shareExportedFile(context, file, "application/pdf") }
                                    .onFailure { onToast("PDF export failed: ${it.localizedMessage}") }
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                DocumentExporter.exportDocxToCache(context, "$chapter Notes", subject, liveContent)
                                    .onSuccess { file ->
                                        DocumentExporter.shareExportedFile(
                                            context, file,
                                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                        )
                                    }
                                    .onFailure { onToast("DOCX export failed: ${it.localizedMessage}") }
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("DOCX")
                    }
                }
            }

            // Live A4 Preview Pages
            val pages = DocumentExporter.splitIntoA4Pages(liveContent)
            items(pages.size) { pageIdx ->
                A4PaperPreview(
                    title = if (chapter.isNotBlank()) "$chapter Notes" else "$subject Notes",
                    subject = subject,
                    lines = pages[pageIdx],
                    pageNumber = pageIdx + 1,
                    totalPages = pages.size
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
