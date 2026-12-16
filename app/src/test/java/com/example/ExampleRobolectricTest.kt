package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.billing.PlayBillingUiState
import com.example.data.VpnServerCatalog
import com.example.firebase.UiState
import com.example.model.AppDesignTheme
import com.example.model.BillingCycle
import com.example.model.DnsAction
import com.example.model.DnsLogEntry
import com.example.model.DnsResolverOption
import com.example.model.InstalledAppInfo
import com.example.model.NetworkSecurityAudit
import com.example.model.SecurityPreset
import com.example.model.ServerRegion
import com.example.model.ServerSortMode
import com.example.model.SubscriptionTier
import com.example.model.VpnConnectionState
import com.example.model.VpnServerNode
import com.example.model.VpnSettingsState
import com.example.model.VpnTelemetry
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.SecurityCenterScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.ShieldDashboardScreen
import com.example.ui.screens.SplitTunnelAndSettingsScreen
import com.example.ui.theme.TanmayVpnTheme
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
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `subscription tier entitlements enforce free and paid plans`() {
    assertTrue(SubscriptionTier.FREE.includes(SubscriptionTier.FREE))
    assertFalse(SubscriptionTier.FREE.includes(SubscriptionTier.PRO))
    assertFalse(SubscriptionTier.FREE.includes(SubscriptionTier.ULTRA))

    assertTrue(SubscriptionTier.PRO.includes(SubscriptionTier.FREE))
    assertTrue(SubscriptionTier.PRO.includes(SubscriptionTier.PRO))
    assertFalse(SubscriptionTier.PRO.includes(SubscriptionTier.ULTRA))

    assertTrue(SubscriptionTier.ULTRA.includes(SubscriptionTier.FREE))
    assertTrue(SubscriptionTier.ULTRA.includes(SubscriptionTier.PRO))
    assertTrue(SubscriptionTier.ULTRA.includes(SubscriptionTier.ULTRA))
  }

  @Test
  fun `app metadata string resources match branding and firestore config`() {
    val context: Context = ApplicationProvider.getApplicationContext()
    assertEquals("TANMAY VPN APP", context.getString(R.string.app_name))
    assertEquals("Secure • Private • Unlimited", context.getString(R.string.app_tagline))
    assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
  }

  @Test
  fun `shield dashboard shows conflict clash banner favorite switcher and preset controls`() {
    var selectedPreset: SecurityPreset? = null
    var selectedFavorite: VpnServerNode? = null
    var resolvedSettingsClicked = false

    val sampleAudit = NetworkSecurityAudit(
      transportLabel = "Wi-Fi Network",
      isWifiConnected = true,
      isInternetValidated = true,
      isVpnTransportActive = true,
      hasCaptivePortal = false,
      isMetered = false,
      underlyingDnsLabel = "9.9.9.9",
      interfaceName = "wlan0",
      securityScore = 65,
      activeProtectionsCount = 5,
      totalProtectionsCount = 10,
      statusMessage = "External VPN Active • Slot Conflict Detected",
      recommendations = listOf("Disconnect conflicting VPN."),
      hasConflictingVpn = true
    )

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        ShieldDashboardScreen(
          connectionState = VpnConnectionState.DISCONNECTED,
          selectedServer = VpnServerCatalog.defaultNodes.first(),
          servers = VpnServerCatalog.defaultNodes,
          settings = VpnSettingsState(
            favoriteServerIds = setOf("in-mum-01", "us-sjc-01")
          ),
          telemetry = VpnTelemetry(),
          networkAudit = sampleAudit,
          publicIpReport = null,
          isCheckingIp = false,
          activePreset = SecurityPreset.BALANCED,
          lastError = null,
          onToggleConnect = {},
          onOpenServers = {},
          onOpenSecurity = {},
          onQuickestServer = {},
          onSelectFavoriteServer = { selectedFavorite = it },
          onApplyPreset = { selectedPreset = it },
          onCheckPublicIp = {},
          onToggleMalwareShield = {},
          onToggleAdTracker = {},
          onToggleDohDns = {},
          onToggleCryptoGuard = {},
          onToggleKillSwitch = {},
          onCycleTheme = {},
          onOpenPlans = {},
          onRepairWifi = {},
          onOpenSystemVpnSettings = { resolvedSettingsClicked = true }
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("shield_dashboard_list")
      .performScrollToNode(hasTestTag("vpn_clash_banner"))
    composeTestRule.onNodeWithTag("vpn_clash_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("clash_vpn_settings_button").performClick()
    assertTrue(resolvedSettingsClicked)

    composeTestRule.onNodeWithTag("shield_dashboard_list")
      .performScrollToNode(hasTestTag("preset_chip_stealth"))
    composeTestRule.onNodeWithTag("preset_chip_stealth").performClick()
    assertEquals(SecurityPreset.STEALTH_FORTRESS, selectedPreset)

    composeTestRule.onNodeWithTag("shield_dashboard_list")
      .performScrollToNode(hasTestTag("favorite_quick_chip_us-sjc-01"))
    composeTestRule.onNodeWithTag("favorite_quick_chip_us-sjc-01").performClick()
    assertEquals("us-sjc-01", selectedFavorite?.id)
  }

  @Test
  fun `servers screen supports search filtering and favorite toggle`() {
    var searchValue = ""
    var toggledFavoriteId: String? = null

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        ServersScreen(
          servers = VpnServerCatalog.defaultNodes,
          selectedServerId = "in-mum-01",
          currentTier = SubscriptionTier.PRO,
          favoriteIds = setOf("in-mum-01"),
          searchQuery = "",
          selectedRegion = ServerRegion.ALL,
          sortMode = ServerSortMode.RECOMMENDED,
          isPinging = false,
          onSearchChange = { searchValue = it },
          onRegionSelected = {},
          onSortModeSelected = {},
          onPingAll = {},
          onSelectServer = {},
          onToggleFavorite = { toggledFavoriteId = it },
          onQuickestServer = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("server_search_input").performTextInput("Mumbai")
    assertEquals("Mumbai", searchValue)

    composeTestRule.onNodeWithTag("servers_list")
      .performScrollToNode(hasTestTag("fav_btn_us-sjc-01"))
    composeTestRule.onNodeWithTag("fav_btn_us-sjc-01").performClick()
    assertEquals("us-sjc-01", toggledFavoriteId)
  }

  @Test
  fun `security center exposes dns latency badges report export and log filtering`() {
    var probedDns = false
    var exportedReport = false
    var inspectedDomain = ""

    val sampleAudit = NetworkSecurityAudit(
      transportLabel = "Wi-Fi + VPN Tunnel",
      isWifiConnected = true,
      isInternetValidated = true,
      isVpnTransportActive = true,
      hasCaptivePortal = false,
      isMetered = false,
      underlyingDnsLabel = "9.9.9.9",
      interfaceName = "tun0",
      securityScore = 95,
      activeProtectionsCount = 9,
      totalProtectionsCount = 10,
      statusMessage = "Hardened Perimeter",
      recommendations = listOf("All shields active")
    )

    val sampleLogs = listOf(
      DnsLogEntry(10L, 1000L, "coinhive.com", DnsAction.BLOCKED_CRYPTO, "Firewall"),
      DnsLogEntry(11L, 2000L, "developer.android.com", DnsAction.ALLOWED, "9.9.9.9")
    )

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        SecurityCenterScreen(
          settings = VpnSettingsState(),
          networkAudit = sampleAudit,
          dnsLogs = sampleLogs,
          diagnosticResult = null,
          isRunningDiagnostic = false,
          speedBenchmark = null,
          isRunningSpeedTest = false,
          domainCheckResult = null,
          isInspectingDomain = false,
          dnsLatencies = mapOf(DnsResolverOption.CLOUDFLARE to 18),
          isProbingDns = false,
          cloudAuditsState = UiState.Success(emptyList()),
          cloudSpeedTestsState = UiState.Success(emptyList()),
          onRunDiagnostic = {},
          onRunSpeedTest = {},
          onDeleteCloudSpeedTest = {},
          onInspectDomain = { inspectedDomain = it },
          onProbeDnsResolvers = { probedDns = true },
          onShareDiagnosticReport = { exportedReport = true },
          onSaveCloudAudit = {},
          onDeleteCloudAudit = {},
          onRepairWifi = {},
          onOpenSystemVpnSettings = {},
          onSetMalwareShield = {},
          onSetPhishingGuard = {},
          onSetAdTrackerBlocker = {},
          onSetCryptoMinerGuard = {},
          onSetSocialTrackerBlocker = {},
          onSetFamilySafeFilter = {},
          onSetDohEncryptedDns = {},
          onSetKillSwitch = {},
          onSetDnsLeakProtection = {},
          onSetIpv6LeakGuard = {},
          onSetProtocol = {},
          onSetDnsResolver = {},
          onAddBlockedDomain = {},
          onRemoveBlockedDomain = {},
          onAddAllowedDomain = {},
          onRemoveAllowedDomain = {},
          onClearLogs = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasTestTag("export_security_report_button"))
    composeTestRule.onNodeWithTag("export_security_report_button").performClick()
    assertTrue(exportedReport)

    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasTestTag("domain_inspector_input"))
    composeTestRule.onNodeWithTag("domain_inspector_input").performTextInput("eicar.org")
    composeTestRule.onNodeWithTag("inspect_domain_button").performClick()
    assertEquals("eicar.org", inspectedDomain)

    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasTestTag("probe_dns_button"))
    composeTestRule.onNodeWithTag("probe_dns_button").performClick()
    assertTrue(probedDns)
    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasText("18ms"))
    composeTestRule.onNodeWithText("18ms").assertIsDisplayed()

    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasTestTag("dns_log_search_input"))
    composeTestRule.onNodeWithTag("dns_log_search_input").performTextInput("coinhive")
    composeTestRule.onNodeWithTag("security_center_list")
      .performScrollToNode(hasText("coinhive.com"))
    composeTestRule.onNodeWithText("coinhive.com").assertIsDisplayed()
  }

  @Test
  fun `split tunnel screen renders account cloud sync status and app list`() {
    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        SplitTunnelAndSettingsScreen(
          settings = VpnSettingsState(),
          userDisplayName = "Tanmay Security",
          userEmail = "tanmay@example.com",
          isCloudSynced = true,
          installedApps = listOf(
            InstalledAppInfo("com.android.chrome", "Chrome", isBypassed = false)
          ),
          appSearchQuery = "",
          onAppSearchChange = {},
          onToggleAppBypass = {},
          onSetAutoConnect = {},
          onSetMtuSize = {},
          onSetDesignTheme = {},
          onOpenSystemVpnSettings = {},
          onSignOut = {}
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("tanmay@example.com").assertIsDisplayed()
    composeTestRule.onNodeWithTag("split_tunnel_list")
      .performScrollToNode(hasText("Chrome"))
    composeTestRule.onNodeWithText("Chrome").assertIsDisplayed()
  }

  @Test
  fun `plans screen renders google play billing cycle and subscription purchase button`() {
    var selectedCycle: BillingCycle? = null
    var boughtTier: SubscriptionTier? = null

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        PlansScreen(
          currentTier = SubscriptionTier.FREE,
          billingCycle = BillingCycle.MONTHLY,
          billingState = PlayBillingUiState(isPlayStoreConnected = true),
          onSelectBillingCycle = { selectedCycle = it },
          onBuyViaGooglePlay = { boughtTier = it },
          onRestorePurchases = {},
          onManagePlaySubscriptions = {}
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("billing_cycle_annual").performClick()
    assertEquals(BillingCycle.ANNUAL, selectedCycle)

    composeTestRule.onNodeWithTag("plans_list")
      .performScrollToNode(hasTestTag("buy_google_play_btn_pro"))
    composeTestRule.onNodeWithTag("buy_google_play_btn_pro").performClick()
    assertEquals(SubscriptionTier.PRO, boughtTier)
  }
}
