package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.TrafficStats
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.VpnPreferencesRepository
import com.example.model.DnsAction
import com.example.model.DnsResolverOption
import com.example.model.VpnConnectionState
import com.example.model.VpnSettingsState
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URL
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

class TanmayVpnService : VpnService() {

  companion object {
    const val ACTION_CONNECT = "com.example.vpn.ACTION_CONNECT"
    const val ACTION_DISCONNECT = "com.example.vpn.ACTION_DISCONNECT"
    const val ACTION_RELOAD = "com.example.vpn.ACTION_RELOAD"
    const val EXTRA_SERVER_NAME = "extra_server_name"

    private const val CHANNEL_ID = "tanmay_vpn_tunnel_channel"
    private const val NOTIFICATION_ID = 1042
    private const val TUN_CLIENT_IP = "10.8.0.2"
    private const val TUN_DNS_IP = "10.8.0.1"
    private const val TUN_CLIENT_IPV6 = "fd00:10:8::2"
    private const val TUN_DNS_IPV6 = "fd00:10:8::1"
    const val MIN_IPV4_MTU = 576
    const val MIN_IPV6_MTU = 1280
    const val MAX_TUNNEL_MTU = 1500

    /**
     * Clamps the tunnel MTU to safe RFC bounds. RFC 8200 mandates >= 1280 bytes
     * whenever IPv6 addresses or routes are attached to the TUN interface.
     */
    fun computeSafeTunnelMtu(requestedMtu: Int, ipv6Enabled: Boolean): Int {
      val clamped = requestedMtu.coerceIn(MIN_IPV4_MTU, MAX_TUNNEL_MTU)
      return if (ipv6Enabled) maxOf(clamped, MIN_IPV6_MTU) else clamped
    }
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val writeMutex = Mutex()
  private val tunnelStateMutex = Mutex()
  private val dnsQuerySemaphore = Semaphore(24)
  private val underlyingWifiDnsIps = CopyOnWriteArrayList<String>()

  @Volatile
  private var underlyingNonVpnNetwork: Network? = null

  @Volatile
  private var vpnInterface: ParcelFileDescriptor? = null
  @Volatile
  private var startTunnelJob: Job? = null
  @Volatile
  private var packetLoopJob: Job? = null
  @Volatile
  private var telemetryJob: Job? = null
  private var networkCallback: ConnectivityManager.NetworkCallback? = null
  private lateinit var prefsRepository: VpnPreferencesRepository
  private var activeServerLabel: String = "Secure Node"

  override fun onCreate() {
    super.onCreate()
    prefsRepository = VpnPreferencesRepository(applicationContext)
    createNotificationChannel()
    registerNetworkMonitor()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_DISCONNECT -> {
        disconnectTunnel()
        return START_NOT_STICKY
      }
      ACTION_CONNECT, ACTION_RELOAD, null -> {
        val serverName = intent?.getStringExtra(EXTRA_SERVER_NAME)
        if (!serverName.isNullOrBlank()) {
          activeServerLabel = serverName
        }
        startTunnel()
        return START_STICKY
      }
    }
    return START_NOT_STICKY
  }

  override fun onRevoke() {
    disconnectTunnel()
    super.onRevoke()
  }

  override fun onDestroy() {
    unregisterNetworkMonitor()
    stopAllTunnelWork()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun registerNetworkMonitor() {
    val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
    refreshUnderlyingNetworkState(cm)
    val request = NetworkRequest.Builder()
      .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
      .build()
    val callback = object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        refreshUnderlyingNetworkState(cm)
        updateUnderlyingTunnelNetworks()
      }

      override fun onLinkPropertiesChanged(
        network: Network,
        linkProperties: android.net.LinkProperties
      ) {
        refreshUnderlyingNetworkState(cm)
      }

      override fun onLost(network: Network) {
        refreshUnderlyingNetworkState(cm)
        updateUnderlyingTunnelNetworks()
      }
    }
    try {
      cm.registerNetworkCallback(request, callback)
      networkCallback = callback
    } catch (_: Exception) {
    }
  }

  private fun unregisterNetworkMonitor() {
    val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
    networkCallback?.let { cb ->
      try {
        cm.unregisterNetworkCallback(cb)
      } catch (_: Exception) {
      }
    }
    networkCallback = null
  }

  private fun refreshUnderlyingNetworkState(cm: ConnectivityManager) {
    val foundDns = linkedSetOf<String>()
    var preferredNetwork: Network? = null
    runCatching {
      @Suppress("DEPRECATION")
      val networks = cm.allNetworks
      for (network in networks) {
        val caps = runCatching { cm.getNetworkCapabilities(network) }.getOrNull() ?: continue
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) continue
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) continue
        if (preferredNetwork == null || caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
          preferredNetwork = network
        }
        val lp = runCatching { cm.getLinkProperties(network) }.getOrNull() ?: continue
        for (dns in lp.dnsServers) {
          if (dns is Inet4Address || dns is Inet6Address) {
            val ip = dns.hostAddress?.substringBefore("%") ?: continue
            if (ip != TUN_DNS_IP &&
              ip != TUN_CLIENT_IP &&
              ip != TUN_DNS_IPV6 &&
              ip != TUN_CLIENT_IPV6
            ) {
              foundDns.add(ip)
            }
          }
        }
      }
    }
    underlyingNonVpnNetwork = preferredNetwork
    underlyingWifiDnsIps.clear()
    underlyingWifiDnsIps.addAll(foundDns)
  }

  private fun updateUnderlyingTunnelNetworks() {
    if (vpnInterface != null) {
      val preferred = underlyingNonVpnNetwork
      try {
        if (preferred != null) {
          setUnderlyingNetworks(arrayOf(preferred))
        } else {
          setUnderlyingNetworks(null)
        }
      } catch (_: Exception) {
        try {
          setUnderlyingNetworks(null)
        } catch (_: Exception) {
        }
      }
    }
  }

  private fun startTunnel() {
    startTunnelJob?.cancel()
    VpnRuntimeController.updateConnectionState(VpnConnectionState.CONNECTING)
    if (!promoteToForeground("Establishing encrypted tunnel...")) {
      VpnRuntimeController.updateConnectionState(
        VpnConnectionState.ERROR,
        "Android blocked starting the VPN foreground service from the background."
      )
      stopSelf()
      return
    }

    startTunnelJob = serviceScope.launch {
      try {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm != null) refreshUnderlyingNetworkState(cm)
        val settings = prefsRepository.settingsFlow.first()
        establishVpnInterface(settings)
      } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
      } catch (e: Exception) {
        VpnRuntimeController.updateConnectionState(
          VpnConnectionState.ERROR,
          e.localizedMessage ?: "Failed to establish VPN tunnel"
        )
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
      }
    }
  }

  private suspend fun establishVpnInterface(settings: VpnSettingsState) {
    tunnelStateMutex.withLock {
      // Only tear down the previous TUN interface and worker loops — never cancel startTunnelJob here.
      closeTunnelInterfaceOnly()

      var activeIpv6 = settings.ipv6LeakGuardEnabled
      val pfd = try {
        buildVpnBuilder(settings, includeIpv6 = activeIpv6).establish()
      } catch (e: Exception) {
        if (activeIpv6) {
          // Graceful IPv4-only fallback for devices/networks without working IPv6 TUN support.
          activeIpv6 = false
          buildVpnBuilder(settings, includeIpv6 = false).establish()
        } else {
          throw e
        }
      } ?: throw IllegalStateException(
        "VPN permission not granted or another VPN holds Android's active tunnel slot."
      )

      if (!currentCoroutineContext().isActive) {
        runCatching { pfd.close() }
        return
      }

      vpnInterface = pfd
      updateUnderlyingTunnelNetworks()

      val resolverIp = settings.dnsResolver.primaryIp
      VpnRuntimeController.resetSessionTelemetry(resolverIp)
      VpnRuntimeController.updateConnectionState(VpnConnectionState.CONNECTED)
      val ipv6Suffix = if (settings.ipv6LeakGuardEnabled && !activeIpv6) " • IPv4 Safe Mode" else ""
      promoteToForeground("$activeServerLabel • ${settings.protocol.displayName}$ipv6Suffix")

      startPacketLoop(pfd, settings)
      startTelemetryLoop()
    }
  }

  private fun buildVpnBuilder(settings: VpnSettingsState, includeIpv6: Boolean): Builder {
    val safeMtu = computeSafeTunnelMtu(settings.mtuSize, includeIpv6)
    val builder = Builder()
      .setSession("TANMAY VPN APP - $activeServerLabel")
      .setMtu(safeMtu)
      .addAddress(TUN_CLIENT_IP, 32)
      .addDnsServer(TUN_DNS_IP)
      .addRoute(TUN_DNS_IP, 32)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      builder.setMetered(false)
    }

    if (includeIpv6) {
      builder.addAddress(TUN_CLIENT_IPV6, 128)
      builder.addDnsServer(TUN_DNS_IPV6)
      builder.addRoute(TUN_DNS_IPV6, 128)
    }

    if (!settings.killSwitchEnabled) {
      builder.allowBypass()
    }

    settings.bypassedPackages.forEach { pkg ->
      if (pkg != packageName) {
        try {
          builder.addDisallowedApplication(pkg)
        } catch (_: Exception) {
        }
      }
    }
    return builder
  }

  private fun startPacketLoop(pfd: ParcelFileDescriptor, initialSettings: VpnSettingsState) {
    packetLoopJob = serviceScope.launch {
      val input = FileInputStream(pfd.fileDescriptor)
      val output = FileOutputStream(pfd.fileDescriptor)
      val buffer = ByteArray(32767)
      var liveSettings = initialSettings

      val settingsWatcher = launch {
        prefsRepository.settingsFlow.collect { updated ->
          liveSettings = updated
        }
      }

      try {
        while (isActive) {
          val bytesRead = input.read(buffer)
          if (bytesRead <= 0) {
            delay(10)
            continue
          }
          val packetCopy = buffer.copyOf(bytesRead)
          val parsed = DnsPacketProcessor.parseUdpDns(packetCopy, bytesRead) ?: continue

          launch {
            dnsQuerySemaphore.withPermit {
              handleDnsQuery(parsed, liveSettings, output)
            }
          }
        }
      } catch (_: Exception) {
        // Stream closed cleanly on disconnect
      } finally {
        settingsWatcher.cancel()
      }
    }
  }

  private suspend fun handleDnsQuery(
    parsed: DnsPacketProcessor.ParsedDnsPacket,
    settings: VpnSettingsState,
    output: FileOutputStream
  ) {
    val verdict = ThreatBlocklist.evaluateDomain(
      rawDomain = parsed.queriedDomain,
      malwareShieldEnabled = settings.malwareShieldEnabled,
      phishingGuardEnabled = settings.phishingGuardEnabled,
      adTrackerBlockerEnabled = settings.adTrackerBlockerEnabled,
      customBlockedDomains = settings.customBlockedDomains,
      cryptoMinerGuardEnabled = settings.cryptoMinerGuardEnabled,
      socialTrackerBlockerEnabled = settings.socialTrackerBlockerEnabled,
      familySafeFilterEnabled = settings.familySafeFilterEnabled,
      customAllowedDomains = settings.customAllowedDomains
    )

    val dnsResponseBytes: ByteArray
    val usedResolver: String

    if (verdict != DnsAction.ALLOWED) {
      dnsResponseBytes = DnsPacketProcessor.buildBlockedDnsPayload(parsed.dnsPayload)
      usedResolver = "Firewall"
      VpnRuntimeController.recordDnsEvent(
        domain = parsed.queriedDomain,
        action = verdict,
        resolverIp = usedResolver
      )
    } else {
      val upstream = forwardDnsUpstream(
        queryPayload = parsed.dnsPayload,
        resolver = settings.dnsResolver,
        useDoh = settings.dohEncryptedDnsEnabled
      ) ?: return
      dnsResponseBytes = upstream.first
      usedResolver = upstream.second
      VpnRuntimeController.recordDnsEvent(
        domain = parsed.queriedDomain,
        action = DnsAction.ALLOWED,
        resolverIp = usedResolver
      )
    }

    if (dnsResponseBytes.size < 12 || dnsResponseBytes.size > 4096) return
    val replyPacket = DnsPacketProcessor.buildUdpResponsePacket(parsed, dnsResponseBytes)
    writeMutex.withLock {
      if (vpnInterface != null) {
        try {
          output.write(replyPacket)
        } catch (_: Exception) {
        }
      }
    }
  }

  private fun forwardDnsUpstream(
    queryPayload: ByteArray,
    resolver: DnsResolverOption,
    useDoh: Boolean
  ): Pair<ByteArray, String>? {
    if (useDoh) {
      val dohResult = forwardDnsOverHttps(queryPayload, resolver)
      if (dohResult != null) return dohResult
    }

    // Build resilient UDP fallback list:
    // Chosen encrypted DNS -> secondary -> public fallback -> underlying Wi-Fi/5G IPv4/IPv6 DNS
    val candidates = linkedSetOf(resolver.primaryIp, resolver.secondaryIp, "1.1.1.1", "8.8.8.8")
    candidates.addAll(underlyingWifiDnsIps)

    for (ip in candidates) {
      var socket: DatagramSocket? = null
      try {
        socket = DatagramSocket()
        protect(socket)
        socket.soTimeout = 1350
        val address = InetAddress.getByName(ip)
        val outPacket = DatagramPacket(queryPayload, queryPayload.size, address, 53)
        socket.send(outPacket)

        val respBuffer = ByteArray(4096)
        val inPacket = DatagramPacket(respBuffer, respBuffer.size)
        socket.receive(inPacket)
        if (inPacket.length >= 12) {
          return respBuffer.copyOf(inPacket.length) to ip
        }
      } catch (_: Exception) {
        // Try next DNS candidate (including Wi-Fi/Cellular DHCP DNS)
      } finally {
        socket?.close()
      }
    }
    return null
  }

  private fun forwardDnsOverHttps(
    queryPayload: ByteArray,
    resolver: DnsResolverOption
  ): Pair<ByteArray, String>? {
    var network = underlyingNonVpnNetwork
    if (network == null) {
      val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      if (cm != null) {
        refreshUnderlyingNetworkState(cm)
        network = underlyingNonVpnNetwork
      }
    }
    if (network == null) return null
    var connection: HttpURLConnection? = null
    return try {
      connection = network.openConnection(URL(resolver.dohEndpoint)) as? HttpURLConnection
        ?: return null
      connection.requestMethod = "POST"
      connection.connectTimeout = 1600
      connection.readTimeout = 1600
      connection.doOutput = true
      connection.setRequestProperty("Content-Type", "application/dns-message")
      connection.setRequestProperty("Accept", "application/dns-message")
      connection.setFixedLengthStreamingMode(queryPayload.size)

      connection.outputStream.use { os ->
        os.write(queryPayload)
        os.flush()
      }

      if (connection.responseCode in 200..299) {
        val responseBytes = connection.inputStream.use { it.readBytes() }
        if (responseBytes.size >= 12) {
          responseBytes to "DoH (${resolver.primaryIp})"
        } else {
          null
        }
      } else {
        null
      }
    } catch (_: Exception) {
      null
    } finally {
      connection?.disconnect()
    }
  }

  private fun startTelemetryLoop() {
    telemetryJob = serviceScope.launch {
      val initialRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
      val initialTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
      var prevRx = initialRx
      var prevTx = initialTx

      while (isActive) {
        delay(1000L)
        val nowRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
        val nowTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)

        val deltaRx = (nowRx - prevRx).coerceAtLeast(0L)
        val deltaTx = (nowTx - prevTx).coerceAtLeast(0L)
        prevRx = nowRx
        prevTx = nowTx

        val downKbps = (deltaRx * 8f) / 1000f
        val upKbps = (deltaTx * 8f) / 1000f
        val sessionRx = (nowRx - initialRx).coerceAtLeast(0L)
        val sessionTx = (nowTx - initialTx).coerceAtLeast(0L)

        VpnRuntimeController.updateTrafficTelemetry(
          downloadKbps = downKbps,
          uploadKbps = upKbps,
          sessionRxBytes = sessionRx,
          sessionTxBytes = sessionTx
        )

        val blocked = VpnRuntimeController.telemetry.value.threatsBlockedCount
        updateNotification("$activeServerLabel • Threats blocked: $blocked")
      }
    }
  }

  private fun disconnectTunnel() {
    VpnRuntimeController.updateConnectionState(VpnConnectionState.DISCONNECTING)
    stopAllTunnelWork()
    VpnRuntimeController.updateConnectionState(VpnConnectionState.DISCONNECTED)
    runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
    stopSelf()
  }

  private fun stopAllTunnelWork() {
    startTunnelJob?.cancel()
    startTunnelJob = null
    closeTunnelInterfaceOnly()
  }

  private fun closeTunnelInterfaceOnly() {
    packetLoopJob?.cancel()
    packetLoopJob = null
    telemetryJob?.cancel()
    telemetryJob = null
    try {
      vpnInterface?.close()
    } catch (_: Exception) {
    }
    vpnInterface = null
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(NotificationManager::class.java) ?: return
      val channel = NotificationChannel(
        CHANNEL_ID,
        getString(R.string.vpn_channel_name),
        NotificationManager.IMPORTANCE_LOW
      ).apply {
        description = getString(R.string.vpn_channel_description)
        setShowBadge(false)
      }
      manager.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(statusText: String): Notification {
    val openIntent = PendingIntent.getActivity(
      this,
      0,
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
      },
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    val disconnectIntent = PendingIntent.getService(
      this,
      1,
      Intent(this, TanmayVpnService::class.java).apply {
        action = ACTION_DISCONNECT
      },
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setContentTitle(getString(R.string.vpn_notif_title_connected))
      .setContentText(statusText)
      .setSmallIcon(R.drawable.ic_vpn_shield)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setContentIntent(openIntent)
      .addAction(
        android.R.drawable.ic_menu_close_clear_cancel,
        getString(R.string.vpn_notif_action_disconnect),
        disconnectIntent
      )
      .build()
  }

  private fun promoteToForeground(statusText: String): Boolean {
    return try {
      val notification = buildNotification(statusText)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        startForeground(
          NOTIFICATION_ID,
          notification,
          ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )
      } else {
        startForeground(NOTIFICATION_ID, notification)
      }
      true
    } catch (_: Exception) {
      false
    }
  }

  private fun updateNotification(statusText: String) {
    try {
      val manager = getSystemService(NotificationManager::class.java) ?: return
      manager.notify(NOTIFICATION_ID, buildNotification(statusText))
    } catch (_: SecurityException) {
    } catch (_: Exception) {
    }
  }
}
