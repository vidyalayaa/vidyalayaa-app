package com.vidyalayaa.app.ui.platform

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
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
import com.vidyalayaa.app.util.pretty
import kotlinx.serialization.json.JsonObject

@Composable
fun PlatformScreen(
    container: AppContainer,
    me: Me,
    section: String,
    nav: NavHostController,
) {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var items by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var refresh by remember { mutableStateOf(0) }

    val title = when (section) {
        "health" -> "System Health & Overview"
        "schools" -> "Schools Directory"
        "devices" -> "Global Device Fleet"
        "plans" -> "Subscription Plans"
        "support-grants" -> "Support Access Grants"
        "support-requests" -> "Support Requests"
        "notices" -> "Platform Notices"
        "audit" -> "Audit Trail"
        "organizations" -> "Campus Groups"
        "usage" -> "Resource Usage"
        "offboarding" -> "School Offboarding"
        else -> section.replace('-', ' ').replaceFirstChar { it.uppercase() }
    }

    LaunchedEffect(section, refresh) {
        loading = true
        error = null
        try {
            val res = container.api.get("/platform/$section")
            val obj = res as? JsonObject
            items = obj?.objects("data") ?: emptyList()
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
                title = title,
                subtitle = "Super Admin console",
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        ) {
            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error = error!!, offline = offline, onRetry = { refresh++ })
                items.isEmpty() -> EmptyState(
                    title = "No records in $title",
                    subtitle = "There are currently no items to display for this platform section.",
                )
                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(items) { item ->
                            val name = item.string("name") ?: item.string("title") ?: item.string("id") ?: "Record"
                            val status = item.string("status") ?: item.string("state")
                            val desc = item.string("description") ?: item.string("email")

                            SurfaceCard {
                                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (!status.isNullOrBlank()) {
                                            StatusBadge(status = status)
                                        }
                                    }
                                    if (!desc.isNullOrBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(desc, style = MaterialTheme.typography.bodyMedium)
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
