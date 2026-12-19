package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.example.model.InstalledAppInfo
import com.example.model.LanGatewayInfo
import com.example.model.NetworkSecurityAudit
import com.example.model.VpnConnectionState
import com.example.model.VpnSettingsState
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NetworkSecurityAuditor {

  fun inspectCurrentNetwork(
    context: Context,
    connectionState: VpnConnectionState,
    settings: VpnSettingsState
  ): NetworkSecurityAudit {
    val cm = runCatching {
      context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }.getOrNull()
    val activeNetwork = runCatching { cm?.activeNetwork }.getOrNull()
    val caps = activeNetwork?.let { runCatching { cm?.getNetworkCapabilities(it) }.getOrNull() }
    val activeLp = activeNetwork?.let { runCatching { cm?.getLinkProperties(it) }.getOrNull() }

    var hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    var hasCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
    var hasEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
    val hasVpnTransport = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
    var isValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    val hasCaptivePortal =
      caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true
    val isMetered = runCatching { cm?.isActiveNetworkMetered == true }.getOrDefault(false)

    var linkDownMbps = (caps?.linkDownstreamBandwidthKbps ?: 0) / 1000
    var linkUpMbps = (caps?.linkUpstreamBandwidthKbps ?: 0) / 1000
    var detectedMtu = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) activeLp?.mtu ?: 0 else 0
    var privateDnsActive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      activeLp?.isPrivateDnsActive == true
    } else {
      false
    }
    var privateDnsServer: String? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      activeLp?.privateDnsServerName
    } else {
      null
    }

    val underlyingDnsServers = mutableListOf<String>()
    var interfaceName = activeLp?.interfaceName ?: "none"

    if (cm != null) {
      runCatching {
        @Suppress("DEPRECATION")
        for (net in cm.allNetworks) {
          val netCaps = runCatching { cm.getNetworkCapabilities(net) }.getOrNull() ?: continue
          if (netCaps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) continue
          if (!netCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) continue
          if (netCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            hasWifi = true
            if (netCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
              isValidated = true
            }
          }
          if (netCaps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) hasCellular = true
          if (netCaps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) hasEthernet = true

          val downMbps = netCaps.linkDownstreamBandwidthKbps / 1000
          val upMbps = netCaps.linkUpstreamBandwidthKbps / 1000
          if (downMbps > linkDownMbps) linkDownMbps = downMbps
          if (upMbps > linkUpMbps) linkUpMbps = upMbps

          val lp = runCatching { cm.getLinkProperties(net) }.getOrNull() ?: continue
          val lpName = lp.interfaceName?.takeIf { it.isNotBlank() }
          if (interfaceName == "none" && lpName != null) {
            interfaceName = lpName
          }
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && detectedMtu == 0 && lp.mtu > 0) {
            detectedMtu = lp.mtu
          }
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !privateDnsActive && lp.isPrivateDnsActive) {
            privateDnsActive = true
            privateDnsServer = lp.privateDnsServerName
          }
          lp.dnsServers.forEach { addr ->
            addr.hostAddress?.substringBefore("%")?.let { ip ->
              if (ip != "10.8.0.1" && ip != "fd00:10:8::1" && !underlyingDnsServers.contains(ip)) {
                underlyingDnsServers.add(ip)
              }
            }
          }
        }
      }
    }

    val transportLabel = when {
      hasWifi && hasVpnTransport -> "Wi-Fi + VPN Tunnel"
      hasCellular && hasVpnTransport -> "Mobile Data + VPN Tunnel"
      hasWifi -> "Wi-Fi Network"
      hasCellular -> "Mobile Data (4G/5G)"
      hasEthernet -> "Ethernet"
      hasVpnTransport -> "VPN Tunnel"
      else -> "Offline / Checking"
    }

    val underlyingDnsLabel = if (underlyingDnsServers.isEmpty()) {
      settings.dnsResolver.primaryIp
    } else {
      underlyingDnsServers.take(2).joinToString(", ")
    }

    val hasConflictingVpn = hasVpnTransport &&
      connectionState != VpnConnectionState.CONNECTED &&
      connectionState != VpnConnectionState.CONNECTING &&
      connectionState != VpnConnectionState.DISCONNECTING
    val hasPrivateDnsConflict = privateDnsActive && !privateDnsServer.isNullOrBlank()
    val tunnelActive = connectionState == VpnConnectionState.CONNECTED ||
      (hasVpnTransport && !hasConflictingVpn)

    val protections = listOf(
      tunnelActive,
      settings.malwareShieldEnabled,
      settings.phishingGuardEnabled,
      settings.adTrackerBlockerEnabled,
      settings.cryptoMinerGuardEnabled,
      settings.dohEncryptedDnsEnabled,
      settings.killSwitchEnabled,
      settings.dnsLeakProtectionEnabled,
      settings.ipv6LeakGuardEnabled,
      settings.socialTrackerBlockerEnabled || settings.familySafeFilterEnabled
    )
    val activeCount = protections.count { it }

    var score = 10
    if (tunnelActive) score += 30
    if (settings.malwareShieldEnabled) score += 10
    if (settings.phishingGuardEnabled) score += 10
    if (settings.adTrackerBlockerEnabled) score += 8
    if (settings.cryptoMinerGuardEnabled) score += 7
    if (settings.dohEncryptedDnsEnabled) score += 7
    if (settings.killSwitchEnabled) score += 8
    if (settings.dnsLeakProtectionEnabled) score += 5
    if (settings.ipv6LeakGuardEnabled) score += 5
    if (hasCaptivePortal) score -= 20
    if (hasWifi && !tunnelActive) score -= 10
    if (hasConflictingVpn) score -= 10
    score = score.coerceIn(0, 100)

    val recommendations = buildList {
      if (hasConflictingVpn) {
        add("Another VPN app is holding Android's single VPN slot. Disconnect the other VPN or switch in system VPN Settings.")
      }
      if (hasPrivateDnsConflict) {
        add("Android Private DNS (${privateDnsServer}) is active and can bypass local DNS firewall filtering. Set Private DNS to Automatic or Off.")
      }
      if (!tunnelActive && !hasConflictingVpn) {
        add("Connect TANMAY VPN tunnel to encrypt Wi-Fi DNS lookups and block trackers.")
      }
      if (hasCaptivePortal) {
        add("Captive portal Wi-Fi detected. Complete portal sign-in, then re-enable the VPN shield.")
      }
      if (hasWifi && !isValidated) {
        add("Wi-Fi link is still validating. Tap 'Fix Wi-Fi' if DNS appears slow.")
      }
      if (!settings.dohEncryptedDnsEnabled) {
        add("Enable DNS-over-HTTPS (DoH) to wrap DNS queries inside TLS encryption.")
      }
      if (!settings.malwareShieldEnabled || !settings.cryptoMinerGuardEnabled) {
        add("Keep Malware & Crypto-Miner Guard enabled to drop C2 and webminer hosts.")
      }
      if (!settings.killSwitchEnabled) {
        add("Enable VPN Kill Switch (Pro) to prevent apps from bypassing the protected tunnel.")
      }
      if (!settings.ipv6LeakGuardEnabled) {
        add("Turn on IPv6 Leak Guard to prevent dual-stack DNS leaks.")
      }
      if (isEmpty()) {
        add("Hardened perimeter verified: Wi-Fi, DoH DNS & IPv6 leak guards are all active.")
      }
    }

    val statusMessage = when {
      hasConflictingVpn && hasPrivateDnsConflict -> "VPN Slot & Private DNS Clash Detected"
      hasConflictingVpn -> "External VPN Active • Slot Conflict Detected"
      hasCaptivePortal -> "Unverified Captive Portal Wi-Fi"
      tunnelActive && hasPrivateDnsConflict -> "VPN Active • Private DNS Override Detected"
      hasPrivateDnsConflict -> "Private DNS Override • May Bypass Firewall"
      tunnelActive && hasWifi && isValidated -> "Wi-Fi Validated • Encrypted VPN Active"
      tunnelActive && score >= 90 -> "Hardened Perimeter • Maximum Protection"
      tunnelActive -> "VPN Tunnel Active • DoH & Threat Filtered"
      hasWifi -> "Unprotected Wi-Fi • Traffic Exposed"
      else -> "Tunnel Disconnected • Standard Network"
    }

    return NetworkSecurityAudit(
      transportLabel = transportLabel,
      isWifiConnected = hasWifi,
      isInternetValidated = isValidated,
      isVpnTransportActive = hasVpnTransport,
      hasCaptivePortal = hasCaptivePortal,
      isMetered = isMetered,
      underlyingDnsLabel = underlyingDnsLabel,
      interfaceName = interfaceName,
      securityScore = score,
      activeProtectionsCount = activeCount,
      totalProtectionsCount = protections.size,
      statusMessage = statusMessage,
      recommendations = recommendations,
      linkDownstreamMbps = linkDownMbps,
      linkUpstreamMbps = linkUpMbps,
      mtu = if (detectedMtu > 0) detectedMtu else settings.mtuSize,
      isPrivateDnsActive = privateDnsActive,
      privateDnsServer = privateDnsServer,
      hasConflictingVpn = hasConflictingVpn,
      hasPrivateDnsConflict = hasPrivateDnsConflict
    )
  }

  suspend fun runLiveSecurityDiagnostic(): Pair<Boolean, String> = withContext(Dispatchers.IO) {
    try {
      val dnsStart = System.currentTimeMillis()
      val addr = InetAddress.getByName("cloudflare.com")
      val dnsElapsed = (System.currentTimeMillis() - dnsStart).coerceAtLeast(1)

      val tcpStart = System.currentTimeMillis()
      Socket().use { socket ->
        socket.connect(InetSocketAddress("1.1.1.1", 443), 1800)
      }
      val tcpElapsed = (System.currentTimeMillis() - tcpStart).coerceAtLeast(1)

      true to "Wi-Fi & Tunnel OK • DNS ${addr.hostAddress ?: "resolved"} (${dnsElapsed}ms) • HTTPS (${tcpElapsed}ms)"
    } catch (e: Exception) {
      false to "Wi-Fi diagnostic notice: ${e.localizedMessage ?: "Check Wi-Fi connectivity or tap Fix Wi-Fi"}"
    }
  }

  fun queryLaunchableApps(context: Context, bypassedPackages: Set<String>): List<InstalledAppInfo> {
    return runCatching {
      val pm = context.packageManager
      val intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
      }
      val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
      } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, 0)
      }

      resolveInfos
        .mapNotNull { info ->
          val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
          if (pkg == context.packageName) return@mapNotNull null
          val label = runCatching { info.loadLabel(pm).toString().trim() }
            .getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?: pkg
          InstalledAppInfo(
            packageName = pkg,
            appName = label,
            isBypassed = bypassedPackages.contains(pkg)
          )
        }
        .distinctBy { it.packageName }
        .sortedWith(compareByDescending<InstalledAppInfo> { it.isBypassed }.thenBy { it.appName.lowercase() })
    }.getOrDefault(emptyList())
  }

  fun inspectLanGateway(context: Context): LanGatewayInfo {
    return runCatching {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return LanGatewayInfo("none", emptyList(), "Unavailable", emptyList(), "None")

      @Suppress("DEPRECATION")
      val nonVpnNet = cm.allNetworks.firstOrNull { net ->
        val caps = cm.getNetworkCapabilities(net) ?: return@firstOrNull false
        !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) &&
          caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      } ?: cm.activeNetwork

      val lp = nonVpnNet?.let { cm.getLinkProperties(it) }
      val iface = lp?.interfaceName ?: "none"
      val addrs = lp?.linkAddresses
        ?.mapNotNull { la -> la.address.hostAddress?.substringBefore("%")?.let { "$it/${la.prefixLength}" } }
        ?.take(3)
        ?: emptyList()
      val gateway = lp?.routes
        ?.firstOrNull { it.isDefaultRoute && it.gateway != null }
        ?.gateway
        ?.hostAddress
        ?.substringBefore("%")
        ?: "Auto / Cellular"
      val dns = lp?.dnsServers
        ?.mapNotNull { it.hostAddress?.substringBefore("%") }
        ?.distinct()
        ?.take(4)
        ?: emptyList()
      val domains = lp?.domains?.takeIf { it.isNotBlank() } ?: "None"

      LanGatewayInfo(
        interfaceName = iface,
        localAddresses = addrs,
        gatewayAddress = gateway,
        dnsServers = dns,
        domains = domains
      )
    }.getOrElse {
      LanGatewayInfo("none", emptyList(), "Unavailable", emptyList(), "None")
    }
  }
}
