package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.ProfileValidationResult
import com.example.data.StudentClass
import com.example.data.StudentCurriculumCatalog
import com.example.data.StudentProfile
import com.example.data.StudentStream
import com.example.data.normalizeIndianMobile
import com.example.data.validateStudentProfile
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlowingCard
import com.example.ui.components.GradientActionButton
import com.example.ui.theme.MedxBackgroundBrush
import com.example.ui.theme.MedxCyanGlow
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
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun StudentProfileScreen(
    existingProfile: StudentProfile?,
    onSaveProfile: suspend (StudentProfile) -> Result<StudentProfile>,
    onProfileSaved: (StudentProfile) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    val isEditMode = existingProfile != null
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (isEditMode && onCancel != null) {
        BackHandler(onBack = onCancel)
    }

    var fullName by remember(existingProfile) { mutableStateOf(existingProfile?.fullName.orEmpty()) }
    var mobileNumber by remember(existingProfile) { mutableStateOf(existingProfile?.mobileNumber.orEmpty()) }
    var selectedClass by remember(existingProfile) { mutableStateOf(existingProfile?.classLevel ?: StudentClass.CLASS_11) }
    var selectedStream by remember(existingProfile) { mutableStateOf(existingProfile?.stream ?: StudentStream.PCB) }
    var selectedSubjects by remember(existingProfile) {
        val initial = existingProfile?.subjects?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: StudentCurriculumCatalog.defaultSubjectsFor(
                existingProfile?.classLevel ?: StudentClass.CLASS_11,
                existingProfile?.stream ?: StudentStream.PCB
            ).toSet()
        mutableStateOf(initial)
    }

    var classDropdownExpanded by remember { mutableStateOf(false) }
    var subjectsDropdownExpanded by remember { mutableStateOf(false) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var mobileError by remember { mutableStateOf<String?>(null) }
    var subjectsError by remember { mutableStateOf<String?>(null) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val availableSubjects = remember(selectedClass, selectedStream) {
        StudentCurriculumCatalog.subjectsFor(selectedClass, selectedStream)
    }
    val isSeniorClass = selectedClass == StudentClass.CLASS_11 || selectedClass == StudentClass.CLASS_12

    fun applyCurriculumChange(newClass: StudentClass, newStream: StudentStream, forcePreset: Boolean = false) {
        val changed = newClass != selectedClass || newStream != selectedStream
        selectedClass = newClass
        selectedStream = newStream
        if (changed || forcePreset) {
            val nextAllowed = StudentCurriculumCatalog.subjectsFor(newClass, newStream).toSet()
            val retained = if (forcePreset) emptySet() else selectedSubjects.intersect(nextAllowed)
            selectedSubjects = if (retained.isNotEmpty()) {
                retained
            } else {
                StudentCurriculumCatalog.defaultSubjectsFor(newClass, newStream).toSet()
            }
            subjectsError = null
        }
    }

    val selectedInCurrent = remember(selectedSubjects, availableSubjects) {
        availableSubjects.filter { it in selectedSubjects }
    }
    val subjectsSummaryText = if (selectedInCurrent.isEmpty()) {
        "Select subjects"
    } else {
        selectedInCurrent.joinToString(", ")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MedxBackgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar for edit mode, or visual banner for first-time registration
            if (isEditMode && onCancel != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("profile_cancel_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = MedxTextPrimary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text(
                            "Edit Student Profile",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MedxTextPrimary
                        )
                        Text(
                            "Update your class, combination, and subjects anytime",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedxTextSecondary
                        )
                    }
                }
            } else {
                // Preserved MedXAliul AI Welcome Header: neon stethoscope, badge, title, subtitle & 3 feature cards
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(MedxNavyElevated)
                            .border(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(MedxElectricBlue.copy(0.65f), MedxRoyalViolet.copy(0.65f))
                                ),
                                RoundedCornerShape(28.dp)
                            )
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(R.drawable.img_auth_banner_1797742231308)
                                .crossfade(true)
                                .build(),
                            contentDescription = "MedXAliul AI neon stethoscope illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MedxRoyalViolet.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, MedxElectricBlue.copy(alpha = 0.45f))
                    ) {
                        Text(
                            "NEET • JEE • OLYMPIAD SUITE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MedxElectricBlue,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Text(
                        "MEDXALIUL AI",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MedxTextPrimary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Text(
                        "Your ultimate AI study platform for NCERT notes, MCQ practice, exact PDF conversion & live tutoring.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MedxTextSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WelcomeFeatureCard(
                            icon = Icons.Rounded.AutoAwesome,
                            label = "AI MCQs &\nNotes",
                            accent = MedxElectricBlue,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("welcome_feature_card_1")
                        )
                        WelcomeFeatureCard(
                            icon = Icons.Rounded.MenuBook,
                            label = "Exact PDF &\nNCERT",
                            accent = MedxCyanGlow,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("welcome_feature_card_2")
                        )
                        WelcomeFeatureCard(
                            icon = Icons.Rounded.Shield,
                            label = "Private &\nNo Login",
                            accent = MedxEmerald,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("welcome_feature_card_3")
                        )
                    }
                }
            }

            // Main Registration Form Card
            GlowingCard(glowColor = MedxElectricBlue) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // 1. Full Name
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = {
                            fullName = it
                            if (nameError != null) nameError = null
                            if (saveError != null) saveError = null
                        },
                        label = { Text("Full Name") },
                        placeholder = { Text("e.g., Aarav Sharma") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = MedxElectricBlue)
                        },
                        singleLine = true,
                        isError = nameError != null,
                        supportingText = nameError?.let { err -> { Text(err, color = MedxRose) } },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        colors = profileFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )

                    // 2. 10-digit Indian Mobile Number (NO OTP, NO SMS verification)
                    OutlinedTextField(
                        value = mobileNumber,
                        onValueChange = { raw ->
                            mobileNumber = normalizeIndianMobile(raw).take(10)
                            if (mobileError != null) mobileError = null
                            if (saveError != null) saveError = null
                        },
                        label = { Text("Mobile Number") },
                        placeholder = { Text("10-digit Indian number") },
                        prefix = { Text("+91 ", color = MedxCyanGlow) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Phone, contentDescription = null, tint = MedxCyanGlow)
                        },
                        singleLine = true,
                        isError = mobileError != null,
                        supportingText = {
                            if (mobileError != null) {
                                Text(mobileError.orEmpty(), color = MedxRose)
                            } else {
                                Text("No email, Google account, or OTP required.", color = MedxTextMuted)
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done
                        ),
                        colors = profileFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_mobile_input")
                    )

                    // 3. Class Dropdown (Class 9, 10, 11, 12)
                    ExposedDropdownMenuBox(
                        expanded = classDropdownExpanded,
                        onExpandedChange = { classDropdownExpanded = !classDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedClass.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Class") },
                            leadingIcon = {
                                Icon(Icons.Rounded.School, contentDescription = null, tint = MedxElectricBlue)
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = classDropdownExpanded)
                            },
                            colors = profileFieldColors(),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("class_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = classDropdownExpanded,
                            onDismissRequest = { classDropdownExpanded = false },
                            modifier = Modifier.background(MedxNavyElevated)
                        ) {
                            StudentClass.entries.forEach { cls ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            cls.label,
                                            color = if (cls == selectedClass) MedxElectricBlue else MedxTextPrimary
                                        )
                                    },
                                    trailingIcon = if (cls == selectedClass) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = MedxElectricBlue) }
                                    } else null,
                                    onClick = {
                                        applyCurriculumChange(cls, selectedStream)
                                        classDropdownExpanded = false
                                    },
                                    modifier = Modifier.testTag("class_option_${cls.code}")
                                )
                            }
                        }
                    }

                    // 4. Subject Combination / Stream (highlighted for Class 11 & 12: PCM, PCB, PCMB, Commerce, Arts)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (isSeniorClass) "Subject Combination (Stream)" else "Stream Focus (Optional)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MedxTextPrimary
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudentStream.entries.forEach { stream ->
                                val selected = selectedStream == stream
                                FilterChip(
                                    selected = selected,
                                    onClick = { applyCurriculumChange(selectedClass, stream, forcePreset = true) },
                                    label = { Text(stream.label) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MedxElectricBlue.copy(alpha = 0.26f),
                                        selectedLabelColor = MedxElectricBlue,
                                        selectedLeadingIconColor = MedxElectricBlue,
                                        containerColor = MedxNavyElevated,
                                        labelColor = MedxTextSecondary
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("stream_chip_${stream.code}")
                                )
                            }
                        }
                        Text(
                            selectedStream.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MedxTextMuted
                        )
                    }

                    // 5. Multi-select Subjects Dropdown
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExposedDropdownMenuBox(
                            expanded = subjectsDropdownExpanded,
                            onExpandedChange = { subjectsDropdownExpanded = !subjectsDropdownExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = subjectsSummaryText,
                                onValueChange = {},
                                readOnly = true,
                                maxLines = 2,
                                isError = subjectsError != null,
                                label = { Text("Subjects (${selectedInCurrent.size} selected)") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MedxEmerald)
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectsDropdownExpanded)
                                },
                                supportingText = subjectsError?.let { err -> { Text(err, color = MedxRose) } },
                                colors = profileFieldColors(),
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("subjects_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = subjectsDropdownExpanded,
                                onDismissRequest = { subjectsDropdownExpanded = false },
                                modifier = Modifier.background(MedxNavyElevated)
                            ) {
                                availableSubjects.forEach { subject ->
                                    val checked = subject in selectedSubjects
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Checkbox(
                                                    checked = checked,
                                                    onCheckedChange = null,
                                                    colors = CheckboxDefaults.colors(
                                                        checkedColor = MedxEmerald,
                                                        checkmarkColor = MedxNavySurface
                                                    )
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    subject,
                                                    color = if (checked) MedxEmerald else MedxTextPrimary
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedSubjects = if (checked) {
                                                selectedSubjects - subject
                                            } else {
                                                selectedSubjects + subject
                                            }
                                            subjectsError = null
                                        },
                                        modifier = Modifier.testTag(
                                            "subject_option_${subject.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
                                        )
                                    )
                                }
                            }
                        }

                        if (selectedInCurrent.isNotEmpty()) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                selectedInCurrent.forEach { subject ->
                                    InputChip(
                                        selected = true,
                                        onClick = {
                                            selectedSubjects = selectedSubjects - subject
                                            subjectsError = null
                                        },
                                        label = { Text(subject) },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Remove $subject",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        colors = InputChipDefaults.inputChipColors(
                                            selectedContainerColor = MedxEmerald.copy(alpha = 0.2f),
                                            selectedLabelColor = MedxEmerald,
                                            selectedTrailingIconColor = MedxEmerald
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }

                    saveError?.let { err ->
                        ErrorBanner(err)
                    }

                    Spacer(Modifier.height(4.dp))

                    GradientActionButton(
                        text = if (isEditMode) "Save Profile Changes" else "Submit & Continue",
                        icon = Icons.Rounded.AutoAwesome,
                        isLoading = isSaving,
                        onClick = {
                            if (isSaving) return@GradientActionButton
                            val validation = validateStudentProfile(
                                fullName = fullName,
                                mobileInput = mobileNumber,
                                classLevel = selectedClass,
                                stream = selectedStream,
                                selectedSubjects = selectedSubjects,
                                existingCreatedAtMs = existingProfile?.createdAtMs
                            )
                            when (validation) {
                                is ProfileValidationResult.Invalid -> {
                                    nameError = validation.nameError
                                    mobileError = validation.mobileError
                                    subjectsError = validation.subjectsError
                                }
                                is ProfileValidationResult.Valid -> {
                                    isSaving = true
                                    saveError = null
                                    subjectsDropdownExpanded = false
                                    classDropdownExpanded = false
                                    scope.launch {
                                        onSaveProfile(validation.profile)
                                            .onSuccess { saved ->
                                                isSaving = false
                                                onProfileSaved(saved)
                                            }
                                            .onFailure { err ->
                                                isSaving = false
                                                saveError = err.localizedMessage ?: "Failed to save profile securely."
                                            }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "profile_submit_button"
                    )
                }
            }

            // Local privacy badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MedxEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Encrypted locally with Android Keystore • No login or OTP needed",
                    style = MaterialTheme.typography.bodySmall,
                    color = MedxTextMuted
                )
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun profileFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MedxElectricBlue,
    unfocusedBorderColor = MedxNavyStroke,
    errorBorderColor = MedxRose,
    focusedTextColor = MedxTextPrimary,
    unfocusedTextColor = MedxTextPrimary,
    focusedContainerColor = MedxNavySurface,
    unfocusedContainerColor = MedxNavySurface,
    focusedLabelColor = MedxElectricBlue,
    unfocusedLabelColor = MedxTextSecondary
)

@Composable
private fun WelcomeFeatureCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MedxNavyElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MedxTextPrimary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
