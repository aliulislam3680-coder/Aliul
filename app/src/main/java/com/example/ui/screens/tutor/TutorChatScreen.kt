package com.example.ui.screens.tutor

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChatMessageEntry
import com.example.data.ChatSession
import com.example.data.TutorLanguage
import com.example.data.UiState
import com.example.export.SourceFileHelper
import com.example.tutor.VoiceTutorController
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlowingCard
import com.example.ui.components.GlowingIconBadge
import com.example.ui.theme.MedxAmethyst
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TutorChatScreen(
    activeTitle: String,
    language: TutorLanguage,
    messages: List<ChatMessageEntry>,
    streamState: UiState<String>,
    sessionsState: UiState<List<ChatSession>>,
    onLanguageSelected: (TutorLanguage) -> Unit,
    onSendMessage: (String, Bitmap?) -> Unit,
    onNewChat: () -> Unit,
    onOpenSession: (ChatSession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onOpenVoiceMode: () -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val voiceController = remember { VoiceTutorController(context) }
    val isListening by voiceController.isListening.collectAsStateWithLifecycle()
    val isSpeaking by voiceController.isSpeaking.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose { voiceController.release() }
    }

    var input by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showHistorySheet by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = SourceFileHelper.loadBitmapScaled(context, uri, maxDimension = 1280)
                if (bmp != null) {
                    attachedBitmap = bmp
                } else {
                    onToast("Could not load selected image.")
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
                    input = if (input.isBlank()) spoken else "$input $spoken"
                },
                onError = onToast
            )
        } else {
            onToast("Microphone permission denied.")
        }
    }

    val streamingText = (streamState as? UiState.Streaming)?.partialText
    val isBusy = streamState is UiState.Loading || streamState is UiState.Streaming

    LaunchedEffect(messages.size, streamingText?.length) {
        val count = messages.size + if (streamingText != null) 1 else 0
        if (count > 0) {
            listState.animateScrollToItem(count - 1)
        }
    }

    val quickPrompts = remember {
        listOf(
            "Explain Gauss Law in Hinglish",
            "Krebs cycle short tricks for NEET",
            "Solve x² - 5x + 6 = 0 step by step",
            "Difference between SN1 and SN2"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MedxTextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    activeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MedxTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "AI Tutor • ${language.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MedxElectricBlue
                )
            }
            IconButton(
                onClick = onOpenVoiceMode,
                modifier = Modifier.testTag("chat_open_voice_button")
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = "Real-time voice mode", tint = MedxAmethyst)
            }
            IconButton(
                onClick = { showHistorySheet = true },
                modifier = Modifier.testTag("chat_history_button")
            ) {
                Icon(Icons.Rounded.History, contentDescription = "Chat history", tint = MedxTextSecondary)
            }
            IconButton(
                onClick = {
                    voiceController.stopSpeaking()
                    onNewChat()
                },
                modifier = Modifier.testTag("chat_new_button")
            ) {
                Icon(Icons.Rounded.AddComment, contentDescription = "New chat", tint = MedxElectricBlue)
            }
        }

        // Language chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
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

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && streamingText == null) {
                item {
                    Spacer(Modifier.height(24.dp))
                    GlowingCard(glowColor = MedxElectricBlue) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            GlowingIconBadge(Icons.Rounded.AutoAwesome, MedxCyanGlow, size = 54.dp)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Ask anything — Physics, Chemistry, Bio or Maths",
                                style = MaterialTheme.typography.titleMedium,
                                color = MedxTextPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Upload question photos, speak in Hindi/English/Hinglish, and hear answers aloud.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MedxTextSecondary
                            )
                            Spacer(Modifier.height(14.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                quickPrompts.forEach { qp ->
                                    Surface(
                                        onClick = { onSendMessage(qp, null) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MedxNavyElevated,
                                        border = BorderStroke(1.dp, MedxNavyStroke),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Text(qp, style = MaterialTheme.typography.bodyMedium, color = MedxElectricBlue)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubble(
                    entry = msg,
                    isSpeaking = isSpeaking,
                    onCopy = {
                        clipboard.setText(AnnotatedString(msg.text))
                        onToast("Copied reply!")
                    },
                    onSpeak = {
                        if (isSpeaking) voiceController.stopSpeaking()
                        else voiceController.speak(msg.text, language.speechTag)
                    }
                )
            }

            if (streamState is UiState.Loading) {
                item {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MedxElectricBlue)
                        Spacer(Modifier.width(10.dp))
                        Text("MedXAliul AI is thinking...", style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
                    }
                }
            }

            if (!streamingText.isNullOrEmpty()) {
                item {
                    ChatBubble(
                        entry = ChatMessageEntry(role = "model", text = streamingText),
                        isSpeaking = false,
                        onCopy = { clipboard.setText(AnnotatedString(streamingText)); onToast("Copied!") },
                        onSpeak = { voiceController.speak(streamingText, language.speechTag) }
                    )
                }
            }

            if (streamState is UiState.Error) {
                item {
                    ErrorBanner(message = streamState.message)
                }
            }

            item { Spacer(Modifier.height(6.dp)) }
        }

        // Attached image preview
        attachedBitmap?.let { previewBitmap ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MedxNavyElevated)
                    .border(1.dp, MedxElectricBlue.copy(0.5f), RoundedCornerShape(12.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Attached question image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Image ready for AI analysis",
                    style = MaterialTheme.typography.bodySmall,
                    color = MedxTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { attachedBitmap = null }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove image", tint = MedxRose)
                }
            }
        }

        // Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = {
                    imagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.testTag("chat_attach_image_button")
            ) {
                Icon(Icons.Rounded.Image, contentDescription = "Upload image", tint = MedxCyanGlow)
            }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask in Hindi, English or Hinglish...", color = MedxTextMuted) },
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MedxElectricBlue,
                    unfocusedBorderColor = MedxNavyStroke,
                    focusedTextColor = MedxTextPrimary,
                    unfocusedTextColor = MedxTextPrimary,
                    focusedContainerColor = MedxNavySurface,
                    unfocusedContainerColor = MedxNavySurface
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input")
            )

            IconButton(
                onClick = {
                    if (isListening) {
                        voiceController.stopListening()
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            voiceController.startListening(
                                languageTag = language.speechTag,
                                onResult = { spoken ->
                                    input = if (input.isBlank()) spoken else "$input $spoken"
                                },
                                onError = onToast
                            )
                        } else {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                modifier = Modifier.testTag("chat_mic_button")
            ) {
                Icon(
                    if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = "Voice dictation",
                    tint = if (isListening) MedxRose else MedxAmethyst
                )
            }

            Surface(
                onClick = {
                    if (!isBusy && (input.isNotBlank() || attachedBitmap != null)) {
                        val textToSend = input
                        val imgToSend = attachedBitmap
                        input = ""
                        attachedBitmap = null
                        onSendMessage(textToSend, imgToSend)
                    }
                },
                shape = CircleShape,
                color = if (isBusy) MedxNavyElevated else MedxRoyalViolet,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send message",
                        tint = if (isBusy) MedxTextMuted else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    // Chat History Sheet
    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = MedxNavySurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Saved Chat History", style = MaterialTheme.typography.titleLarge, color = MedxTextPrimary)
                    Surface(
                        onClick = {
                            onNewChat()
                            showHistorySheet = false
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MedxRoyalViolet.copy(0.28f),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text("+ New Chat", color = MedxElectricBlue, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                when (sessionsState) {
                    is UiState.Loading -> CircularProgressIndicator(color = MedxElectricBlue)
                    is UiState.Error -> ErrorBanner(sessionsState.message)
                    is UiState.Success -> {
                        if (sessionsState.data.isEmpty()) {
                            Text(
                                "No saved conversations yet. Ask your first question!",
                                color = MedxTextSecondary,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.heightIn(max = 380.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(sessionsState.data, key = { it.id }) { session ->
                                    Surface(
                                        onClick = {
                                            onOpenSession(session)
                                            showHistorySheet = false
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MedxNavyElevated,
                                        border = BorderStroke(1.dp, MedxNavyStroke)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    session.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MedxTextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    "${session.language} • ${session.messageCount} msgs • ${session.lastMessagePreview}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MedxTextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(onClick = { onDeleteSession(session.id) }) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete chat",
                                                    tint = MedxRose
                                                )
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

@Composable
private fun ChatBubble(
    entry: ChatMessageEntry,
    isSpeaking: Boolean,
    onCopy: () -> Unit,
    onSpeak: () -> Unit
) {
    val isUser = entry.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) MedxRoyalViolet.copy(alpha = 0.35f) else MedxNavyElevated,
            border = BorderStroke(
                1.dp,
                if (isUser) MedxElectricBlue.copy(0.55f) else MedxNavyStroke
            ),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        if (isUser) "You" else "MedXAliul AI",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isUser) MedxCyanGlow else MedxElectricBlue
                    )
                    if (entry.hasImage) {
                        Text(
                            "• Photo attached",
                            style = MaterialTheme.typography.labelSmall,
                            color = MedxAmethyst
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    entry.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MedxTextPrimary
                )
                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = onSpeak) {
                            Icon(
                                if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                contentDescription = "Read answer aloud",
                                tint = MedxCyanGlow,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onCopy) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "Copy reply",
                                tint = MedxTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
