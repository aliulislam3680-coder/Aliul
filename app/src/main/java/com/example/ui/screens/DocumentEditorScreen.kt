package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schema
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.export.DocumentExporter
import com.example.ui.components.A4PaperPreview
import com.example.ui.components.GlowingCard
import com.example.ui.components.ScientificSymbolBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxEmerald
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxNavyStroke
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary
import com.example.viewmodel.EditorDocumentState
import kotlinx.coroutines.launch

@Composable
fun DocumentEditorScreen(
    editorState: EditorDocumentState,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSaveToCloud: () -> Unit,
    onAiRewrite: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showPreview by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var currentPageIndex by remember { mutableIntStateOf(0) }
    var showAiDialog by remember { mutableStateOf(false) }
    var aiInstruction by remember { mutableStateOf("Improve clarity, preserve formulas and add a high-yield callout box.") }

    val pages = remember(editorState.content) {
        DocumentExporter.splitIntoA4Pages(editorState.content)
    }
    val safePageIdx = currentPageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                DocumentExporter.exportPdfToUri(
                    context = context,
                    uri = uri,
                    title = editorState.title,
                    subject = editorState.subject,
                    content = editorState.content,
                    accentHex = editorState.accentHex,
                    handwrittenMode = editorState.docType == "handwritten"
                ).onSuccess { onToast("Continuous A4 PDF saved successfully.") }
                    .onFailure { onToast("PDF save failed: ${it.localizedMessage}") }
            }
        }
    }

    val createDocxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        )
    ) { uri ->
        if (uri != null) {
            scope.launch {
                DocumentExporter.exportDocxToUri(
                    context = context,
                    uri = uri,
                    title = editorState.title,
                    subject = editorState.subject,
                    content = editorState.content
                ).onSuccess { onToast("DOCX document saved successfully.") }
                    .onFailure { onToast("DOCX save failed: ${it.localizedMessage}") }
            }
        }
    }

    if (showAiDialog) {
        AlertDialog(
            onDismissRequest = { showAiDialog = false },
            title = { Text("AI-Assisted Document Edit") },
            text = {
                OutlinedTextField(
                    value = aiInstruction,
                    onValueChange = { aiInstruction = it },
                    label = { Text("How should AI refine this document?") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAiRewrite(aiInstruction)
                        showAiDialog = false
                    }
                ) { Text("Apply Edit") }
            },
            dismissButton = {
                TextButton(onClick = { showAiDialog = false }) { Text("Cancel") }
            }
        )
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
                title = "A4 Document Editor",
                subtitle = "${pages.size} page(s) • Undo/Redo • PDF & DOCX export",
                trailing = {
                    Row {
                        IconButton(onClick = onUndo, enabled = editorState.undoStack.isNotEmpty()) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = if (editorState.undoStack.isNotEmpty()) MedxElectricBlue else MedxNavyStroke)
                        }
                        IconButton(onClick = onRedo, enabled = editorState.redoStack.isNotEmpty()) {
                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", tint = if (editorState.redoStack.isNotEmpty()) MedxElectricBlue else MedxNavyStroke)
                        }
                        IconButton(onClick = onSaveToCloud, modifier = Modifier.testTag("editor_save_cloud_button")) {
                            Icon(Icons.Rounded.Save, contentDescription = "Save to cloud", tint = MedxEmerald)
                        }
                    }
                }
            )
        }

        // Title & View Mode Toggle
        item {
            OutlinedTextField(
                value = editorState.title,
                onValueChange = onTitleChange,
                label = { Text("Document Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !showPreview,
                    onClick = { showPreview = false },
                    label = { Text("Edit Text") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = showPreview,
                    onClick = { showPreview = true },
                    label = { Text("A4 Preview") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                    onClick = { showAiDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI Edit")
                }
            }
        }

        // Block Insertion & Symbol Toolbar
        if (!showPreview) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditorInsertChip("Heading", Icons.Rounded.Title) {
                        onContentChange(editorState.content + "\n## New Section Heading\n")
                    }
                    EditorInsertChip("Formula", Icons.Rounded.Functions) {
                        onContentChange(editorState.content + "\n[FORMULA] F = G·(m₁·m₂)/r²\n")
                    }
                    EditorInsertChip("Diagram", Icons.Rounded.Schema) {
                        onContentChange(editorState.content + "\n[DIAGRAM] Labeled Diagram | Describe axes, arrows, and labels\n")
                    }
                    EditorInsertChip("Table", Icons.Rounded.TableChart) {
                        onContentChange(editorState.content + "\n[TABLE] Feature | Concept A | Concept B\n")
                    }
                    EditorInsertChip("New Page", Icons.Rounded.Add) {
                        onContentChange(editorState.content + "\n[PAGE_BREAK]\n## Next Page\n")
                    }
                }
                Spacer(Modifier.height(6.dp))
                ScientificSymbolBar { sym ->
                    onContentChange(editorState.content + sym)
                }
            }

            item {
                OutlinedTextField(
                    value = editorState.content,
                    onValueChange = onContentChange,
                    label = { Text("Structured A4 Content (Markdown + Tags)") },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    minLines = 14,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_content_input")
                )
            }
        } else {
            // Zoom + Page Navigation Bar
            item {
                GlowingCard(glowColor = MedxRoyalViolet) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { zoomScale = (zoomScale - 0.15f).coerceAtLeast(0.7f) }) {
                                Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = MedxElectricBlue)
                            }
                            Text("${(zoomScale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = MedxTextPrimary)
                            IconButton(onClick = { zoomScale = (zoomScale + 0.15f).coerceAtMost(1.6f) }) {
                                Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = MedxElectricBlue)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { currentPageIndex = (safePageIdx - 1).coerceAtLeast(0) },
                                enabled = safePageIdx > 0
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous page")
                            }
                            Text("${safePageIdx + 1}/${pages.size}", style = MaterialTheme.typography.labelLarge, color = MedxTextPrimary)
                            IconButton(
                                onClick = { currentPageIndex = (safePageIdx + 1).coerceAtMost(pages.size - 1) },
                                enabled = safePageIdx < pages.size - 1
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next page")
                            }
                        }
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                        }
                        .padding(vertical = 8.dp)
                ) {
                    A4PaperPreview(
                        title = editorState.title,
                        subject = editorState.subject,
                        lines = pages[safePageIdx],
                        pageNumber = safePageIdx + 1,
                        totalPages = pages.size,
                        accentHex = editorState.accentHex,
                        handwrittenStyle = editorState.docType == "handwritten"
                    )
                }
            }
        }

        // Export Controls (Save to device OR Share)
        item {
            GlowingCard(glowColor = MedxElectricBlue) {
                Text("Export Continuous A4 Document", style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val safe = editorState.title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "MedXAliul" }
                            createPdfLauncher.launch("$safe.pdf")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save PDF")
                    }
                    OutlinedButton(
                        onClick = {
                            val safe = editorState.title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "MedXAliul" }
                            createDocxLauncher.launch("$safe.docx")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_docx_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save DOCX")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                DocumentExporter.exportPdfToCache(
                                    context, editorState.title, editorState.subject, editorState.content,
                                    editorState.accentHex, editorState.docType == "handwritten"
                                ).onSuccess { DocumentExporter.shareExportedFile(context, it, "application/pdf") }
                                    .onFailure { onToast("Share failed: ${it.localizedMessage}") }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share PDF")
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                DocumentExporter.exportDocxToCache(
                                    context, editorState.title, editorState.subject, editorState.content
                                ).onSuccess {
                                    DocumentExporter.shareExportedFile(
                                        context, it,
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                    )
                                }.onFailure { onToast("Share failed: ${it.localizedMessage}") }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share DOCX")
                    }
                }
            }
        }

        if (editorState.validationSummary.isNotBlank()) {
            item {
                GlowingCard(glowColor = MedxRoyalViolet) {
                    Text("Conversion Verification Note", style = MaterialTheme.typography.titleSmall, color = MedxElectricBlue)
                    Spacer(Modifier.height(4.dp))
                    Text(editorState.validationSummary, style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
                }
            }
        }

        item { Spacer(Modifier.height(28.dp)) }
    }
}

@Composable
private fun EditorInsertChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MedxNavyElevated,
        border = BorderStroke(1.dp, MedxNavyStroke),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MedxElectricBlue, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MedxTextPrimary)
        }
    }
}
