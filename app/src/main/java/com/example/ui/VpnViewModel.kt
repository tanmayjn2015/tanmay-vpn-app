package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.net.VpnService
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.billing.PlayBillingManager
import com.example.billing.PlayBillingUiState
import com.example.data.CyberNetworkTools
import com.example.data.NetworkSecurityAuditor
import com.example.data.VpnPreferencesRepository
import com.example.data.VpnServerCatalog
import com.example.firebase.CloudUserProfile
import com.example.firebase.CloudVpnConfig
import com.example.model.AppDesignTheme
import com.example.model.BillingCycle
import com.example.model.DnsResolverOption
import com.example.model.DomainCheckResult
import com.example.model.HostStabilityReport
import com.example.model.InstalledAppInfo
import com.example.model.LanGatewayInfo
import com.example.model.NetworkSecurityAudit
import com.example.model.PortScanReport
import com.example.model.PublicIpReport
import com.example.model.SecurityPreset
import com.example.model.ServerFeatureFilter
import com.example.model.ServerRegion
import com.example.model.ServerSortMode
import com.example.model.SpeedBenchmarkResult
import com.example.model.SubscriptionTier
import com.example.model.TlsCertReport
import com.example.model.VpnConnectionState
import com.example.model.VpnProtocol
import com.example.model.VpnServerNode
import com.example.model.VpnSettingsState
import com.example.vpn.TanmayVpnService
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

  private val playBillingManager = PlayBillingManager(
    context = appContext,
    onEntitledTierChanged = { entitledTier ->
      setSubscriptionTier(entitledTier, silent = true)
    },
    onBillingNotice = { msg ->
      _uiNotice.value = msg
    }
  )
  val billingState: StateFlow<PlayBillingUiState> = playBillingManager.uiState

  val settings: StateFlow<VpnSettingsState> = prefsRepo.settingsFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, VpnSettingsState())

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
    playBillingManager.startConnection()
  }

  override fun onCleared() {
    playBillingManager.endConnection()
    super.onCleared()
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
    val current = settings.value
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
          prefsRepo.setDnsResolver(DnsResolverOption.ADGUARD)
          if (current.subscriptionTier != SubscriptionTier.FREE) {
            prefsRepo.setKillSwitch(true)
          }
          _uiNotice.value = "Applied Stealth Fortress (DoH + Social + Crypto Guard)"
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
          prefsRepo.setDnsResolver(DnsResolverOption.QUAD9)
          if (current.subscriptionTier != SubscriptionTier.FREE) {
            prefsRepo.setKillSwitch(true)
            _uiNotice.value = "Applied Public Wi-Fi Lockdown with Strict Kill Switch"
          } else {
            _uiNotice.value = "Applied Public Wi-Fi Lockdown (Upgrade to Pro for Strict Kill Switch)"
          }
        }
      }
      if (connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
  }

  fun selectServer(server: VpnServerNode, autoReconnect: Boolean = true): Boolean {
    val currentTier = settings.value.subscriptionTier
    if (!currentTier.includes(server.requiredTier)) {
      _uiNotice.value = "${server.fullName} requires ${server.requiredTier.displayName} plan."
      return false
    }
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
    val currentTier = settings.value.subscriptionTier
    val allowed = _servers.value.filter { currentTier.includes(it.requiredTier) }
    val fastest = allowed
      .filter { it.latencyMs != null }
      .minByOrNull { it.latencyMs ?: Int.MAX_VALUE }
      ?: allowed.firstOrNull()
      ?: _servers.value.first()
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
    viewModelScope.launch(safeCoroutineHandler) {
      _isPingingServers.value = true
      try {
        val currentList = _servers.value
        val updated = currentList.map { node ->
          async {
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
    val currentTier = settings.value.subscriptionTier
    if (!currentTier.includes(protocol.requiredTier)) {
      _uiNotice.value = "${protocol.displayName} requires ${protocol.requiredTier.displayName} plan."
      return false
    }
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
    if (enabled && settings.value.subscriptionTier == SubscriptionTier.FREE) {
      _uiNotice.value = "Strict VPN Kill Switch is unlocked on Tanmay Pro & Ultra plans."
      return false
    }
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
    val cfg = settings.value
    val isCurrentlyBypassed = cfg.bypassedPackages.contains(packageName)
    if (!isCurrentlyBypassed &&
      cfg.subscriptionTier == SubscriptionTier.FREE &&
      cfg.bypassedPackages.size >= 5
    ) {
      _uiNotice.value = "Free Shield allows up to 5 split-tunnel apps. Upgrade to Pro for unlimited."
      return
    }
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
        _uiNotice.value = "Activated ${tier.displayName} (${tier.badgeLabel}) plan"
      }
      if (connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
  }

  fun launchPlayPurchase(activity: Activity, tier: SubscriptionTier) {
    playBillingManager.launchSubscriptionPurchase(
      activity = activity,
      tier = tier,
      billingCycle = settings.value.billingCycle
    )
  }

  fun restorePlayPurchases() {
    playBillingManager.refreshPurchases()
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
    val currentTier = settings.value.subscriptionTier
    val currentId = settings.value.selectedServerId
    val eligible = _servers.value.filter { currentTier.includes(it.requiredTier) }
    val nextNode = eligible.filter { it.id != currentId }.randomOrNull()
      ?: eligible.firstOrNull()
      ?: _servers.value.first()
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

  fun refreshLanGatewayInfo() {
    viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
      _lanGatewayInfo.value = NetworkSecurityAuditor.inspectLanGateway(appContext)
      _uiNotice.value = "LAN & gateway routing refreshed"
    }
  }

  fun generatePassphrase(length: Int = 24, includeSymbols: Boolean = true) {
    _generatedPassphrase.value = CyberNetworkTools.generateSecurePassphrase(length, includeSymbols)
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
}
