package io.github.revocx35.rubikon.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import io.github.revocx35.rubikon.core.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** One server-rendered image (a job screenshot) as a bitmap; null while loading or when it is missing. */
@Composable
fun rememberRemoteImage(client: ApiClient?, path: String): ImageBitmap? {
    var bitmap by remember(path) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path, client) {
        if (client == null || path.isEmpty()) return@LaunchedEffect
        val bytes = runCatching { client.download(path) }.getOrNull() ?: return@LaunchedEffect
        val decoded = withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
        if (decoded != null) bitmap = decoded.asImageBitmap()
    }
    return bitmap
}

/**
 * Downloads a stored document (the submission PDF or the finished file) into the app cache and hands it to the
 * system viewer. Nothing is written to shared storage; the FileProvider grants a one-shot read.
 */
suspend fun openDocument(context: Context, client: ApiClient, path: String, filename: String) {
    val bytes = client.download(path)
    val dir = File(context.cacheDir, "docs").apply { mkdirs() }
    val file = File(dir, filename.replace(Regex("[^A-Za-z0-9._-]+"), "-"))
    withContext(Dispatchers.IO) { file.writeBytes(bytes) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, context.contentResolver.getType(uri) ?: "application/pdf")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    manager.setPrimaryClip(ClipData.newPlainText(label, text))
}
