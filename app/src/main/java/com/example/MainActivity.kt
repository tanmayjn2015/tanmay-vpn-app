package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOutFromFirebaseAndCredentials
import com.example.firebase.FirebaseSyncRepository
import com.example.firebase.UiState
import com.example.model.VpnSettingsState
import com.example.ui.CloudSyncViewModel
import com.example.ui.VpnViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.LocalVpnColors
import com.example.ui.theme.TanmayVpnTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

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
    runCatching {
      if (FirebaseApp.getApps(context).isEmpty()) {
        FirebaseApp.initializeApp(context)
      }
      FirebaseApp.getApps(context).isNotEmpty()
    }.getOrDefault(false)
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
      LocalVpnWorkspace(
        viewModel = viewModel,
        snackbarHostState = snackbarHostState,
        bannerMessage = "Running in Standalone Local Mode — all VPN, DNS Shield, Port Scanner & Security tools are active."
      )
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
private fun LocalVpnWorkspace(
  viewModel: VpnViewModel,
  snackbarHostState: SnackbarHostState,
  bannerMessage: String
) {
  VpnWorkspaceContent(
    viewModel = viewModel,
    snackbarHostState = snackbarHostState,
    userDisplayName = "TANMAY VPN Local Guard",
    userEmail = "On-Device Encrypted Vault",
    isCloudEnabled = false,
    isCloudSynced = false,
    localModeBanner = bannerMessage,
    cloudAuditsState = UiState.Success(emptyList()),
    cloudSpeedTestsState = UiState.Success(emptyList()),
    onRecordSpeedBenchmark = { _, _, _ -> },
    onDeleteCloudSpeedTest = {},
    onSaveCloudAudit = {},
    onDeleteCloudAudit = {},
    onSignOut = {},
    autoConnectKey = "local"
  )
}

@Composable
private fun AuthenticatedVpnWorkspace(
  user: FirebaseUser,
  viewModel: VpnViewModel
) {
  val context = LocalContext.current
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
    LocalVpnWorkspace(
      viewModel = viewModel,
      snackbarHostState = snackbarHostState,
      bannerMessage = "Cloud Firestore unavailable — running with full local VPN & DNS persistence."
    )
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

  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val isApplyingCloudState by viewModel.isApplyingCloudState.collectAsStateWithLifecycle()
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

  LaunchedEffect(profileState, configState) {
    val profile = (profileState as? UiState.Success)?.data
    val config = (configState as? UiState.Success)?.data
    if (profile != null || config != null) {
      val applied = viewModel.applyCloudSyncedState(profile, config)
      lastSyncedSettings = applied
    }
  }

  LaunchedEffect(settings, workspaceReady, isApplyingCloudState) {
    if (!workspaceReady || isApplyingCloudState) return@LaunchedEffect
    if (settings == lastSyncedSettings) return@LaunchedEffect
    delay(350L)
    if (isApplyingCloudState) return@LaunchedEffect
    lastSyncedSettings = settings
    cloudSyncViewModel.syncAllSettings(settings)
  }

  LaunchedEffect(syncNotice) {
    val msg = syncNotice ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(
      message = msg,
      duration = SnackbarDuration.Short
    )
    cloudSyncViewModel.clearSyncNotice()
  }

  val cloudProfile = (profileState as? UiState.Success)?.data

  VpnWorkspaceContent(
    viewModel = viewModel,
    snackbarHostState = snackbarHostState,
    userDisplayName = cloudProfile?.displayName ?: user.displayName.orEmpty().ifBlank { "Tanmay VPN User" },
    userEmail = cloudProfile?.email ?: user.email.orEmpty(),
    isCloudEnabled = true,
    isCloudSynced = workspaceReady,
    localModeBanner = null,
    cloudAuditsState = auditsState,
    cloudSpeedTestsState = speedBenchmarksState,
    onRecordSpeedBenchmark = cloudSyncViewModel::recordSpeedBenchmark,
    onDeleteCloudSpeedTest = cloudSyncViewModel::deleteSpeedBenchmark,
    onSaveCloudAudit = cloudSyncViewModel::recordSecurityAudit,
    onDeleteCloudAudit = cloudSyncViewModel::deleteSecurityAudit,
    onSignOut = {
      signOutFromFirebaseAndCredentials(
        credentialManager = credentialManager,
        scope = scope
      )
    },
    autoConnectKey = user.uid
  )
}
