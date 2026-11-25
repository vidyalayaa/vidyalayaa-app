package com.vidyalayaa.app.ui.explore

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidyalayaa.app.ui.components.BrandMark
import com.vidyalayaa.app.ui.components.SUPPORT_EMAIL
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SupportContactDialog
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.ThemeToggleButton
import com.vidyalayaa.app.ui.theme.brand

private data class ExploreRoleTab(
    val id: String,
    val label: String,
    val headline: String,
    val summary: String,
    val highlights: List<String>,
    val icon: ImageVector,
)

private data class ExplorePillar(
    val title: String,
    val description: String,
    val tag: String,
    val icon: ImageVector,
)

private val RoleTabs = listOf(
    ExploreRoleTab(
        id = "admin",
        label = "Principals & Admins",
        headline = "Run campus operations from one morning brief.",
        summary = "See live attendance across every class, gate device readiness, term fee collections, pending corrections, and support grants in real time.",
        highlights = listOf(
            "Instant campus roll-call exceptions and gate reader sync",
            "Term fee expected, collected, and overdue breakdown",
            "Role-scoped staff invitations, approvals, and audit trails",
        ),
        icon = Icons.Rounded.School,
    ),
    ExploreRoleTab(
        id = "teacher",
        label = "Teachers",
        headline = "Mark class roll call in under thirty seconds.",
        summary = "Open your assigned classes directly, take daily roll call, publish homework, and enter term exam marks without spreadsheet juggling.",
        highlights = listOf(
            "Dedicated Teacher Cockpit with assigned sections",
            "One-tap present, late, and absent class roll call",
            "Subject homework & examination mark sheets in one place",
        ),
        icon = Icons.Rounded.Assignment,
    ),
    ExploreRoleTab(
        id = "finance",
        label = "Finance",
        headline = "Track every rupee, due date, and receipt cleanly.",
        summary = "Review class-wise fee ledgers, record payments immediately, spot overdue balances, and generate export-ready statements.",
        highlights = listOf(
            "Real-time collection summaries and overdue follow-ups",
            "Receipt history linked straight to student profiles",
            "Audit-safe school financial exports with reason logs",
        ),
        icon = Icons.Rounded.ReceiptLong,
    ),
    ExploreRoleTab(
        id = "family",
        label = "Parents & Students",
        headline = "Every child's school day in calm clarity.",
        summary = "Switch effortlessly between children to view the Digital Student Pass, 30-day attendance trend, homework, results, timetable, and fee receipts.",
        highlights = listOf(
            "Digital Student Pass with school code and class details",
            "Daily attendance alerts, 30-day calendar, and notices",
            "Direct access to homework tasks, marks, and receipts",
        ),
        icon = Icons.Rounded.Groups,
    ),
)

private val CorePillars = listOf(
    ExplorePillar(
        title = "Attendance & Gate Sync",
        description = "Class roll call, RFID/biometric reader health, late/absent flags, and exception review.",
        tag = "Live Roll Call",
        icon = Icons.Rounded.Sensors,
    ),
    ExplorePillar(
        title = "Fee Ledgers & Receipts",
        description = "Fee structures, term collections, overdue alerts, and family receipt views.",
        tag = "Finance",
        icon = Icons.Rounded.ReceiptLong,
    ),
    ExplorePillar(
        title = "Academics, Exams & Marks",
        description = "Structured exam cycles, marks entry, subject averages, and published report cards.",
        tag = "Academics",
        icon = Icons.Rounded.AutoStories,
    ),
    ExplorePillar(
        title = "Homework & Timetable",
        description = "Daily classwork tasks, attachments, due-date reminders, and weekly schedules.",
        tag = "Daily Flow",
        icon = Icons.Rounded.Assignment,
    ),
    ExplorePillar(
        title = "Digital Student Pass",
        description = "Unified parent & student workspace with child switcher and live status cards.",
        tag = "Families",
        icon = Icons.Rounded.QrCode2,
    ),
    ExplorePillar(
        title = "Security & Exports",
        description = "Authenticator MFA, active session controls, login activity alerts, and signed exports.",
        tag = "Trust",
        icon = Icons.Rounded.Security,
    ),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    signedIn: Boolean,
    themeMode: String,
    onThemeChange: (String) -> Unit,
    onSignInOrWorkspace: () -> Unit,
) {
    val brand = MaterialTheme.brand
    var selectedRoleIndex by remember { mutableIntStateOf(0) }
    var showSupportDialog by remember { mutableStateOf(false) }

    if (showSupportDialog) {
        SupportContactDialog(onDismiss = { showSupportDialog = false })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(brand.canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top navigation bar matching Explore.tsx
        Surface(
            color = brand.canvas.copy(alpha = 0.96f),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    BrandMark(size = 34.dp, textSize = 20.sp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ThemeToggleButton(
                            themeMode = themeMode,
                            onChangeTheme = onThemeChange,
                        )
                        IconButton(
                            onClick = { showSupportDialog = true },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                Icons.Rounded.SupportAgent,
                                contentDescription = "Contact support",
                                tint = brand.muted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Button(
                            onClick = onSignInOrWorkspace,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = brand.accent,
                                contentColor = brand.onAccent,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = if (signedIn) "Workspace" else "Sign in",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                HorizontalDivider(color = brand.line, thickness = 1.dp)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Hero Lime Card (matching .login-story / .explore-hero feel)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(brand.accent, brand.accentActive),
                            ),
                        )
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        color = brand.onAccent.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "THE SCHOOL OPERATING SYSTEM",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = brand.onAccent,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        )
                    }

                    Text(
                        text = "One calm workspace for attendance, fees, academics, and families.",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = brand.onAccent,
                    )

                    Text(
                        text = "Vidyalayaa connects classroom roll call, gate readers, fee ledgers, marks, homework, and parent passes inside a single role-aware portal.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = brand.onAccent.copy(alpha = 0.82f),
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onSignInOrWorkspace,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = brand.onAccent,
                                contentColor = Color.White,
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = if (signedIn) "Back to Workspace" else "Sign in to your school",
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        OutlinedButton(
                            onClick = { showSupportDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, brand.onAccent.copy(alpha = 0.35f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = brand.onAccent),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Text("Contact team", fontWeight = FontWeight.Medium)
                        }
                    }

                    // Live product metrics preview strip
                    Surface(
                        color = brand.onAccent,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            HeroMetricItem("94.8%", "Present today", brand.accent)
                            HeroMetricItem("8 / 8", "Gate readers", Color(0xFF9DF09F))
                            HeroMetricItem("Term 2", "Ledger synced", Color.White)
                        }
                    }
                }
            }

            // Role-based interactive selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "BUILT FOR EVERY ROLE",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.9.sp,
                        color = brand.muted,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Every member sees only what helps them move faster.",
                        style = MaterialTheme.typography.titleLarge,
                        color = brand.ink,
                        fontWeight = FontWeight.Bold,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RoleTabs.forEachIndexed { index, role ->
                            val selected = index == selectedRoleIndex
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) brand.ink else brand.surface)
                                    .border(
                                        1.dp,
                                        if (selected) brand.ink else brand.line,
                                        RoundedCornerShape(999.dp),
                                    )
                                    .clickable { selectedRoleIndex = index }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = role.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) brand.canvas else brand.ink,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    val currentRole = RoleTabs[selectedRoleIndex]
                    SurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(brand.accentSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        currentRole.icon,
                                        contentDescription = null,
                                        tint = brand.accentInk,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentRole.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        letterSpacing = 0.8.sp,
                                        color = brand.muted,
                                    )
                                    Text(
                                        text = currentRole.headline,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = brand.ink,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Text(
                                text = currentRole.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = brand.muted,
                            )
                            HorizontalDivider(color = brand.line)
                            currentRole.highlights.forEach { bullet ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = brand.accentInk,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(16.dp),
                                    )
                                    Text(
                                        text = bullet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = brand.ink,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Core modules grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "CORE MODULES",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 0.9.sp,
                                color = brand.muted,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Designed around daily school rhythms",
                                style = MaterialTheme.typography.titleLarge,
                                color = brand.ink,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Icon(
                            Icons.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = brand.accentInk,
                        )
                    }

                    CorePillars.forEach { pillar ->
                        SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(brand.surfaceMuted)
                                        .border(1.dp, brand.line, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        pillar.icon,
                                        contentDescription = null,
                                        tint = brand.ink,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = pillar.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = brand.ink,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        StatusBadge(pillar.tag)
                                    }
                                    Text(
                                        text = pillar.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = brand.muted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Invite & Support CTA card (dark inverse surface)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(brand.inverse)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(brand.accent),
                        )
                        Text(
                            text = "ONBOARDING & SUPPORT",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 0.8.sp,
                            color = brand.accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "Ready to open your school workspace?",
                        style = MaterialTheme.typography.titleLarge,
                        color = brand.inverseInk,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Sign in directly inside the app with email, verification code, or Google — or write to $SUPPORT_EMAIL to onboard a new campus.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = brand.inverseInk.copy(alpha = 0.78f),
                    )
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onSignInOrWorkspace,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = brand.accent,
                                contentColor = brand.onAccent,
                            ),
                        ) {
                            Text(
                                text = if (signedIn) "Open Workspace" else "Sign In Now",
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        OutlinedButton(
                            onClick = { showSupportDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, brand.inverseInk.copy(alpha = 0.25f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = brand.inverseInk),
                        ) {
                            Text("Support", fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "vidyalayaa.",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = brand.muted,
                    )
                    Text(
                        text = SUPPORT_EMAIL,
                        style = MaterialTheme.typography.labelMedium,
                        color = brand.muted,
                        modifier = Modifier.clickable { showSupportDialog = true },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricItem(
    value: String,
    label: String,
    valueColor: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
        )
    }
}
