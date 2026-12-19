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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.auth.DeviceAdminSecurity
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
import com.example.ui.screens.MusicPlayerScreen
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
const val ROUTE_MUSIC = "music"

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
  val urlSafetyReport by viewModel.urlSafetyReport.collectAsStateWithLifecycle()
  val cryptoHashReport by viewModel.cryptoHashReport.collectAsStateWithLifecycle()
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
  val isAdminEmailAuthorized by viewModel.isAdminEmailAuthorized.collectAsStateWithLifecycle()
  val isAdminSessionUnlocked by viewModel.isAdminSessionUnlocked.collectAsStateWithLifecycle()
  val currentDeviceInfo by viewModel.currentDeviceInfo.collectAsStateWithLifecycle()
  val adminAuthError by viewModel.adminAuthError.collectAsStateWithLifecycle()
  val adminAuditLog by viewModel.adminAuditLog.collectAsStateWithLifecycle()
  val musicState by viewModel.musicState.collectAsStateWithLifecycle()
  val autoPilotState by viewModel.autoPilotState.collectAsStateWithLifecycle()
  val wireGuardConfigTemplate = remember(selectedServer, settings) {
    viewModel.buildSelectedWireGuardConfig()
  }
  val adminPolicyJsonBackup = remember(
    settings,
    customRelays,
    userEmail,
    currentDeviceInfo
  ) {
    viewModel.buildAdminPolicyJsonBackup()
  }

  val canShowAdminTab = remember(userEmail, isCloudEnabled) {
    DeviceAdminSecurity.isAuthorizedAdminEmail(userEmail, isCloudEnabled)
  }
  val visibleNavTabs = remember(canShowAdminTab) {
    if (canShowAdminTab) navTabs else navTabs.filterNot { it.route == ROUTE_ADMIN }
  }

  LaunchedEffect(userEmail, isCloudEnabled) {
    viewModel.updateSignedInGoogleAccount(userEmail, isCloudEnabled)
  }

  LaunchedEffect(canShowAdminTab, currentRoute) {
    if (currentRoute == ROUTE_ADMIN && !canShowAdminTab) {
      navController.navigate(ROUTE_SHIELD) {
        popUpTo(navController.graph.findStartDestination().id) {
          saveState = true
        }
        launchSingleTop = true
      }
    } else if (currentRoute == ROUTE_ADMIN) {
      viewModel.refreshCurrentDeviceInfo()
    }
  }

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

  fun openPrivateDnsSettings() {
    val candidates = listOf(
      Settings.ACTION_WIRELESS_SETTINGS,
      Settings.ACTION_NETWORK_OPERATOR_SETTINGS,
      Settings.ACTION_SETTINGS
    )
    for (action in candidates) {
      val started = runCatching {
        context.startActivity(Intent(action))
      }.isSuccess
      if (started) break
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
        Column {
          val activeSong = musicState.currentSong
          if (currentRoute != ROUTE_MUSIC &&
            activeSong != null &&
            (musicState.isPlaying || musicState.positionMs > 0L)
          ) {
            MiniMusicPlayerBar(
              title = activeSong.title,
              artist = activeSong.artist,
              isPlaying = musicState.isPlaying,
              progress = if (musicState.durationMs > 0L) {
                (musicState.positionMs.toFloat() / musicState.durationMs.toFloat()).coerceIn(0f, 1f)
              } else {
                0f
              },
              onOpenStudio = { navigateToTab(ROUTE_MUSIC) },
              onTogglePlayPause = { viewModel.musicController.togglePlayPause() },
              onNext = { viewModel.musicController.playNext() }
            )
          }

          if (!useNavRail) {
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
              windowInsets = WindowInsets.navigationBars
            ) {
              visibleNavTabs.forEach { tab ->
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
                  label = {
                    Text(
                      text = label,
                      maxLines = 1,
                      softWrap = false,
                      overflow = TextOverflow.Ellipsis
                    )
                  },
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
            visibleNavTabs.forEach { tab ->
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
                label = {
                  Text(
                    text = label,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                  )
                },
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
                onOpenPlans = {
                  if (canShowAdminTab) navigateToTab(ROUTE_ADMIN) else navigateToTab(ROUTE_SECURITY)
                },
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
                onShareDiagnosticReport = { shareReport() },
                userEmail = userEmail,
                isFirebaseGoogleSignedIn = isCloudEnabled,
                onQuickSpecialtyMode = { mode ->
                  viewModel.selectBestNodeForSpecialty(mode)
                  if (connectionState == VpnConnectionState.DISCONNECTED) {
                    startVpnFlow()
                  }
                },
                musicState = musicState,
                onOpenMusicStudio = { navigateToTab(ROUTE_MUSIC) },
                onToggleMusicPlayPause = { viewModel.musicController.togglePlayPause() },
                onNextMusicSong = { viewModel.musicController.playNext() },
                autoPilotState = autoPilotState,
                onToggleAutoPilot = viewModel::setAutoPilotEnabled,
                onSelectAutoPilotProfile = viewModel::selectAutoPilotProfile,
                onToggleAutoPilotWifiLock = viewModel::setAutoPilotWifiLock,
                onToggleAutoPilotFastestNode = viewModel::setAutoPilotFastestNode,
                onToggleAutoPilotDnsOpt = viewModel::setAutoPilotDnsOptimize,
                onToggleAutoPilotHeal = viewModel::setAutoPilotHealTunnel,
                onRunAutoPilotSweep = viewModel::runAutoPilotSweepNow,
                onSelectAutoPilotThreshold = viewModel::setAutoPilotLatencyThreshold,
                onOpenPrivateDnsSettings = { openPrivateDnsSettings() }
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
                onInspectHttpHeaders = viewModel::inspectHttpHeaders,
                urlSafetyReport = urlSafetyReport,
                onInspectUrlSafety = viewModel::inspectUrlSafety,
                cryptoHashReport = cryptoHashReport,
                onComputeSecurityHashes = viewModel::computeSecurityHashes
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
              if (!canShowAdminTab) {
                Box(modifier = Modifier.fillMaxSize())
              } else {
                AdminPanelScreen(
                  settings = settings,
                  connectionState = connectionState,
                  telemetry = telemetry,
                  networkAudit = networkAudit,
                  totalServerCount = servers.size,
                  customRelays = customRelays,
                  deviceInfo = currentDeviceInfo,
                  isAdminUnlocked = isAdminSessionUnlocked,
                  adminAuthError = adminAuthError,
                  adminAuditLog = adminAuditLog,
                  wireGuardConfigTemplate = wireGuardConfigTemplate,
                  onRegisterAdminOnThisDevice = viewModel::registerAdminOnThisDevice,
                  onVerifyPin = viewModel::verifyAdminPin,
                  onLockAdmin = viewModel::lockAdminSession,
                  onUpdateAdminPin = viewModel::updateAdminPin,
                  onSetAdminOnlyThisDevice = viewModel::setAdminOnlyThisDevice,
                  onRebindDevice = viewModel::rebindAdminToCurrentDevice,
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
                  onResetAllSettings = viewModel::resetAllSettingsToDefault,
                  signedInEmail = userEmail,
                  isFirebaseGoogleSignedIn = isCloudEnabled,
                  isAdminEmailAuthorized = isAdminEmailAuthorized,
                  adminPolicyJsonBackup = adminPolicyJsonBackup,
                  onSwitchGoogleAccount = {
                    if (connectionState == VpnConnectionState.CONNECTED ||
                      connectionState == VpnConnectionState.CONNECTING
                    ) {
                      viewModel.disconnectVpn()
                    }
                    onSignOut()
                  }
                )
              }
            }

            composable(ROUTE_MUSIC) {
              MusicPlayerScreen(
                state = musicState,
                onBack = {
                  if (!navController.popBackStack()) {
                    navigateToTab(ROUTE_SHIELD)
                  }
                },
                onPlaySong = viewModel.musicController::playSong,
                onTogglePlayPause = viewModel.musicController::togglePlayPause,
                onNext = { viewModel.musicController.playNext() },
                onPrevious = viewModel.musicController::playPrevious,
                onSeekTo = viewModel.musicController::seekTo,
                onToggleShuffle = viewModel.musicController::toggleShuffle,
                onCycleRepeat = viewModel.musicController::cycleRepeatMode,
                onVolumeChange = viewModel.musicController::setVolume,
                onSelectEqualizer = viewModel.musicController::setEqualizerPreset,
                onSelectSleepTimer = viewModel.musicController::setSleepTimer,
                onSearchChange = viewModel.musicController::updateSearchQuery,
                onSelectMoodFilter = viewModel.musicController::selectMoodFilter,
                onToggleFavoritesOnly = viewModel.musicController::toggleFavoritesOnly,
                onToggleFavorite = viewModel.musicController::toggleFavorite,
                onAddDeviceSongUri = viewModel.musicController::addDeviceSongFromUri,
                onAddStreamSong = viewModel.musicController::addStreamSong,
                onComposeCustomSong = viewModel.musicController::composeCustomSynthSong,
                onRemoveSong = viewModel.musicController::removeCustomSong,
                onSelectPlaybackSpeed = viewModel.musicController::setPlaybackSpeed,
                onMixRandomSong = viewModel.musicController::playRandomSong
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MiniMusicPlayerBar(
  title: String,
  artist: String,
  isPlaying: Boolean,
  progress: Float,
  onOpenStudio: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onNext: () -> Unit
) {
  val vpnColors = LocalVpnColors.current
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onOpenStudio)
      .testTag("mini_music_player_bar"),
    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
    border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.45f))
  ) {
    Column {
      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth(),
        color = vpnColors.protectedGreen,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = "Now playing",
            tint = vpnColors.accentMagenta,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = title,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onBackground,
              maxLines = 1
            )
            Text(
              text = artist,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier.testTag("mini_player_play_pause_btn")
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = if (isPlaying) "Pause music" else "Play music",
              tint = vpnColors.protectedGreen
            )
          }
          IconButton(
            onClick = onNext,
            modifier = Modifier.testTag("mini_player_next_btn")
          ) {
            Icon(
              imageVector = Icons.Rounded.SkipNext,
              contentDescription = "Next track",
              tint = vpnColors.telemetryCyan
            )
          }
        }
      }
    }
  }
}
