package net.micapum.neopen.core.capability

import net.micapum.neopen.core.data.AppMode
import net.micapum.neopen.core.data.AppSettings
import net.micapum.neopen.core.data.CapabilitySource
import net.micapum.neopen.core.data.OcrLocalConfig
import net.micapum.neopen.core.data.canRequestOcr
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrAvailabilityTest {
    private val linked = AppSettings(serverUrl = "https://example.test", password = "test", ocrSource = CapabilitySource.SERVER)
    private val phone = OcrLocalConfig(baseUrl = "https://example.test/v1", model = "test")

    @Test fun serverOffersLocalFallbackWhileDisconnected() {
        assertTrue(linked.canRequestOcr(true))
        assertFalse(linked.canRequestOcr(false))
        assertTrue(linked.copy(ocrLocal = phone).canRequestOcr(false))
        assertFalse(linked.copy(appMode = AppMode.LOCAL).canRequestOcr(true))
    }

    @Test fun phoneDoesNotDependOnServerOrOverrideOff() {
        val local = linked.copy(appMode = AppMode.LOCAL, ocrSource = CapabilitySource.PHONE, ocrLocal = phone)
        assertTrue(local.canRequestOcr(false))
        assertFalse(linked.copy(ocrSource = CapabilitySource.PHONE).canRequestOcr(true))
        assertFalse(linked.copy(ocrSource = CapabilitySource.OFF, ocrLocal = phone).canRequestOcr(true))
    }
}
