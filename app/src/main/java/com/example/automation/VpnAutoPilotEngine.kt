package com.example.automation

import com.example.model.DnsResolverOption
import com.example.model.NetworkSecurityAudit
import com.example.model.VpnProtocol
import com.example.model.VpnServerNode
import com.example.model.VpnSettingsState

enum class AutoPilotProfile(
  val id: String,
  val label: String,
  val summary: String
) {
  SMART_SHIELD(
    id = "smart_shield",
    label = "Smart Shield",
    summary = "Auto Wi-Fi lock + fastest server + DoH resolver tuning"
  ),
  PUBLIC_WIFI_FORTRESS(
    id = "wifi_fortress",
    label = "Wi-Fi Fortress",
    summary = "Enforces Kill Switch, IPv6 guard & malware filter on Wi-Fi"
  ),
  GAMING_TURBO(
    id = "gaming_turbo",
    label = "Gaming Auto",
    summary = "Locks lowest-ping WireGuard node under 80ms threshold"
  ),
  ECO_BATTERY(
    id = "eco_battery",
    label = "Eco Battery",
    summary = "Low-overhead Local DNS Shield with essential threat blocking"
  )
}

data class AutoPilotSettings(
  val enabled: Boolean = true,
  val autoProtectUntrustedWifi: Boolean = true,
  val autoSwitchFastestNode: Boolean = true,
  val autoOptimizeDns: Boolean = true,
  val autoHealOnNetworkDrop: Boolean = true,
  val latencyThresholdMs: Int = 180,
  val profile: AutoPilotProfile = AutoPilotProfile.SMART_SHIELD
)

data class AutoPilotEvent(
  val id: Long,
  val timestampMs: Long,
  val title: String,
  val detail: String,
  val actionTag: String,
  val isAlert: Boolean = false
)

data class AutoPilotUiState(
  val settings: AutoPilotSettings = AutoPilotSettings(),
  val statusLabel: String = "Auto-Pilot Active",
  val lastSweepTimestampMs: Long = 0L,
  val totalAutomatedActions: Int = 0,
  val automationHealthScore: Int = 92,
  val recentEvents: List<AutoPilotEvent> = emptyList(),
  val isSweeping: Boolean = false
)

data class AutoPilotDecision(
  val hardenSecurityShields: Boolean = false,
  val recommendedProtocol: VpnProtocol? = null,
  val recommendedServer: VpnServerNode? = null,
  val recommendedDns: DnsResolverOption? = null,
  val triggerTunnelReload: Boolean = false,
  val actionReasons: List<String> = emptyList(),
  val automationHealthScore: Int = 100
)

object VpnAutoPilotEngine {

  fun settingsForProfile(profile: AutoPilotProfile): AutoPilotSettings = when (profile) {
    AutoPilotProfile.SMART_SHIELD -> AutoPilotSettings(
      enabled = true,
      autoProtectUntrustedWifi = true,
      autoSwitchFastestNode = true,
      autoOptimizeDns = true,
      autoHealOnNetworkDrop = true,
      latencyThresholdMs = 180,
      profile = profile
    )
    AutoPilotProfile.PUBLIC_WIFI_FORTRESS -> AutoPilotSettings(
      enabled = true,
      autoProtectUntrustedWifi = true,
      autoSwitchFastestNode = true,
      autoOptimizeDns = true,
      autoHealOnNetworkDrop = true,
      latencyThresholdMs = 200,
      profile = profile
    )
    AutoPilotProfile.GAMING_TURBO -> AutoPilotSettings(
      enabled = true,
      autoProtectUntrustedWifi = false,
      autoSwitchFastestNode = true,
      autoOptimizeDns = true,
      autoHealOnNetworkDrop = true,
      latencyThresholdMs = 85,
      profile = profile
    )
    AutoPilotProfile.ECO_BATTERY -> AutoPilotSettings(
      enabled = true,
      autoProtectUntrustedWifi = true,
      autoSwitchFastestNode = false,
      autoOptimizeDns = false,
      autoHealOnNetworkDrop = true,
      latencyThresholdMs = 240,
      profile = profile
    )
  }

  fun evaluate(
    autoSettings: AutoPilotSettings,
    vpnSettings: VpnSettingsState,
    currentServer: VpnServerNode,
    servers: List<VpnServerNode>,
    audit: NetworkSecurityAudit,
    dnsLatencies: Map<DnsResolverOption, Int?>
  ): AutoPilotDecision {
    val reasons = mutableListOf<String>()
    var hardenShields = false
    var targetProtocol: VpnProtocol? = null
    var targetServer: VpnServerNode? = null
    var targetDns: DnsResolverOption? = null
    var reloadTunnel = false

    val healthBase = computeAutomationHealthScore(
      autoSettings = autoSettings,
      vpnSettings = vpnSettings,
      currentServer = currentServer,
      audit = audit
    )

    if (!autoSettings.enabled) {
      return AutoPilotDecision(
        automationHealthScore = healthBase
      )
    }

    // 1. Public Wi-Fi / Captive Portal / Unprotected Shield Auto-Hardening
    val needsShieldHardening = autoSettings.autoProtectUntrustedWifi && (
      (audit.isWifiConnected && (!vpnSettings.dohEncryptedDnsEnabled || !vpnSettings.malwareShieldEnabled || !vpnSettings.phishingGuardEnabled || !vpnSettings.dnsLeakProtectionEnabled)) ||
        (autoSettings.profile == AutoPilotProfile.PUBLIC_WIFI_FORTRESS && !vpnSettings.killSwitchEnabled) ||
        audit.hasCaptivePortal
      )
    if (needsShieldHardening) {
      hardenShields = true
      reasons += if (audit.hasCaptivePortal) {
        "Captive portal detected: reinforced DoH, Malware & Phishing Guard"
      } else {
        "Auto-hardened Wi-Fi perimeter (DoH, Threat Shield & Leak Guard)"
      }
      reloadTunnel = true
    }

    // 2. Profile Protocol Alignment
    when (autoSettings.profile) {
      AutoPilotProfile.GAMING_TURBO -> {
        if (vpnSettings.protocol != VpnProtocol.WIREGUARD) {
          targetProtocol = VpnProtocol.WIREGUARD
          reasons += "Gaming Auto switched protocol to WireGuard-Sec"
          reloadTunnel = true
        }
      }
      AutoPilotProfile.ECO_BATTERY -> {
        if (vpnSettings.protocol != VpnProtocol.DNS_SHIELD) {
          targetProtocol = VpnProtocol.DNS_SHIELD
          reasons += "Eco Battery switched to low-overhead Local DNS Shield"
          reloadTunnel = true
        }
      }
      AutoPilotProfile.PUBLIC_WIFI_FORTRESS -> {
        if (vpnSettings.protocol != VpnProtocol.WIREGUARD && vpnSettings.protocol != VpnProtocol.IKEV2) {
          targetProtocol = VpnProtocol.WIREGUARD
          reasons += "Wi-Fi Fortress elevated protocol to WireGuard-Sec"
          reloadTunnel = true
        }
      }
      AutoPilotProfile.SMART_SHIELD -> Unit
    }

    // 3. Fastest Node & Congestion Failover
    if (autoSettings.autoSwitchFastestNode && servers.isNotEmpty()) {
      val currentPing = currentServer.latencyMs
      val currentIsOverloaded = currentServer.loadPercent >= 80 ||
        (currentPing != null && currentPing > autoSettings.latencyThresholdMs)

      val candidates = if (autoSettings.profile == AutoPilotProfile.GAMING_TURBO) {
        servers.filter { it.isGaming }.ifEmpty { servers }
      } else {
        servers
      }

      val bestCandidate = candidates.minByOrNull { node ->
        val pingScore = node.latencyMs ?: (95 + node.loadPercent)
        pingScore + (node.loadPercent / 2)
      }

      if (bestCandidate != null && bestCandidate.id != currentServer.id) {
        val bestPing = bestCandidate.latencyMs ?: 999
        val curScore = (currentPing ?: 160) + (currentServer.loadPercent / 2)
        val bestScore = bestPing + (bestCandidate.loadPercent / 2)
        val shouldFailover = currentIsOverloaded || (currentPing != null && bestPing + 25 < currentPing && bestScore < curScore)
        if (shouldFailover) {
          targetServer = bestCandidate
          reasons += "Failover from ${currentServer.city} (${currentPing ?: "--"}ms, ${currentServer.loadPercent}% load) -> ${bestCandidate.fullName} (${bestPing}ms)"
          reloadTunnel = true
        }
      }
    }

    // 4. Fastest Privacy DNS Auto-Optimization
    if (autoSettings.autoOptimizeDns && dnsLatencies.isNotEmpty()) {
      val validLatencies = dnsLatencies.mapNotNull { (resolver, ms) ->
        if (ms != null && ms > 0) resolver to ms else null
      }
      val fastestDns = validLatencies.minByOrNull { it.second }
      val currentDnsLatency = dnsLatencies[vpnSettings.dnsResolver]
      if (fastestDns != null &&
        fastestDns.first != vpnSettings.dnsResolver &&
        (currentDnsLatency == null || fastestDns.second + 18 < currentDnsLatency)
      ) {
        targetDns = fastestDns.first
        reasons += "Auto DNS selected ${fastestDns.first.displayName} (${fastestDns.second}ms)"
        reloadTunnel = true
      }
    }

    return AutoPilotDecision(
      hardenSecurityShields = hardenShields,
      recommendedProtocol = targetProtocol,
      recommendedServer = targetServer,
      recommendedDns = targetDns,
      triggerTunnelReload = reloadTunnel,
      actionReasons = reasons,
      automationHealthScore = healthBase
    )
  }

  fun computeAutomationHealthScore(
    autoSettings: AutoPilotSettings,
    vpnSettings: VpnSettingsState,
    currentServer: VpnServerNode,
    audit: NetworkSecurityAudit
  ): Int {
    var score = 50
    if (autoSettings.enabled) score += 12
    if (autoSettings.autoProtectUntrustedWifi) score += 8
    if (autoSettings.autoSwitchFastestNode) score += 8
    if (autoSettings.autoOptimizeDns) score += 6
    if (autoSettings.autoHealOnNetworkDrop) score += 6
    if (vpnSettings.malwareShieldEnabled && vpnSettings.dohEncryptedDnsEnabled) score += 6
    if (audit.isVpnTransportActive) score += 4
    if (currentServer.loadPercent > 80) score -= 8
    if (audit.hasCaptivePortal) score -= 10
    return score.coerceIn(0, 100)
  }
}
