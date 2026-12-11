package com.vidyalayaa.app.ui.legal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.SUPPORT_EMAIL
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.theme.brand

/**
 * Native legal & preferences documents matching D:\AI\vidyalayaa\apps\web\src\features\legal\LegalPages.tsx.
 * Renders completely inside the Android app without external browser redirects.
 */
enum class LegalDoc(val routeKey: String, val label: String, val eyebrow: String) {
    DISCLAIMER("disclaimer", "Disclaimer", "PLATFORM NOTICE"),
    TERMS("terms", "Terms & Conditions", "TERMS OF USE"),
    PRIVACY("privacy", "Privacy", "DATA & PRIVACY"),
    PREFERENCES("preferences", "Storage & Preferences", "STORAGE & PRIVACY"),
}

internal fun parseLegalDoc(raw: String?): LegalDoc =
    LegalDoc.entries.firstOrNull { it.routeKey.equals(raw?.trim(), ignoreCase = true) }
        ?: LegalDoc.DISCLAIMER

private data class LegalSection(
    val heading: String,
    val body: String,
)

private fun sectionsFor(doc: LegalDoc): Pair<String, List<LegalSection>> = when (doc) {
    LegalDoc.DISCLAIMER -> (
        "Important information about Vidyalayaa's public previews, school-managed records, AI guidance tools, NFC attendance hardware, and external services."
        ) to listOf(
        LegalSection(
            "1. Public Explore Previews & Illustrative Data",
            "The public Explore experience showcases Vidyalayaa's capabilities using illustrative previews, sample study plans, and role summaries. Those previews never display real student records, call private school APIs, or grant workspace access.",
        ),
        LegalSection(
            "2. AI Guidance & Operations Assistant Limitations",
            "Academic AI relies strictly on published exam marks, percentages, and anonymous subject indices ([S1], [S2]) — outputs are optional educational guidance only and never modify official marks, grades, or ranks. Ask Vidyalayaa for staff operates within the signed-in member's authorized school records and does not replace human judgment.",
        ),
        LegalSection(
            "3. School-Controlled Records & Accuracy",
            "Each participating school administers its own students, families, staff invitations, timetables, homework, attendance records, official results, calendars, and fee ledgers. Vidyalayaa does not independently verify records entered by school personnel.",
        ),
        LegalSection(
            "4. NFC Hardware, Connectivity & Offline Mode",
            "Attendance check-ins and gate reader status depend on school reader hardware, firmware, and network connectivity. While offline, Vidyalayaa may display saved cached data, and edits require a live connection.",
        ),
        LegalSection(
            "5. Third-Party Services & Payment Checkouts",
            "Where enabled, Vidyalayaa integrates with Supabase Auth, Google Sign-In, Cloudflare Turnstile security verification, Firebase Cloud Messaging, and school-configured fee gateways. Use of those services is also subject to their respective provider terms.",
        ),
        LegalSection(
            "6. No Legal or Financial Advice",
            "Nothing in Vidyalayaa constitutes legal, financial, tax, or accreditation advice. Contact your School Admin for student/fee records, or $SUPPORT_EMAIL for platform inquiries.",
        ),
    )

    LegalDoc.TERMS -> (
        "Terms governing access to Vidyalayaa's public previews, school workspaces, role-based portals, NFC tools, and administrative features."
        ) to listOf(
        LegalSection(
            "1. Acceptance of Terms",
            "By browsing Vidyalayaa or signing in to a school or platform workspace, you agree to comply with these Terms & Conditions and the Privacy Policy. Institutional users confirm they have authority to bind their school.",
        ),
        LegalSection(
            "2. Eligibility, Invitations & Role-Based Access",
            "Anyone may browse Explore and legal notices. School workspaces require authentication (email/password, OTP, or Google Sign-In) and an active membership assigned by a School Admin. Access is scoped by role across Super Admin, School Admin, Principal, Teacher, Finance Staff, Parent, and Student.",
        ),
        LegalSection(
            "3. Account Security & Acceptable Use",
            "Safeguard your credentials, authenticator (TOTP MFA) device, and biometric app lock. Never share accounts, attempt cross-school or cross-role access, circumvent MFA, Cloudflare Turnstile, or rate limits, or tamper with NFC readers, firmware endpoints, or file uploads.",
        ),
        LegalSection(
            "4. School Responsibilities & Governance",
            "Schools are responsible for verifying identities before inviting members, maintaining accurate parent-student links, configuring security and retention policies, and completing final exports before school closure.",
        ),
        LegalSection(
            "5. Fee Records & Online Payments",
            "Vidyalayaa records fee schedules, receipts, reminders, and gateway payment confirmations. Tuition amounts, due dates, late fees, and refund rules are governed solely by the school.",
        ),
        LegalSection(
            "6. Availability & Contact",
            "Vidyalayaa is provided on an 'as is' and 'as available' basis. Schools retain ownership of their institutional records. Contact $SUPPORT_EMAIL for legal notices.",
        ),
    )

    LegalDoc.PRIVACY -> (
        "How Vidyalayaa collects, isolates, protects, and processes account, school, AI, notification, and security data."
        ) to listOf(
        LegalSection(
            "1. Role of Schools & Tenant Isolation",
            "Participating schools control their student, parent, staff, academic, attendance, and fee records. Vidyalayaa operates tenant-isolated databases and role-based access controls so each school's records stay strictly separated.",
        ),
        LegalSection(
            "2. Information Processed in the App",
            "Public Explore visitors trigger zero private school queries. Signed-in accounts process authentication details (email, name, sign-in method, MFA status, session IDs), school records scoped to your role, optional photo/document uploads, and security audit logs.",
        ),
        LegalSection(
            "3. Privacy-First AI Processing",
            "Academic AI receives only published marks/percentages and generic subject indices ([S1], [S2]) — zero student names or personal identifiers are sent to AI models. Ask Vidyalayaa accesses only datasets permitted for the signed-in staff role.",
        ),
        LegalSection(
            "4. Push Notifications & Lock-Screen Privacy",
            "When you enable notifications, Vidyalayaa registers an Android Firebase Cloud Messaging token (unregistered on sign-out). Parent accounts also include a Notification Privacy toggle in Settings to hide sensitive details on lock screens.",
        ),
        LegalSection(
            "5. Security, Storage & Your Choices",
            "All network requests use HTTPS, and tokens/cached records on-device are stored in encrypted app storage (EncryptedSharedPreferences / KeyStore). You can update credentials, manage active sessions, revoke MFA, clear local cache, or contact $SUPPORT_EMAIL.",
        ),
    )

    LegalDoc.PREFERENCES -> (
        "Vidyalayaa Android uses zero third-party advertising or tracking SDKs. Review on-device encrypted storage and security controls below."
        ) to listOf(
        LegalSection(
            "1. Strictly Necessary Authentication & Security Storage",
            "Encrypted on-device storage keeps your Supabase session tokens, selected school workspace, PKCE OAuth verifier, and security challenge state so sign-in and offline safety work reliably. These are cleared automatically on Sign Out.",
        ),
        LegalSection(
            "2. Cloudflare Turnstile Bot Protection",
            "When enabled on the authentication project, Cloudflare Turnstile verifies sign-in, password reset, and email OTP requests inside an isolated in-app security dialog.",
        ),
        LegalSection(
            "3. Functional & Appearance Preferences",
            "Theme selection (Light, Dark, System), dynamic color preference, biometric App Lock timeout, and parent selected child ID are stored locally on your device.",
        ),
        LegalSection(
            "4. Offline Cache & Push Registration",
            "Read-only campus snapshots may be cached encrypted on-device for offline resilience, and FCM device registration can be toggled off anytime in Settings or Notifications.",
        ),
    )
}

@Composable
fun LegalDocumentScreen(
    initialDoc: LegalDoc,
    onClearCache: (() -> Unit)? = null,
    onBack: () -> Unit,
) {
    val palette = MaterialTheme.brand
    var selected by remember(initialDoc) { mutableStateOf(initialDoc) }
    var cacheCleared by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(Modifier.width(4.dp))
            Text("Back", style = MaterialTheme.typography.labelLarge, color = palette.muted)
        }

        LegalDocumentBody(
            selected = selected,
            onSelect = { selected = it },
            cacheCleared = cacheCleared,
            onClearCache = onClearCache?.let { clear ->
                {
                    clear()
                    cacheCleared = true
                }
            },
        )
    }
}

@Composable
fun LegalDocumentDialog(
    initialDoc: LegalDoc,
    onDismiss: () -> Unit,
) {
    val palette = MaterialTheme.brand
    var selected by remember(initialDoc) { mutableStateOf(initialDoc) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(20.dp)),
            color = palette.canvas,
            border = BorderStroke(1.dp, palette.line),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Legal & Preferences",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LegalDocumentBody(
                        selected = selected,
                        onSelect = { selected = it },
                        cacheCleared = false,
                        onClearCache = null,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegalDocumentBody(
    selected: LegalDoc,
    onSelect: (LegalDoc) -> Unit,
    cacheCleared: Boolean,
    onClearCache: (() -> Unit)?,
) {
    val palette = MaterialTheme.brand
    val (summary, sections) = remember(selected) { sectionsFor(selected) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LegalDoc.entries.forEach { doc ->
            val icon = when (doc) {
                LegalDoc.DISCLAIMER -> Icons.Rounded.Shield
                LegalDoc.TERMS -> Icons.Rounded.Description
                LegalDoc.PRIVACY -> Icons.Rounded.VerifiedUser
                LegalDoc.PREFERENCES -> Icons.Rounded.Cookie
            }
            FilterChip(
                selected = selected == doc,
                onClick = { onSelect(doc) },
                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(doc.label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = palette.accent,
                    selectedLabelColor = palette.onAccent,
                    selectedLeadingIconColor = palette.onAccent,
                ),
            )
        }
    }

    PageHeading(
        eyebrow = "VIDYALAYAA · ${selected.eyebrow}",
        title = selected.label,
        subtitle = summary,
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusBadge("Updated Dec 2026")
        if (selected == LegalDoc.PREFERENCES) {
            StatusBadge("Zero ad tracking", positive = true)
        }
    }

    sections.forEach { sec ->
        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selected == LegalDoc.PREFERENCES && sec.heading.startsWith("1.")) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(16.dp))
                }
                Text(sec.heading, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(4.dp))
            Text(sec.body, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, lineHeight = 19.sp)
        }
    }

    if (selected == LegalDoc.PREFERENCES && onClearCache != null) {
        OutlinedButton(
            onClick = onClearCache,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (cacheCleared) "Local cache cleared" else "Clear cached offline records")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LegalLinksRow(
    onOpenDoc: (LegalDoc) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.brand
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LegalDoc.entries.forEach { doc ->
            Text(
                text = doc.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    textDecoration = TextDecoration.Underline,
                ),
                color = palette.muted,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onOpenDoc(doc) }
                    .padding(horizontal = 3.dp, vertical = 2.dp),
            )
        }
    }
}
