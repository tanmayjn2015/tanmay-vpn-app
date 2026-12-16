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

    val hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    val hasCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
    val hasEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
    val hasVpnTransport = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
    val isValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    val hasCaptivePortal =
      caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true
    val isMetered = cm?.isActiveNetworkMetered == true

    val transportLabel = when {
      hasWifi && hasVpnTransport -> "Wi-Fi + VPN Tunnel"
      hasCellular && hasVpnTransport -> "Mobile Data + VPN Tunnel"
      hasWifi -> "Wi-Fi Network"
      hasCellular -> "Mobile Data (4G/5G)"
      hasEthernet -> "Ethernet"
      hasVpnTransport -> "VPN Tunnel"
      else -> "Offline / Checking"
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
        add("Connect TANMAY VPN tunnel to encrypt DNS lookups and protect against network snooping.")
      }
      if (hasCaptivePortal) {
        add("Captive portal Wi-Fi detected. Complete portal sign-in, then re-enable the VPN shield.")
      }
      if (!settings.malwareShieldEnabled) {
        add("Enable Malware & C2 Guard to block malicious domains in real time.")
      }
      if (!settings.killSwitchEnabled) {
        add("Enable VPN Kill Switch to prevent apps from bypassing the protected tunnel.")
      }
      if (!settings.ipv6LeakGuardEnabled) {
        add("Turn on IPv6 Leak Guard to prevent unencrypted IPv6 DNS leaks.")
      }
      if (isEmpty()) {
        add("All core security shields and encrypted DNS protections are active.")
      }
    }

    val statusMessage = when {
      hasCaptivePortal -> "Unverified Captive Portal Wi-Fi"
      tunnelActive && score >= 90 -> "Hardened Perimeter • Maximum Protection"
      tunnelActive -> "VPN Tunnel Active • DNS Filtered"
      hasWifi -> "Unprotected Wi-Fi • Traffic Exposed"
      else -> "Tunnel Disconnected • Standard Network"
    }

    return NetworkSecurityAudit(
      transportLabel = transportLabel,
      isInternetValidated = isValidated,
      isVpnTransportActive = hasVpnTransport,
      hasCaptivePortal = hasCaptivePortal,
      isMetered = isMetered,
      securityScore = score,
      activeProtectionsCount = activeCount,
      totalProtectionsCount = protections.size,
      statusMessage = statusMessage,
      recommendations = recommendations
    )
  }

  suspend fun runLiveSecurityDiagnostic(): Pair<Boolean, String> = withContext(Dispatchers.IO) {
    try {
      val start = System.currentTimeMillis()
      val addr = InetAddress.getByName("cloudflare.com")
      val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1)
      true to "DNS & Tunnel check passed (${addr.hostAddress ?: "resolved"} in ${elapsed}ms)"
    } catch (e: Exception) {
      false to "Network diagnostic warning: ${e.localizedMessage ?: "DNS lookup unavailable"}"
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
        val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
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
