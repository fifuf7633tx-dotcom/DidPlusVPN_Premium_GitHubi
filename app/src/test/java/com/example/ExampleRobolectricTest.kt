package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.vpn.VpnConfigValidator
import com.example.vpn.VpnStatus
import com.example.vpn.VpnTrafficStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Did+VPN", appName)
    }

    @Test
    fun `test SoftEther configuration validation`() {
        val sampleOvpn = "dev tun\n" +
                "proto tcp\n" +
                "remote 65.109.137.25 110\n" +
                "cipher AES-128-CBC\n" +
                "auth SHA1\n" +
                "remote-cert-tls server\n" +
                "<ca>\n-----BEGIN CERTIFICATE-----\nTEST_CA\n-----END CERTIFICATE-----\n</ca>\n" +
                "<cert>\n-----BEGIN CERTIFICATE-----\nVPNGateClientCert\n-----END CERTIFICATE-----\n</cert>\n" +
                "<key>\n-----BEGIN RSA PRIVATE KEY-----\nKEY\n-----END RSA PRIVATE KEY-----\n</key>"

        val report = VpnConfigValidator.validate(sampleOvpn)
        assertTrue("SoftEther profile should be valid", report.isValid)
        assertEquals("65.109.137.25", report.remoteHost)
        assertEquals(110, report.remotePort)
        assertEquals("TCP", report.protocol)
        assertTrue("Should detect dummy cert notice", report.hasDummyCredentials())
        assertTrue("Should preserve server TLS verification", report.preservesTlsVerification())
    }

    @Test
    fun `test invalid TAP layer rejected`() {
        val invalidTapOvpn = "dev tap\nproto tcp\nremote 65.109.137.25 110\n"
        val report = VpnConfigValidator.validate(invalidTapOvpn)
        assertFalse("dev tap must be rejected on Android", report.isValid)
    }

    @Test
    fun `test traffic stats formatting`() {
        val stats = VpnTrafficStats(1500000, 500000, 102400, 51200, 3665)
        assertEquals("01:01:05", stats.formattedDuration)
        assertTrue(stats.formattedRx.contains("MB"))
        assertTrue(stats.formattedTx.contains("KB"))
    }

    @Test
    fun `test VpnStatus states`() {
        assertTrue(VpnStatus.CONNECTED.isConnected)
        assertTrue(VpnStatus.CONNECTING.isTransitioning)
        assertTrue(VpnStatus.DISCONNECTING.isTransitioning)
        assertTrue(VpnStatus.AUTH_FAILED.isError)
        assertTrue(VpnStatus.CERT_VERIFICATION_FAILED.isError)
        assertTrue(VpnStatus.SERVER_UNREACHABLE.isError)
    }
}
