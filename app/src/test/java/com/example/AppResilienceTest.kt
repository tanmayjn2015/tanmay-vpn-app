package com.example

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.billing.PlayBillingManager
import com.example.data.VpnPreferencesRepository
import com.example.data.VpnServerCatalog
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AppDesignTheme
import com.example.model.BillingCycle
import com.example.model.LanGatewayInfo
import com.example.model.NetworkSecurityAudit
import com.example.model.SecurityPreset
import com.example.model.ServerFeatureFilter
import com.example.model.ServerRegion
import com.example.model.ServerSortMode
import com.example.model.SubscriptionTier
import com.example.model.VpnConnectionState
import com.example.model.VpnSettingsState
import com.example.model.VpnTelemetry
import com.example.ui.VpnViewModel
import com.example.ui.components.CyberToolkitSection
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.ShieldDashboardScreen
import com.example.ui.theme.TanmayVpnTheme
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppResilienceTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `preferences repository recovers gracefully from corrupted datastore file and clamps mtu`() =
    runBlocking {
      val context: Context = ApplicationProvider.getApplicationContext()
      val datastoreDir = File(context.filesDir, "datastore")
      datastoreDir.mkdirs()
      val prefsFile = File(datastoreDir, "tanmay_vpn_prefs.preferences_pb")
      prefsFile.writeBytes(byteArrayOf(0x01, 0x7F, -1, 0x55, 0x00, 0x3A, -42))

      val repo = VpnPreferencesRepository(context)
      val recovered = repo.settingsFlow.first()
      assertEquals("in-mum-01", recovered.selectedServerId)
      assertTrue(recovered.mtuSize in 576..1500)

      repo.setMtuSize(200)
      assertEquals(576, repo.settingsFlow.first().mtuSize)

      repo.setMtuSize(9000)
      assertEquals(1500, repo.settingsFlow.first().mtuSize)
    }

  @Test
  fun `play billing manager handles absent play store service without crashing`() {
    val context: Context = ApplicationProvider.getApplicationContext()
    val notices = mutableListOf<String>()
    val manager = PlayBillingManager(
      context = context,
      onEntitledTierChanged = {},
      onBillingNotice = { notices.add(it) }
    )

    manager.startConnection()
    manager.refreshPurchases()

    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    manager.launchSubscriptionPurchase(activity, SubscriptionTier.FREE, BillingCycle.MONTHLY)
    manager.launchSubscriptionPurchase(activity, SubscriptionTier.PRO, BillingCycle.ANNUAL)
    manager.endConnection()

    assertTrue(notices.isNotEmpty())
  }

  @Test
  fun `vpn viewmodel initializes and executes core and toolkit actions safely under robolectric`() {
    val app: Application = ApplicationProvider.getApplicationContext()
    val viewModel = VpnViewModel(app)

    viewModel.prepareVpnIntent()
    viewModel.applySecurityPreset(SecurityPreset.BALANCED)
    viewModel.setMtuSize(1360)
    val initialKey = viewModel.generatedPassphrase.value
    viewModel.generatePassphrase(32, false)
    assertEquals(32, viewModel.generatedPassphrase.value.length)
    assertNotEquals(initialKey, viewModel.generatedPassphrase.value)

    viewModel.updateSelectedFeatureFilter(ServerFeatureFilter.DOUBLE_HOP)
    assertEquals(ServerFeatureFilter.DOUBLE_HOP, viewModel.selectedFeatureFilter.value)

    viewModel.selectRandomServer()
    viewModel.addStarterBlocklistPack(listOf("telemetry.example.com"), "Test Pack")
    viewModel.clearAllBypassedApps()

    val report = viewModel.buildShareableSecurityReport()
    assertTrue(report.contains("TANMAY VPN"))

    viewModel.disconnectVpn()
    viewModel.clearUiNotice()
    assertNotNull(viewModel.networkAudit.value)
  }

  @Test
  fun `firestore error handler formats payload safely even when auth is uninitialized`() {
    val payload = handleFirestoreError(
      exception = IllegalStateException("Simulated offline permission failure"),
      operationType = OperationType.GET,
      path = "users/test-uid/config/vpn"
    )
    val json = org.json.JSONObject(payload)
    assertEquals("Simulated offline permission failure", json.getString("error"))
    assertEquals("users/test-uid/config/vpn", json.getString("path"))
    assertEquals("get", json.getString("operationType"))
  }

  @Test
  fun `auth screen renders gracefully without crashing when credential manager is checked`() {
    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        AuthScreen(onAuthSuccess = {})
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("TANMAY VPN").assertIsDisplayed()
    composeTestRule.onNodeWithTag("google_sign_in_button")
      .performScrollTo()
      .assertIsDisplayed()
  }

  @Test
  fun `cyber toolkit section renders all diagnostic cards and triggers callbacks`() {
    var lanRefreshed = false
    var scannedHost = ""
    var tlsHost = ""
    var probedHost = ""
    var regenerated = false

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          CyberToolkitSection(
            lanGatewayInfo = LanGatewayInfo(
              interfaceName = "wlan0",
              localAddresses = listOf("192.168.1.45/24"),
              gatewayAddress = "192.168.1.1",
              dnsServers = listOf("192.168.1.1"),
              domains = "lan"
            ),
            portScanReport = null,
            isScanningPorts = false,
            tlsCertReport = null,
            isInspectingTls = false,
            hostStabilityReport = null,
            isProbingStability = false,
            generatedPassphrase = "Abc123!@#SecureKeyTest01",
            onRefreshLanGateway = { lanRefreshed = true },
            onScanHostPorts = { scannedHost = it },
            onInspectTlsCertificate = { tlsHost = it },
            onRunHostStabilityProbe = { probedHost = it },
            onGeneratePassphrase = { _, _ -> regenerated = true }
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("refresh_lan_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("inspect_tls_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("scan_ports_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("probe_stability_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("generate_key_button").performScrollTo().performClick()

    assertTrue(lanRefreshed)
    assertEquals("cloudflare.com", tlsHost)
    assertEquals("1.1.1.1", scannedHost)
    assertEquals("1.1.1.1", probedHost)
    assertTrue(regenerated)
  }

  @Test
  fun `shield dashboard displays local mode notice and triggers privacy hop`() {
    var privacyHopClicked = false
    val server = VpnServerCatalog.defaultNodes.first()
    val audit = NetworkSecurityAudit(
      transportLabel = "Wi-Fi",
      isWifiConnected = true,
      isInternetValidated = true,
      isVpnTransportActive = false,
      hasCaptivePortal = false,
      isMetered = false,
      underlyingDnsLabel = "1.1.1.1",
      interfaceName = "wlan0",
      securityScore = 78,
      activeProtectionsCount = 7,
      totalProtectionsCount = 10,
      statusMessage = "Protected locally",
      recommendations = listOf("Connect tunnel for full encryption")
    )

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        ShieldDashboardScreen(
          connectionState = VpnConnectionState.DISCONNECTED,
          selectedServer = server,
          servers = VpnServerCatalog.defaultNodes,
          settings = VpnSettingsState(),
          telemetry = VpnTelemetry(),
          networkAudit = audit,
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
          onRepairWifi = {},
          onOpenSystemVpnSettings = {},
          localModeBanner = "Standalone Device Mode active (local persistence enabled).",
          onRandomPrivacyHop = { privacyHopClicked = true }
        )
      }
    }

    composeTestRule.onNodeWithTag("local_mode_notice_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("shield_dashboard_list")
      .performScrollToNode(hasTestTag("privacy_hop_button"))
    composeTestRule.onNodeWithTag("privacy_hop_button").performClick()
    assertTrue(privacyHopClicked)
  }

  @Test
  fun `servers screen supports specialty feature filters and privacy hop`() {
    var selectedFilter = ServerFeatureFilter.ALL
    var hopTriggered = false

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        ServersScreen(
          servers = VpnServerCatalog.defaultNodes,
          selectedServerId = VpnServerCatalog.defaultNodes.first().id,
          currentTier = SubscriptionTier.ULTRA,
          favoriteIds = emptySet(),
          searchQuery = "",
          selectedRegion = ServerRegion.ALL,
          sortMode = ServerSortMode.RECOMMENDED,
          isPinging = false,
          onSearchChange = {},
          onRegionSelected = {},
          onSortModeSelected = {},
          onPingAll = {},
          onSelectServer = {},
          onToggleFavorite = {},
          onQuickestServer = {},
          selectedFeatureFilter = selectedFilter,
          onFeatureFilterSelected = { selectedFilter = it },
          onRandomPrivacyHop = { hopTriggered = true }
        )
      }
    }

    composeTestRule.onNodeWithTag("feature_filter_DOUBLE_HOP").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("servers_privacy_hop_card").performClick()

    assertEquals(ServerFeatureFilter.DOUBLE_HOP, selectedFilter)
    assertTrue(hopTriggered)
  }
}
