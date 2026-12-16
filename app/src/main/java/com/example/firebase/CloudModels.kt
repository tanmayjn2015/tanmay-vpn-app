package com.example.firebase

import androidx.annotation.Keep
import com.example.model.AppDesignTheme
import com.example.model.BillingCycle
import com.example.model.DnsResolverOption
import com.example.model.NetworkSecurityAudit
import com.example.model.SpeedBenchmarkResult
import com.example.model.SubscriptionTier
import com.example.model.VpnProtocol
import com.example.model.VpnSettingsState
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "Tanmay VPN User",
  val email: String? = null,
  val subscriptionTier: String = SubscriptionTier.FREE.id,
  val billingCycle: String = BillingCycle.MONTHLY.id,
  val designTheme: String = AppDesignTheme.PREMIUM_NEON.id,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun resolvedTier(): SubscriptionTier =
    SubscriptionTier.entries.firstOrNull { it.id == subscriptionTier } ?: SubscriptionTier.FREE

  fun resolvedBillingCycle(): BillingCycle =
    BillingCycle.entries.firstOrNull { it.id == billingCycle } ?: BillingCycle.MONTHLY

  fun resolvedTheme(): AppDesignTheme =
    AppDesignTheme.entries.firstOrNull { it.id == designTheme } ?: AppDesignTheme.PREMIUM_NEON

  fun toCreateMap(): Map<String, Any> {
    val cleanName = displayName.trim().ifBlank { "Tanmay VPN User" }.take(80)
    val cleanEmail = email?.trim()?.takeIf { it.isNotBlank() }?.take(160)
    @Suppress("UNCHECKED_CAST")
    return mapOf(
      "userId" to userId,
      "displayName" to cleanName,
      "email" to cleanEmail,
      "subscriptionTier" to resolvedTier().id,
      "billingCycle" to resolvedBillingCycle().id,
      "designTheme" to resolvedTheme().id,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class CloudVpnConfig(
  @DocumentId val id: String = "",
  val userId: String = "",
  val selectedServerId: String = "in-mum-01",
  val protocol: String = VpnProtocol.DNS_SHIELD.name,
  val dnsResolver: String = DnsResolverOption.QUAD9.id,
  val malwareShieldEnabled: Boolean = true,
  val adTrackerBlockerEnabled: Boolean = true,
  val phishingGuardEnabled: Boolean = true,
  val cryptoMinerGuardEnabled: Boolean = true,
  val socialTrackerBlockerEnabled: Boolean = false,
  val familySafeFilterEnabled: Boolean = false,
  val dohEncryptedDnsEnabled: Boolean = true,
  val killSwitchEnabled: Boolean = false,
  val dnsLeakProtectionEnabled: Boolean = true,
  val ipv6LeakGuardEnabled: Boolean = true,
  val autoConnectOnLaunch: Boolean = false,
  val mtuSize: Int = 1400,
  val favoriteServerIds: List<String> = listOf("in-mum-01", "us-sjc-01", "nl-ams-01"),
  val bypassedPackages: List<String> = emptyList(),
  val customBlockedDomains: List<String> = emptyList(),
  val customAllowedDomains: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun resolvedProtocol(): VpnProtocol =
    VpnProtocol.entries.firstOrNull { it.name == protocol } ?: VpnProtocol.DNS_SHIELD

  fun resolvedDnsResolver(): DnsResolverOption =
    DnsResolverOption.entries.firstOrNull { it.id == dnsResolver } ?: DnsResolverOption.QUAD9

  fun toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "selectedServerId" to selectedServerId.ifBlank { "in-mum-01" }.take(64),
    "protocol" to resolvedProtocol().name,
    "dnsResolver" to resolvedDnsResolver().id,
    "malwareShieldEnabled" to malwareShieldEnabled,
    "adTrackerBlockerEnabled" to adTrackerBlockerEnabled,
    "phishingGuardEnabled" to phishingGuardEnabled,
    "cryptoMinerGuardEnabled" to cryptoMinerGuardEnabled,
    "socialTrackerBlockerEnabled" to socialTrackerBlockerEnabled,
    "familySafeFilterEnabled" to familySafeFilterEnabled,
    "dohEncryptedDnsEnabled" to dohEncryptedDnsEnabled,
    "killSwitchEnabled" to killSwitchEnabled,
    "dnsLeakProtectionEnabled" to dnsLeakProtectionEnabled,
    "ipv6LeakGuardEnabled" to ipv6LeakGuardEnabled,
    "autoConnectOnLaunch" to autoConnectOnLaunch,
    "mtuSize" to mtuSize.coerceIn(576, 1500),
    "favoriteServerIds" to favoriteServerIds.take(50).map { it.take(200) },
    "bypassedPackages" to bypassedPackages.take(200).map { it.take(200) },
    "customBlockedDomains" to customBlockedDomains.take(200).map { it.take(200) },
    "customAllowedDomains" to customAllowedDomains.take(200).map { it.take(200) },
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  companion object {
    fun fromSettings(userId: String, settings: VpnSettingsState): CloudVpnConfig = CloudVpnConfig(
      userId = userId,
      selectedServerId = settings.selectedServerId,
      protocol = settings.protocol.name,
      dnsResolver = settings.dnsResolver.id,
      malwareShieldEnabled = settings.malwareShieldEnabled,
      adTrackerBlockerEnabled = settings.adTrackerBlockerEnabled,
      phishingGuardEnabled = settings.phishingGuardEnabled,
      cryptoMinerGuardEnabled = settings.cryptoMinerGuardEnabled,
      socialTrackerBlockerEnabled = settings.socialTrackerBlockerEnabled,
      familySafeFilterEnabled = settings.familySafeFilterEnabled,
      dohEncryptedDnsEnabled = settings.dohEncryptedDnsEnabled,
      killSwitchEnabled = settings.killSwitchEnabled,
      dnsLeakProtectionEnabled = settings.dnsLeakProtectionEnabled,
      ipv6LeakGuardEnabled = settings.ipv6LeakGuardEnabled,
      autoConnectOnLaunch = settings.autoConnectOnLaunch,
      mtuSize = settings.mtuSize,
      favoriteServerIds = settings.favoriteServerIds.toList(),
      bypassedPackages = settings.bypassedPackages.toList(),
      customBlockedDomains = settings.customBlockedDomains.toList(),
      customAllowedDomains = settings.customAllowedDomains.toList()
    )
  }
}

@Keep
@IgnoreExtraProperties
data class CloudSecurityAudit(
  @DocumentId val id: String = "",
  val userId: String = "",
  val transportLabel: String = "Wi-Fi",
  val interfaceName: String = "wlan0",
  val securityScore: Int = 0,
  val activeProtectionsCount: Int = 0,
  val totalProtectionsCount: Int = 0,
  val wifiConnected: Boolean = false,
  val vpnActive: Boolean = false,
  val internetValidated: Boolean = false,
  val captivePortal: Boolean = false,
  val underlyingDnsLabel: String = "System DNS",
  val statusMessage: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "transportLabel" to transportLabel.ifBlank { "Network" }.take(64),
    "interfaceName" to interfaceName.ifBlank { "default" }.take(64),
    "securityScore" to securityScore.coerceIn(0, 100),
    "activeProtectionsCount" to activeProtectionsCount.coerceIn(0, 20),
    "totalProtectionsCount" to totalProtectionsCount.coerceIn(0, 20),
    "wifiConnected" to wifiConnected,
    "vpnActive" to vpnActive,
    "internetValidated" to internetValidated,
    "captivePortal" to captivePortal,
    "underlyingDnsLabel" to underlyingDnsLabel.ifBlank { "Unknown" }.take(120),
    "statusMessage" to statusMessage.ifBlank { "Security diagnostic recorded." }.take(400),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  companion object {
    fun fromNetworkAudit(userId: String, audit: NetworkSecurityAudit): CloudSecurityAudit =
      CloudSecurityAudit(
        userId = userId,
        transportLabel = audit.transportLabel,
        interfaceName = audit.interfaceName,
        securityScore = audit.securityScore,
        activeProtectionsCount = audit.activeProtectionsCount,
        totalProtectionsCount = audit.totalProtectionsCount,
        wifiConnected = audit.isWifiConnected,
        vpnActive = audit.isVpnTransportActive,
        internetValidated = audit.isInternetValidated,
        captivePortal = audit.hasCaptivePortal,
        underlyingDnsLabel = audit.underlyingDnsLabel,
        statusMessage = audit.statusMessage
      )
  }
}

@Keep
@IgnoreExtraProperties
data class CloudSpeedBenchmark(
  @DocumentId val id: String = "",
  val userId: String = "",
  val downloadMbps: Double = 0.0,
  val latencyMs: Int = 0,
  val jitterMs: Int = 0,
  val serverLabel: String = "India • Mumbai",
  val protocol: String = VpnProtocol.DNS_SHIELD.name,
  val endpointLabel: String = "Cloudflare Edge (443)",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "downloadMbps" to downloadMbps.coerceIn(0.0, 10000.0),
    "latencyMs" to latencyMs.coerceIn(1, 30000),
    "jitterMs" to jitterMs.coerceIn(0, 10000),
    "serverLabel" to serverLabel.ifBlank { "Secure Node" }.take(100),
    "protocol" to (VpnProtocol.entries.firstOrNull { it.name == protocol } ?: VpnProtocol.DNS_SHIELD).name,
    "endpointLabel" to endpointLabel.ifBlank { "Edge Probe" }.take(100),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  companion object {
    fun fromResult(
      userId: String,
      result: SpeedBenchmarkResult,
      serverLabel: String,
      protocol: VpnProtocol
    ): CloudSpeedBenchmark = CloudSpeedBenchmark(
      userId = userId,
      downloadMbps = result.downloadMbps.toDouble(),
      latencyMs = result.latencyMs,
      jitterMs = result.jitterMs,
      serverLabel = serverLabel,
      protocol = protocol.name,
      endpointLabel = result.endpointLabel
    )
  }
}
