package com.example.ui.screens.tutor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChatSession
import com.example.data.StudyPlan
import com.example.data.TutorLanguage
import com.example.data.UiState
import com.example.data.WhiteboardLesson
import com.example.ui.components.GlowingCard
import com.example.ui.components.GlowingIconBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MedxAmethyst
import com.example.ui.theme.MedxCyanGlow
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxEmerald
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxNavyStroke
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary

private data class TutorFeatureItem(
    val route: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String
)

@Composable
fun TutorHubScreen(
    language: TutorLanguage,
    chatSessionsState: UiState<List<ChatSession>>,
    studyPlansState: UiState<List<StudyPlan>>,
    lessonsState: UiState<List<WhiteboardLesson>>,
    onLanguageSelected: (TutorLanguage) -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val features = listOf(
        TutorFeatureItem(
            "tutor_chat", "AI Chat", "Multi-turn tutoring with images, history & Hinglish",
            "CHAT", Icons.Rounded.Forum, MedxElectricBlue, "tutor_btn_chat"
        ),
        TutorFeatureItem(
            "tutor_voice", "Voice Tutor", "Real-time speech-to-text & spoken explanations",
            "LIVE VOICE", Icons.Rounded.GraphicEq, MedxAmethyst, "tutor_btn_voice"
        ),
        TutorFeatureItem(
            "tutor_planner", "Study Planner", "Daily & weekly schedules with topic tracking",
            "PLAN", Icons.Rounded.CalendarMonth, MedxEmerald, "tutor_btn_planner"
        ),
        TutorFeatureItem(
            "tutor_images", "Image Studio", "Generate, edit & understand educational visuals",
            "VISUALS", Icons.Rounded.Image, Color(0xFFF59E0B), "tutor_btn_images"
        ),
        TutorFeatureItem(
            "tutor_text_fix", "Text Correction", "Fix Hindi, English & Hinglish grammar & clarity",
            "POLISH", Icons.Rounded.AutoFixHigh, Color(0xFFF43F5E), "tutor_btn_text_fix"
        ),
        TutorFeatureItem(
            "tutor_whiteboard", "Live Board", "Step-by-step equations, graphs, ink & voice Q&A",
            "FLAGSHIP", Icons.Rounded.Draw, MedxCyanGlow, "tutor_btn_whiteboard"
        )
    )

    val chatCount = (chatSessionsState as? UiState.Success)?.data?.size ?: 0
    val planCount = (studyPlansState as? UiState.Success)?.data?.size ?: 0
    val lessonCount = (lessonsState as? UiState.Success)?.data?.size ?: 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("tutor_hub_back")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MedxTextPrimary)
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "MedXAliul AI Tutor",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MedxTextPrimary
                    )
                    Text(
                        "Chat, Voice, Planner, Visuals, Grammar & Live Board",
                        style = MaterialTheme.typography.bodySmall,
                        color = MedxElectricBlue
                    )
                }
            }
        }

        // Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MedxRoyalViolet.copy(alpha = 0.38f),
                                MedxElectricBlue.copy(alpha = 0.22f),
                                MedxNavyElevated
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(MedxCyanGlow.copy(0.6f), MedxRoyalViolet.copy(0.6f))),
                        RoundedCornerShape(22.dp)
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlowingIconBadge(Icons.Rounded.Psychology, MedxCyanGlow, size = 46.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "Personal Gemini Tutor",
                                style = MaterialTheme.typography.titleLarge,
                                color = MedxTextPrimary
                            )
                            Text(
                                "Choose your preferred teaching language",
                                style = MaterialTheme.typography.bodySmall,
                                color = MedxTextSecondary
                            )
                        }
                    }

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
                                    selectedContainerColor = MedxRoyalViolet.copy(alpha = 0.35f),
                                    selectedLabelColor = MedxElectricBlue,
                                    containerColor = MedxNavyElevated,
                                    labelColor = MedxTextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = language == lang,
                                    borderColor = MedxNavyStroke,
                                    selectedBorderColor = MedxElectricBlue
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("tutor_lang_${lang.label.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Cloud Stats Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TutorStatBadge("Saved Chats", "$chatCount", MedxElectricBlue, Modifier.weight(1f))
                TutorStatBadge("Study Plans", "$planCount", MedxEmerald, Modifier.weight(1f))
                TutorStatBadge("Board Lessons", "$lessonCount", MedxCyanGlow, Modifier.weight(1f))
            }
        }

        item {
            SectionHeader(
                title = "AI Tutor Tools",
                subtitle = "Six dedicated workspaces powered by Gemini AI"
            )
        }

        // 2-col (phone) / 3-col (tablet) feature cards
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cols = if (maxWidth >= 680.dp) 3 else 2
                val rows = features.chunked(cols)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { f ->
                                GlowingCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag(f.testTag),
                                    glowColor = f.accent,
                                    cornerRadius = 20.dp,
                                    onClick = { onNavigate(f.route) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        GlowingIconBadge(f.icon, f.accent, size = 44.dp)
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = f.accent.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, f.accent.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                f.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = f.accent,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        f.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MedxTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        f.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MedxTextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            repeat(cols - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun TutorStatBadge(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MedxNavyElevated,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = color
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MedxTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
