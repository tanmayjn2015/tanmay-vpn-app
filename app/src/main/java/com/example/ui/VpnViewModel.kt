package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.VpnService
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.DeviceAdminSecurity
import com.example.auth.DeviceHardwareInfo
import com.example.automation.AutoPilotEvent
import com.example.automation.AutoPilotProfile
import com.example.automation.AutoPilotSettings
import com.example.automation.AutoPilotUiState
import com.example.automation.VpnAutoPilotEngine
import com.example.data.CyberNetworkTools
import com.example.data.NetworkSecurityAuditor
import com.example.data.VpnPreferencesRepository
import com.example.data.VpnServerCatalog
import com.example.firebase.CloudUserProfile
import com.example.firebase.CloudVpnConfig
import com.example.model.AdminAuditEvent
import com.example.model.AppDesignTheme
import com.example.model.BillingCycle
import com.example.model.CryptoHashReport
import com.example.model.DnsAction
import com.example.model.DnsResolverOption
import com.example.model.DohLookupReport
import com.example.model.DomainCheckResult
import com.example.model.HostStabilityReport
import com.example.model.HttpSecurityHeaderReport
import com.example.model.InstalledAppInfo
import com.example.model.LanGatewayInfo
import com.example.model.NetworkSecurityAudit
import com.example.model.PassphraseAuditReport
import com.example.model.PortScanReport
import com.example.model.PublicIpReport
import com.example.model.SecurityPreset
import com.example.model.ServerFeatureFilter
import com.example.model.ServerRegion
import com.example.model.ServerSortMode
import com.example.model.SpeedBenchmarkResult
import com.example.model.SubnetAnalysisReport
import com.example.model.SubscriptionTier
import com.example.model.TlsCertReport
import com.example.model.UrlSafetyReport
import com.example.model.VpnConnectionState
import com.example.model.VpnProtocol
import com.example.model.VpnServerNode
import com.example.model.VpnSettingsState
import com.example.music.MusicPlayerController
import com.example.music.MusicPlayerUiState
import com.example.vpn.TanmayVpnService
import com.example.vpn.ThreatBlocklist
import com.example.vpn.VpnRuntimeController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VpnViewModel(application: Application) : AndroidViewModel(application) {

  private val appContext = application.applicationContext
  private val prefsRepo = VpnPreferencesRepository(appContext)

  private val _servers = MutableStateFlow(VpnServerCatalog.defaultNodes)
  val servers: StateFlow<List<VpnServerNode>> = _servers

  private val _isPingingServers = MutableStateFlow(false)
  val isPingingServers: StateFlow<Boolean> = _isPingingServers

  private val _serverSearchQuery = MutableStateFlow("")
  val serverSearchQuery: StateFlow<String> = _serverSearchQuery

  private val _selectedRegion = MutableStateFlow(ServerRegion.ALL)
  val selectedRegion: StateFlow<ServerRegion> = _selectedRegion

  private val _serverSortMode = MutableStateFlow(ServerSortMode.RECOMMENDED)
  val serverSortMode: StateFlow<ServerSortMode> = _serverSortMode

  private val _selectedFeatureFilter = MutableStateFlow(ServerFeatureFilter.ALL)
  val selectedFeatureFilter: StateFlow<ServerFeatureFilter> = _selectedFeatureFilter

  private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
  val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps

  private val _appSearchQuery = MutableStateFlow("")
  val appSearchQuery: StateFlow<String> = _appSearchQuery

  private val _diagnosticResult = MutableStateFlow<String?>(null)
  val diagnosticResult: StateFlow<String?> = _diagnosticResult

  private val _isRunningDiagnostic = MutableStateFlow(false)
  val isRunningDiagnostic: StateFlow<Boolean> = _isRunningDiagnostic

  private val _publicIpReport = MutableStateFlow<PublicIpReport?>(null)
  val publicIpReport: StateFlow<PublicIpReport?> = _publicIpReport

  private val _isCheckingIp = MutableStateFlow(false)
  val isCheckingIp: StateFlow<Boolean> = _isCheckingIp

  private val _speedBenchmark = MutableStateFlow<SpeedBenchmarkResult?>(null)
  val speedBenchmark: StateFlow<SpeedBenchmarkResult?> = _speedBenchmark

  private val _isRunningSpeedTest = MutableStateFlow(false)
  val isRunningSpeedTest: StateFlow<Boolean> = _isRunningSpeedTest

  private val _domainCheckResult = MutableStateFlow<DomainCheckResult?>(null)
  val domainCheckResult: StateFlow<DomainCheckResult?> = _domainCheckResult

  private val _isInspectingDomain = MutableStateFlow(false)
  val isInspectingDomain: StateFlow<Boolean> = _isInspectingDomain

  private val _portScanReport = MutableStateFlow<PortScanReport?>(null)
  val portScanReport: StateFlow<PortScanReport?> = _portScanReport

  private val _isScanningPorts = MutableStateFlow(false)
  val isScanningPorts: StateFlow<Boolean> = _isScanningPorts

  private val _tlsCertReport = MutableStateFlow<TlsCertReport?>(null)
  val tlsCertReport: StateFlow<TlsCertReport?> = _tlsCertReport

  private val _isInspectingTls = MutableStateFlow(false)
  val isInspectingTls: StateFlow<Boolean> = _isInspectingTls

  private val _hostStabilityReport = MutableStateFlow<HostStabilityReport?>(null)
  val hostStabilityReport: StateFlow<HostStabilityReport?> = _hostStabilityReport

  private val _isProbingStability = MutableStateFlow(false)
  val isProbingStability: StateFlow<Boolean> = _isProbingStability

  private val _lanGatewayInfo = MutableStateFlow(
    LanGatewayInfo("checking", emptyList(), "Auto", emptyList(), "None")
  )
  val lanGatewayInfo: StateFlow<LanGatewayInfo> = _lanGatewayInfo

  private val _generatedPassphrase = MutableStateFlow(CyberNetworkTools.generateSecurePassphrase())
  val generatedPassphrase: StateFlow<String> = _generatedPassphrase

  private val _passphraseAudit = MutableStateFlow(
    CyberNetworkTools.auditPassphraseStrength(_generatedPassphrase.value)
  )
  val passphraseAudit: StateFlow<PassphraseAuditReport> = _passphraseAudit

  private val _subnetReport = MutableStateFlow<SubnetAnalysisReport?>(
    CyberNetworkTools.analyzeSubnetCidr("10.8.0.0/24").getOrNull()
  )
  val subnetReport: StateFlow<SubnetAnalysisReport?> = _subnetReport

  private val _dohLookupReport = MutableStateFlow<DohLookupReport?>(null)
  val dohLookupReport: StateFlow<DohLookupReport?> = _dohLookupReport

  private val _isLookingUpDoh = MutableStateFlow(false)
  val isLookingUpDoh: StateFlow<Boolean> = _isLookingUpDoh

  private val _httpHeaderReport = MutableStateFlow<HttpSecurityHeaderReport?>(null)
  val httpHeaderReport: StateFlow<HttpSecurityHeaderReport?> = _httpHeaderReport

  private val _isAuditingHeaders = MutableStateFlow(false)
  val isAuditingHeaders: StateFlow<Boolean> = _isAuditingHeaders

  private val _urlSafetyReport = MutableStateFlow<UrlSafetyReport?>(null)
  val urlSafetyReport: StateFlow<UrlSafetyReport?> = _urlSafetyReport

  private val _cryptoHashReport = MutableStateFlow<CryptoHashReport?>(
    CyberNetworkTools.computeSecurityHashes("TANMAY-VPN-SHIELD")
  )
  val cryptoHashReport: StateFlow<CryptoHashReport?> = _cryptoHashReport

  private val _activePreset = MutableStateFlow<SecurityPreset?>(SecurityPreset.BALANCED)
  val activePreset: StateFlow<SecurityPreset?> = _activePreset

  private val _isApplyingCloudState = MutableStateFlow(false)
  val isApplyingCloudState: StateFlow<Boolean> = _isApplyingCloudState

  private val _dnsLatencies = MutableStateFlow<Map<DnsResolverOption, Int?>>(emptyMap())
  val dnsLatencies: StateFlow<Map<DnsResolverOption, Int?>> = _dnsLatencies

  private val _isProbingDns = MutableStateFlow(false)
  val isProbingDns: StateFlow<Boolean> = _isProbingDns

  private val _uiNotice = MutableStateFlow<String?>(null)
  val uiNotice: StateFlow<String?> = _uiNotice

  private val _autoPilotRuntime = MutableStateFlow(AutoPilotUiState())
  private val _autoPilotOverride = MutableStateFlow<AutoPilotSettings?>(null)
  private var nextAutoPilotEventId = 1L

  val autoPilotSettings: StateFlow<AutoPilotSettings> = combine(
    prefsRepo.autoPilotFlow,
    _autoPilotOverride
  ) { persisted, override ->
    override ?: persisted
  }.stateIn(viewModelScope, SharingStarted.Eagerly, AutoPilotSettings())

  val musicController = MusicPlayerController(
    context = appContext,
    scope = viewModelScope,
    onNotice = { message -> _uiNotice.value = message }
  )
  val musicState: StateFlow<MusicPlayerUiState> = musicController.uiState

  private val _signedInAccountEmail = MutableStateFlow("")
  val signedInAccountEmail: StateFlow<String> = _signedInAccountEmail

  private val _isFirebaseGoogleSignedIn = MutableStateFlow(false)
  val isFirebaseGoogleSignedIn: StateFlow<Boolean> = _isFirebaseGoogleSignedIn

  private val _isAdminEmailAuthorized = MutableStateFlow(false)
  val isAdminEmailAuthorized: StateFlow<Boolean> = _isAdminEmailAuthorized

  private val _isAdminSessionUnlocked = MutableStateFlow(false)
  val isAdminSessionUnlocked: StateFlow<Boolean> = _isAdminSessionUnlocked

  private val _currentDeviceInfo = MutableStateFlow(
    DeviceAdminSecurity.inspectCurrentDevice(appContext)
  )
  val currentDeviceInfo: StateFlow<DeviceHardwareInfo> = _currentDeviceInfo

  private val _adminAuthError = MutableStateFlow<String?>(null)
  val adminAuthError: StateFlow<String?> = _adminAuthError

  private val _adminAuditLog = MutableStateFlow<List<AdminAuditEvent>>(emptyList())
  val adminAuditLog: StateFlow<List<AdminAuditEvent>> = _adminAuditLog

  private var failedAdminAttempts = 0
  private var adminLockoutUntilMs = 0L
  private var nextAuditEventId = 1L

  val customRelays: StateFlow<List<VpnServerNode>> = prefsRepo.customRelaysFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val settings: StateFlow<VpnSettingsState> = prefsRepo.settingsFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, VpnSettingsState())

  val autoPilotState: StateFlow<AutoPilotUiState> = combine(
    autoPilotSettings,
    _autoPilotRuntime
  ) { persistedSettings, runtime ->
    val status = if (!persistedSettings.enabled) {
      "Paused (Manual Mode)"
    } else if (runtime.isSweeping) {
      "Running Smart Sweep..."
    } else {
      "${persistedSettings.profile.label} Active"
    }
    runtime.copy(
      settings = persistedSettings,
      statusLabel = status
    )
  }.stateIn(viewModelScope, SharingStarted.Eagerly, AutoPilotUiState())

  val connectionState = VpnRuntimeController.connectionState
  val telemetry = VpnRuntimeController.telemetry
  val dnsLogs = VpnRuntimeController.dnsLogs
  val lastError = VpnRuntimeController.lastError

  private val safeCoroutineHandler = CoroutineExceptionHandler { _, throwable ->
    if (throwable !is CancellationException) {
      _uiNotice.value = throwable.localizedMessage ?: "An unexpected operation error occurred"
    }
  }

  private val _networkAudit = MutableStateFlow(
    NetworkSecurityAudit(
      transportLabel = "Checking Network...",
      isWifiConnected = false,
      isInternetValidated = false,
      isVpnTransportActive = false,
      hasCaptivePortal = false,
      isMetered = false,
      underlyingDnsLabel = DnsResolverOption.QUAD9.primaryIp,
      interfaceName = "checking",
      securityScore = 50,
      activeProtectionsCount = 5,
      totalProtectionsCount = 10,
      statusMessage = "Initializing network perimeter...",
      recommendations = listOf("Analyzing Wi-Fi, DNS & VPN routes...")
    )
  )
  val networkAudit: StateFlow<NetworkSecurityAudit> = _networkAudit

  val selectedServer: StateFlow<VpnServerNode> = combine(settings, servers) { cfg, list ->
    list.firstOrNull { it.id == cfg.selectedServerId } ?: list.first()
  }.stateIn(viewModelScope, SharingStarted.Eagerly, VpnServerCatalog.defaultNodes.first())

  init {
    viewModelScope.launch(safeCoroutineHandler) {
      customRelays.collect { extras ->
        val existingPings = _servers.value.associate { it.id to it.latencyMs }
        val combined = (extras + VpnServerCatalog.defaultNodes)
          .distinctBy { it.id }
          .map { node -> node.copy(latencyMs = existingPings[node.id] ?: node.latencyMs) }
        _servers.value = combined
      }
    }

    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      combine(connectionState, settings) { conn, cfg -> conn to cfg }
        .collect { (conn, cfg) ->
          _networkAudit.value = NetworkSecurityAuditor.inspectCurrentNetwork(appContext, conn, cfg)
          _lanGatewayInfo.value = NetworkSecurityAuditor.inspectLanGateway(appContext)
        }
    }

    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      while (isActive) {
        delay(4000L)
        _networkAudit.value = NetworkSecurityAuditor.inspectCurrentNetwork(
          appContext,
          connectionState.value,
          settings.value
        )
        _lanGatewayInfo.value = NetworkSecurityAuditor.inspectLanGateway(appContext)
      }
    }

    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      settings.collect { cfg ->
        _installedApps.value =
          NetworkSecurityAuditor.queryLaunchableApps(appContext, cfg.bypassedPackages)
      }
    }

    pingAllServers()
    probeDnsResolvers()

    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      delay(3_000L)
      while (isActive) {
        if (autoPilotSettings.value.enabled) {
          executeAutoPilotSweep(manualTrigger = false)
        }
        delay(18_000L)
      }
    }
  }

  fun clearUiNotice() {
    _uiNotice.value = null
  }

  fun applyCloudSyncedState(
    profile: CloudUserProfile?,
    config: CloudVpnConfig?
  ): VpnSettingsState {
    val current = settings.value
    val next = VpnSettingsState(
      selectedServerId = config?.selectedServerId?.ifBlank { current.selectedServerId }
        ?: current.selectedServerId,
      protocol = config?.resolvedProtocol() ?: current.protocol,
      dnsResolver = config?.resolvedDnsResolver() ?: current.dnsResolver,
      malwareShieldEnabled = config?.malwareShieldEnabled ?: current.malwareShieldEnabled,
      adTrackerBlockerEnabled = config?.adTrackerBlockerEnabled ?: current.adTrackerBlockerEnabled,
      phishingGuardEnabled = config?.phishingGuardEnabled ?: current.phishingGuardEnabled,
      cryptoMinerGuardEnabled = config?.cryptoMinerGuardEnabled ?: current.cryptoMinerGuardEnabled,
      socialTrackerBlockerEnabled = config?.socialTrackerBlockerEnabled ?: current.socialTrackerBlockerEnabled,
      familySafeFilterEnabled = config?.familySafeFilterEnabled ?: current.familySafeFilterEnabled,
      dohEncryptedDnsEnabled = config?.dohEncryptedDnsEnabled ?: current.dohEncryptedDnsEnabled,
      killSwitchEnabled = config?.killSwitchEnabled ?: current.killSwitchEnabled,
      dnsLeakProtectionEnabled = config?.dnsLeakProtectionEnabled ?: current.dnsLeakProtectionEnabled,
      ipv6LeakGuardEnabled = config?.ipv6LeakGuardEnabled ?: current.ipv6LeakGuardEnabled,
      autoConnectOnLaunch = config?.autoConnectOnLaunch ?: current.autoConnectOnLaunch,
      mtuSize = config?.mtuSize ?: current.mtuSize,
      favoriteServerIds = config?.favoriteServerIds?.toSet() ?: current.favoriteServerIds,
      bypassedPackages = config?.bypassedPackages?.toSet() ?: current.bypassedPackages,
      customBlockedDomains = config?.customBlockedDomains?.toSet() ?: current.customBlockedDomains,
      customAllowedDomains = config?.customAllowedDomains?.toSet() ?: current.customAllowedDomains,
      designTheme = profile?.resolvedTheme() ?: current.designTheme,
      subscriptionTier = profile?.resolvedTier() ?: current.subscriptionTier,
      billingCycle = profile?.resolvedBillingCycle() ?: current.billingCycle
    )
    if (next != current) {
      viewModelScope.launch {
        _isApplyingCloudState.value = true
        try {
          prefsRepo.applyCloudState(
            selectedServerId = next.selectedServerId,
            protocol = next.protocol,
            dnsResolver = next.dnsResolver,
            malwareShieldEnabled = next.malwareShieldEnabled,
            adTrackerBlockerEnabled = next.adTrackerBlockerEnabled,
            phishingGuardEnabled = next.phishingGuardEnabled,
            cryptoMinerGuardEnabled = next.cryptoMinerGuardEnabled,
            socialTrackerBlockerEnabled = next.socialTrackerBlockerEnabled,
            familySafeFilterEnabled = next.familySafeFilterEnabled,
            dohEncryptedDnsEnabled = next.dohEncryptedDnsEnabled,
            killSwitchEnabled = next.killSwitchEnabled,
            dnsLeakProtectionEnabled = next.dnsLeakProtectionEnabled,
            ipv6LeakGuardEnabled = next.ipv6LeakGuardEnabled,
            autoConnectOnLaunch = next.autoConnectOnLaunch,
            mtuSize = next.mtuSize,
            favoriteServerIds = next.favoriteServerIds,
            bypassedPackages = next.bypassedPackages,
            customBlockedDomains = next.customBlockedDomains,
            customAllowedDomains = next.customAllowedDomains,
            designTheme = next.designTheme,
            subscriptionTier = next.subscriptionTier,
            billingCycle = next.billingCycle
          )
        } finally {
          _isApplyingCloudState.value = false
        }
      }
    }
    return next
  }

  fun prepareVpnIntent(): Intent? = runCatching { VpnService.prepare(appContext) }.getOrNull()

  fun connectVpn() {
    if (settings.value.maintenanceLockdown) {
      _uiNotice.value = "Maintenance Lockdown is enabled in Admin Panel. Disable it to connect."
      return
    }
    if (prepareVpnIntent() != null) {
      _uiNotice.value = "Grant Android VPN permission to activate the tunnel."
      return
    }
    val server = selectedServer.value
    val intent = Intent(appContext, TanmayVpnService::class.java).apply {
      action = TanmayVpnService.ACTION_CONNECT
      putExtra(TanmayVpnService.EXTRA_SERVER_NAME, server.fullName)
    }
    startVpnServiceSafely(intent, foreground = true)
  }

  fun disconnectVpn() {
    val intent = Intent(appContext, TanmayVpnService::class.java).apply {
      action = TanmayVpnService.ACTION_DISCONNECT
    }
    startVpnServiceSafely(intent, foreground = false)
  }

  private fun startVpnServiceSafely(intent: Intent, foreground: Boolean) {
    try {
      if (foreground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        appContext.startForegroundService(intent)
      } else {
        appContext.startService(intent)
      }
    } catch (e: Exception) {
      VpnRuntimeController.updateConnectionState(
        VpnConnectionState.ERROR,
        e.localizedMessage ?: "Unable to control VPN service"
      )
      _uiNotice.value = "Unable to update VPN service state: ${e.localizedMessage ?: "try again"}"
    }
  }

  fun repairWifiTunnel() {
    viewModelScope.launch(safeCoroutineHandler) {
      _isRunningDiagnostic.value = true
      try {
        if (connectionState.value == VpnConnectionState.CONNECTED && prepareVpnIntent() == null) {
          val intent = Intent(appContext, TanmayVpnService::class.java).apply {
            action = TanmayVpnService.ACTION_RELOAD
            putExtra(TanmayVpnService.EXTRA_SERVER_NAME, selectedServer.value.fullName)
          }
          startVpnServiceSafely(intent, foreground = true)
          delay(600L)
        }
        val (_, message) = NetworkSecurityAuditor.runLiveSecurityDiagnostic()
        _diagnosticResult.value = message
        val freshAudit = withContext(Dispatchers.IO) {
          NetworkSecurityAuditor.inspectCurrentNetwork(
            appContext,
            connectionState.value,
            settings.value
          )
        }
        _networkAudit.value = freshAudit
        _uiNotice.value = "Wi-Fi DNS & tunnel routes refreshed"
      } finally {
        _isRunningDiagnostic.value = false
      }
      pingAllServers()
      probeDnsResolvers()
    }
  }

  fun checkPublicIpAndLeaks() {
    if (_isCheckingIp.value) return
    viewModelScope.launch(safeCoroutineHandler) {
      _isCheckingIp.value = true
      try {
        val audit = withContext(Dispatchers.IO) {
          NetworkSecurityAuditor.inspectCurrentNetwork(
            appContext,
            connectionState.value,
            settings.value
          )
        }
        _networkAudit.value = audit
        CyberNetworkTools.fetchPublicIpReport(audit, settings.value, connectionState.value)
          .onSuccess { report ->
            _publicIpReport.value = report
          }
          .onFailure { err ->
            _uiNotice.value = "IP check failed: ${err.localizedMessage ?: "Check connection"}"
          }
      } finally {
        _isCheckingIp.value = false
      }
    }
  }

  fun runSpeedBenchmark(onCompleted: (SpeedBenchmarkResult) -> Unit = {}) {
    if (_isRunningSpeedTest.value) return
    viewModelScope.launch(safeCoroutineHandler) {
      _isRunningSpeedTest.value = true
      try {
        CyberNetworkTools.runLiveSpeedBenchmark()
          .onSuccess { result ->
            _speedBenchmark.value = result
            onCompleted(result)
          }
          .onFailure { err ->
            _uiNotice.value = "Speed test failed: ${err.localizedMessage ?: "Network unreachable"}"
          }
      } finally {
        _isRunningSpeedTest.value = false
      }
    }
  }

  fun inspectDomain(domain: String) {
    if (_isInspectingDomain.value) return
    viewModelScope.launch(safeCoroutineHandler) {
      _isInspectingDomain.value = true
      try {
        _domainCheckResult.value = CyberNetworkTools.inspectDomainThreat(domain, settings.value)
      } finally {
        _isInspectingDomain.value = false
      }
    }
  }

  fun applySecurityPreset(preset: SecurityPreset) {
    _activePreset.value = preset
    viewModelScope.launch {
      when (preset) {
        SecurityPreset.BALANCED -> {
          prefsRepo.setMalwareShield(true)
          prefsRepo.setPhishingGuard(true)
          prefsRepo.setAdTrackerBlocker(true)
          prefsRepo.setCryptoMinerGuard(true)
          prefsRepo.setSocialTrackerBlocker(false)
          prefsRepo.setFamilySafeFilter(false)
          prefsRepo.setDohEncryptedDns(true)
          prefsRepo.setDnsLeakProtection(true)
          prefsRepo.setDnsResolver(DnsResolverOption.QUAD9)
          _uiNotice.value = "Applied Balanced Shield preset"
        }
        SecurityPreset.STEALTH_FORTRESS -> {
          prefsRepo.setMalwareShield(true)
          prefsRepo.setPhishingGuard(true)
          prefsRepo.setAdTrackerBlocker(true)
          prefsRepo.setCryptoMinerGuard(true)
          prefsRepo.setSocialTrackerBlocker(true)
          prefsRepo.setDohEncryptedDns(true)
          prefsRepo.setDnsLeakProtection(true)
          prefsRepo.setIpv6LeakGuard(true)
          prefsRepo.setKillSwitch(true)
          prefsRepo.setDnsResolver(DnsResolverOption.ADGUARD)
          _uiNotice.value = "Applied Stealth Fortress (DoH + Kill Switch + Social + Crypto Guard)"
        }
        SecurityPreset.GAMING_LOW_PING -> {
          prefsRepo.setMalwareShield(true)
          prefsRepo.setPhishingGuard(true)
          prefsRepo.setAdTrackerBlocker(false)
          prefsRepo.setCryptoMinerGuard(true)
          prefsRepo.setDohEncryptedDns(false)
          prefsRepo.setMtuSize(1400)
          prefsRepo.setDnsResolver(DnsResolverOption.CLOUDFLARE)
          selectQuickestServer()
          _uiNotice.value = "Applied Gaming Turbo (Low-latency DNS & fastest node)"
        }
        SecurityPreset.PUBLIC_WIFI_LOCKDOWN -> {
          prefsRepo.setMalwareShield(true)
          prefsRepo.setPhishingGuard(true)
          prefsRepo.setAdTrackerBlocker(true)
          prefsRepo.setCryptoMinerGuard(true)
          prefsRepo.setDohEncryptedDns(true)
          prefsRepo.setDnsLeakProtection(true)
          prefsRepo.setIpv6LeakGuard(true)
          prefsRepo.setKillSwitch(true)
          prefsRepo.setDnsResolver(DnsResolverOption.QUAD9)
          _uiNotice.value = "Applied Public Wi-Fi Lockdown with Strict Kill Switch"
        }
      }
      if (connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
  }

  fun selectServer(server: VpnServerNode, autoReconnect: Boolean = true): Boolean {
    viewModelScope.launch {
      prefsRepo.setSelectedServer(server.id)
      prefsRepo.setDnsResolver(server.suggestedDns)
      if (autoReconnect && connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
    return true
  }

  fun selectQuickestServer() {
    val allowed = _servers.value
    val fastest = allowed
      .filter { it.latencyMs != null }
      .minByOrNull { it.latencyMs ?: Int.MAX_VALUE }
      ?: allowed.first()
    selectServer(fastest, autoReconnect = true)
  }

  fun toggleFavorite(serverId: String) {
    viewModelScope.launch { prefsRepo.toggleFavoriteServer(serverId) }
  }

  fun updateServerSearch(query: String) {
    _serverSearchQuery.value = query
  }

  fun updateSelectedRegion(region: ServerRegion) {
    _selectedRegion.value = region
  }

  fun updateServerSortMode(mode: ServerSortMode) {
    _serverSortMode.value = mode
  }

  fun updateAppSearch(query: String) {
    _appSearchQuery.value = query
  }

  fun pingAllServers() {
    if (_isPingingServers.value) return
    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      _isPingingServers.value = true
      try {
        val currentList = _servers.value
        val updated = currentList.map { node ->
          async(Dispatchers.IO) {
            val latency = VpnServerCatalog.measureTcpLatencyMs(node.hostAddress, node.pingPort)
            node.copy(latencyMs = latency)
          }
        }.awaitAll()
        _servers.value = updated
      } finally {
        _isPingingServers.value = false
      }
    }
  }

  fun setProtocol(protocol: VpnProtocol): Boolean {
    viewModelScope.launch {
      prefsRepo.setProtocol(protocol)
      if (connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
    return true
  }

  fun setDnsResolver(resolver: DnsResolverOption) {
    viewModelScope.launch {
      prefsRepo.setDnsResolver(resolver)
      if (connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
  }

  fun setMalwareShield(enabled: Boolean) {
    _activePreset.value = null
    viewModelScope.launch { prefsRepo.setMalwareShield(enabled) }
  }

  fun setAdTrackerBlocker(enabled: Boolean) {
    _activePreset.value = null
    viewModelScope.launch { prefsRepo.setAdTrackerBlocker(enabled) }
  }

  fun setPhishingGuard(enabled: Boolean) {
    _activePreset.value = null
    viewModelScope.launch { prefsRepo.setPhishingGuard(enabled) }
  }

  fun setCryptoMinerGuard(enabled: Boolean) {
    _activePreset.value = null
    viewModelScope.launch { prefsRepo.setCryptoMinerGuard(enabled) }
  }

  fun setSocialTrackerBlocker(enabled: Boolean) {
    _activePreset.value = null
    viewModelScope.launch { prefsRepo.setSocialTrackerBlocker(enabled) }
  }

  fun setFamilySafeFilter(enabled: Boolean) {
    _activePreset.value = null
    viewModelScope.launch { prefsRepo.setFamilySafeFilter(enabled) }
  }

  fun setDohEncryptedDns(enabled: Boolean) {
    _activePreset.value = null
    viewModelScope.launch { prefsRepo.setDohEncryptedDns(enabled) }
  }

  fun setKillSwitch(enabled: Boolean): Boolean {
    _activePreset.value = null
    viewModelScope.launch {
      prefsRepo.setKillSwitch(enabled)
      if (connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
    return true
  }

  fun setDnsLeakProtection(enabled: Boolean) {
    _activePreset.value = null
    viewModelScope.launch { prefsRepo.setDnsLeakProtection(enabled) }
  }

  fun setIpv6LeakGuard(enabled: Boolean) {
    _activePreset.value = null
    viewModelScope.launch {
      prefsRepo.setIpv6LeakGuard(enabled)
      if (connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
  }

  fun setAutoConnect(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setAutoConnect(enabled) }
  }

  fun setMtuSize(mtu: Int) {
    viewModelScope.launch {
      prefsRepo.setMtuSize(mtu)
      if (connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
  }

  fun toggleAppBypass(packageName: String) {
    viewModelScope.launch {
      prefsRepo.toggleBypassedPackage(packageName)
      _installedApps.update { list ->
        list.map { app ->
          if (app.packageName == packageName) app.copy(isBypassed = !app.isBypassed) else app
        }
      }
      if (connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
  }

  fun addCustomBlockedDomain(domain: String) {
    viewModelScope.launch { prefsRepo.addCustomBlockedDomain(domain) }
  }

  fun removeCustomBlockedDomain(domain: String) {
    viewModelScope.launch { prefsRepo.removeCustomBlockedDomain(domain) }
  }

  fun addCustomAllowedDomain(domain: String) {
    viewModelScope.launch { prefsRepo.addCustomAllowedDomain(domain) }
  }

  fun removeCustomAllowedDomain(domain: String) {
    viewModelScope.launch { prefsRepo.removeCustomAllowedDomain(domain) }
  }

  fun setDesignTheme(theme: AppDesignTheme) {
    viewModelScope.launch { prefsRepo.setDesignTheme(theme) }
  }

  fun setSubscriptionTier(tier: SubscriptionTier, silent: Boolean = false) {
    viewModelScope.launch {
      prefsRepo.setSubscriptionTier(tier)
      if (!silent) {
        _uiNotice.value = "All-Free Shield active (${tier.badgeLabel})"
      }
      if (connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
  }

  fun setBillingCycle(cycle: BillingCycle) {
    viewModelScope.launch { prefsRepo.setBillingCycle(cycle) }
  }

  fun clearDnsLogs() {
    VpnRuntimeController.clearLogs()
  }

  fun probeDnsResolvers() {
    if (_isProbingDns.value) return
    viewModelScope.launch(safeCoroutineHandler) {
      _isProbingDns.value = true
      try {
        _dnsLatencies.value = CyberNetworkTools.probeAllDnsResolvers()
      } finally {
        _isProbingDns.value = false
      }
    }
  }

  fun buildShareableSecurityReport(): String {
    return CyberNetworkTools.buildDiagnosticShareReport(
      connectionState = connectionState.value,
      selectedServer = selectedServer.value,
      settings = settings.value,
      audit = networkAudit.value,
      dnsLogs = dnsLogs.value,
      publicIpReport = publicIpReport.value,
      speedBenchmark = speedBenchmark.value
    )
  }

  fun buildSelectedWireGuardConfig(): String {
    return CyberNetworkTools.buildWireGuardConfigTemplate(
      node = selectedServer.value,
      settings = settings.value
    )
  }

  fun runSecurityDiagnostic() {
    if (_isRunningDiagnostic.value) return
    viewModelScope.launch(safeCoroutineHandler) {
      _isRunningDiagnostic.value = true
      try {
        val (_, message) = NetworkSecurityAuditor.runLiveSecurityDiagnostic()
        _diagnosticResult.value = message
        val freshAudit = withContext(Dispatchers.IO) {
          NetworkSecurityAuditor.inspectCurrentNetwork(
            appContext,
            connectionState.value,
            settings.value
          )
        }
        _networkAudit.value = freshAudit
        _lanGatewayInfo.value = withContext(Dispatchers.IO) {
          NetworkSecurityAuditor.inspectLanGateway(appContext)
        }
      } finally {
        _isRunningDiagnostic.value = false
      }
    }
  }

  fun updateSelectedFeatureFilter(filter: ServerFeatureFilter) {
    _selectedFeatureFilter.value = filter
  }

  fun selectRandomServer() {
    val currentId = settings.value.selectedServerId
    val eligible = _servers.value
    val nextNode = eligible.filter { it.id != currentId }.randomOrNull()
      ?: eligible.first()
    selectServer(nextNode, autoReconnect = true)
    _uiNotice.value = "Privacy Hop switched to ${nextNode.fullName}"
  }

  fun scanHostPorts(host: String) {
    if (_isScanningPorts.value) return
    viewModelScope.launch(safeCoroutineHandler) {
      _isScanningPorts.value = true
      try {
        CyberNetworkTools.scanHostPorts(host)
          .onSuccess { _portScanReport.value = it }
          .onFailure { err ->
            _uiNotice.value = err.localizedMessage ?: "Port scan failed"
          }
      } finally {
        _isScanningPorts.value = false
      }
    }
  }

  fun inspectTlsCertificate(host: String) {
    if (_isInspectingTls.value) return
    viewModelScope.launch(safeCoroutineHandler) {
      _isInspectingTls.value = true
      try {
        CyberNetworkTools.inspectTlsCertificate(host)
          .onSuccess { _tlsCertReport.value = it }
          .onFailure { err ->
            _uiNotice.value = "TLS inspection error: ${err.localizedMessage ?: "Handshake failed"}"
          }
      } finally {
        _isInspectingTls.value = false
      }
    }
  }

  fun runHostStabilityProbe(host: String) {
    if (_isProbingStability.value) return
    viewModelScope.launch(safeCoroutineHandler) {
      _isProbingStability.value = true
      try {
        CyberNetworkTools.runHostStabilityProbe(host)
          .onSuccess { _hostStabilityReport.value = it }
          .onFailure { err ->
            _uiNotice.value = err.localizedMessage ?: "Host probe failed"
          }
      } finally {
        _isProbingStability.value = false
      }
    }
  }

  fun analyzeSubnet(rawCidr: String) {
    CyberNetworkTools.analyzeSubnetCidr(rawCidr)
      .onSuccess { _subnetReport.value = it }
      .onFailure { err ->
        _uiNotice.value = err.localizedMessage ?: "Invalid IPv4 CIDR block"
      }
  }

  fun auditCustomPassphrase(passphrase: String) {
    _passphraseAudit.value = CyberNetworkTools.auditPassphraseStrength(passphrase)
  }

  fun runDohLookup(domain: String, type: String = "A") {
    if (_isLookingUpDoh.value) return
    viewModelScope.launch(safeCoroutineHandler) {
      _isLookingUpDoh.value = true
      try {
        CyberNetworkTools.performDohLookup(domain, type)
          .onSuccess { _dohLookupReport.value = it }
          .onFailure { err ->
            _uiNotice.value = err.localizedMessage ?: "DoH lookup failed"
          }
      } finally {
        _isLookingUpDoh.value = false
      }
    }
  }

  fun inspectHttpHeaders(host: String) {
    if (_isAuditingHeaders.value) return
    viewModelScope.launch(safeCoroutineHandler) {
      _isAuditingHeaders.value = true
      try {
        CyberNetworkTools.inspectHttpSecurityHeaders(host)
          .onSuccess { _httpHeaderReport.value = it }
          .onFailure { err ->
            _uiNotice.value = err.localizedMessage ?: "HTTP header audit failed"
          }
      } finally {
        _isAuditingHeaders.value = false
      }
    }
  }

  fun inspectUrlSafety(rawUrl: String) {
    if (rawUrl.isBlank()) {
      _uiNotice.value = "Enter a URL to inspect phishing & redirect safety."
      return
    }
    _urlSafetyReport.value = CyberNetworkTools.inspectUrlSafety(rawUrl, settings.value)
  }

  fun computeSecurityHashes(input: String) {
    _cryptoHashReport.value = CyberNetworkTools.computeSecurityHashes(input)
  }

  fun selectBestNodeForSpecialty(filter: ServerFeatureFilter) {
    val all = _servers.value
    val matching = when (filter) {
      ServerFeatureFilter.ALL -> all
      ServerFeatureFilter.DOUBLE_HOP -> all.filter { it.isDoubleHop }
      ServerFeatureFilter.ANTI_MALWARE -> all.filter { it.isAntiMalware }
      ServerFeatureFilter.LOW_PING -> all.filter { it.isGaming }
      ServerFeatureFilter.STREAMING -> all.filter { it.isStreaming }
    }.ifEmpty { all }
    val best = matching.minByOrNull { it.latencyMs ?: Int.MAX_VALUE } ?: all.first()
    selectServer(best, autoReconnect = true)
    _uiNotice.value = "Quick-Hop routed to ${best.fullName} (${filter.label})"
  }

  fun buildAdminPolicyJsonBackup(): String {
    return CyberNetworkTools.buildAdminPolicyJsonBackup(
      settings = settings.value,
      customRelays = customRelays.value,
      adminEmail = _signedInAccountEmail.value.ifBlank { DeviceAdminSecurity.AUTHORIZED_ADMIN_EMAIL },
      deviceInfo = currentDeviceInfo.value
    )
  }

  fun refreshLanGatewayInfo() {
    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      _lanGatewayInfo.value = NetworkSecurityAuditor.inspectLanGateway(appContext)
      _uiNotice.value = "LAN & gateway routing refreshed"
    }
  }

  fun generatePassphrase(length: Int = 24, includeSymbols: Boolean = true) {
    val next = CyberNetworkTools.generateSecurePassphrase(length, includeSymbols)
    _generatedPassphrase.value = next
    _passphraseAudit.value = CyberNetworkTools.auditPassphraseStrength(next)
  }

  fun addStarterBlocklistPack(domains: List<String>, packLabel: String) {
    viewModelScope.launch(safeCoroutineHandler) {
      domains.forEach { prefsRepo.addCustomBlockedDomain(it) }
      _uiNotice.value = "Added $packLabel (${domains.size} rules)"
    }
  }

  fun clearAllBypassedApps() {
    val current = settings.value.bypassedPackages.toList()
    if (current.isEmpty()) return
    viewModelScope.launch(safeCoroutineHandler) {
      current.forEach { prefsRepo.toggleBypassedPackage(it) }
      _installedApps.update { list -> list.map { it.copy(isBypassed = false) } }
      _uiNotice.value = "Cleared all split-tunnel app bypass rules"
      if (connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
  }

  // --- Firebase Google Admin Email + Device-Locked Admin Panel Authentication & Controls ---

  fun updateSignedInGoogleAccount(email: String?, isFirebaseSignedIn: Boolean) {
    val cleanEmail = email?.trim().orEmpty()
    val authorized = DeviceAdminSecurity.isAuthorizedAdminEmail(cleanEmail, isFirebaseSignedIn)
    _signedInAccountEmail.value = cleanEmail
    _isFirebaseGoogleSignedIn.value = isFirebaseSignedIn
    _isAdminEmailAuthorized.value = authorized
    if (!authorized && _isAdminSessionUnlocked.value) {
      _isAdminSessionUnlocked.value = false
      _adminAuthError.value = null
    }
  }

  fun refreshCurrentDeviceInfo(): DeviceHardwareInfo {
    val live = DeviceAdminSecurity.inspectCurrentDevice(appContext)
    _currentDeviceInfo.value = live
    val cfg = settings.value
    if (_isAdminSessionUnlocked.value &&
      cfg.adminRegistered &&
      cfg.adminOnlyThisDevice &&
      !DeviceAdminSecurity.isDeviceAuthorized(live.fingerprintHash, cfg.boundAdminDeviceHash)
    ) {
      _isAdminSessionUnlocked.value = false
    }
    return live
  }

  fun isCurrentDeviceAuthorizedForAdmin(): Boolean {
    val live = refreshCurrentDeviceInfo()
    val cfg = settings.value
    if (!cfg.adminRegistered || cfg.boundAdminDeviceHash.isBlank()) return true
    if (!cfg.adminOnlyThisDevice) return true
    return DeviceAdminSecurity.isDeviceAuthorized(live.fingerprintHash, cfg.boundAdminDeviceHash)
  }

  private fun appendAdminAudit(title: String, detail: String, isAlert: Boolean = false) {
    val event = AdminAuditEvent(
      id = nextAuditEventId++,
      timestampMs = System.currentTimeMillis(),
      title = title,
      detail = detail,
      isAlert = isAlert
    )
    _adminAuditLog.update { list -> (listOf(event) + list).take(25) }
  }

  private fun requireAdminAuthorized(actionLabel: String): Boolean {
    if (!DeviceAdminSecurity.isAuthorizedAdminEmail(_signedInAccountEmail.value, _isFirebaseGoogleSignedIn.value)) {
      _isAdminSessionUnlocked.value = false
      val account = _signedInAccountEmail.value.ifBlank { "not signed in" }
      appendAdminAudit(
        title = "Unauthorized Google Account Blocked",
        detail = "Attempted '$actionLabel' with $account",
        isAlert = true
      )
      _uiNotice.value =
        "Admin access restricted to Firebase Google account ${DeviceAdminSecurity.AUTHORIZED_ADMIN_EMAIL}."
      return false
    }
    val live = refreshCurrentDeviceInfo()
    val cfg = settings.value
    if (!cfg.adminRegistered) {
      _uiNotice.value = "Complete Admin Device Setup first to $actionLabel."
      return false
    }
    if (cfg.adminOnlyThisDevice &&
      !DeviceAdminSecurity.isDeviceAuthorized(live.fingerprintHash, cfg.boundAdminDeviceHash)
    ) {
      _isAdminSessionUnlocked.value = false
      appendAdminAudit(
        title = "Unauthorized Device Blocked",
        detail = "Attempted '$actionLabel' from ${live.deviceLabel} [${live.shortSignature}]",
        isAlert = true
      )
      _uiNotice.value = "Access denied: Admin Panel is locked to ${cfg.boundAdminDeviceLabel.ifBlank { "owner device" }} only."
      return false
    }
    if (!_isAdminSessionUnlocked.value) {
      _uiNotice.value = "Admin login required to $actionLabel."
      return false
    }
    return true
  }

  fun registerAdminOnThisDevice(pin: String): Boolean {
    if (!DeviceAdminSecurity.isAuthorizedAdminEmail(_signedInAccountEmail.value, _isFirebaseGoogleSignedIn.value)) {
      val msg =
        "Sign in with Firebase Google account ${DeviceAdminSecurity.AUTHORIZED_ADMIN_EMAIL} to claim Admin."
      _adminAuthError.value = msg
      _uiNotice.value = msg
      appendAdminAudit(
        title = "Blocked Admin Claim",
        detail = "Account ${_signedInAccountEmail.value.ifBlank { "none" }} is not ${DeviceAdminSecurity.AUTHORIZED_ADMIN_EMAIL}",
        isAlert = true
      )
      return false
    }
    val live = refreshCurrentDeviceInfo()
    val cfg = settings.value
    if (cfg.adminRegistered) {
      val msg = "Admin is already claimed on ${cfg.boundAdminDeviceLabel.ifBlank { "the owner device" }}."
      _adminAuthError.value = msg
      _uiNotice.value = msg
      return false
    }
    val cleanPin = pin.trim()
    val pinError = DeviceAdminSecurity.validateAdminPin(cleanPin)
    if (pinError != null) {
      _adminAuthError.value = pinError
      _uiNotice.value = pinError
      return false
    }
    val (salt, hash) = DeviceAdminSecurity.hashAdminPin(cleanPin)
    _adminAuthError.value = null
    failedAdminAttempts = 0
    adminLockoutUntilMs = 0L
    _isAdminSessionUnlocked.value = true
    viewModelScope.launch(safeCoroutineHandler) {
      prefsRepo.registerAdminCredentials(
        pinSalt = salt,
        pinHash = hash,
        deviceHash = live.fingerprintHash,
        deviceLabel = live.deviceLabel,
        deviceShortSig = live.shortSignature,
        onlyThisDevice = true
      )
      appendAdminAudit(
        title = "Admin Claimed & Device Bound",
        detail = "${DeviceAdminSecurity.AUTHORIZED_ADMIN_EMAIL} -> ${live.deviceLabel} [${live.shortSignature}]"
      )
      _uiNotice.value = "Admin Panel locked exclusively to ${live.deviceLabel}"
    }
    return true
  }

  fun verifyAdminPin(attempt: String): Boolean {
    if (!DeviceAdminSecurity.isAuthorizedAdminEmail(_signedInAccountEmail.value, _isFirebaseGoogleSignedIn.value)) {
      val msg =
        "Access denied: Sign in with Firebase Google account ${DeviceAdminSecurity.AUTHORIZED_ADMIN_EMAIL}."
      _adminAuthError.value = msg
      _isAdminSessionUnlocked.value = false
      appendAdminAudit(
        title = "Blocked Non-Admin Google Login",
        detail = "Rejected ${_signedInAccountEmail.value.ifBlank { "unauthenticated" }}",
        isAlert = true
      )
      _uiNotice.value = msg
      return false
    }
    val live = refreshCurrentDeviceInfo()
    val cfg = settings.value
    if (!cfg.adminRegistered) {
      _adminAuthError.value = "Register your Admin PIN on this device first."
      return false
    }
    if (cfg.adminOnlyThisDevice &&
      !DeviceAdminSecurity.isDeviceAuthorized(live.fingerprintHash, cfg.boundAdminDeviceHash)
    ) {
      val msg = "Access denied: Only ${cfg.boundAdminDeviceLabel.ifBlank { "the bound device" }} can open Admin Panel."
      _adminAuthError.value = msg
      _isAdminSessionUnlocked.value = false
      appendAdminAudit(
        title = "Blocked Foreign Device Login",
        detail = "Rejected ${live.deviceLabel} [${live.shortSignature}]",
        isAlert = true
      )
      _uiNotice.value = msg
      return false
    }

    val now = System.currentTimeMillis()
    if (now < adminLockoutUntilMs) {
      val waitSec = ((adminLockoutUntilMs - now) / 1000L).coerceAtLeast(1L)
      val msg = "Too many wrong attempts. Try again in ${waitSec}s."
      _adminAuthError.value = msg
      _uiNotice.value = msg
      return false
    }

    val matches = DeviceAdminSecurity.verifyAdminPin(attempt, cfg.adminPinSalt, cfg.adminPinHash)
    if (matches) {
      failedAdminAttempts = 0
      adminLockoutUntilMs = 0L
      _adminAuthError.value = null
      _isAdminSessionUnlocked.value = true
      appendAdminAudit(
        title = "Admin Login Verified",
        detail = "${DeviceAdminSecurity.AUTHORIZED_ADMIN_EMAIL} on ${live.deviceLabel} [${live.shortSignature}]"
      )
      _uiNotice.value = "Admin session unlocked on verified device"
    } else {
      failedAdminAttempts += 1
      val remaining = (5 - failedAdminAttempts).coerceAtLeast(0)
      if (failedAdminAttempts >= 5) {
        adminLockoutUntilMs = now + 30_000L
        failedAdminAttempts = 0
        _adminAuthError.value = "Admin login locked for 30s after 5 failed attempts."
      } else {
        _adminAuthError.value = "Incorrect Admin PIN ($remaining attempts left)."
      }
      appendAdminAudit(
        title = "Failed Admin Login",
        detail = "Wrong PIN entered on ${live.deviceLabel}",
        isAlert = true
      )
      _uiNotice.value = _adminAuthError.value
    }
    return matches
  }

  fun lockAdminSession() {
    _isAdminSessionUnlocked.value = false
    _adminAuthError.value = null
    appendAdminAudit(
      title = "Admin Session Locked",
      detail = "Manual admin logout"
    )
  }

  fun updateAdminPin(currentPin: String, newPin: String): Boolean {
    if (!requireAdminAuthorized("update Admin PIN")) return false
    val cfg = settings.value
    if (!DeviceAdminSecurity.verifyAdminPin(currentPin, cfg.adminPinSalt, cfg.adminPinHash)) {
      _uiNotice.value = "Current Admin PIN is incorrect."
      return false
    }
    val pinError = DeviceAdminSecurity.validateAdminPin(newPin)
    if (pinError != null) {
      _uiNotice.value = pinError
      return false
    }
    val (salt, hash) = DeviceAdminSecurity.hashAdminPin(newPin.trim())
    viewModelScope.launch(safeCoroutineHandler) {
      prefsRepo.updateAdminPinHash(salt, hash)
      appendAdminAudit("Admin PIN Updated", "PBKDF2-HMAC-SHA256 credential rotated")
      _uiNotice.value = "Admin PIN updated securely"
    }
    return true
  }

  fun setAdminOnlyThisDevice(enabled: Boolean) {
    if (!requireAdminAuthorized("change device lock policy")) return
    val live = refreshCurrentDeviceInfo()
    viewModelScope.launch(safeCoroutineHandler) {
      if (enabled) {
        prefsRepo.bindAdminToDevice(
          deviceHash = live.fingerprintHash,
          deviceLabel = live.deviceLabel,
          deviceShortSig = live.shortSignature,
          onlyThisDevice = true
        )
        appendAdminAudit("Single-Device Lock Enforced", "Bound strictly to ${live.deviceLabel}")
        _uiNotice.value = "Admin Panel locked strictly to ${live.deviceLabel}"
      } else {
        prefsRepo.setAdminOnlyThisDevice(false)
        appendAdminAudit("Device Lock Relaxed", "Multi-device PIN mode enabled", isAlert = true)
        _uiNotice.value = "Single-device restriction relaxed"
      }
    }
  }

  fun rebindAdminToCurrentDevice() {
    if (!requireAdminAuthorized("re-bind device")) return
    val live = refreshCurrentDeviceInfo()
    viewModelScope.launch(safeCoroutineHandler) {
      prefsRepo.bindAdminToDevice(
        deviceHash = live.fingerprintHash,
        deviceLabel = live.deviceLabel,
        deviceShortSig = live.shortSignature,
        onlyThisDevice = true
      )
      appendAdminAudit("Device Binding Refreshed", "${live.deviceLabel} [${live.shortSignature}]")
      _uiNotice.value = "Bound exclusively to ${live.deviceLabel}"
    }
  }

  fun setAdminNoticeBanner(banner: String) {
    if (!requireAdminAuthorized("publish broadcast notice")) return
    viewModelScope.launch(safeCoroutineHandler) {
      prefsRepo.setAdminNoticeBanner(banner)
      appendAdminAudit(
        title = if (banner.isBlank()) "Cleared Broadcast" else "Published Broadcast",
        detail = banner.trim().ifBlank { "Dashboard notice removed" }
      )
      _uiNotice.value = if (banner.isBlank()) {
        "Cleared Admin broadcast banner"
      } else {
        "Admin broadcast notice updated"
      }
    }
  }

  fun setMaintenanceLockdown(enabled: Boolean) {
    if (!requireAdminAuthorized("toggle maintenance lockdown")) return
    viewModelScope.launch(safeCoroutineHandler) {
      prefsRepo.setMaintenanceLockdown(enabled)
      if (enabled && connectionState.value == VpnConnectionState.CONNECTED) {
        disconnectVpn()
      }
      appendAdminAudit(
        title = if (enabled) "Maintenance Lockdown ON" else "Maintenance Lockdown OFF",
        detail = if (enabled) "Paused new VPN tunnel connections" else "Resumed normal VPN operation",
        isAlert = enabled
      )
      _uiNotice.value = if (enabled) {
        "Maintenance Lockdown activated"
      } else {
        "Maintenance Lockdown lifted"
      }
    }
  }

  fun addCustomServerNode(
    country: String,
    city: String,
    hostAddress: String,
    pingPort: Int = 443,
    isDoubleHop: Boolean = false,
    isAntiMalware: Boolean = true,
    isStreaming: Boolean = true,
    isGaming: Boolean = true
  ): Boolean {
    if (!requireAdminAuthorized("provision custom relay")) return false
    val cleanCountry = country.trim()
    val cleanCity = city.trim()
    val cleanHost = hostAddress.trim()
    if (cleanCountry.isBlank() || cleanCity.isBlank() || cleanHost.isBlank()) {
      _uiNotice.value = "Enter country, city, and host IP for custom relay."
      return false
    }
    val slug = (cleanCountry.take(2) + "-" + cleanCity.take(3) + "-" + (System.currentTimeMillis() % 10000))
      .lowercase()
      .replace(Regex("[^a-z0-9-]"), "")
    val node = VpnServerNode(
      id = "custom-$slug",
      country = cleanCountry,
      city = cleanCity,
      flagEmoji = "🛰️",
      region = ServerRegion.SPECIALTY,
      hostAddress = cleanHost,
      pingPort = pingPort.coerceIn(1, 65535),
      loadPercent = 8,
      isDoubleHop = isDoubleHop,
      isAntiMalware = isAntiMalware,
      isStreaming = isStreaming,
      isGaming = isGaming,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.QUAD9
    )
    viewModelScope.launch(safeCoroutineHandler) {
      prefsRepo.addCustomRelay(node)
      appendAdminAudit("Provisioned Custom Relay", "${node.fullName} ($cleanHost)")
      _uiNotice.value = "Provisioned custom relay: ${node.fullName}"
    }
    return true
  }

  fun removeCustomServerNode(nodeId: String) {
    if (!requireAdminAuthorized("remove custom relay")) return
    viewModelScope.launch(safeCoroutineHandler) {
      prefsRepo.removeCustomRelay(nodeId)
      if (settings.value.selectedServerId == nodeId) {
        prefsRepo.setSelectedServer("in-mum-01")
      }
      appendAdminAudit("Removed Custom Relay", nodeId)
      _uiNotice.value = "Removed custom relay $nodeId"
    }
  }

  fun enableEnterpriseLockdown() {
    if (!requireAdminAuthorized("enable Enterprise Lockdown")) return
    _activePreset.value = SecurityPreset.STEALTH_FORTRESS
    viewModelScope.launch(safeCoroutineHandler) {
      prefsRepo.setMalwareShield(true)
      prefsRepo.setPhishingGuard(true)
      prefsRepo.setAdTrackerBlocker(true)
      prefsRepo.setCryptoMinerGuard(true)
      prefsRepo.setSocialTrackerBlocker(true)
      prefsRepo.setFamilySafeFilter(true)
      prefsRepo.setDohEncryptedDns(true)
      prefsRepo.setKillSwitch(true)
      prefsRepo.setDnsLeakProtection(true)
      prefsRepo.setIpv6LeakGuard(true)
      prefsRepo.setProtocol(VpnProtocol.WIREGUARD)
      prefsRepo.setDnsResolver(DnsResolverOption.QUAD9)
      appendAdminAudit("10/10 Enterprise Lockdown", "Enabled WireGuard + Kill Switch + all 10 shields")
      _uiNotice.value = "Enterprise 10/10 Firewall Lockdown enabled"
      if (connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
  }

  fun installAllStarterPacks() {
    if (!requireAdminAuthorized("install threat packs")) return
    val combined = (
      ThreatBlocklist.telemetryStarterPack +
        ThreatBlocklist.webminerStarterPack +
        ThreatBlocklist.malwareStarterPack +
        ThreatBlocklist.socialStarterPack
      ).distinct()
    viewModelScope.launch(safeCoroutineHandler) {
      combined.forEach { prefsRepo.addCustomBlockedDomain(it) }
      appendAdminAudit("Installed All Threat Packs", "${combined.size} rules added")
      _uiNotice.value = "Installed all 4 threat intelligence packs (${combined.size} rules)"
    }
  }

  fun importBulkBlockedDomains(rawText: String): Int {
    if (!requireAdminAuthorized("import bulk firewall rules")) return 0
    val tokens = rawText.split(',', '\n', ';', ' ')
      .map { it.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore("/") }
      .filter { it.contains(".") && !it.contains(" ") }
      .distinct()
    if (tokens.isEmpty()) {
      _uiNotice.value = "No valid domains found to import."
      return 0
    }
    viewModelScope.launch(safeCoroutineHandler) {
      tokens.forEach { prefsRepo.addCustomBlockedDomain(it) }
      appendAdminAudit("Bulk Imported Firewall Rules", "${tokens.size} domain(s) blocked")
      _uiNotice.value = "Imported ${tokens.size} custom firewall rule(s)"
    }
    return tokens.size
  }

  fun simulateDnsThreatProbe(domain: String, action: DnsAction) {
    if (!requireAdminAuthorized("simulate DNS threat probe")) return
    val cleanDomain = domain.trim().ifBlank { "probe-malware.invalid" }
    VpnRuntimeController.recordDnsEvent(
      domain = cleanDomain,
      action = action,
      resolverIp = if (action == DnsAction.ALLOWED) settings.value.dnsResolver.primaryIp else "Admin Firewall"
    )
    appendAdminAudit("Simulated Firewall Probe", "$cleanDomain -> ${action.name}")
    _uiNotice.value = "Simulated DNS probe for $cleanDomain (${action.name})"
  }

  fun resetAllSettingsToDefault() {
    if (!requireAdminAuthorized("perform factory reset")) return
    viewModelScope.launch(safeCoroutineHandler) {
      prefsRepo.resetAllToDefaults()
      _autoPilotOverride.value = null
      _activePreset.value = SecurityPreset.BALANCED
      _isAdminSessionUnlocked.value = false
      _adminAuthError.value = null
      _adminAuditLog.value = emptyList()
      _uiNotice.value = "Reset all VPN & Admin settings to factory defaults"
    }
  }

  fun setAutoPilotEnabled(enabled: Boolean) {
    val updated = autoPilotSettings.value.copy(enabled = enabled)
    _autoPilotOverride.value = updated
    recordAutoPilotEvent(
      title = if (enabled) "Auto-Pilot Armed" else "Auto-Pilot Paused",
      detail = if (enabled) {
        "Autonomous Wi-Fi hardening & node optimization enabled"
      } else {
        "Switched to manual security & server control"
      },
      actionTag = if (enabled) "ARMED" else "PAUSED"
    )
    _uiNotice.value = if (enabled) "Automatic VPN System enabled" else "Automatic VPN System paused"
    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      prefsRepo.saveAutoPilotSettings(updated)
      if (enabled) {
        executeAutoPilotSweep(manualTrigger = true)
      }
    }
  }

  fun selectAutoPilotProfile(profile: AutoPilotProfile) {
    val updated = VpnAutoPilotEngine.settingsForProfile(profile)
    _autoPilotOverride.value = updated
    recordAutoPilotEvent(
      title = "Profile: ${profile.label}",
      detail = profile.summary,
      actionTag = "PROFILE"
    )
    _uiNotice.value = "Auto-Pilot profile set to ${profile.label}"
    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      prefsRepo.saveAutoPilotSettings(updated)
      executeAutoPilotSweep(manualTrigger = true)
    }
  }

  fun setAutoPilotWifiLock(enabled: Boolean) {
    val updated = autoPilotSettings.value.copy(autoProtectUntrustedWifi = enabled)
    _autoPilotOverride.value = updated
    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      prefsRepo.saveAutoPilotSettings(updated)
    }
  }

  fun setAutoPilotFastestNode(enabled: Boolean) {
    val updated = autoPilotSettings.value.copy(autoSwitchFastestNode = enabled)
    _autoPilotOverride.value = updated
    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      prefsRepo.saveAutoPilotSettings(updated)
    }
  }

  fun setAutoPilotDnsOptimize(enabled: Boolean) {
    val updated = autoPilotSettings.value.copy(autoOptimizeDns = enabled)
    _autoPilotOverride.value = updated
    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      prefsRepo.saveAutoPilotSettings(updated)
    }
  }

  fun setAutoPilotHealTunnel(enabled: Boolean) {
    val updated = autoPilotSettings.value.copy(autoHealOnNetworkDrop = enabled)
    _autoPilotOverride.value = updated
    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      prefsRepo.saveAutoPilotSettings(updated)
    }
  }

  fun setAutoPilotLatencyThreshold(thresholdMs: Int) {
    val clamped = thresholdMs.coerceIn(60, 400)
    val updated = autoPilotSettings.value.copy(latencyThresholdMs = clamped)
    _autoPilotOverride.value = updated
    _uiNotice.value = "Failover latency threshold set to ${clamped}ms"
    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      prefsRepo.saveAutoPilotSettings(updated)
    }
  }

  fun runAutoPilotSweepNow() {
    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      executeAutoPilotSweep(manualTrigger = true)
    }
  }

  private suspend fun executeAutoPilotSweep(manualTrigger: Boolean) {
    if (_autoPilotRuntime.value.isSweeping) return
    _autoPilotRuntime.update { it.copy(isSweeping = true) }
    try {
      val autoCfg = autoPilotSettings.value
      val vpnCfg = settings.value
      val liveAudit = withContext(Dispatchers.IO) {
        NetworkSecurityAuditor.inspectCurrentNetwork(appContext, connectionState.value, vpnCfg)
      }
      _networkAudit.value = liveAudit

      val decision = VpnAutoPilotEngine.evaluate(
        autoSettings = autoCfg,
        vpnSettings = vpnCfg,
        currentServer = selectedServer.value,
        servers = _servers.value,
        audit = liveAudit,
        dnsLatencies = _dnsLatencies.value
      )

      if (autoCfg.enabled) {
        if (decision.hardenSecurityShields) {
          prefsRepo.setMalwareShield(true)
          prefsRepo.setPhishingGuard(true)
          prefsRepo.setDohEncryptedDns(true)
          prefsRepo.setDnsLeakProtection(true)
          prefsRepo.setIpv6LeakGuard(true)
          if (autoCfg.profile == AutoPilotProfile.PUBLIC_WIFI_FORTRESS) {
            prefsRepo.setKillSwitch(true)
          }
        }
        decision.recommendedProtocol?.let { prefsRepo.setProtocol(it) }
        decision.recommendedServer?.let { prefsRepo.setSelectedServer(it.id) }
        decision.recommendedDns?.let { prefsRepo.setDnsResolver(it) }

        if (decision.actionReasons.isNotEmpty()) {
          decision.actionReasons.forEach { reason ->
            recordAutoPilotEvent(
              title = "Auto-Pilot Optimized",
              detail = reason,
              actionTag = "AUTO",
              isAlert = decision.hardenSecurityShields
            )
          }
          if (decision.triggerTunnelReload && connectionState.value == VpnConnectionState.CONNECTED) {
            repairWifiTunnel()
          }
          if (manualTrigger) {
            _uiNotice.value = decision.actionReasons.first()
          }
        } else if (manualTrigger) {
          recordAutoPilotEvent(
            title = "Perimeter Verified",
            detail = "All shields, DNS (${vpnCfg.dnsResolver.displayName}) & node (${selectedServer.value.fullName}) already optimal.",
            actionTag = "VERIFIED"
          )
          _uiNotice.value = "Auto-Pilot verified: all protections optimal (${decision.automationHealthScore}%)"
        }
      } else if (manualTrigger) {
        _uiNotice.value = "Enable Automatic System first to run autonomous optimization."
      }

      val now = System.currentTimeMillis()
      _autoPilotRuntime.update { current ->
        current.copy(
          lastSweepTimestampMs = now,
          totalAutomatedActions = current.totalAutomatedActions +
            if (decision.actionReasons.isNotEmpty() || manualTrigger) 1 else 0,
          automationHealthScore = decision.automationHealthScore
        )
      }
    } finally {
      _autoPilotRuntime.update { it.copy(isSweeping = false) }
    }
  }

  private fun recordAutoPilotEvent(
    title: String,
    detail: String,
    actionTag: String,
    isAlert: Boolean = false
  ) {
    val event = AutoPilotEvent(
      id = nextAutoPilotEventId++,
      timestampMs = System.currentTimeMillis(),
      title = title,
      detail = detail,
      actionTag = actionTag,
      isAlert = isAlert
    )
    _autoPilotRuntime.update { state ->
      state.copy(recentEvents = (listOf(event) + state.recentEvents).take(12))
    }
  }

  override fun onCleared() {
    musicController.release()
    super.onCleared()
  }
}
