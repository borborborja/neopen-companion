package net.micapum.neopen.app.ui

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.micapum.neopen.app.R
import java.io.File
import java.util.UUID

internal enum class ExportMode { Share, Save }

internal fun fileBaseName(name: String): String {
    val cleaned = name.trim().replace(Regex("[^\\p{L}\\p{N} _-]"), "").replace(' ', '_').take(60)
    return cleaned.ifBlank { "neopen" }
}

/** Una URI por envío. Una segunda hoja homónima no puede sustituir la del destinatario anterior. */
internal fun newExportTarget(context: Context, filename: String): File {
    require(filename.isNotBlank() && filename == File(filename).name && filename != ".." && filename != ".")
    val root = File(context.cacheDir, "exports")
    val expiry = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
    root.listFiles()?.filter { it.isDirectory && it.name.startsWith("send-") && it.lastModified() < expiry }
        ?.forEach { it.deleteRecursively() }
    val dir = File(root, "send-${UUID.randomUUID()}")
    check(dir.mkdirs())
    return File(dir, filename)
}

internal fun fileSendIntent(context: Context, file: File, mime: String): Intent {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TITLE, file.name)
        clipData = ClipData.newRawUri(file.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

internal fun textSendIntent(title: String, text: String): Intent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_SUBJECT, title)
    putExtra(Intent.EXTRA_TEXT, text)
}

internal fun showShareSheet(context: Context, send: Intent) {
    context.startActivity(Intent.createChooser(send, context.getString(R.string.exp_share)))
}

/** También cubre fallos al renderizar, al crear una URI o si no hay aplicaciones de destino. */
internal suspend fun exportSafely(
    context: Context,
    @StringRes errorMessage: Int = R.string.wgt_share_failed,
    action: suspend () -> Unit,
): Boolean = try {
    action()
    true
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
    false
}

internal suspend fun deliverExport(
    context: Context,
    file: ExportFile,
    mode: ExportMode,
    chooseDocument: DocumentPicker? = null,
) {
    if (mode == ExportMode.Share || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        val target = withContext(Dispatchers.IO) {
            newExportTarget(context, file.filename).also { it.writeBytes(file.bytes) }
        }
        if (mode == ExportMode.Share) {
            val intent = withContext(Dispatchers.IO) { fileSendIntent(context, target, file.mime) }
            showShareSheet(context, intent)
        } else {
            checkNotNull(chooseDocument)(target, file.mime)
        }
        return
    }
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, file.filename)
            put(MediaStore.Downloads.MIME_TYPE, file.mime)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values))
        try {
            writeExport(context, uri) { it.write(file.bytes) }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            check(resolver.update(uri, values, null, null) == 1)
        } catch (error: Exception) {
            // Si el proveedor no admite la escritura no dejar una descarga vacía pendiente.
            runCatching { resolver.delete(uri, null, null) }
            throw error
        }
    }
    Toast.makeText(context, R.string.exp_saved_to_downloads, Toast.LENGTH_SHORT).show()
}

internal fun writeExport(context: Context, uri: Uri, write: (java.io.OutputStream) -> Unit) {
    checkNotNull(context.contentResolver.openOutputStream(uri)).use(write)
}
