package net.micapum.neopen.core.capability

import net.micapum.neopen.core.data.FtpLocalConfig
import org.apache.commons.net.ftp.FTPSClient
import org.junit.Assert.*
import org.junit.Test

class FtpConnectorTest {
    @Test fun requiresHostProtocolAndValidPort() {
        for (invalid in listOf("", "files.test", "https://files.test", "ftps:files.test", "sftp://", "ftp://files.test:0", "ftps://files.test:81000")) {
            val config = FtpLocalConfig(url = invalid)
            assertFalse(invalid, config.isUsable)
            assertThrows(IllegalArgumentException::class.java) { FtpConnector(config) }
        }
        assertTrue(FtpLocalConfig("sftp://files.test:22").isUsable)
        assertFalse(FtpConnector(FtpLocalConfig("ftp://files.test")).ftpClient() is FTPSClient)
        assertThrows(IllegalStateException::class.java) { FtpConnector(FtpLocalConfig("sftp://files.test")).ftpClient() }
    }

    @Test fun verifiesSystemTrustAndHostForExplicitAndImplicitTls() {
        for (url in listOf("ftps://files.test", "FTPS://files.test:990")) {
            val client = FtpConnector(FtpLocalConfig(url)).ftpClient() as FTPSClient
            assertTrue(client.isEndpointCheckingEnabled)
            assertNull(client.trustManager) // Commons Net usa el almacén del sistema.
            assertTrue(client.connectTimeout > 0)
            assertTrue(client.defaultTimeout > 0)
        }
    }
}
