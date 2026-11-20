package com.vidyalayaa.app.ui.homework

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.array
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.todayIso
import kotlinx.serialization.json.JsonObject

@Composable
fun HomeworkScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var date by remember { mutableStateOf(todayIso()) }
    var selectedClassId by remember { mutableStateOf<String?>(null) }
    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var homeworkList by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(refresh) {
        try {
            classes = container.repo.classes()
        } catch (_: Throwable) {}
    }

    LaunchedEffect(date, selectedClassId, refresh) {
        loading = true
        error = null
        try {
            val query = buildMap {
                put("date", date)
                put("kind", "HOMEWORK")
                if (!selectedClassId.isNullOrBlank()) put("class_id", selectedClassId)
            }
            val res = container.repo.homeworkDiary(query)
            homeworkList = res.objects("data").ifEmpty { res.objects("rows") }
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PageHeading(
                title = "Homework Diary",
                subtitle = "Assigned class homework by date",
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        ) {
            // Filters bar
            Row(
                Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SurfaceCard(modifier = Modifier.weight(1f)) {
                    Row(
                        Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Date: ${formatDate(date)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Row {
                            TextButton(onClick = { date = todayIso() }) {
                                Text("Today")
                            }
                        }
                    }
                }
            }

            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error = error!!, offline = offline, onRetry = { refresh++ })
                homeworkList.isEmpty() -> EmptyState(
                    title = "No homework assigned",
                    subtitle = "There are no homework tasks assigned for this date.",
                )
                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(homeworkList) { item ->
                            val title = item.string("title") ?: item.string("subject_name") ?: "Homework"
                            val subject = item.string("subject_name") ?: item.string("subject") ?: "General"
                            val className = item.string("class_name") ?: ""
                            val instructions = item.string("instructions") ?: item.string("description").orEmpty()
                            val dueDate = item.string("due_date")
                            val link = item.nonBlank("reference_link") ?: item.nonBlank("link")

                            SurfaceCard {
                                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        StatusBadge(status = subject, roleBadge = true)
                                    }
                                    if (className.isNotBlank()) {
                                        Text(
                                            "Class: $className",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (instructions.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(instructions, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    if (!dueDate.isNullOrBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "Due: ${formatDate(dueDate)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    if (!link.isNullOrBlank()) {
                                        Spacer(Modifier.height(10.dp))
                                        OutlinedButton(
                                            onClick = { runCatching { uriHandler.openUri(link) } },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(Icons.Filled.OpenInBrowser, contentDescription = null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Open Reference Link")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MaterialsScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var materials by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var subjects by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var selectedClassId by remember { mutableStateOf<String?>(null) }
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(refresh) {
        try {
            classes = container.repo.classes()
            subjects = container.repo.subjects()
            if (selectedClassId == null && classes.isNotEmpty()) {
                selectedClassId = classes.first().string("id")
            }
            if (selectedSubjectId == null && subjects.isNotEmpty()) {
                selectedSubjectId = subjects.first().string("id")
            }
        } catch (_: Throwable) {}
    }

    LaunchedEffect(selectedClassId, selectedSubjectId, refresh) {
        val cid = selectedClassId
        val sid = selectedSubjectId
        if (cid.isNullOrBlank() || sid.isNullOrBlank()) {
            materials = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        error = null
        try {
            val res = container.repo.studentMaterials(mapOf("class_id" to cid, "subject_id" to sid))
            materials = res.objects("data").ifEmpty { res.objects("materials") }
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PageHeading(
                title = "Study Materials",
                subtitle = "Course materials, notes and reference guides",
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        ) {
            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error = error!!, offline = offline, onRetry = { refresh++ })
                materials.isEmpty() -> EmptyState(
                    title = "No materials available",
                    subtitle = "Your teachers haven't uploaded any study materials yet.",
                )
                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(materials) { mat ->
                            val title = mat.string("title") ?: "Study Material"
                            val subject = mat.string("subject_name") ?: mat.string("subject") ?: "General"
                            val desc = mat.string("description").orEmpty()
                            val url = mat.string("file_url") ?: mat.string("url")

                            SurfaceCard {
                                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        StatusBadge(status = subject, roleBadge = true)
                                    }
                                    if (desc.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(desc, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    if (!url.isNullOrBlank()) {
                                        Spacer(Modifier.height(10.dp))
                                        Button(
                                            onClick = { runCatching { uriHandler.openUri(url) } },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(Icons.Filled.Download, contentDescription = null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("View / Download")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
