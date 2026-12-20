package com.example.ui.screens.tutor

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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TextCorrectionResult
import com.example.data.TutorLanguage
import com.example.data.UiState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlowingCard
import com.example.ui.components.GradientActionButton
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxEmerald
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxNavyStroke
import com.example.ui.theme.MedxNavySurface
import com.example.ui.theme.MedxRose
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary

@Composable
fun TextCorrectionScreen(
    language: TutorLanguage,
    correctionState: UiState<TextCorrectionResult>,
    onLanguageSelected: (TutorLanguage) -> Unit,
    onCorrect: (input: String, mode: String) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var input by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf("Grammar Fix") }

    val modes = remember {
        listOf("Grammar Fix", "Rewrite Clearly", "Academic Tone", "Exam Answer Polish")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("text_fix_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MedxTextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Text Correction", style = MaterialTheme.typography.headlineSmall, color = MedxTextPrimary)
                    Text("Spelling, grammar & clarity in Hindi, English & Hinglish", style = MaterialTheme.typography.bodySmall, color = MedxRose)
                }
            }
        }

        // Language + Mode Selection
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TutorLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = language == lang,
                        onClick = { onLanguageSelected(lang) },
                        label = { Text(lang.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MedxRoyalViolet.copy(0.32f),
                            selectedLabelColor = MedxElectricBlue,
                            containerColor = MedxNavyElevated,
                            labelColor = MedxTextSecondary
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                modes.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode },
                        label = { Text(mode) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MedxRose.copy(0.26f),
                            selectedLabelColor = MedxRose,
                            containerColor = MedxNavyElevated,
                            labelColor = MedxTextSecondary
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        // Input Card
        item {
            GlowingCard(glowColor = MedxRose) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Enter Hindi, English or Hinglish text") },
                    placeholder = { Text("Paste notes, answers, essays, or Hindi sentences to fix...") },
                    minLines = 5,
                    maxLines = 12,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MedxRose,
                        unfocusedBorderColor = MedxNavyStroke,
                        focusedTextColor = MedxTextPrimary,
                        unfocusedTextColor = MedxTextPrimary,
                        focusedContainerColor = MedxNavySurface,
                        unfocusedContainerColor = MedxNavySurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("text_fix_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            input = "Photosynthesis is a proces where plant make there food using sunlite and co2 in leafs."
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MedxNavyElevated,
                        border = BorderStroke(1.dp, MedxNavyStroke),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text("Try English", style = MaterialTheme.typography.labelMedium, color = MedxElectricBlue)
                        }
                    }
                    Surface(
                        onClick = {
                            input = "प्रकाश संश्लेषण वह प्रक्रिया हे जिसमे पौधे सूर्य के प्रकश से अपना खाना बनाते हे।"
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MedxNavyElevated,
                        border = BorderStroke(1.dp, MedxNavyStroke),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text("Try Hindi", style = MaterialTheme.typography.labelMedium, color = MedxElectricBlue)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                GradientActionButton(
                    text = if (correctionState is UiState.Loading) "Polishing Text..." else "Correct & Rewrite",
                    icon = Icons.Rounded.AutoFixHigh,
                    isLoading = correctionState is UiState.Loading,
                    onClick = { onCorrect(input, selectedMode) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "text_fix_submit_button"
                )
            }
        }

        // Result Card
        item {
            when (correctionState) {
                is UiState.Error -> ErrorBanner(correctionState.message)
                is UiState.Success -> {
                    val res = correctionState.data
                    GlowingCard(glowColor = MedxEmerald) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Corrected Output", style = MaterialTheme.typography.titleMedium, color = MedxEmerald)
                                Text(
                                    "Detected: ${res.detectedLanguage} • ${res.summary}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MedxTextSecondary
                                )
                            }
                            Surface(
                                onClick = {
                                    clipboard.setText(AnnotatedString(res.correctedText))
                                    onToast("Corrected text copied to clipboard!")
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MedxEmerald.copy(0.24f),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("text_fix_copy_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = MedxEmerald, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy", color = MedxEmerald, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MedxNavySurface,
                            border = BorderStroke(1.dp, MedxEmerald.copy(0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                res.correctedText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MedxTextPrimary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                        if (res.improvements.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Key Improvements",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MedxElectricBlue
                            )
                            Spacer(Modifier.height(6.dp))
                            res.improvements.forEach { tip ->
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MedxEmerald,
                                        modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(tip, style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
