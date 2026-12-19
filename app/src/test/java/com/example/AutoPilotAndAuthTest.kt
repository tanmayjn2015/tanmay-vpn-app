package com.example

import android.app.Application
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.auth.DeviceAdminSecurity
import com.example.automation.AutoPilotProfile
import com.example.automation.AutoPilotSettings
import com.example.automation.VpnAutoPilotEngine
import com.example.data.VpnServerCatalog
import com.example.firebase.UiState
import com.example.model.AppDesignTheme
import com.example.model.DnsResolverOption
import com.example.model.NetworkSecurityAudit
import com.example.model.VpnProtocol
import com.example.model.VpnSettingsState
import com.example.ui.VpnViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.TanmayVpnTheme
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AutoPilotAndAuthTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `autopilot engine hardens public wifi and fails over overloaded server`() {
    val servers = listOf(
      VpnServerCatalog.defaultNodes[0].copy(loadPercent = 91, latencyMs = 260),
      VpnServerCatalog.defaultNodes[1].copy(loadPercent = 14, latencyMs = 22, isGaming = true)
    )
    val weakVpnSettings = VpnSettingsState(
      selectedServerId = servers[0].id,
      protocol = VpnProtocol.OPENVPN_UDP,
      dnsResolver = DnsResolverOption.OPENDNS,
      malwareShieldEnabled = false,
      phishingGuardEnabled = false,
      dohEncryptedDnsEnabled = false,
      killSwitchEnabled = false
    )
    val audit = NetworkSecurityAudit(
      transportLabel = "Wi-Fi",
      isWifiConnected = true,
      isInternetValidated = true,
      isVpnTransportActive = false,
      hasCaptivePortal = true,
      isMetered = false,
      underlyingDnsLabel = "ISP DNS",
      interfaceName = "wlan0",
      securityScore = 40,
      activeProtectionsCount = 3,
      totalProtectionsCount = 10,
      statusMessage = "Unsecured public Wi-Fi",
      recommendations = emptyList()
    )
    val autoSettings = VpnAutoPilotEngine.settingsForProfile(AutoPilotProfile.PUBLIC_WIFI_FORTRESS)
    val decision = VpnAutoPilotEngine.evaluate(
      autoSettings = autoSettings,
      vpnSettings = weakVpnSettings,
      currentServer = servers[0],
      servers = servers,
      audit = audit,
      dnsLatencies = mapOf(
        DnsResolverOption.OPENDNS to 85,
        DnsResolverOption.CLOUDFLARE to 12,
        DnsResolverOption.QUAD9 to 28
      )
    )

    assertTrue(decision.hardenSecurityShields)
    assertEquals(VpnProtocol.WIREGUARD, decision.recommendedProtocol)
    assertEquals(servers[1].id, decision.recommendedServer?.id)
    assertEquals(DnsResolverOption.CLOUDFLARE, decision.recommendedDns)
    assertTrue(decision.triggerTunnelReload)
    assertTrue(decision.actionReasons.size >= 3)
  }

  @Test
  fun `autopilot disabled preserves manual controls`() {
    val current = VpnServerCatalog.defaultNodes.first().copy(loadPercent = 95, latencyMs = 300)
    val decision = VpnAutoPilotEngine.evaluate(
      autoSettings = AutoPilotSettings(enabled = false),
      vpnSettings = VpnSettingsState(),
      currentServer = current,
      servers = VpnServerCatalog.defaultNodes,
      audit = NetworkSecurityAudit(
        transportLabel = "Wi-Fi",
        isWifiConnected = true,
        isInternetValidated = true,
        isVpnTransportActive = false,
        hasCaptivePortal = false,
        isMetered = false,
        underlyingDnsLabel = "192.168.1.1",
        interfaceName = "wlan0",
        securityScore = 50,
        activeProtectionsCount = 5,
        totalProtectionsCount = 10,
        statusMessage = "Manual",
        recommendations = emptyList()
      ),
      dnsLatencies = mapOf(DnsResolverOption.CLOUDFLARE to 10)
    )

    assertFalse(decision.hardenSecurityShields)
    assertEquals(null, decision.recommendedServer)
    assertEquals(null, decision.recommendedProtocol)
    assertTrue(decision.actionReasons.isEmpty())
  }

  @Test
  fun `firebase resources and google credential auth screen initialize cleanly`() {
    val context: Application = ApplicationProvider.getApplicationContext()
    val dbId = context.getString(R.string.firestore_database_id)
    assertTrue(dbId.isNotBlank())

    val webClientIdRes = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (webClientIdRes != 0) {
      val app = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(context)
      assertNotNull(app)
      assertTrue(context.getString(webClientIdRes).endsWith(".apps.googleusercontent.com"))
    }

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        AuthScreen(onAuthSuccess = {})
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Firebase Google Account Login").assertIsDisplayed()
    composeTestRule.onNodeWithTag("google_sign_in_button")
      .performScrollTo()
      .assertIsDisplayed()
    assumeTrue(
      "Skipping enabled button check when google-services.json is absent in CI",
      webClientIdRes != 0
    )
    composeTestRule.waitUntil(timeoutMillis = 4_000L) {
      runCatching {
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsEnabled()
        true
      }.getOrDefault(false)
    }
  }

  @Test
  fun `admin email authorization strictly validates tanmayjn2015 and firebase sign in`() {
    assertTrue(DeviceAdminSecurity.isAuthorizedAdminEmail("tanmayjn2015@gmail.com", isFirebaseSignedIn = true))
    assertTrue(DeviceAdminSecurity.isAuthorizedAdminEmail(" TANMAYJN2015@GMAIL.COM ", isFirebaseSignedIn = true))
    assertFalse(DeviceAdminSecurity.isAuthorizedAdminEmail("tanmayjn2015@gmail.com", isFirebaseSignedIn = false))
    assertFalse(DeviceAdminSecurity.isAuthorizedAdminEmail("other@gmail.com", isFirebaseSignedIn = true))
    assertFalse(DeviceAdminSecurity.isAuthorizedAdminEmail("", isFirebaseSignedIn = true))
  }

  @Test
  fun `dashboard renders autopilot card and runs smart auto optimize sweep`() {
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
          autoConnectKey = "autopilot_test"
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("shield_dashboard_list")
      .performScrollToNode(hasAnyDescendant(hasTestTag("autopilot_run_now_button")))
    composeTestRule.onNodeWithTag("shield_dashboard_list")
      .performTouchInput { swipeUp(startY = centerY, endY = top + (height * 0.15f)) }
    composeTestRule.onNodeWithTag("autopilot_profile_gaming_turbo")
      .assertIsDisplayed()
      .performClick()
    composeTestRule.waitUntil(timeoutMillis = 8_000L) {
      viewModel.autoPilotState.value.settings.profile == AutoPilotProfile.GAMING_TURBO &&
        viewModel.autoPilotState.value.recentEvents.any { it.actionTag == "PROFILE" }
    }

    composeTestRule.waitUntil(timeoutMillis = 8_000L) {
      !viewModel.autoPilotState.value.isSweeping
    }

    if (viewModel.autoPilotState.value.totalAutomatedActions < 1) {
      composeTestRule.onNodeWithTag("autopilot_run_now_button")
        .assertIsDisplayed()
        .performClick()
    }
    composeTestRule.waitUntil(timeoutMillis = 8_000L) {
      viewModel.autoPilotState.value.totalAutomatedActions >= 1 &&
        viewModel.autoPilotState.value.recentEvents.isNotEmpty()
    }
    assertEquals(AutoPilotProfile.GAMING_TURBO, viewModel.autoPilotState.value.settings.profile)
  }
}
