package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.example.model.InstalledAppInfo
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
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val activeNetwork = cm?.activeNetwork
    val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
    val activeLp = activeNetwork?.let { cm.getLinkProperties(it) }

    // Also inspect underlying Wi-Fi / Cellular network when VPN is active
    var hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    var hasCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
    var hasEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
    val hasVpnTransport = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
    var isValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    val hasCaptivePortal =
      caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true
    val isMetered = cm?.isActiveNetworkMetered == true

    val underlyingDnsServers = mutableListOf<String>()
    var interfaceName = activeLp?.interfaceName ?: "none"

    if (cm != null) {
      @Suppress("DEPRECATION")
      for (net in cm.allNetworks) {
        val netCaps = cm.getNetworkCapabilities(net) ?: continue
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
        val lp = cm.getLinkProperties(net) ?: continue
        val lpName = lp.interfaceName?.takeIf { it.isNotBlank() }
        if (interfaceName == "none" && lpName != null) {
          interfaceName = lpName
        }
        lp.dnsServers.forEach { addr ->
          addr.hostAddress?.let { ip ->
            if (ip != "10.8.0.1" && !underlyingDnsServers.contains(ip)) {
              underlyingDnsServers.add(ip)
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

    val tunnelActive = connectionState == VpnConnectionState.CONNECTED || hasVpnTransport

    val protections = listOf(
      tunnelActive,
      settings.malwareShieldEnabled,
      settings.phishingGuardEnabled,
      settings.adTrackerBlockerEnabled,
      settings.killSwitchEnabled,
      settings.dnsLeakProtectionEnabled,
      settings.ipv6LeakGuardEnabled
    )
    val activeCount = protections.count { it }

    var score = 15
    if (tunnelActive) score += 35
    if (settings.malwareShieldEnabled) score += 12
    if (settings.phishingGuardEnabled) score += 10
    if (settings.adTrackerBlockerEnabled) score += 8
    if (settings.killSwitchEnabled) score += 10
    if (settings.dnsLeakProtectionEnabled) score += 5
    if (settings.ipv6LeakGuardEnabled) score += 5
    if (hasCaptivePortal) score -= 20
    if (hasWifi && !tunnelActive) score -= 10
    score = score.coerceIn(0, 100)

    val recommendations = buildList {
      if (!tunnelActive) {
        add("Connect TANMAY VPN tunnel to encrypt Wi-Fi DNS lookups and block trackers.")
      }
      if (hasCaptivePortal) {
        add("Captive portal Wi-Fi detected. Complete portal sign-in, then re-enable the VPN shield.")
      }
      if (hasWifi && !isValidated) {
        add("Wi-Fi link is still validating. Tap 'Fix Wi-Fi & Tunnel' if DNS appears slow.")
      }
      if (!settings.malwareShieldEnabled) {
        add("Enable Malware & C2 Guard to block malicious domains in real time.")
      }
      if (!settings.killSwitchEnabled) {
        add("Enable VPN Kill Switch (Pro) to prevent apps from bypassing the protected tunnel.")
      }
      if (!settings.ipv6LeakGuardEnabled) {
        add("Turn on IPv6 Leak Guard to prevent unencrypted IPv6 DNS leaks.")
      }
      if (isEmpty()) {
        add("Wi-Fi & VPN tunnel validated. All core security shields are active.")
      }
    }

    val statusMessage = when {
      hasCaptivePortal -> "Unverified Captive Portal Wi-Fi"
      tunnelActive && hasWifi && isValidated -> "Wi-Fi Validated • Encrypted VPN Active"
      tunnelActive && score >= 90 -> "Hardened Perimeter • Maximum Protection"
      tunnelActive -> "VPN Tunnel Active • DNS Filtered"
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
      recommendations = recommendations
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

    return resolveInfos
      .mapNotNull { info ->
        val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
        if (pkg == context.packageName) return@mapNotNull null
        val label = info.loadLabel(pm).toString().trim().ifEmpty { pkg }
        InstalledAppInfo(
          packageName = pkg,
          appName = label,
          isBypassed = bypassedPackages.contains(pkg)
        )
      }
      .distinctBy { it.packageName }
      .sortedWith(compareByDescending<InstalledAppInfo> { it.isBypassed }.thenBy { it.appName.lowercase() })
  }
}
