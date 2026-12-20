package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Schema
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BiologyAccent
import com.example.ui.theme.ChemistryAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MedxCardGlowGradient
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxNavyElevated
import com.example.ui.theme.MedxNavyStroke
import com.example.ui.theme.MedxNavyStrokeBright
import com.example.ui.theme.MedxPrimaryGradient
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.ui.theme.MedxTextSecondary
import com.example.ui.theme.PhysicsAccent

fun subjectColor(subject: String): Color = when (subject.lowercase()) {
    "physics" -> PhysicsAccent
    "chemistry" -> ChemistryAccent
    "biology" -> BiologyAccent
    else -> MedxRoyalViolet
}

@Composable
fun GlowingCard(
    modifier: Modifier = Modifier,
    glowColor: Color = MedxElectricBlue,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Box(
        modifier = modifier
            .clip(shape)
            .background(MedxCardGlowGradient)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        glowColor.copy(alpha = 0.48f),
                        MedxNavyStroke.copy(alpha = 0.85f),
                        MedxNavyStroke.copy(alpha = 0.45f)
                    )
                ),
                shape = shape
            )
            .then(clickModifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
fun GradientActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    testTag: String = "gradient_action_button"
) {
    val shape = RoundedCornerShape(14.dp)
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = MedxNavyElevated
        ),
        shape = shape,
        modifier = modifier
            .heightIn(min = 50.dp)
            .testTag(testTag)
            .then(
                if (enabled) Modifier.shadow(10.dp, shape, ambientColor = MedxRoyalViolet, spotColor = MedxElectricBlue)
                else Modifier
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .background(
                    if (enabled && !isLoading) MedxPrimaryGradient
                    else Brush.horizontalGradient(listOf(MedxNavyElevated, MedxNavyStroke)),
                    shape
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MedxTextPrimary
                    )
                    Spacer(Modifier.width(10.dp))
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MedxTextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) MedxTextPrimary else MedxTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun GlowingIconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(tint.copy(alpha = 0.25f), tint.copy(alpha = 0.08f))
                )
            )
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MedxTextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MedxTextSecondary
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun ErrorBanner(message: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.WarningAmber,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                Surface(
                    onClick = onRetry,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text(
                        "Retry",
                        style = MaterialTheme.typography.labelLarge,
                        color = MedxTextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    GlowingCard(glowColor = MedxRoyalViolet) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlowingIconBadge(icon = icon, tint = MedxElectricBlue, size = 56.dp)
            Spacer(Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = MedxTextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MedxTextSecondary,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                GradientActionButton(
                    text = actionLabel,
                    onClick = onAction,
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.fillMaxWidth(0.75f)
                )
            }
        }
    }
}

val SCIENTIFIC_SYMBOLS = listOf(
    "α", "β", "γ", "δ", "Δ", "θ", "λ", "μ", "π", "ρ", "σ", "ω", "Ω",
    "∫", "∑", "√", "±", "×", "÷", "≠", "≤", "≥", "≈", "→", "⇌", "°", "Å", "²", "³", "⁻¹", "₂", "₃", "₄"
)

@Composable
fun ScientificSymbolBar(onSymbolSelected: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SCIENTIFIC_SYMBOLS.forEach { sym ->
            Surface(
                onClick = { onSymbolSelected(sym) },
                shape = RoundedCornerShape(10.dp),
                color = MedxNavyElevated,
                border = BorderStroke(1.dp, MedxNavyStrokeBright.copy(alpha = 0.6f)),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = sym,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 15.sp,
                        color = MedxElectricBlue
                    )
                }
            }
        }
    }
}

/**
 * Renders structured educational text inside a crisp white A4 paper sheet with
 * MEDXALIUL header, footer, continuous page number, accent styling, formulas,
 * diagram cards, table rows, callout boxes, and review flags.
 */
@Composable
fun A4PaperPreview(
    title: String,
    subject: String,
    lines: List<String>,
    pageNumber: Int,
    totalPages: Int,
    accentHex: String = "#2563EB",
    handwrittenStyle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accentColor = try {
        Color(android.graphics.Color.parseColor(accentHex))
    } catch (_: Exception) {
        Color(0xFF2563EB)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFFCFDFF),
        border = BorderStroke(1.dp, Color(0xFFD5DDF0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // A4 Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "MEDXALIUL AI • $subject",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Text(
                    title.take(30),
                    fontSize = 9.sp,
                    color = Color(0xFF64748B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(accentColor)
            )
            Spacer(Modifier.height(10.dp))

            lines.forEach { raw ->
                val line = raw.trim()
                if (line.isEmpty()) {
                    Spacer(Modifier.height(6.dp))
                } else {
                    when {
                        line.startsWith("# ") -> Text(
                            text = line.removePrefix("# "),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        line.startsWith("## ") -> Text(
                            text = line.removePrefix("## "),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E1B4B),
                            modifier = Modifier.padding(top = 8.dp, bottom = 3.dp)
                        )
                        line.startsWith("### ") -> Text(
                            text = line.removePrefix("### "),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            modifier = Modifier.padding(top = 5.dp, bottom = 2.dp)
                        )
                        line.startsWith("[FORMULA]") -> Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFEEF2FF),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Functions,
                                    contentDescription = "Formula",
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = line.removePrefix("[FORMULA]").trim(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF0F172A)
                                )
                            }
                        }
                        line.startsWith("[DIAGRAM]") -> Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, Color(0xFF94A3B8)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(accentColor.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Schema,
                                        contentDescription = "Diagram",
                                        tint = accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "DIAGRAM",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor
                                    )
                                    Text(
                                        text = line.removePrefix("[DIAGRAM]").trim(),
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF334155)
                                    )
                                }
                            }
                        }
                        line.startsWith("[CALLOUT]") -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFF5F3FF))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .width(3.dp)
                                    .height(28.dp)
                                    .background(accentColor)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = line.removePrefix("[CALLOUT]").trim(),
                                fontSize = 11.sp,
                                color = Color(0xFF1E1B4B),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        line.startsWith("[FLAG]") -> Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFFEF3C7),
                            border = BorderStroke(1.dp, Color(0xFFD97706)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = "Needs review",
                                    tint = Color(0xFFB45309),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Review: ${line.removePrefix("[FLAG]").trim()}",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFF92400E)
                                )
                            }
                        }
                        line.startsWith("[TABLE]") -> {
                            val cols = line.removePrefix("[TABLE]").split("|").map { it.trim() }.filter { it.isNotEmpty() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .background(Color(0xFFF8FAFC))
                                    .border(0.5.dp, Color(0xFFCBD5E1))
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                cols.forEach { col ->
                                    Text(
                                        text = col,
                                        fontSize = 10.sp,
                                        color = Color(0xFF1E293B),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        else -> Text(
                            text = line,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            fontStyle = if (handwrittenStyle) FontStyle.Italic else FontStyle.Normal,
                            color = Color(0xFF1E293B),
                            modifier = Modifier.padding(vertical = 1.5.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFFCBD5E1), thickness = 0.8.dp)
            Spacer(Modifier.height(5.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "MEDXALIUL AI — Your Ultimate NEET Preparation Partner",
                    fontSize = 8.sp,
                    color = Color(0xFF64748B)
                )
                Text(
                    "Page $pageNumber of $totalPages",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
        }
    }
}
