package com.example.ui.screens.tutor

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChatMessageEntry
import com.example.data.TutorLanguage
import com.example.data.UiState
import com.example.tutor.VoiceTutorController
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlowingCard
import com.example.ui.theme.MedxAmethyst
import com.example.ui.theme.MedxCyanGlow
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxNavyStroke
import com.example.ui.theme.MedxRose
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary

@Composable
fun VoiceTutorScreen(
    language: TutorLanguage,
    messages: List<ChatMessageEntry>,
    streamState: UiState<String>,
    onLanguageSelected: (TutorLanguage) -> Unit,
    onSendVoicePrompt: (String, (String) -> Unit) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val voiceController = remember { VoiceTutorController(context) }
    val isListening by voiceController.isListening.collectAsStateWithLifecycle()
    val isSpeaking by voiceController.isSpeaking.collectAsStateWithLifecycle()
    val partialTranscript by voiceController.partialTranscript.collectAsStateWithLifecycle()
    val audioLevel by voiceController.audioLevel.collectAsStateWithLifecycle()

    var handsFreeLoop by remember { mutableStateOf(true) }
    var statusLabel by remember { mutableStateOf("Tap the glowing orb to start talking") }

    DisposableEffect(Unit) {
        onDispose { voiceController.release() }
    }

    fun startVoiceTurn() {
        statusLabel = "Listening in ${language.label}..."
        voiceController.startListening(
            languageTag = language.speechTag,
            onResult = { spoken ->
                statusLabel = "Thinking..."
                onSendVoicePrompt(spoken) { reply ->
                    statusLabel = "Speaking..."
                    voiceController.speak(
                        text = reply,
                        languageTag = language.speechTag,
                        onDone = {
                            if (handsFreeLoop) {
                                startVoiceTurn()
                            } else {
                                statusLabel = "Tap the orb to continue"
                            }
                        }
                    )
                }
            },
            onError = { err ->
                statusLabel = err
                onToast(err)
            }
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceTurn() else {
            statusLabel = "Microphone permission is required for voice chat."
            onToast("Please grant microphone access to speak with AI Tutor.")
        }
    }

    val targetScale = when {
        isListening -> 1.08f + (audioLevel * 0.25f)
        isSpeaking -> 1.14f
        streamState is UiState.Loading -> 0.96f
        else -> 1.0f
    }
    val orbScale by animateFloatAsState(targetScale, spring(dampingRatio = 0.6f), label = "orb_scale")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("voice_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MedxTextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Real-Time Voice Tutor", style = MaterialTheme.typography.headlineSmall, color = MedxTextPrimary)
                Text("Speech-to-Text + Gemini AI + Text-to-Speech", style = MaterialTheme.typography.bodySmall, color = MedxAmethyst)
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TutorLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = language == lang,
                    onClick = { onLanguageSelected(lang) },
                    label = { Text(lang.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MedxRoyalViolet.copy(0.35f),
                        selectedLabelColor = MedxElectricBlue,
                        containerColor = MedxNavyElevated,
                        labelColor = MedxTextSecondary
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Continuous conversation", style = MaterialTheme.typography.titleSmall, color = MedxTextPrimary)
                Text("Auto-listen again after AI finishes speaking", style = MaterialTheme.typography.bodySmall, color = MedxTextMuted)
            }
            Switch(checked = handsFreeLoop, onCheckedChange = { handsFreeLoop = it })
        }

        // Animated Voice Orb
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .scale(orbScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = when {
                                isListening -> listOf(MedxCyanGlow, MedxRoyalViolet, MedxNavyElevated)
                                isSpeaking -> listOf(MedxAmethyst, MedxElectricBlue, MedxNavyElevated)
                                else -> listOf(MedxRoyalViolet.copy(0.9f), MedxElectricBlue.copy(0.55f), MedxNavyElevated)
                            }
                        )
                    )
                    .border(
                        2.dp,
                        if (isListening || isSpeaking) MedxCyanGlow else MedxRoyalViolet.copy(0.6f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    onClick = {
                        when {
                            isListening -> {
                                voiceController.stopListening()
                                statusLabel = "Paused. Tap to speak again."
                            }
                            isSpeaking -> {
                                voiceController.stopSpeaking()
                                statusLabel = "Stopped speaking. Tap to talk."
                            }
                            else -> {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) startVoiceTurn()
                                else permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("voice_orb_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (streamState is UiState.Loading) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(44.dp))
                        } else {
                            Icon(
                                when {
                                    isListening -> Icons.Rounded.GraphicEq
                                    isSpeaking -> Icons.Rounded.VolumeUp
                                    else -> Icons.Rounded.Mic
                                },
                                contentDescription = "Toggle voice tutor",
                                tint = Color.White,
                                modifier = Modifier.size(54.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                statusLabel,
                style = MaterialTheme.typography.titleSmall,
                color = if (isListening) MedxCyanGlow else if (isSpeaking) MedxAmethyst else MedxTextPrimary,
                textAlign = TextAlign.Center
            )
            if (partialTranscript.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "\"$partialTranscript\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MedxElectricBlue,
                    textAlign = TextAlign.Center
                )
            }
            if (isSpeaking || isListening) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    onClick = {
                        voiceController.stopListening()
                        voiceController.stopSpeaking()
                        statusLabel = "Conversation paused."
                    },
                    shape = RoundedCornerShape(50),
                    color = MedxRose.copy(0.22f),
                    border = BorderStroke(1.dp, MedxRose.copy(0.6f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("voice_stop_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, tint = MedxRose, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Stop", color = MedxRose, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (streamState is UiState.Error) {
            ErrorBanner(streamState.message)
            Spacer(Modifier.height(8.dp))
        }

        if (!voiceController.isSpeechRecognitionAvailable) {
            ErrorBanner("Note: Android Speech Recognition service is not installed on this device/emulator. Voice output (TTS) and AI Chat remain available.")
            Spacer(Modifier.height(8.dp))
        }

        // Recent Voice Transcript
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages.takeLast(8), key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                GlowingCard(glowColor = if (isUser) MedxElectricBlue else MedxAmethyst) {
                    Text(
                        if (isUser) "You said" else "MedXAliul Voice Tutor",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isUser) MedxCyanGlow else MedxAmethyst
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = MedxTextPrimary)
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
