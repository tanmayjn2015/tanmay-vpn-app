package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.VpnService
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NetworkSecurityAuditor
import com.example.data.VpnPreferencesRepository
import com.example.data.VpnServerCatalog
import com.example.model.AppDesignTheme
import com.example.model.DnsResolverOption
import com.example.model.InstalledAppInfo
import com.example.model.NetworkSecurityAudit
import com.example.model.ServerRegion
import com.example.model.VpnConnectionState
import com.example.model.VpnProtocol
import com.example.model.VpnServerNode
import com.example.model.VpnSettingsState
import com.example.vpn.TanmayVpnService
import com.example.vpn.VpnRuntimeController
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

  private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
  val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps

  private val _appSearchQuery = MutableStateFlow("")
  val appSearchQuery: StateFlow<String> = _appSearchQuery

  private val _diagnosticResult = MutableStateFlow<String?>(null)
  val diagnosticResult: StateFlow<String?> = _diagnosticResult

  private val _isRunningDiagnostic = MutableStateFlow(false)
  val isRunningDiagnostic: StateFlow<Boolean> = _isRunningDiagnostic

  val settings: StateFlow<VpnSettingsState> = prefsRepo.settingsFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, VpnSettingsState())

  val connectionState = VpnRuntimeController.connectionState
  val telemetry = VpnRuntimeController.telemetry
  val dnsLogs = VpnRuntimeController.dnsLogs
  val lastError = VpnRuntimeController.lastError

  private val _networkAudit = MutableStateFlow(
    NetworkSecurityAuditor.inspectCurrentNetwork(
      appContext,
      VpnConnectionState.DISCONNECTED,
      VpnSettingsState()
    )
  )
  val networkAudit: StateFlow<NetworkSecurityAudit> = _networkAudit

  val selectedServer: StateFlow<VpnServerNode> = combine(settings, servers) { cfg, list ->
    list.firstOrNull { it.id == cfg.selectedServerId } ?: list.first()
  }.stateIn(viewModelScope, SharingStarted.Eagerly, VpnServerCatalog.defaultNodes.first())

  init {
    // Periodically refresh network security audit
    viewModelScope.launch {
      combine(connectionState, settings) { conn, cfg -> conn to cfg }
        .collect { (conn, cfg) ->
          _networkAudit.value = NetworkSecurityAuditor.inspectCurrentNetwork(appContext, conn, cfg)
        }
    }

    viewModelScope.launch {
      while (isActive) {
        delay(4000L)
        _networkAudit.value = NetworkSecurityAuditor.inspectCurrentNetwork(
          appContext,
          connectionState.value,
          settings.value
        )
      }
    }

    // Load installed launchable apps for split tunneling
    viewModelScope.launch(Dispatchers.IO) {
      settings.collect { cfg ->
        _installedApps.value =
          NetworkSecurityAuditor.queryLaunchableApps(appContext, cfg.bypassedPackages)
      }
    }

    // Initial ping sweep
    pingAllServers()
  }

  fun prepareVpnIntent(): Intent? = VpnService.prepare(appContext)

  fun connectVpn() {
    val server = selectedServer.value
    val intent = Intent(appContext, TanmayVpnService::class.java).apply {
      action = TanmayVpnService.ACTION_CONNECT
      putExtra(TanmayVpnService.EXTRA_SERVER_NAME, server.fullName)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      appContext.startForegroundService(intent)
    } else {
      appContext.startService(intent)
    }
  }

  fun disconnectVpn() {
    val intent = Intent(appContext, TanmayVpnService::class.java).apply {
      action = TanmayVpnService.ACTION_DISCONNECT
    }
    appContext.startService(intent)
  }

  fun selectServer(server: VpnServerNode, autoReconnect: Boolean = true) {
    viewModelScope.launch {
      prefsRepo.setSelectedServer(server.id)
      prefsRepo.setDnsResolver(server.suggestedDns)
      if (autoReconnect && connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
  }

  fun selectQuickestServer() {
    val fastest = _servers.value
      .filter { it.latencyMs != null }
      .minByOrNull { it.latencyMs ?: Int.MAX_VALUE }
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

  fun updateAppSearch(query: String) {
    _appSearchQuery.value = query
  }

  fun pingAllServers() {
    if (_isPingingServers.value) return
    viewModelScope.launch {
      _isPingingServers.value = true
      val currentList = _servers.value
      val updated = currentList.map { node ->
        async {
          val latency = VpnServerCatalog.measureTcpLatencyMs(node.hostAddress, node.pingPort)
          node.copy(latencyMs = latency)
        }
      }.awaitAll()
      _servers.value = updated
      _isPingingServers.value = false
    }
  }

  fun setProtocol(protocol: VpnProtocol) {
    viewModelScope.launch {
      prefsRepo.setProtocol(protocol)
      if (connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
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
    viewModelScope.launch { prefsRepo.setMalwareShield(enabled) }
  }

  fun setAdTrackerBlocker(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setAdTrackerBlocker(enabled) }
  }

  fun setPhishingGuard(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setPhishingGuard(enabled) }
  }

  fun setKillSwitch(enabled: Boolean) {
    viewModelScope.launch {
      prefsRepo.setKillSwitch(enabled)
      if (connectionState.value == VpnConnectionState.CONNECTED) {
        connectVpn()
      }
    }
  }

  fun setDnsLeakProtection(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setDnsLeakProtection(enabled) }
  }

  fun setIpv6LeakGuard(enabled: Boolean) {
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

  fun setDesignTheme(theme: AppDesignTheme) {
    viewModelScope.launch { prefsRepo.setDesignTheme(theme) }
  }

  fun clearDnsLogs() {
    VpnRuntimeController.clearLogs()
  }

  fun runSecurityDiagnostic() {
    if (_isRunningDiagnostic.value) return
    viewModelScope.launch {
      _isRunningDiagnostic.value = true
      val (_, message) = NetworkSecurityAuditor.runLiveSecurityDiagnostic()
      _diagnosticResult.value = message
      _networkAudit.value = NetworkSecurityAuditor.inspectCurrentNetwork(
        appContext,
        connectionState.value,
        settings.value
      )
      _isRunningDiagnostic.value = false
    }
  }
}
