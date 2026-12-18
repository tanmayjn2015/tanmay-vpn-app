package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.firebase.CloudSecurityAudit
import com.example.firebase.CloudSpeedBenchmark
import com.example.firebase.UiState
import com.example.model.AppDesignTheme
import com.example.model.NetworkSecurityAudit
import com.example.model.SpeedBenchmarkResult
import com.example.model.VpnConnectionState
import com.example.model.VpnProtocol
import com.example.ui.VpnViewModel
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.SecurityCenterScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.ShieldDashboardScreen
import com.example.ui.screens.SplitTunnelAndSettingsScreen
import com.example.ui.theme.LocalVpnColors

const val ROUTE_SHIELD = "shield"
const val ROUTE_SERVERS = "servers"
const val ROUTE_SECURITY = "security"
const val ROUTE_APPS = "apps"
const val ROUTE_ADMIN = "admin"

data class NavTab(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector
)

private val navTabs = listOf(
  NavTab(ROUTE_SHIELD, R.string.nav_shield, Icons.Rounded.Shield, Icons.Outlined.Shield),
  NavTab(ROUTE_SERVERS, R.string.nav_nodes, Icons.Rounded.Public, Icons.Outlined.Public),
  NavTab(ROUTE_SECURITY, R.string.nav_security, Icons.Rounded.Security, Icons.Outlined.Security),
  NavTab(ROUTE_APPS, R.string.nav_apps, Icons.Rounded.Apps, Icons.Outlined.Apps),
  NavTab(
    ROUTE_ADMIN,
    R.string.nav_admin,
    Icons.Rounded.AdminPanelSettings,
    Icons.Outlined.AdminPanelSettings
  )
)

private tailrec fun Context?.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

@Composable
fun VpnWorkspaceContent(
  viewModel: VpnViewModel,
  snackbarHostState: SnackbarHostState,
  userDisplayName: String,
  userEmail: String,
  isCloudEnabled: Boolean,
  isCloudSynced: Boolean,
  localModeBanner: String?,
  cloudAuditsState: UiState<List<CloudSecurityAudit>>,
  cloudSpeedTestsState: UiState<List<CloudSpeedBenchmark>>,
  onRecordSpeedBenchmark: (SpeedBenchmarkResult, String, VpnProtocol) -> Unit,
  onDeleteCloudSpeedTest: (String) -> Unit,
  onSaveCloudAudit: (NetworkSecurityAudit) -> Unit,
  onDeleteCloudAudit: (String) -> Unit,
  onSignOut: () -> Unit,
  autoConnectKey: String
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val vpnColors = LocalVpnColors.current
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: ROUTE_SHIELD

  val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
  val servers by viewModel.servers.collectAsStateWithLifecycle()
  val selectedServer by viewModel.selectedServer.collectAsStateWithLifecycle()
  val isPinging by viewModel.isPingingServers.collectAsStateWithLifecycle()
  val serverSearch by viewModel.serverSearchQuery.collectAsStateWithLifecycle()
  val selectedRegion by viewModel.selectedRegion.collectAsStateWithLifecycle()
  val serverSortMode by viewModel.serverSortMode.collectAsStateWithLifecycle()
  val selectedFeatureFilter by viewModel.selectedFeatureFilter.collectAsStateWithLifecycle()
  val networkAudit by viewModel.networkAudit.collectAsStateWithLifecycle()
  val publicIpReport by viewModel.publicIpReport.collectAsStateWithLifecycle()
  val isCheckingIp by viewModel.isCheckingIp.collectAsStateWithLifecycle()
  val speedBenchmark by viewModel.speedBenchmark.collectAsStateWithLifecycle()
  val isRunningSpeedTest by viewModel.isRunningSpeedTest.collectAsStateWithLifecycle()
  val domainCheckResult by viewModel.domainCheckResult.collectAsStateWithLifecycle()
  val isInspectingDomain by viewModel.isInspectingDomain.collectAsStateWithLifecycle()
  val portScanReport by viewModel.portScanReport.collectAsStateWithLifecycle()
  val isScanningPorts by viewModel.isScanningPorts.collectAsStateWithLifecycle()
  val tlsCertReport by viewModel.tlsCertReport.collectAsStateWithLifecycle()
  val isInspectingTls by viewModel.isInspectingTls.collectAsStateWithLifecycle()
  val hostStabilityReport by viewModel.hostStabilityReport.collectAsStateWithLifecycle()
  val isProbingStability by viewModel.isProbingStability.collectAsStateWithLifecycle()
  val lanGatewayInfo by viewModel.lanGatewayInfo.collectAsStateWithLifecycle()
  val generatedPassphrase by viewModel.generatedPassphrase.collectAsStateWithLifecycle()
  val passphraseAudit by viewModel.passphraseAudit.collectAsStateWithLifecycle()
  val subnetReport by viewModel.subnetReport.collectAsStateWithLifecycle()
  val dohLookupReport by viewModel.dohLookupReport.collectAsStateWithLifecycle()
  val isLookingUpDoh by viewModel.isLookingUpDoh.collectAsStateWithLifecycle()
  val httpHeaderReport by viewModel.httpHeaderReport.collectAsStateWithLifecycle()
  val isAuditingHeaders by viewModel.isAuditingHeaders.collectAsStateWithLifecycle()
  val activePreset by viewModel.activePreset.collectAsStateWithLifecycle()
  val dnsLogs by viewModel.dnsLogs.collectAsStateWithLifecycle()
  val lastError by viewModel.lastError.collectAsStateWithLifecycle()
  val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
  val appSearch by viewModel.appSearchQuery.collectAsStateWithLifecycle()
  val diagnosticResult by viewModel.diagnosticResult.collectAsStateWithLifecycle()
  val isRunningDiagnostic by viewModel.isRunningDiagnostic.collectAsStateWithLifecycle()
  val uiNotice by viewModel.uiNotice.collectAsStateWithLifecycle()
  val dnsLatencies by viewModel.dnsLatencies.collectAsStateWithLifecycle()
  val isProbingDns by viewModel.isProbingDns.collectAsStateWithLifecycle()
  val customRelays by viewModel.customRelays.collectAsStateWithLifecycle()
  val isAdminSessionUnlocked by viewModel.isAdminSessionUnlocked.collectAsStateWithLifecycle()

  val vpnPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
      viewModel.connectVpn()
    }
  }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) {
    val prepareIntent = viewModel.prepareVpnIntent()
    if (prepareIntent != null) {
      vpnPermissionLauncher.launch(prepareIntent)
    } else {
      viewModel.connectVpn()
    }
  }

  fun startVpnFlow() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        return
      }
    }
    val prepareIntent = viewModel.prepareVpnIntent()
    if (prepareIntent != null) {
      vpnPermissionLauncher.launch(prepareIntent)
    } else {
      viewModel.connectVpn()
    }
  }

  fun toggleVpnConnection() {
    when (connectionState) {
      VpnConnectionState.CONNECTED, VpnConnectionState.CONNECTING -> viewModel.disconnectVpn()
      VpnConnectionState.DISCONNECTED, VpnConnectionState.ERROR -> startVpnFlow()
      VpnConnectionState.DISCONNECTING -> Unit
    }
  }

  fun navigateToTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  fun openSystemVpnSettings() {
    try {
      context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
    } catch (_: Exception) {
    }
  }

  fun shareReport() {
    val report = viewModel.buildShareableSecurityReport()
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, "TANMAY VPN Diagnostic Report")
      putExtra(Intent.EXTRA_TEXT, report)
    }
    try {
      context.startActivity(Intent.createChooser(shareIntent, "Share Security Report"))
    } catch (_: Exception) {
    }
  }

  LaunchedEffect(uiNotice) {
    val msg = uiNotice ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(
      message = msg,
      duration = SnackbarDuration.Short
    )
    viewModel.clearUiNotice()
  }

  LaunchedEffect(settings.autoConnectOnLaunch, autoConnectKey) {
    if (settings.autoConnectOnLaunch &&
      connectionState == VpnConnectionState.DISCONNECTED &&
      viewModel.prepareVpnIntent() == null &&
      lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
    ) {
      viewModel.connectVpn()
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useNavRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
            windowInsets = WindowInsets.navigationBars
          ) {
            navTabs.forEach { tab ->
              val selected = currentRoute == tab.route
              val label = stringResource(id = tab.labelRes)
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = label
                  )
                },
                label = { Text(label) },
                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = vpnColors.protectedGreen,
                  selectedTextColor = vpnColors.protectedGreen,
                  indicatorColor = vpnColors.protectedGreenContainer,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
              )
            }
          }
        }
      }
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
      ) {
        if (useNavRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
          ) {
            navTabs.forEach { tab ->
              val selected = currentRoute == tab.route
              val label = stringResource(id = tab.labelRes)
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = label
                  )
                },
                label = { Text(label) },
                modifier = Modifier.testTag("nav_rail_${tab.route}"),
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = vpnColors.protectedGreen,
                  selectedTextColor = vpnColors.protectedGreen,
                  indicatorColor = vpnColors.protectedGreenContainer,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f)) {
          NavHost(
            navController = navController,
            startDestination = ROUTE_SHIELD
          ) {
            composable(ROUTE_SHIELD) {
              ShieldDashboardScreen(
                connectionState = connectionState,
                selectedServer = selectedServer,
                servers = servers,
                settings = settings,
                telemetry = telemetry,
                networkAudit = networkAudit,
                publicIpReport = publicIpReport,
                isCheckingIp = isCheckingIp,
                activePreset = activePreset,
                lastError = lastError,
                onToggleConnect = { toggleVpnConnection() },
                onOpenServers = { navigateToTab(ROUTE_SERVERS) },
                onOpenSecurity = { navigateToTab(ROUTE_SECURITY) },
                onQuickestServer = {
                  viewModel.selectQuickestServer()
                  if (connectionState == VpnConnectionState.DISCONNECTED) {
                    startVpnFlow()
                  }
                },
                onSelectFavoriteServer = { node ->
                  viewModel.selectServer(node, autoReconnect = true)
                  if (connectionState == VpnConnectionState.DISCONNECTED) {
                    startVpnFlow()
                  }
                },
                onApplyPreset = viewModel::applySecurityPreset,
                onCheckPublicIp = viewModel::checkPublicIpAndLeaks,
                onToggleMalwareShield = viewModel::setMalwareShield,
                onToggleAdTracker = viewModel::setAdTrackerBlocker,
                onToggleDohDns = viewModel::setDohEncryptedDns,
                onToggleCryptoGuard = viewModel::setCryptoMinerGuard,
                onToggleKillSwitch = { enabled ->
                  viewModel.setKillSwitch(enabled)
                },
                onCycleTheme = {
                  val themes = AppDesignTheme.entries
                  val nextIdx = (themes.indexOf(settings.designTheme) + 1) % themes.size
                  viewModel.setDesignTheme(themes[nextIdx])
                },
                onOpenPlans = { navigateToTab(ROUTE_ADMIN) },
                onRepairWifi = viewModel::repairWifiTunnel,
                onOpenSystemVpnSettings = { openSystemVpnSettings() },
                localModeBanner = localModeBanner,
                dnsLogs = dnsLogs,
                onRandomPrivacyHop = {
                  viewModel.selectRandomServer()
                  if (connectionState == VpnConnectionState.DISCONNECTED) {
                    startVpnFlow()
                  }
                },
                onShareDiagnosticReport = { shareReport() }
              )
            }

            composable(ROUTE_SERVERS) {
              ServersScreen(
                servers = servers,
                selectedServerId = settings.selectedServerId,
                currentTier = settings.subscriptionTier,
                favoriteIds = settings.favoriteServerIds,
                searchQuery = serverSearch,
                selectedRegion = selectedRegion,
                sortMode = serverSortMode,
                isPinging = isPinging,
                onSearchChange = viewModel::updateServerSearch,
                onRegionSelected = viewModel::updateSelectedRegion,
                onSortModeSelected = viewModel::updateServerSortMode,
                onPingAll = viewModel::pingAllServers,
                onSelectServer = { node ->
                  viewModel.selectServer(node, autoReconnect = true)
                  if (connectionState == VpnConnectionState.DISCONNECTED) {
                    startVpnFlow()
                  }
                  navigateToTab(ROUTE_SHIELD)
                },
                onToggleFavorite = viewModel::toggleFavorite,
                onQuickestServer = {
                  viewModel.selectQuickestServer()
                  if (connectionState == VpnConnectionState.DISCONNECTED) {
                    startVpnFlow()
                  }
                  navigateToTab(ROUTE_SHIELD)
                },
                selectedFeatureFilter = selectedFeatureFilter,
                onFeatureFilterSelected = viewModel::updateSelectedFeatureFilter,
                onRandomPrivacyHop = {
                  viewModel.selectRandomServer()
                  if (connectionState == VpnConnectionState.DISCONNECTED) {
                    startVpnFlow()
                  }
                  navigateToTab(ROUTE_SHIELD)
                }
              )
            }

            composable(ROUTE_SECURITY) {
              SecurityCenterScreen(
                settings = settings,
                networkAudit = networkAudit,
                dnsLogs = dnsLogs,
                diagnosticResult = diagnosticResult,
                isRunningDiagnostic = isRunningDiagnostic,
                speedBenchmark = speedBenchmark,
                isRunningSpeedTest = isRunningSpeedTest,
                domainCheckResult = domainCheckResult,
                isInspectingDomain = isInspectingDomain,
                dnsLatencies = dnsLatencies,
                isProbingDns = isProbingDns,
                cloudAuditsState = cloudAuditsState,
                cloudSpeedTestsState = cloudSpeedTestsState,
                onRunDiagnostic = viewModel::runSecurityDiagnostic,
                onRunSpeedTest = {
                  viewModel.runSpeedBenchmark { result ->
                    onRecordSpeedBenchmark(result, selectedServer.fullName, settings.protocol)
                  }
                },
                onDeleteCloudSpeedTest = onDeleteCloudSpeedTest,
                onInspectDomain = viewModel::inspectDomain,
                onProbeDnsResolvers = viewModel::probeDnsResolvers,
                onShareDiagnosticReport = { shareReport() },
                onSaveCloudAudit = { onSaveCloudAudit(networkAudit) },
                onDeleteCloudAudit = onDeleteCloudAudit,
                onRepairWifi = viewModel::repairWifiTunnel,
                onOpenSystemVpnSettings = { openSystemVpnSettings() },
                onSetMalwareShield = viewModel::setMalwareShield,
                onSetPhishingGuard = viewModel::setPhishingGuard,
                onSetAdTrackerBlocker = viewModel::setAdTrackerBlocker,
                onSetCryptoMinerGuard = viewModel::setCryptoMinerGuard,
                onSetSocialTrackerBlocker = viewModel::setSocialTrackerBlocker,
                onSetFamilySafeFilter = viewModel::setFamilySafeFilter,
                onSetDohEncryptedDns = viewModel::setDohEncryptedDns,
                onSetKillSwitch = { enabled ->
                  viewModel.setKillSwitch(enabled)
                },
                onSetDnsLeakProtection = viewModel::setDnsLeakProtection,
                onSetIpv6LeakGuard = viewModel::setIpv6LeakGuard,
                onSetProtocol = { proto ->
                  viewModel.setProtocol(proto)
                },
                onSetDnsResolver = viewModel::setDnsResolver,
                onAddBlockedDomain = viewModel::addCustomBlockedDomain,
                onRemoveBlockedDomain = viewModel::removeCustomBlockedDomain,
                onAddAllowedDomain = viewModel::addCustomAllowedDomain,
                onRemoveAllowedDomain = viewModel::removeCustomAllowedDomain,
                onClearLogs = viewModel::clearDnsLogs,
                lanGatewayInfo = lanGatewayInfo,
                portScanReport = portScanReport,
                isScanningPorts = isScanningPorts,
                tlsCertReport = tlsCertReport,
                isInspectingTls = isInspectingTls,
                hostStabilityReport = hostStabilityReport,
                isProbingStability = isProbingStability,
                generatedPassphrase = generatedPassphrase,
                onRefreshLanGateway = viewModel::refreshLanGatewayInfo,
                onScanHostPorts = viewModel::scanHostPorts,
                onInspectTlsCertificate = viewModel::inspectTlsCertificate,
                onRunHostStabilityProbe = viewModel::runHostStabilityProbe,
                onGeneratePassphrase = viewModel::generatePassphrase,
                onAddStarterBlocklistPack = viewModel::addStarterBlocklistPack,
                isCloudEnabled = isCloudEnabled,
                passphraseAudit = passphraseAudit,
                onAuditCustomPassphrase = viewModel::auditCustomPassphrase,
                subnetReport = subnetReport,
                onAnalyzeSubnet = viewModel::analyzeSubnet,
                dohLookupReport = dohLookupReport,
                isLookingUpDoh = isLookingUpDoh,
                onRunDohLookup = viewModel::runDohLookup,
                httpHeaderReport = httpHeaderReport,
                isAuditingHeaders = isAuditingHeaders,
                onInspectHttpHeaders = viewModel::inspectHttpHeaders
              )
            }

            composable(ROUTE_APPS) {
              SplitTunnelAndSettingsScreen(
                settings = settings,
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                isCloudSynced = isCloudSynced,
                installedApps = installedApps,
                appSearchQuery = appSearch,
                onAppSearchChange = viewModel::updateAppSearch,
                onToggleAppBypass = viewModel::toggleAppBypass,
                onSetAutoConnect = viewModel::setAutoConnect,
                onSetMtuSize = viewModel::setMtuSize,
                onSetDesignTheme = viewModel::setDesignTheme,
                onOpenSystemVpnSettings = { openSystemVpnSettings() },
                onSignOut = {
                  if (connectionState == VpnConnectionState.CONNECTED ||
                    connectionState == VpnConnectionState.CONNECTING
                  ) {
                    viewModel.disconnectVpn()
                  }
                  onSignOut()
                },
                isLocalOnlyMode = !isCloudEnabled,
                onClearAllBypasses = viewModel::clearAllBypassedApps
              )
            }

            composable(ROUTE_ADMIN) {
              AdminPanelScreen(
                settings = settings,
                connectionState = connectionState,
                telemetry = telemetry,
                networkAudit = networkAudit,
                totalServerCount = servers.size,
                customRelays = customRelays,
                isAdminUnlocked = isAdminSessionUnlocked,
                onVerifyPin = viewModel::verifyAdminPin,
                onLockAdmin = viewModel::lockAdminSession,
                onSetAdminPinLock = viewModel::setAdminPinLock,
                onSetAdminNoticeBanner = viewModel::setAdminNoticeBanner,
                onSetMaintenanceLockdown = viewModel::setMaintenanceLockdown,
                onAddCustomRelay = { country, city, host, doubleHop ->
                  viewModel.addCustomServerNode(
                    country = country,
                    city = city,
                    hostAddress = host,
                    isDoubleHop = doubleHop
                  )
                },
                onRemoveCustomRelay = viewModel::removeCustomServerNode,
                onEnableEnterpriseLockdown = viewModel::enableEnterpriseLockdown,
                onInstallAllStarterPacks = viewModel::installAllStarterPacks,
                onImportBulkDomains = viewModel::importBulkBlockedDomains,
                onSimulateThreatProbe = viewModel::simulateDnsThreatProbe,
                onForceDisconnectVpn = viewModel::disconnectVpn,
                onClearAllBypasses = viewModel::clearAllBypassedApps,
                onClearDnsLogs = viewModel::clearDnsLogs,
                onShareDiagnosticReport = { shareReport() },
                onResetAllSettings = viewModel::resetAllSettingsToDefault
              )
            }
          }
        }
      }
    }
  }
}
