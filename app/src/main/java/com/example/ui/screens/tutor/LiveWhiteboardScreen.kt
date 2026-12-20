package com.example.ui.screens.tutor

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BoardElement
import com.example.data.TutorLanguage
import com.example.data.UiState
import com.example.data.WhiteboardLesson
import com.example.data.WhiteboardStep
import com.example.export.BitmapShareHelper
import com.example.export.SourceFileHelper
import com.example.tutor.VoiceTutorController
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlowingCard
import com.example.ui.components.GradientActionButton
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MedxAmethyst
import com.example.ui.theme.MedxCyanGlow
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxEmerald
import com.example.ui.theme.MedxNavyDeep
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxNavyStroke
import com.example.ui.theme.MedxNavySurface
import com.example.ui.theme.MedxRose
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private data class HandStroke(
    val points: List<Offset>, // normalized 0..1 coordinates
    val color: Color,
    val widthPx: Float,
    val isEraser: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveWhiteboardScreen(
    title: String,
    language: TutorLanguage,
    steps: List<WhiteboardStep>,
    activeStepIndex: Int,
    genState: UiState<Unit>,
    doubtState: UiState<String>,
    savedLessonsState: UiState<List<WhiteboardLesson>>,
    onLanguageSelected: (TutorLanguage) -> Unit,
    onGenerateLesson: (subject: String, problem: String, image: Bitmap?) -> Unit,
    onSetStep: (Int) -> Unit,
    onAskDoubt: (question: String, snapshot: Bitmap?, onSpeak: (String) -> Unit) -> Unit,
    onSaveLesson: () -> Unit,
    onOpenLesson: (WhiteboardLesson) -> Unit,
    onDeleteLesson: (String) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val voiceController = remember { VoiceTutorController(context) }
    val isSpeaking by voiceController.isSpeaking.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose { voiceController.release() }
    }

    var selectedSubject by remember { mutableStateOf("Physics") }
    var problemInput by remember { mutableStateOf("") }
    var doubtInput by remember { mutableStateOf("") }
    var bgQuestionImage by remember { mutableStateOf<Bitmap?>(null) }
    var inkColor by remember { mutableStateOf(Color(0xFF38BDF8)) }
    var strokeWidth by remember { mutableFloatStateOf(5f) }
    var isEraser by remember { mutableStateOf(false) }
    var isAutoPlaying by remember { mutableStateOf(false) }
    var showLessonsSheet by remember { mutableStateOf(false) }
    var boardPixelSize by remember { mutableStateOf(IntSize(960, 620)) }

    val strokes = remember { mutableStateListOf<HandStroke>() }
    val activeStrokePoints = remember { mutableStateListOf<Offset>() }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = SourceFileHelper.loadBitmapScaled(context, uri, maxDimension = 1100)
                if (bmp != null) {
                    bgQuestionImage = bmp
                    onToast("Question image placed on whiteboard. Tap 'Teach on Board' to solve!")
                } else {
                    onToast("Could not load image.")
                }
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceController.startListening(
                languageTag = language.speechTag,
                onResult = { spoken ->
                    doubtInput = spoken
                    val snap = renderBoardSnapshot(steps.take(activeStepIndex + 1), strokes, bgQuestionImage)
                    onAskDoubt(spoken, snap) { reply ->
                        voiceController.speak(reply, language.speechTag)
                    }
                },
                onError = onToast
            )
        } else {
            onToast("Microphone permission required to ask voice doubts.")
        }
    }

    // Animated step drawing progress (0f -> 1f whenever step changes)
    val animProgress by animateFloatAsState(
        targetValue = if (steps.isEmpty()) 0f else 1f,
        animationSpec = tween(durationMillis = 700),
        label = "board_step_draw"
    )

    val currentStep = steps.getOrNull(activeStepIndex)

    // Auto-play progression with real Text-to-Speech narration
    LaunchedEffect(isAutoPlaying, activeStepIndex, steps.size) {
        if (isAutoPlaying && currentStep != null) {
            if (currentStep.narration.isNotBlank()) {
                voiceController.speak(
                    text = "${currentStep.title}. ${currentStep.narration}",
                    languageTag = language.speechTag,
                    onDone = {
                        if (isAutoPlaying && activeStepIndex < steps.lastIndex) {
                            onSetStep(activeStepIndex + 1)
                        } else {
                            isAutoPlaying = false
                        }
                    }
                )
            } else {
                delay(3200L)
                if (activeStepIndex < steps.lastIndex) {
                    onSetStep(activeStepIndex + 1)
                } else {
                    isAutoPlaying = false
                }
            }
        }
    }

    val boardColors = remember {
        listOf(
            Color(0xFF38BDF8),
            Color(0xFFA855F7),
            Color(0xFF10B981),
            Color(0xFFF59E0B),
            Color(0xFFF43F5E),
            Color.White
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("wb_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MedxTextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Live AI Whiteboard",
                        style = MaterialTheme.typography.titleLarge,
                        color = MedxTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MedxCyanGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { showLessonsSheet = true }, modifier = Modifier.testTag("wb_lessons_button")) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Saved lessons", tint = MedxTextSecondary)
                }
                IconButton(onClick = onSaveLesson, modifier = Modifier.testTag("wb_save_button")) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save lesson", tint = MedxElectricBlue)
                }
                IconButton(
                    onClick = {
                        val snap = renderBoardSnapshot(steps.take(activeStepIndex + 1), strokes, bgQuestionImage)
                        if (snap == null) {
                            onToast("Could not render board snapshot.")
                        } else {
                            scope.launch {
                                BitmapShareHelper.saveAndSharePng(
                                    context, snap, "medx_whiteboard", "Share Whiteboard"
                                ).onFailure { onToast(it.localizedMessage ?: "Share failed.") }
                            }
                        }
                    },
                    modifier = Modifier.testTag("wb_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share board image", tint = MedxCyanGlow)
                }
            }
        }

        // Subject + Language + Problem Input
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Physics", "Chemistry", "Maths", "Biology").forEach { subj ->
                    FilterChip(
                        selected = selectedSubject == subj,
                        onClick = { selectedSubject = subj },
                        label = { Text(subj) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MedxCyanGlow.copy(0.28f),
                            selectedLabelColor = MedxCyanGlow,
                            containerColor = MedxNavyElevated,
                            labelColor = MedxTextSecondary
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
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
        }

        // Problem Input + Teach Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = problemInput,
                    onValueChange = { problemInput = it },
                    placeholder = { Text("Type a Physics, Chem, or Maths problem...") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MedxCyanGlow,
                        unfocusedBorderColor = MedxNavyStroke,
                        focusedTextColor = MedxTextPrimary,
                        unfocusedTextColor = MedxTextPrimary,
                        focusedContainerColor = MedxNavySurface,
                        unfocusedContainerColor = MedxNavySurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wb_problem_input")
                )
                Surface(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MedxNavyElevated,
                    border = BorderStroke(1.dp, MedxCyanGlow.copy(0.45f)),
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("wb_upload_image_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Image, contentDescription = "Upload question image", tint = MedxCyanGlow)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            GradientActionButton(
                text = if (genState is UiState.Loading) "Preparing Board Lesson..." else "Teach Step-by-Step on Board",
                icon = Icons.Rounded.AutoAwesome,
                isLoading = genState is UiState.Loading,
                onClick = {
                    val boardSnapshot = if (strokes.isNotEmpty() || bgQuestionImage != null) {
                        renderBoardSnapshot(emptyList(), strokes, bgQuestionImage)
                    } else null
                    isAutoPlaying = false
                    voiceController.stopSpeaking()
                    onGenerateLesson(selectedSubject, problemInput, boardSnapshot)
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "wb_generate_button"
            )
            if (genState is UiState.Error) {
                Spacer(Modifier.height(8.dp))
                ErrorBanner(genState.message)
            }
        }

        // Interactive Teaching Canvas
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.45f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0A1628))
                    .border(
                        1.5.dp,
                        if (isSpeaking) MedxCyanGlow else MedxNavyStroke,
                        RoundedCornerShape(18.dp)
                    )
                    .onSizeChanged { boardPixelSize = it }
                    .pointerInput(inkColor, strokeWidth, isEraser) {
                        detectDragGestures(
                            onDragStart = { start ->
                                if (boardPixelSize.width > 0 && boardPixelSize.height > 0) {
                                    activeStrokePoints.clear()
                                    activeStrokePoints.add(
                                        Offset(
                                            (start.x / boardPixelSize.width).coerceIn(0f, 1f),
                                            (start.y / boardPixelSize.height).coerceIn(0f, 1f)
                                        )
                                    )
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                if (boardPixelSize.width > 0 && boardPixelSize.height > 0) {
                                    activeStrokePoints.add(
                                        Offset(
                                            (change.position.x / boardPixelSize.width).coerceIn(0f, 1f),
                                            (change.position.y / boardPixelSize.height).coerceIn(0f, 1f)
                                        )
                                    )
                                }
                            },
                            onDragEnd = {
                                if (activeStrokePoints.size > 1) {
                                    strokes.add(
                                        HandStroke(
                                            points = activeStrokePoints.toList(),
                                            color = if (isEraser) Color(0xFF0A1628) else inkColor,
                                            widthPx = if (isEraser) 26f else strokeWidth,
                                            isEraser = isEraser
                                        )
                                    )
                                }
                                activeStrokePoints.clear()
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle board grid lines
                    val gridSpacing = size.width / 16f
                    var gx = gridSpacing
                    while (gx < size.width) {
                        drawLine(Color(0xFF172B49), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                        gx += gridSpacing
                    }
                    var gy = gridSpacing
                    while (gy < size.height) {
                        drawLine(Color(0xFF172B49), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                        gy += gridSpacing
                    }

                    // Background question image (if uploaded)
                    bgQuestionImage?.let { bmp ->
                        drawImage(
                            image = bmp.asImageBitmap(),
                            dstOffset = IntOffset.Zero,
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                            alpha = 0.28f
                        )
                    }

                    // Cumulative AI Vector Teaching Elements
                    val visibleSteps = steps.take(activeStepIndex + 1)
                    visibleSteps.forEachIndexed { idx, step ->
                        val isLatest = idx == visibleSteps.lastIndex
                        val factor = if (isLatest) animProgress else 1f
                        step.elements.forEach { el ->
                            drawBoardElement(el, factor)
                        }
                    }

                    // Freehand Student Handwriting Strokes
                    strokes.forEach { stroke ->
                        drawHandStroke(stroke)
                    }
                    if (activeStrokePoints.size > 1) {
                        drawHandStroke(
                            HandStroke(
                                points = activeStrokePoints.toList(),
                                color = if (isEraser) Color(0xFF0A1628) else inkColor,
                                widthPx = if (isEraser) 26f else strokeWidth,
                                isEraser = isEraser
                            )
                        )
                    }
                }

                if (steps.isEmpty() && bgQuestionImage == null && strokes.isEmpty()) {
                    Text(
                        "Write a question here with your finger/stylus,\nupload a photo, or ask AI to teach above",
                        style = MaterialTheme.typography.bodySmall,
                        color = MedxTextMuted,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }

                // Live step badge
                if (currentStep != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MedxNavyDeep.copy(0.84f),
                        border = BorderStroke(1.dp, MedxCyanGlow.copy(0.55f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            "Step ${activeStepIndex + 1}/${steps.size}: ${currentStep.title}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MedxCyanGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Drawing Toolbar (Ink Colors, Eraser, Undo, Clear)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                boardColors.forEach { col ->
                    val selected = !isEraser && inkColor == col
                    Surface(
                        onClick = { isEraser = false; inkColor = col },
                        shape = CircleShape,
                        color = col,
                        border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) Color.White else MedxNavyStroke),
                        modifier = Modifier.size(48.dp)
                    ) {}
                }
                FilterChip(
                    selected = isEraser,
                    onClick = { isEraser = !isEraser },
                    label = { Text("Eraser") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                IconButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke", tint = MedxTextPrimary)
                }
                IconButton(
                    onClick = {
                        strokes.clear()
                        bgQuestionImage = null
                        onToast("Cleared ink & image")
                    }
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = "Clear board", tint = MedxRose)
                }
            }
        }

        // Step Playback Controls + Active Equation/Calculation Card
        if (currentStep != null) {
            item {
                GlowingCard(glowColor = MedxCyanGlow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                isAutoPlaying = false
                                voiceController.stopSpeaking()
                                onSetStep((activeStepIndex - 1).coerceAtLeast(0))
                            },
                            enabled = activeStepIndex > 0
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous step", tint = MedxTextPrimary)
                        }

                        Surface(
                            onClick = {
                                if (isAutoPlaying) {
                                    isAutoPlaying = false
                                    voiceController.stopSpeaking()
                                } else {
                                    isAutoPlaying = true
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isAutoPlaying) MedxRose.copy(0.28f) else MedxCyanGlow.copy(0.24f),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wb_play_pause_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (isAutoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = if (isAutoPlaying) MedxRose else MedxCyanGlow
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (isAutoPlaying) "Pause Lesson" else "Play & Speak",
                                    color = if (isAutoPlaying) MedxRose else MedxCyanGlow,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                voiceController.speak(
                                    "${currentStep.title}. ${currentStep.narration}",
                                    language.speechTag
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Speak this step", tint = MedxAmethyst)
                        }

                        IconButton(
                            onClick = {
                                isAutoPlaying = false
                                voiceController.stopSpeaking()
                                onSetStep((activeStepIndex + 1).coerceAtMost(steps.lastIndex))
                            },
                            enabled = activeStepIndex < steps.lastIndex
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next step", tint = MedxTextPrimary)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Step ${currentStep.stepNumber}: ${currentStep.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MedxCyanGlow
                    )
                    if (currentStep.equation.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MedxNavyDeep,
                            border = BorderStroke(1.dp, MedxElectricBlue.copy(0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                currentStep.equation,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = MedxElectricBlue,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    if (currentStep.calculation.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            currentStep.calculation,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MedxTextPrimary
                        )
                    }
                    if (currentStep.narration.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            currentStep.narration,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MedxTextSecondary
                        )
                    }
                }
            }
        }

        // Ask Live Question Mid-Explanation Bar
        item {
            GlowingCard(glowColor = MedxAmethyst) {
                Text("Ask a Doubt About This Step", style = MaterialTheme.typography.titleSmall, color = MedxTextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = doubtInput,
                        onValueChange = { doubtInput = it },
                        placeholder = { Text("Why did we divide by 2 here?") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MedxAmethyst,
                            unfocusedBorderColor = MedxNavyStroke,
                            focusedTextColor = MedxTextPrimary,
                            unfocusedTextColor = MedxTextPrimary,
                            focusedContainerColor = MedxNavySurface,
                            unfocusedContainerColor = MedxNavySurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wb_doubt_input")
                    )
                    IconButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                voiceController.startListening(
                                    languageTag = language.speechTag,
                                    onResult = { spoken ->
                                        doubtInput = spoken
                                        val snap = renderBoardSnapshot(steps.take(activeStepIndex + 1), strokes, bgQuestionImage)
                                        onAskDoubt(spoken, snap) { reply ->
                                            voiceController.speak(reply, language.speechTag)
                                        }
                                    },
                                    onError = onToast
                                )
                            } else {
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Ask by voice", tint = MedxAmethyst)
                    }
                    Surface(
                        onClick = {
                            if (doubtInput.isNotBlank()) {
                                val q = doubtInput
                                doubtInput = ""
                                val snap = renderBoardSnapshot(steps.take(activeStepIndex + 1), strokes, bgQuestionImage)
                                onAskDoubt(q, snap) { reply ->
                                    voiceController.speak(reply, language.speechTag)
                                }
                            }
                        },
                        shape = CircleShape,
                        color = MedxAmethyst,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send doubt", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                when (doubtState) {
                    is UiState.Loading -> {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MedxAmethyst)
                            Spacer(Modifier.width(8.dp))
                            Text("Tutor is reading the board...", style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
                        }
                    }
                    is UiState.Success -> {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MedxNavySurface,
                            border = BorderStroke(1.dp, MedxAmethyst.copy(0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                doubtState.data,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MedxTextPrimary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    is UiState.Error -> {
                        Spacer(Modifier.height(8.dp))
                        ErrorBanner(doubtState.message)
                    }
                    else -> Unit
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    // Saved Lessons Bottom Sheet
    if (showLessonsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLessonsSheet = false },
            containerColor = MedxNavySurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("Saved Whiteboard Lessons", style = MaterialTheme.typography.titleLarge, color = MedxTextPrimary)
                Spacer(Modifier.height(12.dp))
                when (savedLessonsState) {
                    is UiState.Loading -> CircularProgressIndicator(color = MedxCyanGlow)
                    is UiState.Error -> ErrorBanner(savedLessonsState.message)
                    is UiState.Success -> {
                        if (savedLessonsState.data.isEmpty()) {
                            Text("No saved board lessons yet.", color = MedxTextSecondary, modifier = Modifier.padding(vertical = 20.dp))
                        } else {
                            LazyColumn(
                                modifier = Modifier.heightIn(max = 360.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(savedLessonsState.data, key = { it.id }) { lesson ->
                                    Surface(
                                        onClick = {
                                            onOpenLesson(lesson)
                                            showLessonsSheet = false
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MedxNavyElevated,
                                        border = BorderStroke(1.dp, MedxNavyStroke)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(lesson.title, style = MaterialTheme.typography.titleSmall, color = MedxTextPrimary)
                                                Text(
                                                    "${lesson.subject} • ${lesson.stepCount} steps • ${lesson.language}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MedxCyanGlow
                                                )
                                            }
                                            IconButton(onClick = { onDeleteLesson(lesson.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete lesson", tint = MedxRose)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private fun DrawScope.drawHandStroke(stroke: HandStroke) {
    if (stroke.points.size < 2) return
    val path = Path().apply {
        val first = stroke.points.first()
        moveTo(first.x * size.width, first.y * size.height)
        for (i in 1 until stroke.points.size) {
            val pt = stroke.points[i]
            lineTo(pt.x * size.width, pt.y * size.height)
        }
    }
    drawPath(
        path = path,
        color = stroke.color,
        style = Stroke(width = stroke.widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawBoardElement(el: BoardElement, progress: Float) {
    val color = try {
        Color(android.graphics.Color.parseColor(el.colorHex))
    } catch (_: Exception) {
        Color(0xFF38BDF8)
    }
    val x1 = el.x1 * size.width
    val y1 = el.y1 * size.height
    val x2 = x1 + ((el.x2 * size.width) - x1) * progress
    val y2 = y1 + ((el.y2 * size.height) - y1) * progress
    val minDim = minOf(size.width, size.height)

    when (el.type) {
        "line" -> drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = 4f, cap = StrokeCap.Round)
        "arrow" -> {
            drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = 4.5f, cap = StrokeCap.Round)
            if (progress > 0.65f) {
                val angle = atan2(y2 - y1, x2 - x1)
                val headLen = 18f
                val p1 = Offset(x2 - headLen * cos(angle - 0.45f), y2 - headLen * sin(angle - 0.45f))
                val p2 = Offset(x2 - headLen * cos(angle + 0.45f), y2 - headLen * sin(angle + 0.45f))
                drawLine(color, Offset(x2, y2), p1, strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawLine(color, Offset(x2, y2), p2, strokeWidth = 4.5f, cap = StrokeCap.Round)
            }
        }
        "circle" -> drawCircle(
            color = color,
            radius = el.radius * minDim * progress,
            center = Offset(x1, y1),
            style = Stroke(width = 4f)
        )
        "rect" -> drawRect(
            color = color,
            topLeft = Offset(minOf(x1, x2), minOf(y1, y2)),
            size = Size(kotlin.math.abs(x2 - x1).coerceAtLeast(8f), kotlin.math.abs(y2 - y1).coerceAtLeast(8f)),
            style = Stroke(width = 4f)
        )
        "axes" -> {
            val ox = x1
            val oy = y2
            drawLine(color, Offset(ox, oy), Offset(x2, oy), strokeWidth = 3.5f)
            drawLine(color, Offset(ox, oy), Offset(ox, y1), strokeWidth = 3.5f)
        }
        "parabola" -> {
            val path = Path()
            val steps = 36
            val spanX = (el.x2 - el.x1) * size.width
            val peakY = (el.y2 - el.y1) * size.height
            for (i in 0..(steps * progress).toInt()) {
                val t = i.toFloat() / steps
                val px = x1 + spanX * t
                val py = y1 + peakY * (4f * t * (1f - t))
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            drawPath(path, color, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
        }
        "wave" -> {
            val path = Path()
            val steps = 48
            val spanX = (el.x2 - el.x1) * size.width
            val amp = ((el.y2 - el.y1) * size.height).coerceAtLeast(18f) * 0.45f
            val baseY = (el.y1 + el.y2) * 0.5f * size.height
            for (i in 0..(steps * progress).toInt()) {
                val t = i.toFloat() / steps
                val px = x1 + spanX * t
                val py = baseY + sin(t * 4f * PI).toFloat() * amp
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            drawPath(path, color, style = Stroke(width = 4f, cap = StrokeCap.Round))
        }
    }

    if (el.label.isNotBlank() && progress > 0.35f) {
        val paint = Paint().apply {
            this.color = color.toArgb()
            textSize = (minDim * 0.042f).coerceIn(20f, 34f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val lx = if (el.type == "text") x1 else (x1 + x2) * 0.5f
        val ly = if (el.type == "text") y1 else minOf(y1, y2) - 10f
        drawContext.canvas.nativeCanvas.drawText(el.label, lx.coerceIn(12f, size.width - 140f), ly.coerceIn(28f, size.height - 16f), paint)
    }
}

private fun renderBoardSnapshot(
    visibleSteps: List<WhiteboardStep>,
    strokes: List<HandStroke>,
    bgImage: Bitmap?
): Bitmap? = runCatching {
    val w = 960
    val h = 660
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    canvas.drawColor(android.graphics.Color.parseColor("#0A1628"))

    if (bgImage != null && !bgImage.isRecycled) {
        val bgPaint = Paint().apply { alpha = 190 }
        canvas.drawBitmap(bgImage, null, android.graphics.Rect(0, 0, w, h), bgPaint)
    }

    val shapePaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }
    val textPaint = Paint().apply {
        textSize = 26f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
    }

    visibleSteps.forEach { step ->
        step.elements.forEach { el ->
            val col = try { android.graphics.Color.parseColor(el.colorHex) } catch (_: Exception) { android.graphics.Color.CYAN }
            shapePaint.color = col
            textPaint.color = col
            val x1 = el.x1 * w
            val y1 = el.y1 * h
            val x2 = el.x2 * w
            val y2 = el.y2 * h
            when (el.type) {
                "line" -> canvas.drawLine(x1, y1, x2, y2, shapePaint)
                "arrow" -> {
                    canvas.drawLine(x1, y1, x2, y2, shapePaint)
                    val angle = atan2(y2 - y1, x2 - x1)
                    val headLen = 18f
                    val p1x = x2 - headLen * cos(angle - 0.45f)
                    val p1y = y2 - headLen * sin(angle - 0.45f)
                    val p2x = x2 - headLen * cos(angle + 0.45f)
                    val p2y = y2 - headLen * sin(angle + 0.45f)
                    canvas.drawLine(x2, y2, p1x, p1y, shapePaint)
                    canvas.drawLine(x2, y2, p2x, p2y, shapePaint)
                }
                "circle" -> canvas.drawCircle(x1, y1, el.radius * minOf(w, h), shapePaint)
                "rect" -> canvas.drawRect(minOf(x1, x2), minOf(y1, y2), maxOf(x1, x2), maxOf(y1, y2), shapePaint)
                "axes" -> {
                    canvas.drawLine(x1, y2, x2, y2, shapePaint)
                    canvas.drawLine(x1, y2, x1, y1, shapePaint)
                }
                "parabola" -> {
                    val path = android.graphics.Path()
                    val count = 36
                    val spanX = (el.x2 - el.x1) * w
                    val peakY = (el.y2 - el.y1) * h
                    for (i in 0..count) {
                        val t = i.toFloat() / count
                        val px = x1 + spanX * t
                        val py = y1 + peakY * (4f * t * (1f - t))
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    canvas.drawPath(path, shapePaint)
                }
                "wave" -> {
                    val path = android.graphics.Path()
                    val count = 48
                    val spanX = (el.x2 - el.x1) * w
                    val amp = ((el.y2 - el.y1) * h).coerceAtLeast(18f) * 0.45f
                    val baseY = (el.y1 + el.y2) * 0.5f * h
                    for (i in 0..count) {
                        val t = i.toFloat() / count
                        val px = x1 + spanX * t
                        val py = baseY + sin(t * 4f * PI).toFloat() * amp
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    canvas.drawPath(path, shapePaint)
                }
            }
            if (el.label.isNotBlank()) {
                canvas.drawText(el.label, x1.coerceIn(16f, w - 180f), y1.coerceIn(32f, h - 16f), textPaint)
            }
        }
    }

    strokes.forEach { st ->
        if (st.points.size < 2) return@forEach
        val p = Paint().apply {
            color = st.color.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = st.widthPx * 1.4f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }
        val path = android.graphics.Path()
        path.moveTo(st.points.first().x * w, st.points.first().y * h)
        for (i in 1 until st.points.size) {
            path.lineTo(st.points[i].x * w, st.points[i].y * h)
        }
        canvas.drawPath(path, p)
    }

    bmp
}.getOrNull()
