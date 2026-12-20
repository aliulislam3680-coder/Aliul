package com.example.ui.screens.tutor

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ImageGenUiState
import com.example.data.UiState
import com.example.export.BitmapShareHelper
import com.example.export.SourceFileHelper
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlowingCard
import com.example.ui.components.GradientActionButton
import com.example.ui.theme.MedxAmber
import com.example.ui.theme.MedxCyanGlow
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxNavyStroke
import com.example.ui.theme.MedxNavySurface
import com.example.ui.theme.MedxRose
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary
import kotlinx.coroutines.launch

@Composable
fun ImageStudioScreen(
    imageGenState: ImageGenUiState,
    understandState: UiState<String>,
    onGenerateImage: (String) -> Unit,
    onEditImage: (Bitmap, String) -> Unit,
    onAnalyzeImage: (Bitmap, String) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf("generate") } // generate | edit | understand
    var prompt by remember { mutableStateOf("") }
    var uploadedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var pendingSaveBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = SourceFileHelper.loadBitmapScaled(context, uri, maxDimension = 1280)
                if (bmp != null) uploadedBitmap = bmp else onToast("Failed to load image.")
            }
        }
    }

    val createDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val targetBitmap = pendingSaveBitmap
        pendingSaveBitmap = null
        if (uri != null && targetBitmap != null) {
            scope.launch {
                BitmapShareHelper.writePngToUri(context, uri, targetBitmap)
                    .onSuccess { onToast("Saved PNG image.") }
                    .onFailure { onToast(it.localizedMessage ?: "Save failed.") }
            }
        }
    }

    val presets = remember {
        listOf(
            "Clean labeled medical diagram of human heart blood flow, crisp educational textbook illustration, white background",
            "Labeled structure of a plant chloroplast with thylakoids and stroma, scientific vector illustration",
            "Physics ray diagram of a convex lens forming a real inverted image beyond 2F, textbook style",
            "3D molecular geometry of methane CH4 tetrahedral bond angle 109.5 degrees, clean educational visual"
        )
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
                IconButton(onClick = onBack, modifier = Modifier.testTag("image_studio_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MedxTextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Image Studio", style = MaterialTheme.typography.headlineSmall, color = MedxTextPrimary)
                    Text("Generate, edit & understand study visuals", style = MaterialTheme.typography.bodySmall, color = MedxAmber)
                }
            }
        }

        // Mode Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("generate", "Generate Visual", Icons.Rounded.AutoAwesome),
                    Triple("edit", "Edit Image", Icons.Rounded.Edit),
                    Triple("understand", "Understand Image", Icons.Rounded.Psychology)
                ).forEach { (key, label, icon) ->
                    FilterChip(
                        selected = mode == key,
                        onClick = { mode = key },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MedxAmber.copy(0.28f),
                            selectedLabelColor = MedxAmber,
                            selectedLeadingIconColor = MedxAmber,
                            containerColor = MedxNavyElevated,
                            labelColor = MedxTextSecondary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("image_mode_$key")
                    )
                }
            }
        }

        item {
            GlowingCard(glowColor = MedxAmber) {
                if (mode != "generate") {
                    val currentUpload = uploadedBitmap
                    if (currentUpload != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, MedxElectricBlue.copy(0.5f), RoundedCornerShape(14.dp))
                        ) {
                            Image(
                                bitmap = currentUpload.asImageBitmap(),
                                contentDescription = "Uploaded reference image",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().background(MedxNavySurface)
                            )
                            IconButton(
                                onClick = { uploadedBitmap = null },
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove image", tint = MedxRose)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    } else {
                        Surface(
                            onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MedxNavyElevated,
                            border = BorderStroke(1.dp, MedxCyanGlow.copy(0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 100.dp)
                                .testTag("image_upload_button")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, tint = MedxCyanGlow, modifier = Modifier.size(30.dp))
                                Spacer(Modifier.height(6.dp))
                                Text("Upload Diagram or Study Photo", style = MaterialTheme.typography.titleSmall, color = MedxTextPrimary)
                                Text("Zero-permission Android Photo Picker", style = MaterialTheme.typography.bodySmall, color = MedxTextMuted)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }

                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = {
                        Text(
                            when (mode) {
                                "generate" -> "Describe the diagram or illustration"
                                "edit" -> "How should AI edit this image?"
                                else -> "Ask a question about this image"
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            when (mode) {
                                "generate" -> "e.g., Clean labeled diagram of human nephron..."
                                "edit" -> "e.g., Add crisp blue labels and brighten the background"
                                else -> "e.g., Explain every stage shown in this diagram"
                            }
                        )
                    },
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MedxAmber,
                        unfocusedBorderColor = MedxNavyStroke,
                        focusedTextColor = MedxTextPrimary,
                        unfocusedTextColor = MedxTextPrimary,
                        focusedContainerColor = MedxNavySurface,
                        unfocusedContainerColor = MedxNavySurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_prompt_input")
                )

                if (mode == "generate") {
                    Spacer(Modifier.height(10.dp))
                    Text("Quick educational presets", style = MaterialTheme.typography.labelSmall, color = MedxTextMuted)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Human Heart", "Chloroplast", "Convex Lens", "CH₄ Geometry").forEachIndexed { idx, label ->
                            Surface(
                                onClick = { prompt = presets[idx] },
                                shape = RoundedCornerShape(10.dp),
                                color = MedxNavyElevated,
                                border = BorderStroke(1.dp, MedxNavyStroke),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                    Text(label, style = MaterialTheme.typography.labelMedium, color = MedxElectricBlue)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                val isWorking = (mode != "understand" && imageGenState is ImageGenUiState.Loading) ||
                    (mode == "understand" && (understandState is UiState.Loading || understandState is UiState.Streaming))
                GradientActionButton(
                    text = when (mode) {
                        "generate" -> "Generate Visual (Gemini)"
                        "edit" -> "Apply AI Edit"
                        else -> "Analyze Image"
                    },
                    icon = if (mode == "understand") Icons.Rounded.Psychology else Icons.Rounded.Image,
                    isLoading = isWorking,
                    onClick = {
                        when (mode) {
                            "generate" -> onGenerateImage(prompt)
                            "edit" -> {
                                val src = uploadedBitmap
                                    ?: (imageGenState as? ImageGenUiState.Success)?.bitmap
                                if (src == null) onToast("Upload or generate an image first.")
                                else onEditImage(src, prompt)
                            }
                            else -> {
                                val src = uploadedBitmap
                                    ?: (imageGenState as? ImageGenUiState.Success)?.bitmap
                                if (src == null) onToast("Upload an image first to analyze.")
                                else onAnalyzeImage(src, prompt)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "image_action_button"
                )
            }
        }

        // Image Generation / Edit Result Area
        if (mode != "understand") {
            item {
                when (val state = imageGenState) {
                    is ImageGenUiState.Idle -> {
                        Text(
                            "Note: Runtime AI image generation uses Gemini Nano Banana (gemini-nano-banana-2.1) and requires a Firebase Blaze billing plan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedxTextMuted
                        )
                    }
                    is ImageGenUiState.Loading -> {
                        GlowingCard(glowColor = MedxAmber) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = MedxAmber, strokeWidth = 3.dp)
                                Spacer(Modifier.height(12.dp))
                                Text("Synthesizing visual...", style = MaterialTheme.typography.titleSmall, color = MedxTextPrimary)
                                Text(
                                    "High-resolution diagrams typically take 30–60 seconds.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MedxTextSecondary
                                )
                            }
                        }
                    }
                    is ImageGenUiState.Error -> ErrorBanner(state.message)
                    is ImageGenUiState.Success -> {
                        GlowingCard(glowColor = MedxElectricBlue) {
                            Text(
                                if (state.isEdit) "Edited Visual Ready" else "Generated Educational Visual",
                                style = MaterialTheme.typography.titleMedium,
                                color = MedxTextPrimary
                            )
                            Spacer(Modifier.height(10.dp))
                            Image(
                                bitmap = state.bitmap.asImageBitmap(),
                                contentDescription = state.prompt,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        uploadedBitmap = state.bitmap
                                        mode = "edit"
                                        prompt = ""
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MedxRoyalViolet.copy(0.3f),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = MedxElectricBlue, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit", color = MedxElectricBlue, maxLines = 1)
                                    }
                                }
                                Surface(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                            scope.launch {
                                                BitmapShareHelper.saveToGallery(
                                                    context,
                                                    state.bitmap,
                                                    "medx_ai_visual"
                                                ).onSuccess { savedPath ->
                                                    onToast("Saved to $savedPath")
                                                }.onFailure {
                                                    onToast(it.localizedMessage ?: "Save failed.")
                                                }
                                            }
                                        } else {
                                            pendingSaveBitmap = state.bitmap
                                            createDocLauncher.launch("medx_ai_visual_${System.currentTimeMillis()}.png")
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MedxCyanGlow.copy(0.22f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("image_save_gallery_button")
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, tint = MedxCyanGlow, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Save", color = MedxCyanGlow, maxLines = 1)
                                    }
                                }
                                Surface(
                                    onClick = {
                                        scope.launch {
                                            BitmapShareHelper.saveAndSharePng(
                                                context,
                                                state.bitmap,
                                                "medx_ai_visual",
                                                "Share Generated Diagram"
                                            ).onFailure { onToast(it.localizedMessage ?: "Share failed.") }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MedxAmber.copy(0.24f),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, tint = MedxAmber, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Share", color = MedxAmber, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                when (understandState) {
                    is UiState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                            CircularProgressIndicator(color = MedxCyanGlow, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Analyzing image with Gemini Vision...", color = MedxTextSecondary)
                        }
                    }
                    is UiState.Streaming -> GlowingCard(glowColor = MedxCyanGlow) {
                        Text("AI Image Analysis", style = MaterialTheme.typography.titleMedium, color = MedxCyanGlow)
                        Spacer(Modifier.height(6.dp))
                        Text(understandState.partialText, style = MaterialTheme.typography.bodyMedium, color = MedxTextPrimary)
                    }
                    is UiState.Success -> GlowingCard(glowColor = MedxCyanGlow) {
                        Text("AI Image Analysis", style = MaterialTheme.typography.titleMedium, color = MedxCyanGlow)
                        Spacer(Modifier.height(6.dp))
                        Text(understandState.data, style = MaterialTheme.typography.bodyMedium, color = MedxTextPrimary)
                    }
                    is UiState.Error -> ErrorBanner(understandState.message)
                    else -> Unit
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
