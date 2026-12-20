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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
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
import com.example.data.validateStudentProfile
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlowingCard
import com.example.ui.components.GradientActionButton
import com.example.ui.theme.MedxAmethyst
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentProfileScreen(
    existingProfile: StudentProfile?,
    onSaveProfile: (StudentProfile) -> Result<StudentProfile>,
    onProfileSaved: (StudentProfile) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    val isEditMode = existingProfile != null
    val context = LocalContext.current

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

    var nameError by remember { mutableStateOf<String?>(null) }
    var mobileError by remember { mutableStateOf<String?>(null) }
    var subjectsError by remember { mutableStateOf<String?>(null) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val availableSubjects = remember(selectedClass, selectedStream) {
        StudentCurriculumCatalog.subjectsFor(selectedClass, selectedStream)
    }

    fun applyCurriculumChange(newClass: StudentClass, newStream: StudentStream) {
        val changed = newClass != selectedClass || newStream != selectedStream
        selectedClass = newClass
        selectedStream = newStream
        if (changed) {
            val nextAllowed = StudentCurriculumCatalog.subjectsFor(newClass, newStream).toSet()
            val retained = selectedSubjects.intersect(nextAllowed)
            selectedSubjects = if (retained.isNotEmpty()) {
                retained
            } else {
                StudentCurriculumCatalog.defaultSubjectsFor(newClass, newStream).toSet()
            }
            subjectsError = null
        }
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
                            "Update your class, stream, and study subjects anytime",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedxTextSecondary
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MedxNavyElevated)
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(MedxElectricBlue.copy(0.65f), MedxRoyalViolet.copy(0.65f))),
                            RoundedCornerShape(24.dp)
                        )
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(R.drawable.img_auth_banner_1797742231308)
                            .crossfade(true)
                            .build(),
                        contentDescription = "MedXAliul AI student banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x55081024), Color(0xDD081024))
                                )
                            )
                            .padding(18.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MedxElectricBlue.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, MedxElectricBlue.copy(0.55f))
                            ) {
                                Text(
                                    "MEDXALIUL AI • STUDENT SETUP",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MedxElectricBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                "Welcome! Create Your Profile",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MedxTextPrimary
                            )
                        }
                    }
                }
            }

            // Main Form Card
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
                        label = { Text("Student Full Name") },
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

                    // 2. Mobile Number (no OTP, no SMS verification)
                    OutlinedTextField(
                        value = mobileNumber,
                        onValueChange = { raw ->
                            mobileNumber = raw.filter { it.isDigit() }.take(15)
                            if (mobileError != null) mobileError = null
                            if (saveError != null) saveError = null
                        },
                        label = { Text("Mobile Number") },
                        placeholder = { Text("10-digit mobile number") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Phone, contentDescription = null, tint = MedxCyanGlow)
                        },
                        singleLine = true,
                        isError = mobileError != null,
                        supportingText = {
                            if (mobileError != null) {
                                Text(mobileError.orEmpty(), color = MedxRose)
                            } else {
                                Text("Stored privately on this device. No OTP required.", color = MedxTextMuted)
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

                    // 3. Class Selection (9, 10, 11, 12)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.School, contentDescription = null, tint = MedxAmethyst, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Class",
                                style = MaterialTheme.typography.titleSmall,
                                color = MedxTextPrimary
                            )
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudentClass.entries.forEach { cls ->
                                val selected = selectedClass == cls
                                FilterChip(
                                    selected = selected,
                                    onClick = { applyCurriculumChange(cls, selectedStream) },
                                    label = { Text(cls.label) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MedxAmethyst.copy(alpha = 0.28f),
                                        selectedLabelColor = MedxTextPrimary,
                                        selectedLeadingIconColor = MedxElectricBlue,
                                        containerColor = MedxNavyElevated,
                                        labelColor = MedxTextSecondary
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("class_chip_${cls.code}")
                                )
                            }
                        }
                    }

                    // 4. Stream Selection (PCM, PCB, PCMB, Commerce, Arts)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Stream",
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
                                    onClick = { applyCurriculumChange(selectedClass, stream) },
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

                    // 5. Selectable Subjects (tailored to selected Class & Stream)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Subjects (${selectedSubjects.count { it in availableSubjects }} selected)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MedxTextPrimary
                            )
                            Text(
                                "${selectedClass.label} • ${selectedStream.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MedxCyanGlow
                            )
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableSubjects.forEach { subject ->
                                val isChecked = subject in selectedSubjects
                                FilterChip(
                                    selected = isChecked,
                                    onClick = {
                                        selectedSubjects = if (isChecked) {
                                            selectedSubjects - subject
                                        } else {
                                            selectedSubjects + subject
                                        }
                                        subjectsError = null
                                    },
                                    label = { Text(subject) },
                                    leadingIcon = if (isChecked) {
                                        { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MedxEmerald.copy(alpha = 0.24f),
                                        selectedLabelColor = MedxEmerald,
                                        selectedLeadingIconColor = MedxEmerald,
                                        containerColor = MedxNavyElevated,
                                        labelColor = MedxTextSecondary
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("subject_chip_${subject.lowercase().replace(Regex("[^a-z0-9]+"), "_")}")
                                )
                            }
                        }
                        subjectsError?.let { err ->
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MedxRose)
                        }
                    }

                    saveError?.let { err ->
                        ErrorBanner(err)
                    }

                    Spacer(Modifier.height(4.dp))

                    GradientActionButton(
                        text = if (isEditMode) "Save Profile Changes" else "Save Profile & Start Learning",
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
