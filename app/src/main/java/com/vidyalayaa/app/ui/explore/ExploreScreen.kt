package com.vidyalayaa.app.ui.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidyalayaa.app.ui.auth.BrandMark
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.theme.Ink
import com.vidyalayaa.app.ui.theme.Lime

data class RoleItem(
    val name: String,
    val icon: ImageVector,
    val label: String,
    val description: String,
    val focus: String,
    val tools: List<String>,
    val steps: List<String>,
)

private val roles = listOf(
    RoleItem(
        name = "School Admin",
        icon = Icons.Default.School,
        label = "A little less admin. A lot more clarity.",
        description = "Bring students, staff, academics, and school operations into one organized workspace.",
        focus = "Your school, connected",
        tools = listOf(
            "Student & family records",
            "Classes & teacher assignments",
            "Fees & school communication",
        ),
        steps = listOf(
            "Organize classes & sections",
            "Connect students with families",
            "Keep the school day moving",
        ),
    ),
    RoleItem(
        name = "Principal",
        icon = Icons.Default.School,
        label = "See the school beyond the paperwork.",
        description = "Follow attendance, academic records, and school updates with a clear view of the day.",
        focus = "The bigger picture",
        tools = listOf(
            "School overview & attendance",
            "Academic records & insights",
            "Cross-class AI analysis",
            "School announcements",
        ),
        steps = listOf(
            "Review school attendance live",
            "Follow academic progress with AI",
            "Stay close to school updates",
        ),
    ),
    RoleItem(
        name = "Teacher",
        icon = Icons.Default.Book,
        label = "More room for what you do best.",
        description = "Find your assigned classes, share homework, and follow student progress in one place.",
        focus = "Your teaching day",
        tools = listOf(
            "Assigned classes & students",
            "Homework diary & study files",
            "Timetable & NFC card attendance",
            "AI performance analysis",
        ),
        steps = listOf(
            "Check your weekly timetable",
            "Share daily class homework",
            "Record subject test marks",
        ),
    ),
    RoleItem(
        name = "Parent",
        icon = Icons.Default.FamilyRestroom,
        label = "Stay close to their school day.",
        description = "Follow your linked children’s learning, attendance, and important school information.",
        focus = "A stronger school–home connection",
        tools = listOf(
            "Live child attendance & scans",
            "Homework & published marks",
            "Fee payments & receipts",
            "AI guidance on your child's progress",
        ),
        steps = listOf(
            "Follow your child’s daily attendance",
            "Keep up with homework & tests",
            "Track school fee schedules",
        ),
    ),
    RoleItem(
        name = "Student",
        icon = Icons.Default.School,
        label = "Your school day, all together.",
        description = "Know what is next, keep up with your class, and see your own learning records.",
        focus = "Ready for the school day",
        tools = listOf(
            "Weekly class timetable",
            "Homework diary & resources",
            "Published exam results",
            "AI 7-day study plans & Q&A",
        ),
        steps = listOf(
            "See what class is next",
            "Check your assigned homework",
            "Follow your weekly AI study plan",
        ),
    ),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    onSignIn: () -> Unit,
) {
    val scroll = rememberScrollState()
    var selectedRoleIndex by remember { mutableIntStateOf(0) }
    val currentRole = roles[selectedRoleIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .background(MaterialTheme.colorScheme.background),
    ) {
        // 1. Announcement Banner
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(Lime, CircleShape),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "A connected school. A calmer day.",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Lime.copy(alpha = 0.15f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Lime,
                        modifier = Modifier.size(11.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "New: AI study plans",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Lime,
                    )
                }
            }
        }

        // 2. Navigation Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandMark(size = 36.dp, textSize = 22.sp)

            Button(
                onClick = onSignIn,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Lime,
                    contentColor = Ink,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "Sign in",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // 3. Hero Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) {
            Surface(
                color = Lime.copy(alpha = 0.15f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.padding(bottom = 14.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Lime,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "THE AI-POWERED SCHOOL PLATFORM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                        color = Lime,
                    )
                }
            }

            Text(
                text = "School life.\nConnected.\nSmarter with AI.",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = 42.sp,
                ),
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = "One home for your school’s people, learning, and everyday details, with built-in AI that turns published results into clear analysis and a weekly study plan.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 24.sp,
            )

            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onSignIn,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Get Started", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onSignIn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Sign In")
                }
            }
        }

        Spacer(Modifier.height(40.dp))

        // 4. "For Your People" (Interactive Role Explorer)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) {
            Text(
                text = "FOR YOUR PEOPLE",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.primary,
                ),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "A thoughtful home for everyone.",
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Explore the five tailored portals that keep everyone synchronized.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))

            // Role selection tabs
            ScrollableTabRow(
                selectedTabIndex = selectedRoleIndex,
                edgePadding = 0.dp,
                containerColor = Color.Transparent,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedRoleIndex]),
                        color = Lime,
                        height = 3.dp,
                    )
                },
                divider = {},
            ) {
                roles.forEachIndexed { index, r ->
                    Tab(
                        selected = selectedRoleIndex == index,
                        onClick = { selectedRoleIndex = index },
                        text = {
                            Text(
                                text = r.name,
                                fontWeight = if (selectedRoleIndex == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedRoleIndex == index) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Active Role Card
            SurfaceCard {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = Lime.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = currentRole.focus.uppercase(),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Lime,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = currentRole.label,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = currentRole.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 22.sp,
                    )

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Built-in capabilities:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(8.dp))

                    currentRole.tools.forEach { tool ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Lime,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tool,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Daily workflow steps:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(8.dp))

                    currentRole.steps.forEachIndexed { i, step ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 2.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${i + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    fontSize = 11.sp,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(36.dp))

        // 5. AI Features Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) {
            Surface(
                color = Lime.copy(alpha = 0.15f),
                shape = RoundedCornerShape(8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Lime, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "ACADEMIC AI ASSISTANCE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Lime,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("Results, explained by AI.", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "Personalized 7-day study plans, strengths, priorities, and natural Q&A generated purely from official published marks.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))

            val aiHighlights = listOf(
                Pair("Performance Analysis", "Subject-by-subject strengths, improvements, and historical trends."),
                Pair("Targeted Recommendations", "Clear academic focus areas without changing official ranks or grades."),
                Pair("7-Day Study Plans", "Daily bite-sized study blocks scheduled automatically for students."),
                Pair("AI Academic Assistant", "Ask questions: 'Which subject needs attention?' or 'Am I improving?'"),
            )

            aiHighlights.forEach { (title, desc) ->
                SurfaceCard(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(Lime.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Lime, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Spacer(Modifier.height(2.dp))
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(36.dp))

        // 6. Platform Pillars (NFC Attendance, Academics, Operations)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) {
            Text("THE PLATFORM", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp))
            Spacer(Modifier.height(4.dp))
            Text("Every detail of school operations.", style = MaterialTheme.typography.headlineMedium)

            Spacer(Modifier.height(16.dp))

            SurfaceCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Nfc, contentDescription = null, tint = Lime, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("RFID & NFC Smart Card Scanner", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tap physical smart ID cards against this Android device to mark attendance instantly with haptic vibration feedback.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            SurfaceCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CreditCard, contentDescription = null, tint = Lime, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Fees, Receipts & Operations", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Track collections, print formal fee receipts, manage IoT hardware, and maintain an audit log of every action.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(40.dp))

        // 7. Bottom Call to Action
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BrandMark(size = 40.dp, textSize = 24.sp)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "A connected school. A calmer day.",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Sign in to access your school's live attendance, timetable, results, and family records.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onSignIn,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Text("Sign in to your workspace", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}
