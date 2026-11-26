package com.vidyalayaa.app.files

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.vidyalayaa.app.data.net.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Handles authenticated downloads, file saves, URI reads, CSV formula escaping,
 * and 480x480 JPEG square avatar cropping matching D:\AI\vidyalayaa\apps\web.
 */
class FileStore(private val context: Context) {

    fun newDownloadFile(name: String): File {
        val dir = File(context.cacheDir, "downloads").apply { mkdirs() }
        val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "download" }
        return File(dir, safe)
    }

    fun newPhotoFile(): File {
        val dir = File(context.cacheDir, "photos").apply { mkdirs() }
        return File(dir, "capture_${System.currentTimeMillis()}.jpg")
    }

    fun uriFor(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun open(file: File, mime: String) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uriFor(file), mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Open file").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun share(file: File, mime: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uriFor(file))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share file").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    suspend fun publish(file: File, displayName: String, mime: String): Uri? =
        withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext uriFor(file)
            runCatching {
                val values = android.content.ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { output ->
                        file.inputStream().use { input -> input.copyTo(output) }
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                uri
            }.getOrNull()
        }

    suspend fun download(api: ApiClient, pathOrUrl: String, name: String, mime: String): File {
        val file = newDownloadFile(name)
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) {
            api.downloadAbsoluteUrlToFile(pathOrUrl, file)
        } else {
            api.downloadToFile(pathOrUrl, emptyMap(), file)
        }
        return file
    }

    suspend fun downloadAndOpen(api: ApiClient, pathOrUrl: String, name: String, mime: String): File {
        val file = download(api, pathOrUrl, name, mime)
        withContext(Dispatchers.Main) { open(file, mime) }
        return file
    }

    suspend fun downloadAndShare(api: ApiClient, pathOrUrl: String, name: String, mime: String): File {
        val file = download(api, pathOrUrl, name, mime)
        withContext(Dispatchers.Main) { share(file, mime) }
        return file
    }

    suspend fun saveTextAndShare(content: String, fileName: String, mime: String = "text/csv"): File =
        withContext(Dispatchers.IO) {
            val file = newDownloadFile(fileName)
            file.writeText(content, Charsets.UTF_8)
            publish(file, fileName, mime)
            withContext(Dispatchers.Main) { share(file, mime) }
            file
        }

    suspend fun readUri(uri: Uri, maxBytes: Long = 10L * 1024L * 1024L): Triple<ByteArray, String, String> =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri) ?: "application/octet-stream"
            var displayName = "upload"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) {
                            displayName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: displayName
                        }
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            val size = cursor.getLong(sizeIdx)
                            if (size > maxBytes) {
                                error("File exceeds the ${(maxBytes / (1024 * 1024)).coerceAtLeast(1)} MB limit.")
                            }
                        }
                    }
                }
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not read selected file.")
            if (bytes.size.toLong() > maxBytes) {
                error("File exceeds the ${(maxBytes / (1024 * 1024)).coerceAtLeast(1)} MB limit.")
            }
            Triple(bytes, displayName, mime)
        }

    suspend fun cropSquareJpeg(
        uri: Uri,
        zoom: Float = 1f,
        offsetXFraction: Float = 0.5f,
        offsetYFraction: Float = 0.5f,
        targetSize: Int = 480,
    ): ByteArray = withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: error("Could not decode image.")
        val safeZoom = zoom.coerceIn(1f, 3f)
        val minDim = min(raw.width, raw.height).toFloat()
        val cropSize = (minDim / safeZoom).roundToInt().coerceIn(1, min(raw.width, raw.height))
        val maxLeft = (raw.width - cropSize).coerceAtLeast(0)
        val maxTop = (raw.height - cropSize).coerceAtLeast(0)
        val left = (maxLeft * offsetXFraction.coerceIn(0f, 1f)).roundToInt().coerceIn(0, maxLeft)
        val top = (maxTop * offsetYFraction.coerceIn(0f, 1f)).roundToInt().coerceIn(0, maxTop)
        val square = Bitmap.createBitmap(raw, left, top, cropSize, cropSize)
        val scaled = if (square.width != targetSize || square.height != targetSize) {
            Bitmap.createScaledBitmap(square, targetSize, targetSize, true)
        } else square
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
        if (scaled !== square) scaled.recycle()
        if (square !== raw) square.recycle()
        raw.recycle()
        out.toByteArray()
    }

    companion object {
        /** Neutralizes spreadsheet formula injection matching apps/web/src/lib/csv.ts. */
        fun escapeCsvCell(value: String?): String {
            val raw = value.orEmpty()
            val safe = if (raw.isNotEmpty() && raw[0] in charArrayOf('=', '+', '@', '-', '\t', '\r')) {
                "'$raw"
            } else raw
            val escaped = safe.replace("\"", "\"\"")
            return if (escaped.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
                "\"$escaped\""
            } else escaped
        }

        fun toCsv(headers: List<String>, rows: List<List<String?>>): String {
            val sb = StringBuilder("\uFEFF")
            sb.append(headers.joinToString(",") { escapeCsvCell(it) }).append("\r\n")
            rows.forEach { row ->
                sb.append(row.joinToString(",") { escapeCsvCell(it) }).append("\r\n")
            }
            return sb.toString()
        }
    }
}
