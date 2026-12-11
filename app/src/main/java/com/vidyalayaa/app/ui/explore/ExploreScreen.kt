package com.vidyalayaa.app.ui.explore

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SupportAgent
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
import androidx.compose.ui.geometry.Offset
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
import com.vidyalayaa.app.ui.legal.LegalDoc
import com.vidyalayaa.app.ui.legal.LegalDocumentDialog
import com.vidyalayaa.app.ui.legal.LegalLinksRow
import com.vidyalayaa.app.ui.theme.brand

private data class ExploreRoleTab(
    val id: String,
    val label: String,
    val headline: String,
    val summary: String,
    val footnote: String? = null,
    val highlights: List<String>,
    val icon: ImageVector,
)

private data class ExploreModuleCard(
    val eyebrow: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val showHeatmapArt: Boolean = false,
)

private data class ExploreFaq(
    val question: String,
    val answer: String,
)

private val AiStats = listOf(
    "5" to "AI tools built in",
    "7-day" to "Personal study plans",
    "5" to "School roles with AI",
    "0" to "Student names shared with AI",
)

private val AiCapabilities = listOf(
    "PERFORMANCE ANALYSIS" to "Spot rising or dipping subject scores early with term-over-term deltas.",
    "RECOMMENDATIONS" to "Actionable strengths, priorities, and goals grounded in real exam records.",
    "WEEKLY STUDY PLAN" to "Personalized 7-day schedules students check off day by day.",
    "AI ACADEMIC ASSISTANT" to "Ask follow-up study questions scoped cleanly to each student's progress.",
    "FOR SCHOOL STAFF" to "Cohort insights and daily campus operations briefs via Ask Vidyalayaa.",
)

private val RoleTabs = listOf(
    ExploreRoleTab(
        id = "school_admin",
        label = "School Admin",
        headline = "Run the whole campus from one calm command center.",
        summary = "Manage admissions, academic year promotions, fee ledgers, NFC hardware rules, staff invitations, security policies, and backups.",
        highlights = listOf(
            "Atomic student admissions, CSV/XLSX imports, and photo ZIP sync",
            "Class fee structures, installment assessments, and GST/ledger exports",
            "MFA policy enforcement, login session controls, and school exports",
        ),
        icon = Icons.Rounded.School,
    ),
    ExploreRoleTab(
        id = "principal",
        label = "Principal",
        headline = "See academic health and attendance trends at a glance.",
        summary = "Review class-wise exam analytics, approve attendance corrections with dual control, monitor gate readers, and track cohort guidance.",
        highlights = listOf(
            "Cohort & class topper insights across subjects and terms",
            "Dual-control correction reviews and support grant oversight",
            "Daily Ask Vidyalayaa operations briefs and noticeboard oversight",
        ),
        icon = Icons.Rounded.Psychology,
    ),
    ExploreRoleTab(
        id = "teacher",
        label = "Teacher",
        headline = "Mark class roll call in seconds and publish marks cleanly.",
        summary = "Take daily roll call for your assigned homeroom, share study materials and homework, enter subject test scores, and review student rosters.",
        footnote = "Class Teachers hold full roll-call & official exam control for their homeroom; Subject Teachers manage subject tests and materials.",
        highlights = listOf(
            "Teacher Cockpit with assigned homeroom & subject classes",
            "Bulk CSV marks upload and sequential roll-number marks entry",
            "Class homework diary and PDF/image study material sharing",
        ),
        icon = Icons.AutoMirrored.Rounded.Assignment,
    ),
    ExploreRoleTab(
        id = "parent",
        label = "Parent",
        headline = "Stay close to every child's day without chasing circulars.",
        summary = "Switch smoothly between children for the Digital Student Pass, 30-day attendance calendar, AI study guidance, timetable, and fee receipts.",
        highlights = listOf(
            "Real-time NFC gate arrival/departure alerts and attendance calendar",
            "Clear fee statements, payment history, and printable receipts",
            "AI performance analysis, weekly study plan, and AI assistant",
        ),
        icon = Icons.Rounded.Groups,
    ),
    ExploreRoleTab(
        id = "student",
        label = "Student",
        headline = "Your classes, homework, marks, and study plan in one place.",
        summary = "Check today's timetable with live period highlights, download teacher study materials, track exam scores, and follow your 7-day AI study plan.",
        highlights = listOf(
            "Interactive 7-day AI study plan checklist",
            "Subject materials reader and daily homework calendar",
            "Published exam report cards and attendance log",
        ),
        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
    ),
)

private val ExploreModules = listOf(
    ExploreModuleCard(
        eyebrow = "AI GUIDANCE",
        title = "Academic Intelligence & Ask Vidyalayaa",
        description = "Privacy-preserving cohort analysis, personalized 7-day study plans, and role-aware operations Q&A.",
        icon = Icons.Rounded.AutoAwesome,
    ),
    ExploreModuleCard(
        eyebrow = "ATTENDANCE & NFC",
        title = "Gate Sync, Roll Call & Rule Builder",
        description = "Live gate reader heartbeats, annual attendance heatmaps, bulk class registers, and dual-control corrections.",
        icon = Icons.Rounded.Sensors,
        showHeatmapArt = true,
    ),
    ExploreModuleCard(
        eyebrow = "ACADEMICS",
        title = "Exams, Roll Marks & Promotions",
        description = "Academic year promotion wizard, report cards with grade policies, CSV templates, and year archives.",
        icon = Icons.Rounded.School,
    ),
    ExploreModuleCard(
        eyebrow = "SCHOOL & HOME",
        title = "Fees, Transport, Timetable & Diary",
        description = "Term fee structures, transport routes, live running lecture clock, homework uploads, and circulars.",
        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
    ),
    ExploreModuleCard(
        eyebrow = "TRUST & SECURITY",
        title = "Role Isolation, MFA & Audit Logs",
        description = "Per-school tenant isolation, Cloudflare verification, authenticator 2FA, session controls, and full audit history.",
        icon = Icons.Rounded.Security,
    ),
)

private val Faqs = listOf(
    ExploreFaq(
        question = "How does Vidyalayaa protect student names during AI analysis?",
        answer = "Before sending cohort or individual metrics to AI models, personally identifiable student names are omitted or anonymized so recommendations stay grounded purely in scores and subject patterns.",
    ),
    ExploreFaq(
        question = "Do parents, teachers, and admins use the same Android app?",
        answer = "Yes. Signing in detects your workspace role (Super Admin, School Admin, Principal, Teacher, Finance Staff, Parent, or Student) and loads the exact dashboard, permissions, and tools configured by your school.",
    ),
    ExploreFaq(
        question = "Can teachers take attendance without NFC cards?",
        answer = "Yes. Class Teachers can open the bulk Class Register anytime, or schools can combine ESP32 NFC gate readers with manual roll call and correction workflows.",
    ),
    ExploreFaq(
        question = "How are changes synced between the website and Android app?",
        answer = "Both interfaces talk directly to the exact same backend API, Supabase authentication, PostgreSQL database, RLS policies, and storage buckets—so updates reflect immediately everywhere.",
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
    var expandedFaqIndex by remember { mutableIntStateOf(-1) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<LegalDoc?>(null) }

    BackHandler { onSignInOrWorkspace() }

    if (showSupportDialog) {
        SupportContactDialog(onDismiss = { showSupportDialog = false })
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(initialDoc = doc, onDismiss = { activeLegalDoc = null })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(brand.canvas)
            .navigationBarsPadding(),
    ) {
        Surface(
            color = brand.canvas.copy(alpha = 0.96f),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.statusBarsPadding()) {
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
                        ThemeToggleButton(themeMode = themeMode, onChangeTheme = onThemeChange)
                        IconButton(onClick = { showSupportDialog = true }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = "Contact support", tint = brand.muted, modifier = Modifier.size(20.dp))
                        }
                        Button(
                            onClick = onSignInOrWorkspace,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(if (signedIn) "Workspace" else "Sign in", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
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
            // Hero Lime Card matching Explore.tsx
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(colors = listOf(brand.hero, brand.accentActive)))
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(color = brand.heroInk.copy(alpha = 0.1f), shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = "THE AI-POWERED SCHOOL PLATFORM",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = brand.heroInk,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        )
                    }
                    Text(
                        text = "One calm workspace for attendance, fees, AI guidance, and families.",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = brand.heroInk,
                    )
                    Text(
                        text = "Built so every school member—from principal to student—stays connected on the same live records.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = brand.heroMuted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onSignInOrWorkspace,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = brand.action, contentColor = brand.onAction),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        ) {
                            Text(if (signedIn) "Back to Workspace" else "Sign in to your school", fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        OutlinedButton(
                            onClick = { showSupportDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, brand.heroInk.copy(alpha = 0.35f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = brand.heroInk),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Text("Contact team", fontWeight = FontWeight.Medium)
                        }
                    }

                    // Illustrative product highlights (non-tenant generic callouts matching Explore.tsx floating cards)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            color = brand.inverse,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("AI Study Plan", style = MaterialTheme.typography.labelSmall, color = brand.accent, fontWeight = FontWeight.Bold)
                                Text("7 activities ready", style = MaterialTheme.typography.bodySmall, color = brand.inverseInk)
                            }
                        }
                        Surface(
                            color = brand.inverse,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("NFC Attendance", style = MaterialTheme.typography.labelSmall, color = brand.accent, fontWeight = FontWeight.Bold)
                                Text("One tap, clear status", style = MaterialTheme.typography.bodySmall, color = brand.inverseInk)
                            }
                        }
                    }
                }
            }

            // Dark #181818 Academic Intelligence AI showcase matching explore.css
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(brand.exploreAiBackground)
                        .border(1.dp, brand.exploreAiLine, RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "ACADEMIC INTELLIGENCE",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold,
                        color = brand.accent,
                    )
                    Text(
                        text = "AI that helps students grow — without exposing personal identities.",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AiStats.forEach { (stat, label) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(brand.exploreAiSurface)
                                    .border(1.dp, brand.exploreAiLine, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(stat, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = brand.accent)
                                Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFBDBDBD), fontSize = 10.sp)
                            }
                        }
                    }
                    AiCapabilities.forEach { (tag, desc) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(brand.exploreAiSurface)
                                .border(1.dp, brand.exploreAiLine, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(tag, style = MaterialTheme.typography.labelSmall, color = brand.accent, fontWeight = FontWeight.Bold)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE2E2E2))
                        }
                    }
                }
            }

            // 5-Role interactive switcher matching Explore.tsx
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "FIND YOUR PLACE",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.9.sp,
                        color = brand.muted,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Five portals designed around real school responsibilities.",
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
                                    .border(1.dp, if (selected) brand.ink else brand.line, RoundedCornerShape(999.dp))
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
                    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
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
                                    Icon(currentRole.icon, contentDescription = null, tint = brand.accentInk, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(currentRole.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = brand.muted)
                                    Text(currentRole.headline, style = MaterialTheme.typography.titleMedium, color = brand.ink, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(currentRole.summary, style = MaterialTheme.typography.bodyMedium, color = brand.muted)
                            HorizontalDivider(color = brand.line)
                            currentRole.highlights.forEach { bullet ->
                                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = brand.accentInk, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                                    Text(bullet, style = MaterialTheme.typography.bodyMedium, color = brand.ink)
                                }
                            }
                            currentRole.footnote?.let { note ->
                                Surface(color = brand.surfaceMuted, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(note, style = MaterialTheme.typography.bodySmall, color = brand.muted, modifier = Modifier.padding(10.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 5 Feature Bento Cards (with 42-dot NFC heatmap motif)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "PLATFORM MODULES",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.9.sp,
                        color = brand.muted,
                        fontWeight = FontWeight.Bold,
                    )
                    ExploreModules.forEach { mod ->
                        SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(brand.accentSoft),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(mod.icon, contentDescription = null, tint = brand.accentInk, modifier = Modifier.size(18.dp))
                                        }
                                        StatusBadge(mod.eyebrow)
                                    }
                                }
                                Text(mod.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = brand.ink)
                                Text(mod.description, style = MaterialTheme.typography.bodyMedium, color = brand.muted)
                                if (mod.showHeatmapArt) {
                                    AttendanceHeatmapMotif()
                                }
                            }
                        }
                    }
                }
            }

            // Expandable FAQs matching <details> in Explore.tsx
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "FREQUENT QUESTIONS",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.9.sp,
                        color = brand.muted,
                        fontWeight = FontWeight.Bold,
                    )
                    Faqs.forEachIndexed { idx, faq ->
                        val expanded = expandedFaqIndex == idx
                        SurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { expandedFaqIndex = if (expanded) -1 else idx },
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        faq.question,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = brand.ink,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = brand.muted,
                                    )
                                }
                                AnimatedVisibility(visible = expanded) {
                                    Text(faq.answer, style = MaterialTheme.typography.bodySmall, color = brand.muted)
                                }
                            }
                        }
                    }
                }
            }

            // Getting started dark banner
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(brand.inverse)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("GETTING STARTED", style = MaterialTheme.typography.labelSmall, letterSpacing = 0.8.sp, color = brand.accent, fontWeight = FontWeight.Bold)
                    Text("Ready to open your school workspace?", style = MaterialTheme.typography.titleLarge, color = brand.inverseInk, fontWeight = FontWeight.Bold)
                    Text(
                        "Sign in directly inside Vidyalayaa using email, OTP code, or Google — or contact $SUPPORT_EMAIL to onboard your campus.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = brand.inverseMuted,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onSignInOrWorkspace,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                        ) {
                            Text(if (signedIn) "Open Workspace" else "Sign In Now", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { showSupportDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, brand.inverseLine),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = brand.inverseInk),
                        ) {
                            Text("Support")
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("vidyalayaa.", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = brand.muted)
                        Text(
                            SUPPORT_EMAIL,
                            style = MaterialTheme.typography.labelMedium,
                            color = brand.muted,
                            modifier = Modifier.clickable { showSupportDialog = true },
                        )
                    }
                    LegalLinksRow(
                        onOpenDoc = { activeLegalDoc = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AttendanceHeatmapMotif() {
    val brand = MaterialTheme.brand
    val pattern = listOf(
        4, 4, 3, 4, 4, 0, 0,
        4, 2, 4, 4, 3, 0, 0,
        4, 4, 4, 1, 4, 0, 0,
        3, 4, 4, 4, 4, 0, 0,
        4, 4, 3, 4, 4, 0, 0,
        4, 4, 4, 4, 3, 0, 0,
    )
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp),
    ) {
        val cols = 14
        val rows = 3
        val cell = minOf(size.width / (cols * 1.4f), size.height / (rows * 1.4f))
        val stepX = size.width / cols
        val stepY = size.height / rows
        pattern.take(cols * rows).forEachIndexed { idx, level ->
            val col = idx % cols
            val row = idx / cols
            val color = when (level) {
                4 -> brand.chartPrimary
                3 -> brand.accent
                2 -> brand.warningInk
                1 -> brand.dangerInk
                else -> brand.line
            }
            drawCircle(
                color = color,
                radius = cell * 0.42f,
                center = Offset(stepX * (col + 0.5f), stepY * (row + 0.5f)),
            )
        }
    }
}
