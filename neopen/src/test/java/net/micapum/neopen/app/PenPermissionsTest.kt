package net.micapum.neopen.app

import android.Manifest.permission.*
import org.junit.Assert.assertEquals
import org.junit.Test

class PenPermissionsTest {
    @Test fun legacyBleRequestsOnlyTheRequiredLocationLevel() {
        for (sdk in 26..28) assertEquals(listOf(ACCESS_COARSE_LOCATION), penPermissions(sdk))
        for (sdk in 29..30) assertEquals(listOf(ACCESS_FINE_LOCATION), penPermissions(sdk))
    }

    @Test fun currentBleRequestsNoLocationAndControlIsOptional() {
        for (sdk in 31..36) {
            val ble = listOf(BLUETOOTH_SCAN, BLUETOOTH_CONNECT)
            assertEquals(ble, penPermissions(sdk))
            assertEquals(if (sdk >= 33) ble + POST_NOTIFICATIONS else ble, penPermissions(sdk, notifications = true))
        }
    }
}
