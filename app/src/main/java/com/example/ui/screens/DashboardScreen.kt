package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Transform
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.NcertCatalog
import com.example.data.NcertProgress
import com.example.data.StudyDocument
import com.example.data.TestResult
import com.example.data.UiState
import com.example.ui.components.GlowingCard
import com.example.ui.components.GlowingIconBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.subjectColor
import com.example.ui.theme.MedxAmethyst
import com.example.ui.theme.MedxCyanGlow
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxEmerald
import com.example.ui.theme.MedxHeroOverlayGradient
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxNavyStroke
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary

data class DashboardModule(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String
)

@Composable
fun DashboardScreen(
    userDisplayName: String,
    studentProfileSummary: String = "MEDXALIUL AI • Your Ultimate Study Partner",
    documentsState: UiState<List<StudyDocument>>,
    testResultsState: UiState<List<TestResult>>,
    ncertProgressState: UiState<List<NcertProgress>>,
    onNavigate: (String) -> Unit,
    onOpenDocument: (StudyDocument) -> Unit,
    onOpenNewEditor: () -> Unit,
    onEditProfile: () -> Unit
) {
    val modules = listOf(
        DashboardModule("question_maker", "AI Question Maker", "NEET / JEE / Olympiad MCQ, A-R & Numericals", "AI GEN", Icons.Rounded.Quiz, MedxElectricBlue, "module_question_maker"),
        DashboardModule("notes_studio", "AI Notes Studio", "Gemini Canvas A4 notes & saved prompts", "CANVAS", Icons.Rounded.AutoAwesome, MedxAmethyst, "module_notes_studio"),
        DashboardModule("file_converter", "AI File Converter", "PDF, DOCX, PPTX + Exact Handwritten Mode", "EXACT", Icons.Rounded.Transform, MedxCyanGlow, "module_file_converter"),
        DashboardModule("mock_test", "Mock Test", "Timed +4/-1 exam engine & solution review", "EXAM", Icons.Rounded.Timer, MedxRoyalViolet, "module_mock_test"),
        DashboardModule("performance", "Performance Tracker", "Accuracy curves, weak topics & scores", "STATS", Icons.Rounded.Insights, MedxEmerald, "module_performance"),
        DashboardModule("ncert_explorer", "NCERT Explorer", "Class 11–12 PCB syllabus & AI explainer", "NCERT", Icons.AutoMirrored.Rounded.MenuBook, Color(0xFFF59E0B), "module_ncert_explorer")
    )

    val docs = (documentsState as? UiState.Success)?.data.orEmpty()
    val results = (testResultsState as? UiState.Success)?.data.orEmpty()
    val progress = (ncertProgressState as? UiState.Success)?.data.orEmpty()
    val avgAccuracy = if (results.isNotEmpty()) results.map { it.accuracyPercent }.average().toInt() else 0
    val masteredCount = progress.count { it.status == "mastered" }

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(MedxElectricBlue, MedxRoyalViolet))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userDisplayName.firstOrNull()?.uppercase() ?: "M",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Welcome back, ${userDisplayName.substringBefore(' ')}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MedxTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            studentProfileSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MedxElectricBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onEditProfile,
                    modifier = Modifier.testTag("edit_profile_button")
                ) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "Edit student profile",
                        tint = MedxElectricBlue
                    )
                }
            }
        }

        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(MedxElectricBlue.copy(0.65f), MedxRoyalViolet.copy(0.65f))),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                val heroContext = LocalContext.current
                AsyncImage(
                    model = ImageRequest.Builder(heroContext)
                        .data(R.drawable.img_hero_medx_1797742232506)
                        .crossfade(true)
                        .build(),
                    contentDescription = "DNA molecular AI hero artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MedxHeroOverlayGradient)
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(0.76f),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MedxElectricBlue.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, MedxElectricBlue.copy(0.55f))
                        ) {
                            Text(
                                "MEDXALIUL AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MedxElectricBlue,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Master Physics, Chemistry & Biology.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MedxTextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Generate NCERT-aligned questions, convert handwritten PDFs & export A4 notes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedxTextSecondary,
                            maxLines = 2
                        )
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            onClick = onOpenNewEditor,
                            shape = RoundedCornerShape(12.dp),
                            color = MedxRoyalViolet.copy(alpha = 0.9f),
                            modifier = Modifier.testTag("open_document_editor_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open A4 Document Editor", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Live Stats Strip (real data from Firestore)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatChip("Saved Notes", "${docs.size}", MedxElectricBlue, Modifier.weight(1f))
                StatChip("Tests Taken", "${results.size}", MedxAmethyst, Modifier.weight(1f))
                StatChip("Avg Accuracy", if (results.isEmpty()) "—" else "$avgAccuracy%", MedxEmerald, Modifier.weight(1f))
                StatChip("Mastered", "$masteredCount/${NcertCatalog.chapters.size}", Color(0xFFF59E0B), Modifier.weight(1f))
            }
        }

        // Dedicated AI Tutor Section (Preserves all existing dashboard modules below)
        item {
            AiTutorQuickSection(onNavigate = onNavigate)
        }

        item {
            SectionHeader(
                title = "Core Study Modules",
                subtitle = "Six integrated workspaces powered by Gemini AI"
            )
        }

        // Adaptive 2-col (phone) or 3-col (tablet) module grid
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 680.dp) 3 else 2
                val rows = modules.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { mod ->
                                ModuleCard(
                                    module = mod,
                                    onClick = { onNavigate(mod.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Recent Documents Section
        if (docs.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "Recent Documents",
                    subtitle = "Tap to continue editing in A4 workspace"
                )
            }
            items(docs.take(4).size) { idx ->
                val doc = docs[idx]
                GlowingCard(
                    glowColor = subjectColor(doc.subject),
                    onClick = { onOpenDocument(doc) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlowingIconBadge(Icons.Rounded.Description, subjectColor(doc.subject), size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                doc.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MedxTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${doc.subject} • ${doc.docType.uppercase()} • ${doc.pageCount} page(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MedxTextSecondary
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open document",
                            tint = MedxElectricBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun StatChip(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MedxNavyElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                color = accent,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MedxTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModuleCard(
    module: DashboardModule,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlowingCard(
        modifier = modifier.testTag(module.testTag),
        glowColor = module.accent,
        cornerRadius = 20.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            GlowingIconBadge(icon = module.icon, tint = module.accent, size = 44.dp)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = module.accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, module.accent.copy(alpha = 0.45f))
            ) {
                Text(
                    module.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = module.accent,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = module.title,
            style = MaterialTheme.typography.titleMedium,
            color = MedxTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = module.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MedxTextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AiTutorQuickSection(onNavigate: (String) -> Unit) {
    val tutorShortcuts = listOf(
        Triple("tutor_chat", "Chat", Icons.Rounded.Forum to MedxElectricBlue),
        Triple("tutor_voice", "Voice", Icons.Rounded.GraphicEq to MedxAmethyst),
        Triple("tutor_planner", "Planner", Icons.Rounded.CalendarMonth to MedxEmerald),
        Triple("tutor_images", "Image Gen", Icons.Rounded.Image to Color(0xFFF59E0B)),
        Triple("tutor_text_fix", "Text Fix", Icons.Rounded.AutoFixHigh to Color(0xFFF43F5E)),
        Triple("tutor_whiteboard", "Live Board", Icons.Rounded.Draw to MedxCyanGlow)
    )

    GlowingCard(glowColor = MedxCyanGlow, cornerRadius = 22.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                GlowingIconBadge(Icons.Rounded.Psychology, MedxCyanGlow, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        "AI Tutor Studio",
                        style = MaterialTheme.typography.titleMedium,
                        color = MedxTextPrimary
                    )
                    Text(
                        "Hindi • English • Hinglish • Live Board",
                        style = MaterialTheme.typography.bodySmall,
                        color = MedxCyanGlow
                    )
                }
            }
            Surface(
                onClick = { onNavigate("ai_tutor") },
                shape = RoundedCornerShape(10.dp),
                color = MedxRoyalViolet.copy(alpha = 0.28f),
                border = BorderStroke(1.dp, MedxElectricBlue.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("open_ai_tutor_hub_button")
            ) {
                Text(
                    "Open Hub",
                    style = MaterialTheme.typography.labelLarge,
                    color = MedxElectricBlue,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tutorShortcuts.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { (route, label, iconAndColor) ->
                        val (icon, tint) = iconAndColor
                        Surface(
                            onClick = { onNavigate(route) },
                            shape = RoundedCornerShape(14.dp),
                            color = MedxNavyElevated,
                            border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_$route")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MedxTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
