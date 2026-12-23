package net.micapum.neopen.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import net.micapum.neopen.app.R
import net.micapum.neopen.core.data.AppMode

@Composable
internal fun TranscriptionPanel(vm: MainViewModel, id: String, text: String) {
    val transcribing by vm.transcribing.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    var editing by rememberSaveable(id) { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.transcription_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            IconButton(enabled = id !in transcribing, onClick = { editing = true }) {
                Icon(Icons.Filled.Edit, stringResource(R.string.ocr_edit))
            }
            IconButton(onClick = { clipboard.setText(AnnotatedString(text)) }) {
                Icon(Icons.Filled.ContentCopy, stringResource(R.string.action_copy))
            }
        }
        SelectionContainer { Text(text, style = MaterialTheme.typography.bodyMedium) }
        Spacer(Modifier.size(16.dp))
    }
    if (editing) EditTranscription(vm, id, text) { editing = false }
}

@Composable
private fun EditTranscription(vm: MainViewModel, id: String, text: String, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val sync = settings.appMode != AppMode.LOCAL && settings.configured
    val original = rememberSaveable(id) { text }
    var draft by rememberSaveable(id) { mutableStateOf(original) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    var discard by rememberSaveable { mutableStateOf(false) }
    val dirty = draft != original
    fun close() {
        if (saving) return
        if (dirty) discard = true else onClose()
    }

    AlertDialog(
        onDismissRequest = ::close,
        title = { Text(stringResource(R.string.ocr_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it; error = null },
                    readOnly = saving,
                    minLines = 4,
                    maxLines = 10,
                    label = { Text(stringResource(R.string.transcription_title)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    stringResource(if (sync) R.string.ocr_save_sync else R.string.ocr_save_local),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (saving) LinearProgressIndicator(Modifier.fillMaxWidth())
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                enabled = dirty && draft.isNotBlank() && !saving,
                onClick = {
                    saving = true
                    scope.launch {
                        try {
                            if (vm.editTranscription(id, original, draft, sync)) onClose()
                            else error = R.string.ocr_stale
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            error = R.string.ocr_save_failed
                        } finally {
                            saving = false
                        }
                    }
                },
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = ::close) { Text(stringResource(R.string.action_cancel)) } },
    )
    if (discard) {
        AlertDialog(
            onDismissRequest = { discard = false },
            title = { Text(stringResource(R.string.ocr_discard)) },
            confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.offline_reimport_action_discard)) } },
            dismissButton = { TextButton(onClick = { discard = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}
