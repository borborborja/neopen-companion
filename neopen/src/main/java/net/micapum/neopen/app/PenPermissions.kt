package net.micapum.neopen.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/** Permisos para escanear y conectar. Ver o compartir una hoja no necesita ninguno. */
internal fun penPermissions(sdk: Int = Build.VERSION.SDK_INT, notifications: Boolean = false): List<String> = buildList {
    when {
        sdk >= Build.VERSION_CODES.S -> {
            add(Manifest.permission.BLUETOOTH_SCAN)
            add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        sdk >= Build.VERSION_CODES.Q -> add(Manifest.permission.ACCESS_FINE_LOCATION)
        else -> add(Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    if (notifications && sdk >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
}

internal fun Context.hasPenAccess(notifications: Boolean = false): Boolean =
    penPermissions(notifications = notifications).all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
