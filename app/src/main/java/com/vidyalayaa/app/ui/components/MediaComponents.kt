package com.vidyalayaa.app.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.data.model.strings
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.initials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

private object InMemoryImageCache {
    private val map = object : LinkedHashMap<String, ImageBitmap>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean = size > 80
    }

    @Synchronized
    fun get(key: String): ImageBitmap? = map[key]

    @Synchronized
    fun put(key: String, bmp: ImageBitmap) {
        map[key] = bmp
    }

    @Synchronized
    fun invalidatePrefix(prefix: String) {
        val keys = map.keys.filter { it.startsWith(prefix) }
        keys.forEach { map.remove(it) }
    }
}

@Composable
fun PersonAvatar(
    container: AppContainer,
    kind: String, // "student" or "staff"
    personId: String?,
    name: String,
    revision: String? = null,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    val brand = MaterialTheme.brand
    val rev = revision?.takeIf { it.isNotBlank() } ?: "1"
    val path = if (!personId.isNullOrBlank()) "/profiles/$kind/$personId/photo/$rev" else null
    var image by remember(path) { mutableStateOf(path?.let { InMemoryImageCache.get(it) }) }

    LaunchedEffect(path) {
        if (path != null && image == null && revision != null && revision.isNotBlank()) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val (bytes, _) = container.api.downloadBytes(path)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }.getOrNull()
            }
            if (loaded != null) {
                InMemoryImageCache.put(path, loaded)
                image = loaded
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(brand.accentSoft)
            .border(1.dp, brand.line, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(
                bitmap = image!!,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = name.initials(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = brand.accentInk,
            )
        }
    }
}

@Composable
fun AuthorizedImage(
    container: AppContainer,
    apiPath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    var bitmap by remember(apiPath) { mutableStateOf(apiPath?.let { InMemoryImageCache.get(it) }) }

    LaunchedEffect(apiPath) {
        if (!apiPath.isNullOrBlank() && bitmap == null) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val (bytes, _) = container.api.downloadBytes(apiPath)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }.getOrNull()
            }
            if (loaded != null) {
                InMemoryImageCache.put(apiPath, loaded)
                bitmap = loaded
            }
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.brand.surfaceMuted),
            contentAlignment = Alignment.Center,
        ) {
            Text("Loading image…", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.brand.muted)
        }
    }
}

@Composable
fun PhotoEditorDialog(
    container: AppContainer,
    kind: String, // "student" or "staff"
    personId: String,
    personName: String,
    hasPhoto: Boolean,
    currentPhotoId: String? = null,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val brand = MaterialTheme.brand
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var captureUri by remember { mutableStateOf<Uri?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0.5f) }
    var panY by remember { mutableFloatStateOf(0.5f) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            error = null
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { ok ->
        if (ok && captureUri != null) {
            pickedUri = captureUri
            error = null
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val photoFile = container.files.newPhotoFile()
            val uri = container.files.uriFor(photoFile)
            captureUri = uri
            cameraLauncher.launch(uri)
        } else {
            error = "Camera permission is needed to take a profile photo."
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Update photo · $personName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Choose a clear face photo from your camera or gallery. Photos are cropped to 480x480 JPEG.",
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.muted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                val photoFile = container.files.newPhotoFile()
                                val uri = container.files.uriFor(photoFile)
                                captureUri = uri
                                cameraLauncher.launch(uri)
                            } else {
                                cameraPermLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera")
                    }
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gallery")
                    }
                }

                pickedUri?.let { uri ->
                    var preview by remember(uri, zoom, panX, panY) { mutableStateOf<ImageBitmap?>(null) }
                    LaunchedEffect(uri, zoom, panX, panY) {
                        preview = runCatching {
                            val jpeg = container.files.cropSquareJpeg(uri, zoom, panX, panY, 240)
                            BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)?.asImageBitmap()
                        }.getOrNull()
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        preview?.let { bmp ->
                            Image(
                                bitmap = bmp,
                                contentDescription = "Cropped preview",
                                modifier = Modifier
                                    .size(130.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, brand.accentActive, CircleShape),
                            )
                        }
                        Text("Zoom (${String.format(Locale.US, "%.1fx", zoom)})", style = MaterialTheme.typography.labelSmall, color = brand.muted)
                        Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 1f..3f)
                        Text("Horizontal crop", style = MaterialTheme.typography.labelSmall, color = brand.muted)
                        Slider(value = panX, onValueChange = { panX = it }, valueRange = 0f..1f)
                        Text("Vertical crop", style = MaterialTheme.typography.labelSmall, color = brand.muted)
                        Slider(value = panY, onValueChange = { panY = it }, valueRange = 0f..1f)
                    }
                }

                if (hasPhoto && pickedUri == null) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                busy = true
                                error = null
                                try {
                                    container.repo.deleteProfilePhoto(kind, personId, currentPhotoId)
                                    InMemoryImageCache.invalidatePrefix("/profiles/$kind/$personId/photo/")
                                    onSaved()
                                } catch (t: Throwable) {
                                    error = t.friendlyMessage()
                                } finally {
                                    busy = false
                                }
                            }
                        },
                        enabled = !busy,
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = brand.dangerInk, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Remove current photo", color = brand.dangerInk)
                    }
                }

                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = brand.dangerInk)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val uri = pickedUri ?: return@Button
                    scope.launch {
                        busy = true
                        error = null
                        try {
                            val bytes = container.files.cropSquareJpeg(uri, zoom, panX, panY, 480)
                            container.repo.uploadProfilePhoto(
                                kind = kind,
                                id = personId,
                                jpegBytes = bytes,
                                expectedPhotoId = currentPhotoId,
                                replace = !currentPhotoId.isNullOrBlank() || hasPhoto,
                            )
                            InMemoryImageCache.invalidatePrefix("/profiles/$kind/$personId/photo/")
                            onSaved()
                        } catch (t: Throwable) {
                            error = t.friendlyMessage()
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy && pickedUri != null,
                colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
            ) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = brand.onAccent)
                    Spacer(Modifier.width(6.dp))
                }
                Text("Save photo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShowDatePickerDialog(
    initialIso: String?,
    onDismiss: () -> Unit,
    onSelected: (String) -> Unit,
) {
    val initialMillis = remember(initialIso) {
        runCatching {
            val d = LocalDate.parse(initialIso?.take(10))
            d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull() ?: System.currentTimeMillis()
    }
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = state.selectedDateMillis
                if (millis != null) {
                    val iso = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    onSelected(iso)
                }
                onDismiss()
            }) { Text("Select") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShowTimePickerDialog(
    initialHm: String?,
    onDismiss: () -> Unit,
    onSelected: (String) -> Unit,
) {
    val parts = initialHm.orEmpty().split(":")
    val initHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
    val initMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val state = rememberTimePickerState(initialHour = initHour, initialMinute = initMinute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select time") },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = {
                onSelected(String.format(Locale.US, "%02d:%02d", state.hour, state.minute))
                onDismiss()
            }) { Text("Done") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AskVidyalayaaDialog(
    container: AppContainer,
    me: Me,
    nav: NavHostController,
    onDismiss: () -> Unit,
) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val topics = remember(me) {
        buildList {
            if (me.can("attendance.read")) add("attendance" to "Attendance brief")
            if (me.can("fees.read")) add("fees" to "Fees & overdue")
            if (me.can("attendance.correct_approve") || me.can("attendance.read")) add("corrections" to "Pending corrections")
            if (me.can("devices.read") && me.featureOn("nfc_attendance")) add("devices" to "Gate readers")
            if (me.can("timetable.read") && me.featureOn("timetable")) add("timetable" to "Today's timetable")
        }
    }

    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var response by remember { mutableStateOf<JsonObject?>(null) }

    fun ask(question: String, topic: String? = null) {
        scope.launch {
            busy = true
            error = null
            try {
                val payload = buildJsonObject {
                    if (question.isNotBlank()) put("prompt", question.trim())
                    if (!topic.isNullOrBlank()) put("topic", topic)
                }
                response = container.repo.operationsAssistant(payload)
            } catch (t: Throwable) {
                error = t.friendlyMessage()
            } finally {
                busy = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = brand.accentInk)
                Text("Ask Vidyalayaa")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Get an instant campus operations summary or ask about attendance, fees, corrections, devices, or timetable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.muted,
                )

                Button(
                    onClick = { ask("Give me today's daily operations brief", "brief") },
                    enabled = !busy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Daily operations brief", fontWeight = FontWeight.SemiBold)
                }

                if (topics.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        topics.forEach { (id, label) ->
                            Surface(
                                color = brand.surfaceMuted,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, brand.line),
                                modifier = Modifier.clickable(enabled = !busy) { ask(label, id) },
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.ink,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("Ask a question") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    OutlinedButton(
                        onClick = { ask(prompt) },
                        enabled = !busy && prompt.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Ask")
                    }
                }

                if (busy) {
                    InlineLoading()
                }
                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = brand.dangerInk)
                }

                response?.let { res ->
                    val data = res.obj("data") ?: res
                    val summary = data.string("summary") ?: data.string("answer") ?: data.string("headline")
                    val bullets = data.strings("notes").ifEmpty { data.strings("bullets") }.ifEmpty { data.strings("highlights") }
                    val actions = data.objects("actions").ifEmpty { data.objects("links") }

                    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!summary.isNullOrBlank()) {
                                Text(summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = brand.ink)
                            }
                            bullets.forEach { note ->
                                Text("• $note", style = MaterialTheme.typography.bodySmall, color = brand.textSecondary)
                            }
                            if (actions.isNotEmpty()) {
                                HorizontalDivider(color = brand.line)
                                actions.forEach { act ->
                                    val label = act.string("label") ?: act.string("title") ?: "Open"
                                    val route = (act.string("route") ?: act.string("path")).orEmpty().removePrefix("/")
                                    if (route.isNotBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    val mapped = route.removePrefix("r/").let {
                                                        if (route.startsWith("r/")) "resource/$it" else it
                                                    }
                                                    onDismiss()
                                                    runCatching { nav.navigate(mapped) }
                                                }
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(label, style = MaterialTheme.typography.labelLarge, color = brand.accentInk)
                                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = brand.accentInk, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
