package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.attemptAutoSignIn
import com.example.core.onGoogleSignInClicked
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlowingCard
import com.example.ui.components.GradientActionButton
import com.example.ui.theme.MedxBackgroundBrush
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxEmerald
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxNavyStroke
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary
import kotlinx.coroutines.delay

@Composable
fun AuthScreen(onAuthSuccess: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Defer CredentialManager IPC until after the first frame commits so SurfaceSyncGroup never stalls.
    LaunchedEffect(Unit) {
        delay(500L)
        try {
            val credentialManager = CredentialManager.create(context)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = { /* keep interactive Sign-In screen visible */ }
            )
        } catch (_: Exception) {
            // Keep manual Sign-In button visible if Credential Manager is unavailable.
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MedxBackgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(MedxNavyElevated)
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(MedxElectricBlue.copy(0.6f), MedxRoyalViolet.copy(0.6f))),
                        RoundedCornerShape(28.dp)
                    )
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(R.drawable.img_auth_banner_1797742231308)
                        .crossfade(true)
                        .build(),
                    contentDescription = "MedXAliul AI medical illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(28.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = MedxRoyalViolet.copy(alpha = 0.16f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MedxElectricBlue.copy(alpha = 0.4f))
            ) {
                Text(
                    "NEET • JEE • OLYMPIAD SUITE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MedxElectricBlue,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "MEDXALIUL AI",
                style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 1.sp),
                color = MedxTextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Your Ultimate NEET Preparation Partner",
                style = MaterialTheme.typography.bodyLarge,
                color = MedxTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(26.dp))

            GlowingCard(glowColor = MedxRoyalViolet) {
                AuthFeatureRow(Icons.Rounded.AutoAwesome, MedxElectricBlue, "AI Question Maker & Notes Studio")
                Spacer(Modifier.height(12.dp))
                AuthFeatureRow(Icons.Rounded.DocumentScanner, MedxRoyalViolet, "Exact Handwritten PDF Conversion & Verification")
                Spacer(Modifier.height(12.dp))
                AuthFeatureRow(Icons.Rounded.VerifiedUser, MedxEmerald, "Private Cloud Sync for Every Document & Score")
            }

            Spacer(Modifier.height(24.dp))

            errorMessage?.let { msg ->
                ErrorBanner(message = msg)
                Spacer(Modifier.height(14.dp))
            }

            GradientActionButton(
                text = if (isLoading) "Signing in..." else "Sign in with Google",
                icon = Icons.Rounded.Login,
                isLoading = isLoading,
                testTag = "google_sign_in_button",
                onClick = {
                    errorMessage = null
                    isLoading = true
                    try {
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = CredentialManager.create(context),
                            scope = scope,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    } catch (e: Exception) {
                        isLoading = false
                        errorMessage = e.localizedMessage ?: "Google Sign-In is unavailable on this device."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Secure Google Sign-In protects your notes, prompts, mock tests, and analytics.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF7B8BB2),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AuthFeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.16f))
                .border(1.dp, MedxNavyStroke, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MedxTextPrimary
        )
    }
}
