package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.authStateFlow
import com.example.auth.signOutFromFirebaseAndCredentials
import com.example.firebase.FirebaseSyncRepository
import com.example.firebase.UiState
import com.example.model.AppDesignTheme
import com.example.model.VpnConnectionState
import com.example.model.VpnSettingsState
import com.example.ui.CloudSyncViewModel
import com.example.ui.VpnViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.SecurityCenterScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.ShieldDashboardScreen
import com.example.ui.screens.SplitTunnelAndSettingsScreen
import com.example.ui.theme.LocalVpnColors
import com.example.ui.theme.TanmayVpnTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

const val ROUTE_SHIELD = "shield"
const val ROUTE_SERVERS = "servers"
const val ROUTE_SECURITY = "security"
const val ROUTE_APPS = "apps"
const val ROUTE_PLANS = "plans"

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
    ROUTE_PLANS,
    R.string.nav_plans,
    Icons.Rounded.WorkspacePremium,
    Icons.Outlined.WorkspacePremium
  )
)

private tailrec fun Context?.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

class MainActivity : ComponentActivity() {
  private var activeViewModel: VpnViewModel? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
    )
    setContent {
      val viewModel: VpnViewModel = viewModel()
      activeViewModel = viewModel
      val settings by viewModel.settings.collectAsStateWithLifecycle()
      TanmayVpnTheme(designTheme = settings.designTheme) {
        TanmayVpnApp(viewModel = viewModel)
      }
    }
  }

  override fun onResume() {
    super.onResume()
    activeViewModel?.restorePlayPurchases()
  }
}

@Composable
fun TanmayVpnApp(viewModel: VpnViewModel = viewModel()) {
  val context = LocalContext.current
  val firebaseInitialized = remember(context) {
    runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
  }
  val auth: FirebaseAuth? = remember(firebaseInitialized) {
    if (firebaseInitialized) runCatching { Firebase.auth }.getOrNull() else null
  }
  val vpnColors = LocalVpnColors.current
  val snackbarHostState = remember { SnackbarHostState() }
  val uiNotice by viewModel.uiNotice.collectAsStateWithLifecycle()

  LaunchedEffect(uiNotice) {
    val msg = uiNotice ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(
      message = msg,
      duration = SnackbarDuration.Short
    )
    viewModel.clearUiNotice()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    // Ambient futuristic cybersecurity neon glow backdrop
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            vpnColors.telemetryCyan.copy(alpha = 0.14f),
            vpnColors.electricBlue.copy(alpha = 0.08f),
            Color.Transparent
          ),
          center = Offset(size.width * 0.18f, size.height * 0.12f),
          radius = size.maxDimension * 0.55f
        ),
        radius = size.maxDimension * 0.55f,
        center = Offset(size.width * 0.18f, size.height * 0.12f)
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            vpnColors.accentMagenta.copy(alpha = 0.12f),
            vpnColors.electricBlue.copy(alpha = 0.06f),
            Color.Transparent
          ),
          center = Offset(size.width * 0.88f, size.height * 0.84f),
          radius = size.maxDimension * 0.5f
        ),
        radius = size.maxDimension * 0.5f,
        center = Offset(size.width * 0.88f, size.height * 0.84f)
      )
    }

    if (auth == null) {
      Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
      ) { innerPadding ->
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .padding(24.dp),
          contentAlignment = Alignment.Center
        ) {
          Surface(
            modifier = Modifier
              .widthIn(max = 460.dp)
              .fillMaxWidth()
              .testTag("firebase_unavailable_card"),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = "Configuration required",
                tint = vpnColors.warningAmber
              )
              Text(
                text = "Firebase Configuration Required",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "Firebase Services (google-services.json) are not configured in this build. Add a valid Firebase Android configuration to enable Google Sign-In and Cloud Firestore sync.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    } else {
      val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
      val user = currentUser
      if (user == null) {
        Scaffold(
          containerColor = Color.Transparent,
          contentWindowInsets = WindowInsets.safeDrawing,
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
          AuthScreen(
            onAuthSuccess = { /* Reactive authStateFlow transitions automatically */ },
            modifier = Modifier.padding(innerPadding)
          )
        }
      } else {
        key(user.uid) {
          AuthenticatedVpnWorkspace(
            user = user,
            viewModel = viewModel
          )
        }
      }
    }
  }
}

@Composable
private fun AuthenticatedVpnWorkspace(
  user: FirebaseUser,
  viewModel: VpnViewModel
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val vpnColors = LocalVpnColors.current
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: ROUTE_SHIELD
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) {
    runCatching { CredentialManager.create(context) }.getOrNull()
  }

  val firestoreDb = remember(context) {
    runCatching {
      val dbId = context.getString(R.string.firestore_database_id)
      FirebaseFirestore.getInstance(dbId)
    }.getOrNull()
  }

  if (firestoreDb == null) {
    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .padding(24.dp),
        contentAlignment = Alignment.Center
      ) {
        Surface(
          modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = "Firestore unavailable",
              tint = vpnColors.warningAmber
            )
            Text(
              text = "Cloud Sync Temporarily Unavailable",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground
            )
            Text(
              text = "Unable to connect to the configured Cloud Firestore database.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
              onClick = {
                signOutFromFirebaseAndCredentials(
                  credentialManager = credentialManager,
                  scope = scope
                )
              }
            ) {
              Text("Sign Out")
            }
          }
        }
      }
    }
    return
  }

  val cloudSyncViewModel: CloudSyncViewModel = viewModel(
    key = user.uid,
    factory = viewModelFactory {
      initializer {
        CloudSyncViewModel(
          repository = FirebaseSyncRepository(firestoreDb),
          currentUserId = user.uid,
          initialDisplayName = user.displayName.orEmpty().ifBlank { "Tanmay VPN User" },
          initialEmail = user.email
        )
      }
    }
  )

  val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
  val servers by viewModel.servers.collectAsStateWithLifecycle()
  val selectedServer by viewModel.selectedServer.collectAsStateWithLifecycle()
  val isPinging by viewModel.isPingingServers.collectAsStateWithLifecycle()
  val serverSearch by viewModel.serverSearchQuery.collectAsStateWithLifecycle()
  val selectedRegion by viewModel.selectedRegion.collectAsStateWithLifecycle()
  val serverSortMode by viewModel.serverSortMode.collectAsStateWithLifecycle()
  val networkAudit by viewModel.networkAudit.collectAsStateWithLifecycle()
  val publicIpReport by viewModel.publicIpReport.collectAsStateWithLifecycle()
  val isCheckingIp by viewModel.isCheckingIp.collectAsStateWithLifecycle()
  val speedBenchmark by viewModel.speedBenchmark.collectAsStateWithLifecycle()
  val isRunningSpeedTest by viewModel.isRunningSpeedTest.collectAsStateWithLifecycle()
  val domainCheckResult by viewModel.domainCheckResult.collectAsStateWithLifecycle()
  val isInspectingDomain by viewModel.isInspectingDomain.collectAsStateWithLifecycle()
  val activePreset by viewModel.activePreset.collectAsStateWithLifecycle()
  val dnsLogs by viewModel.dnsLogs.collectAsStateWithLifecycle()
  val lastError by viewModel.lastError.collectAsStateWithLifecycle()
  val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
  val appSearch by viewModel.appSearchQuery.collectAsStateWithLifecycle()
  val diagnosticResult by viewModel.diagnosticResult.collectAsStateWithLifecycle()
  val isRunningDiagnostic by viewModel.isRunningDiagnostic.collectAsStateWithLifecycle()
  val uiNotice by viewModel.uiNotice.collectAsStateWithLifecycle()
  val billingState by viewModel.billingState.collectAsStateWithLifecycle()
  val isApplyingCloudState by viewModel.isApplyingCloudState.collectAsStateWithLifecycle()
  val dnsLatencies by viewModel.dnsLatencies.collectAsStateWithLifecycle()
  val isProbingDns by viewModel.isProbingDns.collectAsStateWithLifecycle()

  val profileState by cloudSyncViewModel.profileState.collectAsStateWithLifecycle()
  val configState by cloudSyncViewModel.configState.collectAsStateWithLifecycle()
  val auditsState by cloudSyncViewModel.auditsState.collectAsStateWithLifecycle()
  val speedBenchmarksState by cloudSyncViewModel.speedBenchmarksState.collectAsStateWithLifecycle()
  val workspaceReady by cloudSyncViewModel.workspaceReady.collectAsStateWithLifecycle()
  val syncNotice by cloudSyncViewModel.syncNotice.collectAsStateWithLifecycle()

  var lastSyncedSettings by remember(user.uid) { mutableStateOf<VpnSettingsState?>(null) }

  LaunchedEffect(user.uid) {
    cloudSyncViewModel.initializeWorkspaceIfNeeded(settings)
  }

  // Pull cloud updates into local VPN preferences cleanly
  LaunchedEffect(profileState, configState) {
    val profile = (profileState as? UiState.Success)?.data
    val config = (configState as? UiState.Success)?.data
    if (profile != null || config != null) {
      val applied = viewModel.applyCloudSyncedState(profile, config)
      lastSyncedSettings = applied
    }
  }

  // Push local preference mutations to Firestore
  LaunchedEffect(settings, workspaceReady, isApplyingCloudState) {
    if (!workspaceReady || isApplyingCloudState) return@LaunchedEffect
    if (settings == lastSyncedSettings) return@LaunchedEffect
    delay(350L)
    if (isApplyingCloudState) return@LaunchedEffect
    lastSyncedSettings = settings
    cloudSyncViewModel.syncAllSettings(settings)
  }

  val activity = context.findActivity()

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

  fun openPlaySubscriptions() {
    try {
      val uri = "https://play.google.com/store/account/subscriptions?package=${context.packageName}".toUri()
      context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: Exception) {
    }
  }

  LaunchedEffect(uiNotice) {
    val msg = uiNotice ?: return@LaunchedEffect
    val needsUpgrade = msg.contains("requires", ignoreCase = true) ||
      msg.contains("Upgrade", ignoreCase = true) ||
      msg.contains("unlocked", ignoreCase = true)
    val result = snackbarHostState.showSnackbar(
      message = msg,
      actionLabel = if (needsUpgrade) "Plans" else null,
      duration = SnackbarDuration.Short
    )
    if (result == SnackbarResult.ActionPerformed) {
      navigateToTab(ROUTE_PLANS)
    }
    viewModel.clearUiNotice()
  }

  LaunchedEffect(syncNotice) {
    val msg = syncNotice ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(
      message = msg,
      duration = SnackbarDuration.Short
    )
    cloudSyncViewModel.clearSyncNotice()
  }

  LaunchedEffect(settings.autoConnectOnLaunch, user.uid) {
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
                  val allowed = viewModel.selectServer(node, autoReconnect = true)
                  if (allowed) {
                    if (connectionState == VpnConnectionState.DISCONNECTED) {
                      startVpnFlow()
                    }
                  } else {
                    navigateToTab(ROUTE_PLANS)
                  }
                },
                onApplyPreset = viewModel::applySecurityPreset,
                onCheckPublicIp = viewModel::checkPublicIpAndLeaks,
                onToggleMalwareShield = viewModel::setMalwareShield,
                onToggleAdTracker = viewModel::setAdTrackerBlocker,
                onToggleDohDns = viewModel::setDohEncryptedDns,
                onToggleCryptoGuard = viewModel::setCryptoMinerGuard,
                onToggleKillSwitch = { enabled ->
                  if (!viewModel.setKillSwitch(enabled)) {
                    navigateToTab(ROUTE_PLANS)
                  }
                },
                onCycleTheme = {
                  val themes = AppDesignTheme.entries
                  val nextIdx = (themes.indexOf(settings.designTheme) + 1) % themes.size
                  viewModel.setDesignTheme(themes[nextIdx])
                },
                onOpenPlans = { navigateToTab(ROUTE_PLANS) },
                onRepairWifi = viewModel::repairWifiTunnel,
                onOpenSystemVpnSettings = { openSystemVpnSettings() }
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
                  val allowed = viewModel.selectServer(node, autoReconnect = true)
                  if (allowed) {
                    if (connectionState == VpnConnectionState.DISCONNECTED) {
                      startVpnFlow()
                    }
                    navigateToTab(ROUTE_SHIELD)
                  } else {
                    navigateToTab(ROUTE_PLANS)
                  }
                },
                onToggleFavorite = viewModel::toggleFavorite,
                onQuickestServer = {
                  viewModel.selectQuickestServer()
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
                cloudAuditsState = auditsState,
                cloudSpeedTestsState = speedBenchmarksState,
                onRunDiagnostic = viewModel::runSecurityDiagnostic,
                onRunSpeedTest = {
                  viewModel.runSpeedBenchmark { result ->
                    cloudSyncViewModel.recordSpeedBenchmark(
                      result = result,
                      serverLabel = selectedServer.fullName,
                      protocol = settings.protocol
                    )
                  }
                },
                onDeleteCloudSpeedTest = cloudSyncViewModel::deleteSpeedBenchmark,
                onInspectDomain = viewModel::inspectDomain,
                onProbeDnsResolvers = viewModel::probeDnsResolvers,
                onShareDiagnosticReport = {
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
                },
                onSaveCloudAudit = { cloudSyncViewModel.recordSecurityAudit(networkAudit) },
                onDeleteCloudAudit = cloudSyncViewModel::deleteSecurityAudit,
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
                  if (!viewModel.setKillSwitch(enabled)) {
                    navigateToTab(ROUTE_PLANS)
                  }
                },
                onSetDnsLeakProtection = viewModel::setDnsLeakProtection,
                onSetIpv6LeakGuard = viewModel::setIpv6LeakGuard,
                onSetProtocol = { proto ->
                  if (!viewModel.setProtocol(proto)) {
                    navigateToTab(ROUTE_PLANS)
                  }
                },
                onSetDnsResolver = viewModel::setDnsResolver,
                onAddBlockedDomain = viewModel::addCustomBlockedDomain,
                onRemoveBlockedDomain = viewModel::removeCustomBlockedDomain,
                onAddAllowedDomain = viewModel::addCustomAllowedDomain,
                onRemoveAllowedDomain = viewModel::removeCustomAllowedDomain,
                onClearLogs = viewModel::clearDnsLogs
              )
            }

            composable(ROUTE_APPS) {
              val cloudProfile = (profileState as? UiState.Success)?.data
              SplitTunnelAndSettingsScreen(
                settings = settings,
                userDisplayName = cloudProfile?.displayName
                  ?: user.displayName.orEmpty().ifBlank { "Tanmay VPN User" },
                userEmail = cloudProfile?.email ?: user.email.orEmpty(),
                isCloudSynced = workspaceReady,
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
                  signOutFromFirebaseAndCredentials(
                    credentialManager = credentialManager,
                    scope = scope
                  )
                }
              )
            }

            composable(ROUTE_PLANS) {
              PlansScreen(
                currentTier = settings.subscriptionTier,
                billingCycle = settings.billingCycle,
                billingState = billingState,
                onSelectBillingCycle = viewModel::setBillingCycle,
                onBuyViaGooglePlay = { tier ->
                  if (activity != null) {
                    viewModel.launchPlayPurchase(activity, tier)
                  }
                },
                onRestorePurchases = viewModel::restorePlayPurchases,
                onManagePlaySubscriptions = { openPlaySubscriptions() }
              )
            }
          }
        }
      }
    }
  }
}
