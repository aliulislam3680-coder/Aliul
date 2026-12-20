package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ExactConversionReport
import com.example.data.UiState
import com.example.data.UploadedSourceFile
import com.example.export.DocumentExporter
import com.example.export.SourceFileHelper
import com.example.ui.components.A4PaperPreview
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlowingCard
import com.example.ui.components.GlowingIconBadge
import com.example.ui.components.GradientActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MedxAmber
import com.example.ui.theme.MedxCyanGlow
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxEmerald
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxNavyStroke
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary
import kotlinx.coroutines.launch

@Composable
fun FileConverterScreen(
    uploadedFiles: List<UploadedSourceFile>,
    exactSourcePdf: UploadedSourceFile?,
    exactReferenceImage: UploadedSourceFile?,
    exactReport: ExactConversionReport?,
    converterState: UiState<String>,
    progressLabel: String,
    onAddSourceUris: (List<Uri>) -> Unit,
    onRemoveSourceFile: (String) -> Unit,
    onSetExactPdf: (Uri) -> Unit,
    onSetExactRefImage: (Uri) -> Unit,
    onRunSmartConversion: (outputFormat: String, customPrompt: String) -> Unit,
    onRunExactConversion: (customInstruction: String) -> Unit,
    onOpenInEditor: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var modeTab by remember { mutableIntStateOf(0) } // 0 = Smart Converter, 1 = Exact Handwritten Conversion
    var outputFormat by remember { mutableStateOf("Structured A4 Notes") }
    var customPrompt by remember { mutableStateOf("") }
    var exactInstruction by remember { mutableStateOf("") }

    val multiFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> if (uris.isNotEmpty()) onAddSourceUris(uris) }

    val exactPdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onSetExactPdf(uri) }

    val refImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onSetExactRefImage(uri) }

    val resultText = when (converterState) {
        is UiState.Streaming -> converterState.partialText
        is UiState.Success -> converterState.data
        else -> ""
    }

    val isBusy = converterState is UiState.Loading || converterState is UiState.Streaming

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(
                title = "AI File & Handwritten Converter",
                subtitle = "Zero-permission picker • PDF, DOCX, PPTX, TXT & Images"
            )
        }

        // Mode Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { modeTab = 0 },
                    shape = RoundedCornerShape(14.dp),
                    color = if (modeTab == 0) MedxElectricBlue.copy(0.2f) else MedxNavyElevated,
                    border = BorderStroke(1.dp, if (modeTab == 0) MedxElectricBlue else MedxNavyStroke),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("tab_smart_converter")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = if (modeTab == 0) MedxElectricBlue else MedxTextSecondary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Smart Converter", style = MaterialTheme.typography.labelLarge, color = MedxTextPrimary)
                    }
                }
                Surface(
                    onClick = { modeTab = 1 },
                    shape = RoundedCornerShape(14.dp),
                    color = if (modeTab == 1) MedxRoyalViolet.copy(0.25f) else MedxNavyElevated,
                    border = BorderStroke(1.dp, if (modeTab == 1) MedxRoyalViolet else MedxNavyStroke),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("tab_exact_handwritten")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.DocumentScanner, contentDescription = null, tint = if (modeTab == 1) MedxRoyalViolet else MedxTextSecondary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Exact Handwritten", style = MaterialTheme.typography.labelLarge, color = MedxTextPrimary)
                    }
                }
            }
        }

        if (modeTab == 0) {
            // --- SMART FILE CONVERTER ---
            item {
                GlowingCard(glowColor = MedxCyanGlow) {
                    Text("Source Files (${uploadedFiles.size})", style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
                    Text(
                        "Supports PDF, DOCX, PPTX, TXT, PNG/JPG/WEBP (max 15 MB each, 18 MB total).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MedxTextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            multiFilePicker.launch(
                                arrayOf(
                                    "application/pdf",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                                    "text/plain",
                                    "image/*"
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("upload_source_files_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Select Source File(s)")
                    }

                    if (uploadedFiles.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        uploadedFiles.forEach { file ->
                            SourceFileRow(file = file, onRemove = { onRemoveSourceFile(file.id) })
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Output Format", style = MaterialTheme.typography.labelLarge, color = MedxTextSecondary)
                    val formats = listOf("Structured A4 Notes", "High-Yield Revision Sheet", "Practice MCQs", "Formula Summary")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        formats.forEach { f ->
                            FilterChip(
                                selected = outputFormat == f,
                                onClick = { outputFormat = f },
                                label = { Text(f) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customPrompt,
                        onValueChange = { customPrompt = it },
                        label = { Text("Custom Conversion Prompt (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Spacer(Modifier.height(12.dp))
                    GradientActionButton(
                        text = if (isBusy) "Converting..." else "Convert Files with AI",
                        icon = Icons.Rounded.AutoAwesome,
                        isLoading = converterState is UiState.Loading,
                        enabled = uploadedFiles.isNotEmpty() && !isBusy,
                        onClick = { onRunSmartConversion(outputFormat, customPrompt) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "run_smart_conversion_button"
                    )
                }
            }
        } else {
            // --- EXACT HANDWRITTEN NOTES CONVERSION (MEDXALIUL MASTER PROMPT) ---
            item {
                GlowingCard(glowColor = MedxRoyalViolet) {
                    Text("MEDXALIUL Master Prompt Workflow", style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
                    Text(
                        "Extracts source PDF page-by-page preserving exact wording, MCQs, options, formulas & diagrams while matching your reference handwriting palette. Generates a verification report and flags uncertain content instead of inventing text.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MedxTextSecondary
                    )
                    Spacer(Modifier.height(12.dp))

                    // Step 1: Original Source PDF
                    Text("1. Original Source PDF", style = MaterialTheme.typography.labelLarge, color = MedxElectricBlue)
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { exactPdfPicker.launch(arrayOf("application/pdf")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pick_exact_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(exactSourcePdf?.let { "${it.name} (${it.pageCount}p)" } ?: "Upload Original Source PDF")
                    }

                    Spacer(Modifier.height(12.dp))

                    // Step 2: Reference Handwriting Image
                    Text("2. Reference Handwriting Image", style = MaterialTheme.typography.labelLarge, color = MedxRoyalViolet)
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            refImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pick_reference_image_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(exactReferenceImage?.name ?: "Pick Reference Handwriting Image")
                    }

                    if (exactReferenceImage != null) {
                        Spacer(Modifier.height(8.dp))
                        AsyncImage(
                            model = exactReferenceImage.uriString,
                            contentDescription = "Handwriting reference preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = exactInstruction,
                        onValueChange = { exactInstruction = it },
                        label = { Text("Extra Preservation Rules (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    Spacer(Modifier.height(12.dp))
                    GradientActionButton(
                        text = if (isBusy) "Processing Pages..." else "Run Exact Conversion & Verify",
                        icon = Icons.Rounded.DocumentScanner,
                        isLoading = converterState is UiState.Loading,
                        enabled = exactSourcePdf != null && !isBusy,
                        onClick = { onRunExactConversion(exactInstruction) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "run_exact_conversion_button"
                    )
                }
            }
        }

        // Progress Bar
        if (isBusy || progressLabel.isNotBlank()) {
            item {
                GlowingCard(glowColor = MedxElectricBlue) {
                    if (isBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = MedxElectricBlue)
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(
                        progressLabel.ifBlank { "Processing source material..." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MedxTextPrimary
                    )
                }
            }
        }

        if (converterState is UiState.Error) {
            item { ErrorBanner(converterState.message) }
        }

        // Exact Conversion Verification Report
        if (exactReport != null) {
            item {
                ValidationReportCard(exactReport)
            }
        }

        // Output Preview & Export
        if (resultText.isNotBlank()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GradientActionButton(
                        text = "Edit A4 Document",
                        icon = Icons.Rounded.EditNote,
                        onClick = onOpenInEditor,
                        modifier = Modifier.weight(1f),
                        testTag = "converter_open_editor_button"
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                DocumentExporter.exportPdfToCache(
                                    context = context,
                                    title = exactSourcePdf?.name?.substringBeforeLast('.') ?: "Converted Notes",
                                    subject = "Mixed",
                                    content = resultText,
                                    accentHex = exactReport?.detectedAccentHex ?: "#2563EB",
                                    handwrittenMode = modeTab == 1
                                ).onSuccess { file ->
                                    DocumentExporter.shareExportedFile(context, file, "application/pdf")
                                }.onFailure { onToast("PDF export failed: ${it.localizedMessage}") }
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
                                DocumentExporter.exportDocxToCache(
                                    context, "Converted Notes", "Mixed", resultText
                                ).onSuccess { file ->
                                    DocumentExporter.shareExportedFile(
                                        context, file,
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                    )
                                }.onFailure { onToast("DOCX export failed: ${it.localizedMessage}") }
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("DOCX")
                    }
                }
            }

            val pages = DocumentExporter.splitIntoA4Pages(resultText)
            items(pages.size) { idx ->
                A4PaperPreview(
                    title = if (modeTab == 1) "Exact Handwritten Conversion" else "Converted Study Notes",
                    subject = "Mixed",
                    lines = pages[idx],
                    pageNumber = idx + 1,
                    totalPages = pages.size,
                    accentHex = exactReport?.detectedAccentHex ?: "#2563EB",
                    handwrittenStyle = modeTab == 1
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SourceFileRow(file: UploadedSourceFile, onRemove: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MedxNavyElevated,
        border = BorderStroke(1.dp, MedxNavyStroke),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (file.mimeType.startsWith("image/")) {
                AsyncImage(
                    model = file.uriString,
                    contentDescription = file.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                GlowingIconBadge(Icons.Rounded.PictureAsPdf, MedxElectricBlue, size = 42.dp)
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(file.name, style = MaterialTheme.typography.titleSmall, color = MedxTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${SourceFileHelper.formatSize(file.sizeBytes)} • ${file.pageCount} page(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MedxTextMuted
                )
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Close, contentDescription = "Remove file", tint = MedxTextMuted)
            }
        }
    }
}

@Composable
private fun ValidationReportCard(report: ExactConversionReport) {
    val hasFlags = report.flaggedForReview.isNotEmpty()
    GlowingCard(glowColor = if (hasFlags) MedxAmber else MedxEmerald) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (hasFlags) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (hasFlags) MedxAmber else MedxEmerald
            )
            Spacer(Modifier.width(8.dp))
            Text("Final Validation Report", style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
        }
        Spacer(Modifier.height(6.dp))
        Text(report.verificationNote, style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReportMetric("Pages", "${report.totalPages}", Modifier.weight(1f))
            ReportMetric("Words", "${report.totalWords}", Modifier.weight(1f))
            ReportMetric("MCQs OK", "${report.mcqsWithAllOptions}/${report.mcqsDetected}", Modifier.weight(1f))
            ReportMetric("Formulas", "${report.formulasDetected}", Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReportMetric("Diagrams", "${report.diagramsDetected}", Modifier.weight(1f))
            ReportMetric("Paragraphs", "${report.totalParagraphs}", Modifier.weight(1f))
            ReportMetric("Overflow", "${report.overflowWarnings}", Modifier.weight(1f))
            ReportMetric("Flags", "${report.flaggedForReview.size}", Modifier.weight(1f))
        }

        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val accentColor = try { Color(android.graphics.Color.parseColor(report.detectedAccentHex)) } catch (_: Exception) { MedxElectricBlue }
            Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(accentColor))
            Spacer(Modifier.width(8.dp))
            Text("Matched Ink Accent: ${report.detectedAccentHex} — ${report.styleNotes}", style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
        }

        if (report.flaggedForReview.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("Flagged Items for User Review:", style = MaterialTheme.typography.labelLarge, color = MedxAmber)
            Spacer(Modifier.height(4.dp))
            report.flaggedForReview.take(10).forEach { flag ->
                Text("• $flag", style = MaterialTheme.typography.bodySmall, color = MedxTextPrimary)
            }
        }
    }
}

@Composable
private fun ReportMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MedxNavyElevated,
        border = BorderStroke(1.dp, MedxNavyStroke)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MedxElectricBlue)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MedxTextMuted, maxLines = 1)
        }
    }
}
