package net.micapum.neopen.app.ui

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.micapum.neopen.app.R
import java.io.File

internal typealias DocumentPicker = (File, String) -> Unit
internal val LocalDocumentPicker = staticCompositionLocalOf<DocumentPicker?> { null }

internal fun createDocumentIntent(name: String, mime: String): Intent =
    Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = mime
        putExtra(Intent.EXTRA_TITLE, name)
    }

/**
 * En Android 8 y 9 no existe MediaStore.Downloads. El usuario elige un archivo
 * sin permisos de almacenamiento. El selector pertenece a la actividad, no a
 * la hoja que se cierra al iniciarlo. En el Bundle solo va la ruta temporal.
 */
@Composable
internal fun ProvideDocumentPicker(content: @Composable () -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        content()
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val file = pending?.let(::File) ?: return@rememberLauncherForActivityResult
        pending = null
        scope.launch {
            exportSafely(context, R.string.exp_save_failed) {
                val saved = withContext(Dispatchers.IO) {
                    try {
                        if (result.resultCode != Activity.RESULT_OK) return@withContext false
                        val uri = checkNotNull(result.data?.data)
                        file.inputStream().use { input ->
                            writeExport(context, uri) { output -> input.copyTo(output) }
                        }
                        true
                    } finally {
                        file.delete()
                        file.parentFile?.delete()
                    }
                }
                if (saved) Toast.makeText(context, R.string.exp_saved_file, Toast.LENGTH_SHORT).show()
            }
        }
    }
    val choose: DocumentPicker = remember(picker) {
        { file, mime ->
            check(pending == null)
            pending = file.absolutePath
            try {
                picker.launch(createDocumentIntent(file.name, mime))
            } catch (failure: Exception) {
                pending = null
                throw failure
            }
        }
    }
    CompositionLocalProvider(LocalDocumentPicker provides choose, content = content)
}
