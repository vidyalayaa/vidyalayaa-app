package com.vidyalayaa.app.ui.notifications

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.bool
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
import com.vidyalayaa.app.util.relativeTime
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

@Composable
fun NotificationsScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var notifications by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            val res = container.repo.notifications()
            notifications = res.objects("data").ifEmpty { res.objects("notifications") }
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
                title = "Notifications",
                subtitle = "School announcements and personal alerts",
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        ) {
            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error = error!!, offline = offline, onRetry = { refresh++ })
                notifications.isEmpty() -> EmptyState(
                    title = "All caught up",
                    subtitle = "You have no new alerts or announcements right now.",
                )
                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(notifications) { item ->
                            val id = item.string("id").orEmpty()
                            val title = item.string("title") ?: "Notification"
                            val body = item.string("message") ?: item.string("body").orEmpty()
                            val isRead = item.bool("read") == true || item.bool("is_read") == true
                            val time = item.string("created_at")
                            val type = item.string("type") ?: "ALERT"

                            SurfaceCard(
                                modifier = Modifier.clickable {
                                    if (!isRead && id.isNotBlank()) {
                                        scope.launch {
                                            runCatching { container.repo.markNotificationRead(id) }
                                            refresh++
                                        }
                                    }
                                },
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Box(
                                        Modifier.size(10.dp)
                                            .padding(top = 4.dp)
                                            .clip(CircleShape)
                                            .then(
                                                if (!isRead) Modifier.clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                                else Modifier
                                            )
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = if (isRead) FontWeight.Normal else FontWeight.Bold,
                                            )
                                            StatusBadge(status = type, roleBadge = true)
                                        }
                                        if (body.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                body,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isRead) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                        if (!time.isNullOrBlank()) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                relativeTime(time),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.outline,
                                            )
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
