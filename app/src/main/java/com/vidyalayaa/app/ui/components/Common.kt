package com.vidyalayaa.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidyalayaa.app.data.auth.AuthException
import com.vidyalayaa.app.data.model.ApiException
import com.vidyalayaa.app.ui.theme.Lime
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.pretty

const val SUPPORT_EMAIL = "vidyalayaainfo@gmail.com"

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Failed(val message: String, val offline: Boolean = false) : LoadState<Nothing>
    data class Ready<T>(val value: T) : LoadState<T>
}

fun Throwable.friendlyMessage(): String = when (this) {
    is ApiException -> message
    is AuthException -> message ?: "Something went wrong."
    is java.net.UnknownHostException, is java.net.ConnectException, is java.net.SocketTimeoutException ->
        "You appear to be offline. Check your connection and try again."
    else -> message ?: "Something went wrong."
}

fun Throwable.isOffline(): Boolean =
    this is ApiException && isOffline || this is AuthException && code == "OFFLINE" ||
        this is java.net.UnknownHostException || this is java.net.ConnectException ||
        this is java.net.SocketTimeoutException

/**
 * Shared Vidyalayaa brand wordmark matching `.brand` in styles.css.
 */
@Composable
fun BrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 37.dp,
    textSize: TextUnit = 24.sp,
    showPeriod: Boolean = true,
    onHeroBackground: Boolean = false,
) {
    val palette = MaterialTheme.brand
    val badgeColor = if (onHeroBackground) palette.action else palette.accent
    val badgeInk = if (onHeroBackground) palette.accent else palette.onAccent
    val wordColor = if (onHeroBackground) palette.heroInk else palette.ink
    val periodColor = if (onHeroBackground) palette.heroMuted else palette.muted

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .rotate(-4f)
                .clip(RoundedCornerShape((size.value * 0.28f).dp))
                .background(badgeColor),
        ) {
            Text(
                text = "v",
                color = badgeInk,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.85f).sp,
                lineHeight = (size.value * 0.85f).sp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = (-2).dp, y = (-3).dp),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = (size.value * 0.14f).dp, bottom = (size.value * 0.20f).dp)
                    .size((size.value * 0.16f).dp)
                    .clip(CircleShape)
                    .background(badgeInk),
            )
        }
        Spacer(Modifier.width(9.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "vidyalayaa",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = textSize,
                    letterSpacing = (-1.2).sp,
                ),
                color = wordColor,
            )
            if (showPeriod) {
                Text(
                    text = ".",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = textSize,
                    ),
                    color = periodColor,
                )
            }
        }
    }
}

/**
 * Compact Theme selector matching `ThemeSelect compact` on the website.
 */
@Composable
fun ThemeToggleButton(
    themeMode: String,
    onChangeTheme: (String) -> Unit,
    tint: Color = MaterialTheme.brand.muted,
) {
    var expanded by remember { mutableStateOf(false) }
    val icon = when (themeMode) {
        "light" -> Icons.Filled.LightMode
        "dark" -> Icons.Filled.DarkMode
        else -> Icons.Filled.BrightnessAuto
    }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(icon, contentDescription = "Appearance theme", tint = tint)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf(
                "system" to "System theme",
                "light" to "Light theme",
                "dark" to "Dark theme",
            ).forEach { (mode, label) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            label,
                            fontWeight = if (themeMode == mode) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    onClick = {
                        expanded = false
                        onChangeTheme(mode)
                    },
                )
            }
        }
    }
}

/**
 * In-app support contact dialog matching `SupportContact.tsx`.
 */
@Composable
fun SupportContactDialog(
    onDismiss: () -> Unit,
    onOpenSupportRequests: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val palette = MaterialTheme.brand
    var status by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Text("Contact Vidyalayaa support", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Open a draft in your email app or copy our support address.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surfaceMuted,
                    border = BorderStroke(1.dp, palette.line),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = SUPPORT_EMAIL,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp),
                    )
                }
                if (!status.isNullOrBlank()) {
                    Text(
                        status!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.accentInk,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:$SUPPORT_EMAIL?subject=${Uri.encode("Vidyalayaa support")}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(intent) }
                        .onFailure { status = "No mail app found. Copy the address instead." }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
            ) {
                Icon(Icons.Filled.Mail, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Email support")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Support email", SUPPORT_EMAIL))
                        status = "Support email copied."
                    },
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy")
                }
                if (onOpenSupportRequests != null) {
                    TextButton(onClick = {
                        onDismiss()
                        onOpenSupportRequests()
                    }) {
                        Text("Requests")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        },
    )
}

@Composable
fun PageHeading(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    eyebrow: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val palette = MaterialTheme.brand
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(Modifier.width(2.dp))
        }
        Column(Modifier.weight(1f)) {
            if (!eyebrow.isNullOrBlank()) {
                Text(
                    eyebrow.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.sp,
                    ),
                    color = palette.muted,
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                )
            }
        }
        if (action != null) action()
    }
}

@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val palette = MaterialTheme.brand
    val shape = RoundedCornerShape(16.dp)
    val base = modifier.fillMaxWidth().then(
        if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    )
    Surface(
        modifier = base,
        shape = shape,
        color = palette.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, palette.line),
    ) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
fun SectionTitle(
    text: String = "",
    trailing: (@Composable () -> Unit)? = null,
    title: String? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title ?: text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    hint: String? = null,
    accent: Color = MaterialTheme.brand.accentSoft,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.brand
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.line),
    ) {
        Column(Modifier.padding(15.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(palette.ink.copy(alpha = 0.6f)),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            if (!hint.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    hint,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun LoadingState(message: String = "Loading…") {
    val palette = MaterialTheme.brand
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(strokeWidth = 2.5.dp, color = palette.accentInk)
        Spacer(Modifier.height(14.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = palette.muted)
    }
}

@Composable
fun InlineLoading() {
    val palette = MaterialTheme.brand
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(24.dp), color = palette.accentInk)
    }
}

@Composable
fun ErrorState(
    message: String? = null,
    offline: Boolean = false,
    error: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    val palette = MaterialTheme.brand
    val display = error ?: message ?: "Something went wrong."
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        shape = RoundedCornerShape(14.dp),
        color = palette.dangerSoft,
        border = BorderStroke(1.dp, palette.dangerLine),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                if (offline) Icons.Filled.CloudOff else Icons.Filled.Info,
                contentDescription = null,
                tint = palette.dangerInk,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                display,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.dangerInk,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            if (onRetry != null) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = onRetry) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Try again")
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String? = null,
    action: (@Composable () -> Unit)? = null,
    subtitle: String? = null,
) {
    val palette = MaterialTheme.brand
    val body = message ?: subtitle
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textSecondary)
        if (!body.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        if (action != null) {
            Spacer(Modifier.height(14.dp))
            action()
        }
    }
}

@Composable
fun StatusBadge(
    text: String = "",
    positive: Boolean? = null,
    status: String? = null,
    roleBadge: Boolean = false,
) {
    val palette = MaterialTheme.brand
    val label = status ?: text
    val upper = label.uppercase()
    val positiveValue = positive ?: when {
        upper in setOf("ACTIVE", "APPROVED", "COMPLETED", "SENT", "READY", "PRESENT", "PAID", "APPLIED", "ONLINE", "ON_TIME", "ON_CAMPUS") -> true
        upper in setOf("SUSPENDED", "FAILED", "REJECTED", "REVOKED", "DENIED", "ABSENT", "OFFLINE", "DEAD", "EXPIRED", "BLOCKED") -> false
        else -> null
    }
    val warnValue = upper in setOf("LATE", "PARTIAL", "PENDING", "PAST_DUE", "REQUESTED", "HALF_DAY")
    val background = when {
        positiveValue == true -> palette.successSoft
        positiveValue == false -> palette.dangerSoft
        warnValue -> palette.warningSoft
        roleBadge -> palette.accentSoft
        else -> palette.surfaceMuted
    }
    val foreground = when {
        positiveValue == true -> palette.successInk
        positiveValue == false -> palette.dangerInk
        warnValue -> palette.warningInk
        roleBadge -> palette.accentInk
        else -> palette.muted
    }
    Surface(color = background, shape = RoundedCornerShape(6.dp)) {
        Text(
            label.pretty(),
            style = MaterialTheme.typography.labelSmall,
            color = foreground,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun InfoRow(label: String, value: String, strong: Boolean = false) {
    val palette = MaterialTheme.brand
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.muted,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(1.3f),
        )
    }
}

@Composable
fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    supporting: String? = null,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 4,
        enabled = enabled,
        supportingText = supporting?.let { { Text(it) } },
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun ActionRow(text: String, subtitle: String? = null, onClick: () -> Unit) {
    val palette = MaterialTheme.brand
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyLarge)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                )
            }
        }
        Text("›", style = MaterialTheme.typography.titleLarge, color = palette.muted)
    }
}

@Composable
fun KeyValuePill(label: String, value: String) {
    val palette = MaterialTheme.brand
    Column(
        Modifier.border(1.dp, palette.line, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.muted)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun BarChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    highlightLast: Boolean = false,
    secondaryValues: List<Float>? = null,
) {
    val palette = MaterialTheme.brand
    val primary = palette.chartPrimary
    val secondary = palette.chartSecondary
    val accent = palette.accent
    val grid = palette.line
    Canvas(modifier.fillMaxWidth().height(150.dp)) {
        if (values.isEmpty()) return@Canvas
        val hasDual = secondaryValues != null && secondaryValues.size == values.size
        val maxVal = maxOf(
            values.maxOrNull() ?: 0f,
            secondaryValues?.maxOrNull() ?: 0f,
            1f,
        )
        // Dashed-style horizontal guide lines
        for (i in 0..3) {
            val y = (size.height - 1f) * (i / 3f)
            drawLine(grid, Offset(0f, y), Offset(size.width, y), 1f)
        }
        if (hasDual) {
            val groupSpace = size.width / values.size
            val barW = (groupSpace * 0.3f).coerceAtLeast(6f)
            val pairGap = (barW * 0.25f).coerceAtLeast(3f)
            values.forEachIndexed { index, v ->
                val secV = secondaryValues!![index]
                val h1 = (v / maxVal) * (size.height - 20.dp.toPx())
                val h2 = (secV / maxVal) * (size.height - 20.dp.toPx())
                val startX = index * groupSpace + (groupSpace - (barW * 2 + pairGap)) / 2f
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(startX, size.height - h1),
                    size = Size(barW, h1.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(barW / 3f, barW / 3f),
                )
                drawRoundRect(
                    color = secondary.copy(alpha = 0.45f),
                    topLeft = Offset(startX + barW + pairGap, size.height - h2),
                    size = Size(barW, h2.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(barW / 3f, barW / 3f),
                )
            }
        } else {
            val gap = size.width / (values.size * 2.2f)
            val barWidth = (size.width - gap * (values.size + 1)) / values.size
            values.forEachIndexed { index, value ->
                val height = (value / maxVal) * (size.height - 24.dp.toPx())
                val left = gap + index * (barWidth + gap)
                drawRoundRect(
                    color = if (highlightLast && index == values.lastIndex) accent else primary,
                    topLeft = Offset(left, size.height - height),
                    size = Size(barWidth, height.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(barWidth / 3f, barWidth / 3f),
                )
            }
        }
    }
    if (labels.isNotEmpty()) {
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            labels.forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    maxLines = 1,
                    fontSize = 10.sp,
                )
            }
        }
    }
}

@Composable
fun ProgressRow(label: String, value: Double, max: Double, valueLabel: String? = null) {
    val palette = MaterialTheme.brand
    val fraction = if (max <= 0) 0f else (value / max).toFloat().coerceIn(0f, 1f)
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1)
            Text(
                valueLabel ?: "${(fraction * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.fillMaxWidth().height(7.dp)
                .background(palette.surfaceMuted, RoundedCornerShape(50)),
        ) {
            Box(
                Modifier.fillMaxWidth(fraction).height(7.dp)
                    .background(palette.chartPrimary, RoundedCornerShape(50)),
            )
        }
    }
}

@Composable
fun LinkRow(title: String, subtitle: String, onClick: () -> Unit) {
    val palette = MaterialTheme.brand
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = palette.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, palette.line),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text("›", style = MaterialTheme.typography.headlineSmall, color = palette.muted)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBarBack(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        actions()
    }
}
