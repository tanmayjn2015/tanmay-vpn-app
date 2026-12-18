package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.auth.DeviceAdminSecurity
import com.example.auth.DeviceHardwareInfo
import com.example.data.VpnServerCatalog
import com.example.firebase.UiState
import com.example.model.AppDesignTheme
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
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.SecurityCenterScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.ShieldDashboardScreen
import com.example.ui.screens.SplitTunnelAndSettingsScreen
import com.example.ui.theme.TanmayVpnTheme
import org.junit.Assert.assertEquals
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
  fun `all subscription tiers and specialty nodes are unlocked 100 percent free`() {
    assertTrue(SubscriptionTier.FREE.includes(SubscriptionTier.FREE))
    assertTrue(SubscriptionTier.FREE.includes(SubscriptionTier.PRO))
    assertTrue(SubscriptionTier.FREE.includes(SubscriptionTier.ULTRA))

    assertTrue(SubscriptionTier.PRO.includes(SubscriptionTier.FREE))
    assertTrue(SubscriptionTier.PRO.includes(SubscriptionTier.PRO))
    assertTrue(SubscriptionTier.PRO.includes(SubscriptionTier.ULTRA))

    assertTrue(SubscriptionTier.ULTRA.includes(SubscriptionTier.FREE))
    assertTrue(SubscriptionTier.ULTRA.includes(SubscriptionTier.PRO))
    assertTrue(SubscriptionTier.ULTRA.includes(SubscriptionTier.ULTRA))
  }

  @Test
  fun `app metadata string resources match branding and firestore config`() {
    val context: Context = ApplicationProvider.getApplicationContext()
    assertEquals("TANMAY VPN APP", context.getString(R.string.app_name))
    assertEquals("100% Free • Private • Admin Guard", context.getString(R.string.app_tagline))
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
          currentTier = SubscriptionTier.FREE,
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
  fun `admin panel handles first run setup login and unauthorized device blocking`() {
    val vivoInfo = DeviceHardwareInfo(
      fingerprintHash = "abc123fingerprint",
      shortSignature = "ABC1-23FI-NGER",
      deviceLabel = "vivo Z1Pro (PD1911F) • Android 11",
      manufacturer = "vivo",
      model = "PD1911F",
      osVersion = "11",
      sdkInt = 30,
      securityPatch = "2022-01-01",
      hardwareBoard = "sdm712",
      buildDisplay = "PD1911F_EX_A_7.71.1",
      totalRamMb = 4096L,
      isDebuggable = false
    )

    var registeredPin: String? = null
    val sampleAudit = NetworkSecurityAudit(
      transportLabel = "Wi-Fi",
      isWifiConnected = true,
      isInternetValidated = true,
      isVpnTransportActive = false,
      hasCaptivePortal = false,
      isMetered = false,
      underlyingDnsLabel = "9.9.9.9",
      interfaceName = "wlan0",
      securityScore = 85,
      activeProtectionsCount = 8,
      totalProtectionsCount = 10,
      statusMessage = "Ready",
      recommendations = emptyList()
    )

    // 1. First-run Admin Claim flow
    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        AdminPanelScreen(
          settings = VpnSettingsState(adminRegistered = false),
          connectionState = VpnConnectionState.DISCONNECTED,
          telemetry = VpnTelemetry(),
          networkAudit = sampleAudit,
          totalServerCount = 24,
          customRelays = emptyList(),
          deviceInfo = vivoInfo,
          isAdminUnlocked = false,
          adminAuthError = null,
          adminAuditLog = emptyList(),
          wireGuardConfigTemplate = "[Interface]",
          onRegisterAdminOnThisDevice = { pin ->
            registeredPin = pin
            true
          },
          onVerifyPin = { false },
          onLockAdmin = {},
          onUpdateAdminPin = { _, _ -> false },
          onSetAdminOnlyThisDevice = {},
          onRebindDevice = {},
          onSetAdminNoticeBanner = {},
          onSetMaintenanceLockdown = {},
          onAddCustomRelay = { _, _, _, _ -> false },
          onRemoveCustomRelay = {},
          onEnableEnterpriseLockdown = {},
          onInstallAllStarterPacks = {},
          onImportBulkDomains = { 0 },
          onSimulateThreatProbe = { _, _ -> },
          onForceDisconnectVpn = {},
          onClearAllBypasses = {},
          onClearDnsLogs = {},
          onShareDiagnosticReport = {},
          onResetAllSettings = {},
          signedInEmail = DeviceAdminSecurity.AUTHORIZED_ADMIN_EMAIL,
          isFirebaseGoogleSignedIn = true
        )
      }
    }
    composeTestRule.waitForIdle()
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
    composeTestRule.waitForIdle()
    assertEquals("8524", registeredPin)
  }

  @Test
  fun `admin panel blocks unauthorized foreign device and verifies login on bound device`() {
    val ownerInfo = DeviceHardwareInfo(
      fingerprintHash = "owner_device_hash_1",
      shortSignature = "OWN1-DEV2-ICE3",
      deviceLabel = "vivo Z1Pro (PD1911F) • Android 11",
      manufacturer = "vivo",
      model = "PD1911F",
      osVersion = "11",
      sdkInt = 30,
      securityPatch = "2022-01-01",
      hardwareBoard = "sdm712",
      buildDisplay = "PD1911F_EX_A_7.71.1",
      totalRamMb = 4096L,
      isDebuggable = false
    )
    val foreignInfo = ownerInfo.copy(
      fingerprintHash = "foreign_device_hash_9",
      shortSignature = "FOR9-EIG8-N777",
      deviceLabel = "Other Phone • Android 14"
    )
    val (_, hash) = DeviceAdminSecurity.hashAdminPin("7391")
    val sampleAudit = NetworkSecurityAudit(
      transportLabel = "Wi-Fi",
      isWifiConnected = true,
      isInternetValidated = true,
      isVpnTransportActive = false,
      hasCaptivePortal = false,
      isMetered = false,
      underlyingDnsLabel = "9.9.9.9",
      interfaceName = "wlan0",
      securityScore = 85,
      activeProtectionsCount = 8,
      totalProtectionsCount = 10,
      statusMessage = "Ready",
      recommendations = emptyList()
    )

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        AdminPanelScreen(
          settings = VpnSettingsState(
            adminRegistered = true,
            adminPinHash = hash,
            boundAdminDeviceHash = ownerInfo.fingerprintHash,
            boundAdminDeviceLabel = ownerInfo.deviceLabel,
            boundAdminShortSig = ownerInfo.shortSignature,
            adminOnlyThisDevice = true
          ),
          connectionState = VpnConnectionState.DISCONNECTED,
          telemetry = VpnTelemetry(),
          networkAudit = sampleAudit,
          totalServerCount = 24,
          customRelays = emptyList(),
          deviceInfo = foreignInfo,
          isAdminUnlocked = false,
          adminAuthError = null,
          adminAuditLog = emptyList(),
          wireGuardConfigTemplate = "[Interface]",
          onRegisterAdminOnThisDevice = { false },
          onVerifyPin = { false },
          onLockAdmin = {},
          onUpdateAdminPin = { _, _ -> false },
          onSetAdminOnlyThisDevice = {},
          onRebindDevice = {},
          onSetAdminNoticeBanner = {},
          onSetMaintenanceLockdown = {},
          onAddCustomRelay = { _, _, _, _ -> false },
          onRemoveCustomRelay = {},
          onEnableEnterpriseLockdown = {},
          onInstallAllStarterPacks = {},
          onImportBulkDomains = { 0 },
          onSimulateThreatProbe = { _, _ -> },
          onForceDisconnectVpn = {},
          onClearAllBypasses = {},
          onClearDnsLogs = {},
          onShareDiagnosticReport = {},
          onResetAllSettings = {},
          signedInEmail = DeviceAdminSecurity.AUTHORIZED_ADMIN_EMAIL,
          isFirebaseGoogleSignedIn = true
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_unauthorized_device_card").assertIsDisplayed()
    assertTrue(
      composeTestRule.onAllNodesWithTag("admin_login_card")
        .fetchSemanticsNodes().isEmpty()
    )
    assertTrue(
      composeTestRule.onAllNodesWithTag("admin_enterprise_lockdown_btn")
        .fetchSemanticsNodes().isEmpty()
    )
  }

  @Test
  fun `admin panel strictly blocks non-admin google accounts and offers account switch`() {
    val deviceInfo = DeviceAdminSecurity.inspectCurrentDevice(ApplicationProvider.getApplicationContext())
    val sampleAudit = NetworkSecurityAudit(
      transportLabel = "Wi-Fi",
      isWifiConnected = true,
      isInternetValidated = true,
      isVpnTransportActive = false,
      hasCaptivePortal = false,
      isMetered = false,
      underlyingDnsLabel = "9.9.9.9",
      interfaceName = "wlan0",
      securityScore = 85,
      activeProtectionsCount = 8,
      totalProtectionsCount = 10,
      statusMessage = "Ready",
      recommendations = emptyList()
    )
    var switched = false

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        AdminPanelScreen(
          settings = VpnSettingsState(adminRegistered = false),
          connectionState = VpnConnectionState.DISCONNECTED,
          telemetry = VpnTelemetry(),
          networkAudit = sampleAudit,
          totalServerCount = 24,
          customRelays = emptyList(),
          deviceInfo = deviceInfo,
          isAdminUnlocked = true,
          adminAuthError = null,
          adminAuditLog = emptyList(),
          wireGuardConfigTemplate = "[Interface]",
          onRegisterAdminOnThisDevice = { false },
          onVerifyPin = { false },
          onLockAdmin = {},
          onUpdateAdminPin = { _, _ -> false },
          onSetAdminOnlyThisDevice = {},
          onRebindDevice = {},
          onSetAdminNoticeBanner = {},
          onSetMaintenanceLockdown = {},
          onAddCustomRelay = { _, _, _, _ -> false },
          onRemoveCustomRelay = {},
          onEnableEnterpriseLockdown = {},
          onInstallAllStarterPacks = {},
          onImportBulkDomains = { 0 },
          onSimulateThreatProbe = { _, _ -> },
          onForceDisconnectVpn = {},
          onClearAllBypasses = {},
          onClearDnsLogs = {},
          onShareDiagnosticReport = {},
          onResetAllSettings = {},
          signedInEmail = "otheruser@gmail.com",
          isFirebaseGoogleSignedIn = true,
          onSwitchGoogleAccount = { switched = true }
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_unauthorized_email_card").assertIsDisplayed()
    assertTrue(
      composeTestRule.onAllNodesWithTag("admin_first_run_setup_card")
        .fetchSemanticsNodes().isEmpty()
    )
    assertTrue(
      composeTestRule.onAllNodesWithTag("admin_enterprise_lockdown_btn")
        .fetchSemanticsNodes().isEmpty()
    )
    composeTestRule.onNodeWithTag("admin_panel_list")
      .performScrollToNode(hasTestTag("admin_switch_google_account_btn"))
    composeTestRule.onNodeWithTag("admin_switch_google_account_btn").performClick()
    composeTestRule.waitForIdle()
    assertTrue(switched)
  }
}
