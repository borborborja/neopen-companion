package net.micapum.neopen.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import net.micapum.neopen.app.R
import net.micapum.neopen.app.hasPenAccess
import net.micapum.neopen.app.penPermissions

/** Solo se lanza al tocar la opción correspondiente. Una denegación deja la opción apagada. */
@Composable
internal fun rememberPenPermissionRequest(notifications: Boolean = false, onGranted: () -> Unit): () -> Unit {
    val context = LocalContext.current
    var denied by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (context.hasPenAccess(notifications)) onGranted() else denied = true
    }
    if (denied) {
        AlertDialog(
            onDismissRequest = { denied = false },
            text = { Text(stringResource(R.string.pen_permissions_needed)) },
            confirmButton = {
                TextButton(onClick = {
                    denied = false
                    val uri = Uri.fromParts("package", context.packageName, null)
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
                }) { Text(stringResource(R.string.tab_settings)) }
            },
            dismissButton = {
                TextButton(onClick = { denied = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
    return {
        if (context.hasPenAccess(notifications)) onGranted()
        else launcher.launch(penPermissions(notifications = notifications).toTypedArray())
    }
}
