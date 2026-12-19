package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.VpnServerCatalog
import com.example.model.AppDesignTheme
import com.example.model.NetworkSecurityAudit
import com.example.model.SecurityPreset
import com.example.model.VpnConnectionState
import com.example.model.VpnSettingsState
import com.example.model.VpnTelemetry
import com.example.ui.screens.ShieldDashboardScreen
import com.example.ui.theme.TanmayVpnTheme
import com.example.vpn.TanmayVpnService
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClashAndServiceSafetyTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `computeSafeTunnelMtu clamps ipv6 to RFC 8200 minimum 1280 and ipv4 within safe bounds`() {
    assertEquals(1280, TanmayVpnService.computeSafeTunnelMtu(1200, ipv6Enabled = true))
    assertEquals(1280, TanmayVpnService.computeSafeTunnelMtu(400, ipv6Enabled = true))
    assertEquals(1420, TanmayVpnService.computeSafeTunnelMtu(1420, ipv6Enabled = true))
    assertEquals(1500, TanmayVpnService.computeSafeTunnelMtu(1800, ipv6Enabled = true))

    assertEquals(1200, TanmayVpnService.computeSafeTunnelMtu(1200, ipv6Enabled = false))
    assertEquals(576, TanmayVpnService.computeSafeTunnelMtu(300, ipv6Enabled = false))
    assertEquals(1500, TanmayVpnService.computeSafeTunnelMtu(2000, ipv6Enabled = false))
  }

  @Test
  fun `shield dashboard displays simultaneous vpn slot and private dns clash with all three resolution controls`() {
    var vpnSettingsClicked = false
    var privateDnsClicked = false
    var autoFixClicked = false

    val dualClashAudit = NetworkSecurityAudit(
      transportLabel = "Wi-Fi + VPN Tunnel",
      isWifiConnected = true,
      isInternetValidated = true,
      isVpnTransportActive = true,
      hasCaptivePortal = false,
      isMetered = false,
      underlyingDnsLabel = "9.9.9.9",
      interfaceName = "wlan0",
      securityScore = 52,
      activeProtectionsCount = 5,
      totalProtectionsCount = 10,
      statusMessage = "VPN Slot & Private DNS Clash Detected",
      recommendations = listOf(
        "Disconnect conflicting VPN.",
        "Set Private DNS to Automatic or Off."
      ),
      isPrivateDnsActive = true,
      privateDnsServer = "dns.adguard-dns.com",
      hasConflictingVpn = true,
      hasPrivateDnsConflict = true
    )

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        ShieldDashboardScreen(
          connectionState = VpnConnectionState.DISCONNECTED,
          selectedServer = VpnServerCatalog.defaultNodes.first(),
          servers = VpnServerCatalog.defaultNodes,
          settings = VpnSettingsState(),
          telemetry = VpnTelemetry(),
          networkAudit = dualClashAudit,
          publicIpReport = null,
          isCheckingIp = false,
          activePreset = SecurityPreset.BALANCED,
          lastError = null,
          onToggleConnect = {},
          onOpenServers = {},
          onOpenSecurity = {},
          onQuickestServer = {},
          onSelectFavoriteServer = {},
          onApplyPreset = {},
          onCheckPublicIp = {},
          onToggleMalwareShield = {},
          onToggleAdTracker = {},
          onToggleDohDns = {},
          onToggleCryptoGuard = {},
          onToggleKillSwitch = {},
          onCycleTheme = {},
          onOpenPlans = {},
          onRepairWifi = { autoFixClicked = true },
          onOpenSystemVpnSettings = { vpnSettingsClicked = true },
          onOpenPrivateDnsSettings = { privateDnsClicked = true }
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("shield_dashboard_list")
      .performScrollToNode(hasTestTag("vpn_clash_banner"))
    composeTestRule.onNodeWithTag("vpn_clash_banner").assertIsDisplayed()
    composeTestRule.onNodeWithText("VPN Slot & Private DNS Clash").assertIsDisplayed()
    composeTestRule.onNodeWithText(
      "Private DNS (dns.adguard-dns.com) is active and can bypass local port-53 firewall filtering."
    ).assertIsDisplayed()

    composeTestRule.onNodeWithTag("clash_vpn_settings_button").performClick()
    composeTestRule.onNodeWithTag("clash_private_dns_button").performClick()
    composeTestRule.onNodeWithTag("clash_auto_fix_button").performClick()

    assertTrue(vpnSettingsClicked)
    assertTrue(privateDnsClicked)
    assertTrue(autoFixClicked)
  }

  @Test
  fun `github actions build workflow uses resilient api 36_1 sdk setup and keystore verification`() {
    val candidates = listOf(
      File("../.github/workflows/build-apk.yml"),
      File(".github/workflows/build-apk.yml")
    )
    val workflowFile = candidates.firstOrNull { it.exists() }
      ?: error("build-apk.yml workflow not found")
    val content = workflowFile.readText()

    assertFalse(
      "Workflow must not rely on fragile setup-android@v3 action",
      content.contains("android-actions/setup-android@v3")
    )
    assertTrue(content.contains("platforms;android-36.1"))
    assertTrue(content.contains("chmod +x gradlew"))
    assertTrue(content.contains("keytool -list"))
    assertTrue(content.contains(":app:assembleDebug"))
    assertTrue(content.contains(":app:testDebugUnitTest"))
    assertTrue(
      "APK build must run before unit tests so artifacts are never blocked by CI test timeouts",
      content.indexOf(":app:assembleDebug") < content.indexOf(":app:testDebugUnitTest")
    )
  }
}
