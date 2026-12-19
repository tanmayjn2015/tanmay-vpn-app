package com.example

import android.app.Application
import android.content.Context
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
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.CyberNetworkTools
import com.example.data.VpnPreferencesRepository
import com.example.data.VpnServerCatalog
import com.example.firebase.UiState
import com.example.model.AppDesignTheme
import com.example.model.DnsAction
import com.example.model.SecurityPreset
import com.example.model.SubscriptionTier
import com.example.model.VpnConnectionState
import com.example.model.VpnProtocol
import com.example.ui.VpnViewModel
import com.example.ui.theme.TanmayVpnTheme
import com.example.vpn.VpnRuntimeController
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowBuild
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FullAppCujTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Before
  fun resetRuntimeState() = runBlocking {
    ShadowBuild.reset()
    val context: Context = ApplicationProvider.getApplicationContext()
    VpnPreferencesRepository(context).resetAllToDefaults()
    VpnRuntimeController.clearLogs()
    VpnRuntimeController.updateConnectionState(VpnConnectionState.DISCONNECTED, null)
  }

  @After
  fun cleanupDeviceShadows() {
    ShadowBuild.reset()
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
  fun `full five tab user journey works end to end including device locked admin console`() {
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

    // 1. Shield Tab: verify standalone banner, power orb & preset toggles
    composeTestRule.onNodeWithTag("local_mode_notice_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("shield_dashboard_list")
      .performScrollToNode(hasTestTag("vpn_power_button"))
    composeTestRule.onNodeWithTag("vpn_power_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("shield_dashboard_list")
      .performScrollToNode(hasTestTag("preset_chip_stealth"))
    composeTestRule.onNodeWithTag("preset_chip_stealth").performClick()
    composeTestRule.waitForIdle()
    assertEquals(SecurityPreset.STEALTH_FORTRESS, viewModel.activePreset.value)

    // 2. Servers Tab: search, select Zurich Ultra relay 100% free & return to Shield
    composeTestRule.onNodeWithTag("nav_tab_servers").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("server_search_input").performTextInput("Zurich")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("servers_list")
      .performScrollToNode(hasTestTag("server_card_ch-zrh-01"))
    composeTestRule.onNodeWithTag("server_card_ch-zrh-01").assertIsDisplayed()
    composeTestRule.onNodeWithTag("server_card_ch-zrh-01").performClick()
    waitForCondition { viewModel.settings.value.selectedServerId == "ch-zrh-01" }
    composeTestRule.onNodeWithTag("shield_dashboard_list").assertIsDisplayed()

    // 3. Security Tab: domain inspector, blocklist starter pack, key generator & CIDR preset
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

    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasTestTag("subnet_preset_10_8_0_0_24"))
    composeTestRule.onNodeWithTag("subnet_preset_10_8_0_0_24").performClick()
    assertEquals("10.8.0.1", viewModel.subnetReport.value?.firstUsableHost)

    // Verify Cloud Audit Log is hidden when isCloudEnabled = false
    assertTrue(
      composeTestRule.onAllNodesWithTag("save_cloud_audit_button")
        .fetchSemanticsNodes().isEmpty()
    )

    // 4. Apps & Settings Tab: verify local storage badge, hidden Sign Out, theme & MTU change
    composeTestRule.onNodeWithTag("nav_tab_apps").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Local Device Storage Mode").assertIsDisplayed()
    composeTestRule.onNodeWithTag("local_mode_google_login_note").assertIsDisplayed()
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

    // 5. Admin Tab is completely hidden for regular/local users
    composeTestRule.onNodeWithTag("nav_tab_shield").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_tab_servers").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_tab_security").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_tab_apps").assertIsDisplayed()
    assertTrue(
      composeTestRule.onAllNodesWithTag("nav_tab_admin")
        .fetchSemanticsNodes().isEmpty()
    )
    assertTrue(
      composeTestRule.onAllNodesWithTag("nav_rail_admin")
        .fetchSemanticsNodes().isEmpty()
    )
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

    // Apps tab shows Firebase Google Synced + Sign Out button
    composeTestRule.onNodeWithTag("nav_tab_apps").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Firebase Google Synced").assertIsDisplayed()

    // Admin tab is strictly hidden for non-admin Google accounts; user signs out from Apps tab
    assertTrue(
      composeTestRule.onAllNodesWithTag("nav_tab_admin")
        .fetchSemanticsNodes().isEmpty()
    )
    assertTrue(
      composeTestRule.onAllNodesWithTag("nav_rail_admin")
        .fetchSemanticsNodes().isEmpty()
    )
    composeTestRule.onNodeWithTag("sign_out_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(signOutTriggered)
  }

  @Test
  fun `authorized admin tanmayjn2015 gmail account unlocks admin panel on this device only`() {
    val app: Application = ApplicationProvider.getApplicationContext()
    val viewModel = VpnViewModel(app)

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        val snackbarHostState = remember { SnackbarHostState() }
        VpnWorkspaceContent(
          viewModel = viewModel,
          snackbarHostState = snackbarHostState,
          userDisplayName = "Tanmay Owner",
          userEmail = "tanmayjn2015@gmail.com",
          isCloudEnabled = true,
          isCloudSynced = true,
          localModeBanner = null,
          cloudAuditsState = UiState.Success(emptyList()),
          cloudSpeedTestsState = UiState.Success(emptyList()),
          onRecordSpeedBenchmark = { _, _, _ -> },
          onDeleteCloudSpeedTest = {},
          onSaveCloudAudit = {},
          onDeleteCloudAudit = {},
          onSignOut = {},
          autoConnectKey = "admin_uid"
        )
      }
    }
    composeTestRule.waitForIdle()

    // Dashboard shows owner Google account badge and 1-Tap Specialty Quick-Hop
    composeTestRule.onNodeWithTag("dashboard_google_account_label").assertIsDisplayed()
    composeTestRule.onNodeWithTag("shield_dashboard_list")
      .performScrollToNode(hasTestTag("quick_mode_DOUBLE_HOP"))
    composeTestRule.onNodeWithTag("quick_mode_DOUBLE_HOP").performClick()
    waitForCondition { viewModel.selectedServer.value.isDoubleHop }

    // Apps tab shows ADMIN OWNER badge
    composeTestRule.onNodeWithTag("nav_tab_apps").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_admin_owner_badge").assertIsDisplayed()

    // Security tab: test new URL Phishing Safety Analyzer & Hash Digest Studio
    composeTestRule.onNodeWithTag("nav_tab_security").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasTestTag("inspect_url_safety_button"))
    composeTestRule.onNodeWithTag("inspect_url_safety_button").performClick()
    waitForCondition { viewModel.urlSafetyReport.value?.isSafe == true }
    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasTestTag("url_safety_result_card"))
    composeTestRule.onNodeWithTag("url_safety_result_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasTestTag("compute_hash_button"))
    composeTestRule.onNodeWithTag("compute_hash_button").performClick()
    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasTestTag("hash_studio_result_card"))
    composeTestRule.onNodeWithTag("hash_studio_result_card").assertIsDisplayed()

    // Admin Tab: First-run claim on this device -> JSON backup -> broadcast -> lock -> wrong PIN -> login -> foreign device lock
    composeTestRule.onNodeWithTag("nav_tab_admin").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_panel_list")
      .performScrollToNode(hasTestTag("admin_first_run_setup_card"))
    composeTestRule.onNodeWithTag("admin_first_run_setup_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_panel_list")
      .performScrollToNode(hasTestTag("admin_setup_pin_input"))
    composeTestRule.onNodeWithTag("admin_setup_pin_input").performTextInput("8524")
    composeTestRule.onNodeWithTag("admin_panel_list")
      .performScrollToNode(hasTestTag("admin_setup_confirm_pin_input"))
    composeTestRule.onNodeWithTag("admin_setup_confirm_pin_input").performTextInput("8524")
    composeTestRule.onNodeWithTag("admin_panel_list")
      .performScrollToNode(hasTestTag("admin_claim_device_btn"))
    composeTestRule.onNodeWithTag("admin_claim_device_btn").performClick()
    waitForCondition {
      viewModel.settings.value.adminRegistered && viewModel.isAdminSessionUnlocked.value
    }

    composeTestRule.onNodeWithTag("admin_panel_list")
      .performScrollToNode(hasTestTag("admin_export_json_backup_btn"))
    composeTestRule.onNodeWithTag("admin_export_json_backup_btn").performClick()

    composeTestRule.onNodeWithTag("admin_panel_list")
      .performScrollToNode(hasTestTag("admin_banner_input"))
    composeTestRule.onNodeWithTag("admin_banner_input").performTextInput("Zero-Log Guard Online")
    composeTestRule.onNodeWithTag("admin_panel_list")
      .performScrollToNode(hasTestTag("save_admin_banner_btn"))
    composeTestRule.onNodeWithTag("save_admin_banner_btn").performClick()
    waitForCondition {
      viewModel.settings.value.adminNoticeBanner == "Zero-Log Guard Online"
    }

    composeTestRule.onNodeWithTag("nav_tab_shield").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("shield_dashboard_list")
      .performScrollToNode(hasTestTag("admin_broadcast_banner"))
    composeTestRule.onNodeWithTag("admin_broadcast_banner").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_tab_admin").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_panel_list")
      .performScrollToNode(hasTestTag("lock_admin_now_btn"))
    composeTestRule.onNodeWithTag("lock_admin_now_btn").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_login_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("admin_panel_list")
      .performScrollToNode(hasTestTag("admin_unlock_pin_input"))
    composeTestRule.onNodeWithTag("admin_unlock_pin_input").performTextInput("9999")
    composeTestRule.onNodeWithTag("admin_unlock_button").performClick()
    composeTestRule.waitForIdle()
    assertFalse(viewModel.isAdminSessionUnlocked.value)

    composeTestRule.onNodeWithTag("admin_unlock_pin_input").performTextReplacement("8524")
    composeTestRule.onNodeWithTag("admin_unlock_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(viewModel.isAdminSessionUnlocked.value)

    ShadowBuild.setModel("FOREIGN-UNAUTHORIZED-DEVICE")
    viewModel.refreshCurrentDeviceInfo()
    composeTestRule.waitForIdle()
    assertFalse(viewModel.isAdminSessionUnlocked.value)
    composeTestRule.onNodeWithTag("admin_panel_list")
      .performScrollToNode(hasTestTag("admin_unauthorized_device_card"))
    composeTestRule.onNodeWithTag("admin_unauthorized_device_card").assertIsDisplayed()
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
  fun `all protocols servers and kill switch are free and cyber validation behaves safely`() {
    val app: Application = ApplicationProvider.getApplicationContext()
    val viewModel = VpnViewModel(app)

    viewModel.setSubscriptionTier(SubscriptionTier.FREE, silent = true)
    assertTrue(viewModel.setProtocol(VpnProtocol.WIREGUARD))
    assertTrue(viewModel.setKillSwitch(true))

    val doubleHopNode = VpnServerCatalog.defaultNodes.first { it.isDoubleHop }
    assertTrue(viewModel.selectServer(doubleHopNode, autoReconnect = false))
    waitForCondition { viewModel.settings.value.selectedServerId == doubleHopNode.id }

    runBlocking {
      assertTrue(CyberNetworkTools.scanHostPorts("   ").isFailure)
      assertTrue(CyberNetworkTools.inspectTlsCertificate("   ").isFailure)
      assertTrue(CyberNetworkTools.runHostStabilityProbe("   ").isFailure)
    }
  }
}
