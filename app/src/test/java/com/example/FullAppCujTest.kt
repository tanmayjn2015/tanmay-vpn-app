package com.example

import android.app.Application
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.CyberNetworkTools
import com.example.data.VpnServerCatalog
import com.example.firebase.UiState
import com.example.model.AppDesignTheme
import com.example.model.BillingCycle
import com.example.model.DnsAction
import com.example.model.SecurityPreset
import com.example.model.SubscriptionTier
import com.example.model.VpnConnectionState
import com.example.model.VpnProtocol
import com.example.ui.VpnViewModel
import com.example.ui.theme.TanmayVpnTheme
import com.example.vpn.VpnRuntimeController
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FullAppCujTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Before
  fun resetRuntimeState() {
    VpnRuntimeController.clearLogs()
    VpnRuntimeController.updateConnectionState(VpnConnectionState.DISCONNECTED, null)
  }

  private fun waitForCondition(timeoutMs: Long = 5000L, predicate: () -> Boolean) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (!predicate() && System.currentTimeMillis() < deadline) {
      ShadowLooper.idleMainLooper()
      composeTestRule.waitForIdle()
      Thread.sleep(20L)
    }
    assertTrue("Timed out waiting for state update", predicate())
  }

  @Test
  fun `full five tab user journey works end to end in standalone local mode`() {
    val app: Application = ApplicationProvider.getApplicationContext()
    val viewModel = VpnViewModel(app)
    var signedOutCalled = false

    VpnRuntimeController.recordDnsEvent(
      domain = "malware.testing.google.test",
      action = DnsAction.BLOCKED_MALWARE,
      resolverIp = "9.9.9.9"
    )

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        val snackbarHostState = remember { SnackbarHostState() }
        VpnWorkspaceContent(
          viewModel = viewModel,
          snackbarHostState = snackbarHostState,
          userDisplayName = "TANMAY VPN Local Guard",
          userEmail = "On-Device Encrypted Vault",
          isCloudEnabled = false,
          isCloudSynced = false,
          localModeBanner = "Running in Standalone Local Mode",
          cloudAuditsState = UiState.Success(emptyList()),
          cloudSpeedTestsState = UiState.Success(emptyList()),
          onRecordSpeedBenchmark = { _, _, _ -> },
          onDeleteCloudSpeedTest = {},
          onSaveCloudAudit = {},
          onDeleteCloudAudit = {},
          onSignOut = { signedOutCalled = true },
          autoConnectKey = "local_test"
        )
      }
    }
    composeTestRule.waitForIdle()

    // 1. Shield Tab: verify standalone banner, power orb, intercepted feed & preset toggles
    composeTestRule.onNodeWithTag("local_mode_notice_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("shield_dashboard_list")
      .performScrollToNode(hasTestTag("vpn_power_button"))
    composeTestRule.onNodeWithTag("vpn_power_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("shield_dashboard_list")
      .performScrollToNode(hasTestTag("preset_chip_stealth"))
    composeTestRule.onNodeWithTag("preset_chip_stealth").performClick()
    composeTestRule.waitForIdle()
    assertEquals(SecurityPreset.STEALTH_FORTRESS, viewModel.activePreset.value)

    // 2. Servers Tab: search, filter, favorite, and verify server list
    composeTestRule.onNodeWithTag("nav_tab_servers").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("server_search_input").performTextInput("Zurich")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("servers_list")
      .performScrollToNode(hasTestTag("server_card_ch-zrh-01"))
    composeTestRule.onNodeWithTag("server_card_ch-zrh-01").assertIsDisplayed()

    // Selecting an Ultra server on Free tier navigates to Plans tab cleanly
    composeTestRule.onNodeWithTag("server_card_ch-zrh-01").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("plans_list").assertIsDisplayed()

    // 3. Plans Tab: toggle Annual/Monthly billing cycles and inspect all tier cards
    composeTestRule.onNodeWithTag("billing_cycle_annual").performClick()
    waitForCondition { viewModel.settings.value.billingCycle == BillingCycle.ANNUAL }
    assertEquals(BillingCycle.ANNUAL, viewModel.settings.value.billingCycle)
    composeTestRule.onNodeWithTag("plans_list")
      .performScrollToNode(hasTestTag("plan_card_ultra"))
    composeTestRule.onNodeWithTag("plan_card_ultra").assertIsDisplayed()

    // 4. Security Tab: inspect domain threat, add starter pack, generate passphrase, filter logs
    composeTestRule.onNodeWithTag("nav_tab_security").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasTestTag("domain_inspector_input"))
    composeTestRule.onNodeWithTag("domain_inspector_input").performTextInput("eicar.org")
    composeTestRule.onNodeWithTag("inspect_domain_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasTestTag("add_telemetry_pack_btn"))
    composeTestRule.onNodeWithTag("add_telemetry_pack_btn").performClick()
    waitForCondition {
      viewModel.settings.value.customBlockedDomains.contains("doubleclick.net")
    }
    assertTrue(viewModel.settings.value.customBlockedDomains.contains("doubleclick.net"))

    val keyBefore = viewModel.generatedPassphrase.value
    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasTestTag("generate_key_button"))
    composeTestRule.onNodeWithTag("generate_key_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(viewModel.generatedPassphrase.value != keyBefore)

    // Verify Cloud Audit Log is hidden when isCloudEnabled = false
    assertTrue(
      composeTestRule.onAllNodesWithTag("save_cloud_audit_button")
        .fetchSemanticsNodes().isEmpty()
    )

    // 5. Apps & Settings Tab: verify local storage badge, hidden Sign Out, theme & MTU change
    composeTestRule.onNodeWithTag("nav_tab_apps").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Local Device Storage Mode").assertIsDisplayed()
    assertTrue(
      composeTestRule.onAllNodesWithTag("sign_out_button")
        .fetchSemanticsNodes().isEmpty()
    )
    composeTestRule.onNodeWithTag("split_tunnel_list")
      .performScrollToNode(hasTestTag("theme_option_obsidian_emerald"))
    composeTestRule.onNodeWithTag("theme_option_obsidian_emerald").performClick()
    waitForCondition {
      viewModel.settings.value.designTheme == AppDesignTheme.OBSIDIAN_EMERALD
    }
    assertEquals(AppDesignTheme.OBSIDIAN_EMERALD, viewModel.settings.value.designTheme)

    composeTestRule.onNodeWithTag("split_tunnel_list")
      .performScrollToNode(hasTestTag("mtu_chip_1280"))
    composeTestRule.onNodeWithTag("mtu_chip_1280").performClick()
    waitForCondition { viewModel.settings.value.mtuSize == 1280 }
    assertEquals(1280, viewModel.settings.value.mtuSize)
    assertFalse(signedOutCalled)
  }

  @Test
  fun `cloud enabled workspace displays cloud audit controls and sign out button`() {
    val app: Application = ApplicationProvider.getApplicationContext()
    val viewModel = VpnViewModel(app)
    var signOutTriggered = false
    var cloudAuditSaved = false

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        val snackbarHostState = remember { SnackbarHostState() }
        VpnWorkspaceContent(
          viewModel = viewModel,
          snackbarHostState = snackbarHostState,
          userDisplayName = "Tanmay Test",
          userEmail = "tanmay@example.com",
          isCloudEnabled = true,
          isCloudSynced = true,
          localModeBanner = null,
          cloudAuditsState = UiState.Success(emptyList()),
          cloudSpeedTestsState = UiState.Success(emptyList()),
          onRecordSpeedBenchmark = { _, _, _ -> },
          onDeleteCloudSpeedTest = {},
          onSaveCloudAudit = { cloudAuditSaved = true },
          onDeleteCloudAudit = {},
          onSignOut = { signOutTriggered = true },
          autoConnectKey = "cloud_uid"
        )
      }
    }
    composeTestRule.waitForIdle()

    // No local mode notice in cloud mode
    assertTrue(
      composeTestRule.onAllNodesWithTag("local_mode_notice_banner")
        .fetchSemanticsNodes().isEmpty()
    )

    // Security tab shows Cloud Security Audit save button
    composeTestRule.onNodeWithTag("nav_tab_security").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasTestTag("save_cloud_audit_button"))
    composeTestRule.onNodeWithTag("save_cloud_audit_button").performClick()
    assertTrue(cloudAuditSaved)

    // Apps tab shows Firestore Cloud Synced + Sign Out button
    composeTestRule.onNodeWithTag("nav_tab_apps").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Firestore Cloud Synced").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sign_out_button").performClick()
    assertTrue(signOutTriggered)
  }

  @Test
  fun `vpn runtime controller enforces rolling log cap telemetry history and error clearing`() {
    VpnRuntimeController.resetSessionTelemetry(activeDnsIp = "9.9.9.9")
    assertEquals("9.9.9.9", VpnRuntimeController.telemetry.value.activeDnsIp)
    assertTrue(VpnRuntimeController.telemetry.value.connectedSinceMs > 0L)

    VpnRuntimeController.updateTrafficTelemetry(1200f, 300f, 1024L, 512L)
    VpnRuntimeController.updateTrafficTelemetry(2400f, 600f, 4096L, 1024L)
    val t = VpnRuntimeController.telemetry.value
    assertEquals(20, t.speedHistoryRx.size)
    assertEquals(20, t.speedHistoryTx.size)
    assertEquals(2400f, t.speedHistoryRx.last())
    assertEquals(600f, t.speedHistoryTx.last())

    repeat(135) { index ->
      val action = if (index % 2 == 0) DnsAction.BLOCKED_TRACKER else DnsAction.ALLOWED
      VpnRuntimeController.recordDnsEvent("host$index.example.com", action, "9.9.9.9")
    }
    assertEquals(120, VpnRuntimeController.dnsLogs.value.size)
    assertEquals(135, VpnRuntimeController.telemetry.value.dnsQueriesCount)
    assertEquals(68, VpnRuntimeController.telemetry.value.threatsBlockedCount)

    VpnRuntimeController.clearLogs()
    assertTrue(VpnRuntimeController.dnsLogs.value.isEmpty())

    VpnRuntimeController.updateConnectionState(VpnConnectionState.ERROR, "Simulated fault")
    assertEquals("Simulated fault", VpnRuntimeController.lastError.value)

    VpnRuntimeController.updateConnectionState(VpnConnectionState.DISCONNECTED, null)
    assertEquals(0f, VpnRuntimeController.telemetry.value.downloadSpeedKbps)
    assertEquals(0L, VpnRuntimeController.telemetry.value.connectedSinceMs)
  }

  @Test
  fun `subscription tier gating and cyber network input validation behave safely`() {
    val app: Application = ApplicationProvider.getApplicationContext()
    val viewModel = VpnViewModel(app)

    viewModel.setSubscriptionTier(SubscriptionTier.FREE, silent = true)
    assertFalse(viewModel.setProtocol(VpnProtocol.WIREGUARD))
    assertFalse(viewModel.setKillSwitch(true))

    val ultraNode = VpnServerCatalog.defaultNodes.first { it.requiredTier == SubscriptionTier.ULTRA }
    assertFalse(viewModel.selectServer(ultraNode, autoReconnect = false))

    viewModel.setSubscriptionTier(SubscriptionTier.ULTRA, silent = true)
    waitForCondition { viewModel.settings.value.subscriptionTier == SubscriptionTier.ULTRA }
    assertTrue(viewModel.setProtocol(VpnProtocol.WIREGUARD))
    assertTrue(viewModel.setKillSwitch(true))
    assertTrue(viewModel.selectServer(ultraNode, autoReconnect = false))

    runBlocking {
      assertTrue(CyberNetworkTools.scanHostPorts("   ").isFailure)
      assertTrue(CyberNetworkTools.inspectTlsCertificate("   ").isFailure)
      assertTrue(CyberNetworkTools.runHostStabilityProbe("   ").isFailure)
    }
  }
}
