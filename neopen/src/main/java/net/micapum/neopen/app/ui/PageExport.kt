package net.micapum.neopen.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Polyline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import net.micapum.neopen.app.R
import net.micapum.neopen.app.data.Capture
import net.micapum.neopen.app.render.ExportFormat

@Composable
internal fun PageShareButton(vm: MainViewModel, id: String, name: String, prominent: Boolean = false) {
    var open by rememberSaveable(id) { mutableStateOf(false) }
    if (prominent) {
        FilledTonalButton(onClick = { open = true }) {
            Icon(Icons.Filled.Share, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_share))
        }
    } else {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.Share, stringResource(R.string.share_named, name), tint = MaterialTheme.colorScheme.primary)
        }
    }
    if (open) PageExportSheet(vm, id, name, ExportMode.Share) { open = false }
}

/** Carga el detalle solo al abrir el selector, nunca por cada miniatura de una lista. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PageExportSheet(vm: MainViewModel, id: String, name: String, mode: ExportMode, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val chooseDocument = LocalDocumentPicker.current
    val share = mode == ExportMode.Share
    val error = if (share) R.string.wgt_share_failed else R.string.exp_save_failed
    val page by produceState<Capture?>(null, id) {
        if (!exportSafely(context, error) { value = checkNotNull(vm.captureFlow(id).first()) }) onDismiss()
    }

    fun send(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            val success = exportSafely(context, error, action)
            busy = false
            if (success) onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Text(
                stringResource(if (share) R.string.action_share else R.string.action_download),
                Modifier.padding(horizontal = 24.dp),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                name, Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            val capture = page
            if (busy || capture == null) {
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(24.dp))
            } else {
                for (format in ExportFormat.entries) {
                    val (icon, description) = when (format) {
                        ExportFormat.PDF -> Icons.Filled.PictureAsPdf to R.string.export_pdf_hint
                        ExportFormat.PNG -> Icons.Filled.Image to R.string.export_png_hint
                        ExportFormat.SVG -> Icons.Filled.Polyline to R.string.export_svg_hint
                    }
                    ExportOption(format.name, stringResource(description), icon) {
                        send { deliverExport(context, vm.exportPage(capture, format), mode, chooseDocument) }
                    }
                }
                val text = capture.transcription?.text
                if (share && !text.isNullOrBlank()) {
                    HorizontalDivider(Modifier.padding(horizontal = 24.dp))
                    ExportOption(stringResource(R.string.transcription_title), stringResource(R.string.export_text_hint), Icons.Filled.Description) {
                        send { showShareSheet(context, textSendIntent(capture.name, text)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportOption(label: String, hint: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 8.dp),
        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
        headlineContent = { Text(label) },
        supportingContent = { Text(hint) },
        leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
    )
}
