package com.example.ui.screens.tutor

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.StudyPlan
import com.example.data.UiState
import com.example.data.toPlanItems
import com.example.tutor.StudyReminderScheduler
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlowingCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.subjectColor
import com.example.ui.theme.MedxAmethyst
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

@Composable
fun StudyPlannerScreen(
    plansState: UiState<List<StudyPlan>>,
    generationState: UiState<Unit>,
    onGeneratePlan: (examGoal: String, subjects: String, scheduleType: String, hoursPerDay: Int, weakChapters: String) -> Unit,
    onToggleTask: (StudyPlan, String) -> Unit,
    onDeletePlan: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var reminderConfig by remember { mutableStateOf(StudyReminderScheduler.load(context)) }
    var reminderStatus by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            StudyReminderScheduler.scheduleDaily(context, reminderConfig.hour, reminderConfig.minute)
                .onSuccess {
                    reminderConfig = reminderConfig.copy(enabled = true)
                    reminderStatus = "Daily reminder set for ${StudyReminderScheduler.formatTimeLabel(reminderConfig.hour, reminderConfig.minute)}"
                }
                .onFailure {
                    reminderStatus = it.localizedMessage ?: "Could not schedule reminder."
                }
        } else {
            reminderConfig = reminderConfig.copy(enabled = false)
            reminderStatus = "Notifications permission denied. Enable it in Settings to receive study reminders."
        }
    }

    var scheduleType by remember { mutableStateOf("weekly") }
    var examGoal by remember { mutableStateOf("NEET 2026") }
    var subjectFocus by remember { mutableStateOf("Physics, Chemistry & Biology") }
    var weakChapters by remember { mutableStateOf("") }
    var hoursFloat by remember { mutableFloatStateOf(6f) }
    var selectedPlanId by remember { mutableStateOf<String?>(null) }
    var filterPendingOnly by remember { mutableStateOf(false) }

    val plans = (plansState as? UiState.Success)?.data.orEmpty()
    val activePlan = plans.firstOrNull { it.id == selectedPlanId } ?: plans.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("planner_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MedxTextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Smart Study Planner", style = MaterialTheme.typography.headlineSmall, color = MedxTextPrimary)
                    Text("Daily & weekly chapter-wise schedules saved on this device", style = MaterialTheme.typography.bodySmall, color = MedxEmerald)
                }
            }
        }

        // Daily Study Reminder Card (inexact AlarmManager + POST_NOTIFICATIONS)
        item {
            val timePresets = remember { listOf(6 to 0, 19 to 0, 21 to 0) }
            GlowingCard(glowColor = MedxElectricBlue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MedxElectricBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "Daily Study Reminder",
                                style = MaterialTheme.typography.titleSmall,
                                color = MedxTextPrimary
                            )
                            Text(
                                if (reminderConfig.enabled) {
                                    "Scheduled near ${StudyReminderScheduler.formatTimeLabel(reminderConfig.hour, reminderConfig.minute)}"
                                } else {
                                    "Off • gentle daily NEET study alert"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (reminderConfig.enabled) MedxEmerald else MedxTextSecondary
                            )
                        }
                    }
                    Switch(
                        checked = reminderConfig.enabled,
                        onCheckedChange = { enable ->
                            if (!enable) {
                                StudyReminderScheduler.cancel(context)
                                reminderConfig = reminderConfig.copy(enabled = false)
                                reminderStatus = "Daily reminder turned off."
                            } else {
                                val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                if (needsPermission) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    StudyReminderScheduler.scheduleDaily(context, reminderConfig.hour, reminderConfig.minute)
                                        .onSuccess {
                                            reminderConfig = reminderConfig.copy(enabled = true)
                                            reminderStatus = "Daily reminder set for ${StudyReminderScheduler.formatTimeLabel(reminderConfig.hour, reminderConfig.minute)}"
                                        }
                                        .onFailure {
                                            reminderStatus = it.localizedMessage ?: "Could not schedule reminder."
                                        }
                                }
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MedxNavyDeep,
                            checkedTrackColor = MedxEmerald
                        ),
                        modifier = Modifier.testTag("planner_reminder_switch")
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    timePresets.forEach { (presetHour, presetMinute) ->
                        val selected = reminderConfig.hour == presetHour && reminderConfig.minute == presetMinute
                        FilterChip(
                            selected = selected,
                            onClick = {
                                reminderConfig = reminderConfig.copy(hour = presetHour, minute = presetMinute)
                                if (reminderConfig.enabled) {
                                    StudyReminderScheduler.scheduleDaily(context, presetHour, presetMinute)
                                        .onSuccess {
                                            reminderStatus = "Reminder moved to ${StudyReminderScheduler.formatTimeLabel(presetHour, presetMinute)}"
                                        }
                                        .onFailure {
                                            reminderStatus = it.localizedMessage ?: "Could not reschedule reminder."
                                        }
                                }
                            },
                            label = { Text(StudyReminderScheduler.formatTimeLabel(presetHour, presetMinute)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MedxElectricBlue.copy(0.28f),
                                selectedLabelColor = MedxElectricBlue,
                                containerColor = MedxNavyElevated,
                                labelColor = MedxTextSecondary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                reminderStatus?.let { status ->
                    Spacer(Modifier.height(6.dp))
                    Text(status, style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
                }
            }
        }

        // Generator Form
        item {
            GlowingCard(glowColor = MedxEmerald) {
                Text("Generate Personalized Schedule", style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("daily" to "Daily Plan", "weekly" to "Weekly Plan").forEach { (key, label) ->
                        FilterChip(
                            selected = scheduleType == key,
                            onClick = { scheduleType = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MedxEmerald.copy(0.28f),
                                selectedLabelColor = MedxEmerald,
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = examGoal,
                        onValueChange = { examGoal = it },
                        label = { Text("Exam Goal") },
                        singleLine = true,
                        colors = plannerFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = subjectFocus,
                        onValueChange = { subjectFocus = it },
                        label = { Text("Subjects") },
                        singleLine = true,
                        colors = plannerFieldColors(),
                        modifier = Modifier.weight(1.3f)
                    )
                }
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = weakChapters,
                    onValueChange = { weakChapters = it },
                    label = { Text("Weak or priority chapters (optional)") },
                    placeholder = { Text("e.g., Rotational Motion, Equilibrium, Genetics") },
                    colors = plannerFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("planner_weak_chapters_input")
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Daily Study Time", style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
                    Text("${hoursFloat.toInt()} hrs/day", style = MaterialTheme.typography.labelLarge, color = MedxEmerald)
                }
                Slider(
                    value = hoursFloat,
                    onValueChange = { hoursFloat = it },
                    valueRange = 2f..14f,
                    steps = 11,
                    colors = SliderDefaults.colors(thumbColor = MedxEmerald, activeTrackColor = MedxEmerald)
                )

                Spacer(Modifier.height(6.dp))
                GradientActionButton(
                    text = if (generationState is UiState.Loading) "Building Schedule..." else "Generate Study Plan",
                    icon = Icons.Rounded.AutoAwesome,
                    isLoading = generationState is UiState.Loading,
                    onClick = {
                        onGeneratePlan(examGoal, subjectFocus, scheduleType, hoursFloat.toInt(), weakChapters)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "planner_generate_button"
                )
            }
        }

        if (generationState is UiState.Error) {
            item { ErrorBanner(generationState.message) }
        }

        // Saved Plan Selector Pills
        if (plans.isNotEmpty()) {
            item {
                SectionHeader(title = "Your Saved Plans", subtitle = "${plans.size} active schedule(s)")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    plans.forEach { p ->
                        FilterChip(
                            selected = activePlan?.id == p.id,
                            onClick = { selectedPlanId = p.id },
                            label = { Text(p.title.take(26), maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
        }

        when (plansState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MedxEmerald)
                }
            }
            is UiState.Error -> item { ErrorBanner(plansState.message) }
            is UiState.Success -> {
                if (activePlan == null) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.CalendarMonth,
                            title = "No Study Plan Yet",
                            description = "Enter your exam target and weak chapters above to generate a tailored schedule with revision & practice tasks."
                        )
                    }
                } else {
                    val allItems = activePlan.toPlanItems()
                    val doneCount = allItems.count { it.completed }
                    val ratio = if (allItems.isNotEmpty()) doneCount.toFloat() / allItems.size else 0f
                    val shownItems = if (filterPendingOnly) allItems.filter { !it.completed } else allItems

                    item {
                        GlowingCard(glowColor = MedxElectricBlue) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(activePlan.title, style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
                                    Text(
                                        "${activePlan.scheduleType.uppercase()} • ${activePlan.hoursPerDay}h/day • $doneCount/${allItems.size} completed",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MedxEmerald
                                    )
                                }
                                IconButton(onClick = { onDeletePlan(activePlan.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete plan", tint = MedxRose)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                color = MedxEmerald,
                                trackColor = MedxNavyStroke,
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !filterPendingOnly,
                                    onClick = { filterPendingOnly = false },
                                    label = { Text("All (${allItems.size})") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                FilterChip(
                                    selected = filterPendingOnly,
                                    onClick = { filterPendingOnly = true },
                                    label = { Text("Pending (${allItems.size - doneCount})") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    if (activePlan.revisionAdvice.isNotBlank() || activePlan.practiceAdvice.isNotBlank()) {
                        item {
                            GlowingCard(glowColor = MedxAmethyst) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Revision & Practice Strategy", style = MaterialTheme.typography.titleSmall, color = MedxTextPrimary)
                                }
                                if (activePlan.revisionAdvice.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text("Revision: ${activePlan.revisionAdvice}", style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
                                }
                                if (activePlan.practiceAdvice.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text("Practice: ${activePlan.practiceAdvice}", style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
                                }
                            }
                        }
                    }

                    items(shownItems, key = { "${activePlan.id}_${it.id}" }) { task ->
                        val accent = subjectColor(task.subject)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MedxNavyElevated,
                            border = BorderStroke(1.dp, if (task.completed) MedxEmerald.copy(0.45f) else accent.copy(0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleTask(activePlan, task.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (task.completed) "Completed" else "Pending",
                                    tint = if (task.completed) MedxEmerald else accent,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(task.dayLabel, style = MaterialTheme.typography.labelSmall, color = MedxElectricBlue)
                                        Text("• ${task.subject}", style = MaterialTheme.typography.labelSmall, color = accent)
                                        Text("• ${task.durationMinutes} min", style = MaterialTheme.typography.labelSmall, color = MedxTextMuted)
                                    }
                                    Text(
                                        "${task.chapter}: ${task.topic}",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (task.completed) MedxTextMuted else MedxTextPrimary
                                    )
                                    if (task.notes.isNotBlank()) {
                                        Text(task.notes, style = MaterialTheme.typography.bodySmall, color = MedxTextSecondary)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accent.copy(0.16f)
                                ) {
                                    Text(
                                        task.taskType.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            else -> Unit
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun plannerFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MedxEmerald,
    unfocusedBorderColor = MedxNavyStroke,
    focusedTextColor = MedxTextPrimary,
    unfocusedTextColor = MedxTextPrimary,
    focusedContainerColor = MedxNavySurface,
    unfocusedContainerColor = MedxNavySurface,
    focusedLabelColor = MedxEmerald,
    unfocusedLabelColor = MedxTextMuted
)
