package com.example.model

enum class VpnConnectionState {
  DISCONNECTED,
  CONNECTING,
  CONNECTED,
  DISCONNECTING,
  ERROR
}

enum class AppDesignTheme(val id: String, val displayName: String) {
  PREMIUM_NEON("premium_neon", "TANMAY Neon"),
  OBSIDIAN_EMERALD("obsidian_emerald", "Obsidian Emerald"),
  CYBER_COBALT("cyber_cobalt", "Cyber Cobalt"),
  TACTICAL_AMBER("tactical_amber", "Tactical Gold"),
  CRIMSON_STEALTH("crimson_stealth", "Crimson Stealth")
}

enum class SubscriptionTier(
  val id: String,
  val displayName: String,
  val badgeLabel: String,
  val monthlyPrice: String,
  val annualPrice: String,
  val annualSavingsLabel: String,
  val tagline: String,
  val features: List<String>
) {
  FREE(
    id = "free",
    displayName = "Free Shield",
    badgeLabel = "FREE",
    monthlyPrice = "$0",
    annualPrice = "$0",
    annualSavingsLabel = "Always Free",
    tagline = "Essential encrypted DNS & Wi-Fi security for everyday browsing",
    features = listOf(
      "4 Global VPN Nodes (India, US, Netherlands)",
      "Local DNS Shield & OpenVPN UDP",
      "Malware, Phishing & Ad/Tracker Blocker",
      "Wi-Fi Security Audit & DNS Auto-Fallback",
      "Per-App Split Tunneling (up to 5 apps)"
    )
  ),
  PRO(
    id = "pro",
    displayName = "Tanmay Pro",
    badgeLabel = "PRO",
    monthlyPrice = "$4.99/mo",
    annualPrice = "$39.99/yr",
    annualSavingsLabel = "Save 33%",
    tagline = "High-speed global relays, WireGuard-Sec & full leak protection",
    features = listOf(
      "12+ Global High-Speed VPN Locations",
      "WireGuard-Sec & IKEv2 / IPSec Protocols",
      "Strict VPN Kill Switch & IPv6 Leak Guard",
      "Unlimited Split Tunneling & Custom Blocklist",
      "Low-Ping Gaming & Streaming Optimized Nodes"
    )
  ),
  ULTRA(
    id = "ultra",
    displayName = "Ultra Security",
    badgeLabel = "ULTRA",
    monthlyPrice = "$8.99/mo",
    annualPrice = "$69.99/yr",
    annualSavingsLabel = "Save 35%",
    tagline = "Maximum privacy with Double-Hop Core & multi-device protection",
    features = listOf(
      "All 15+ Nodes + Double-Hop Security Core",
      "Zurich Vault, Stockholm & Reykjavik Relays",
      "All 5 Tactical & Neon Themes & Deep Packet Audit",
      "Priority Upstream Threat Intelligence DNS",
      "Protected Multi-Device License (up to 10 devices)"
    )
  );

  fun includes(required: SubscriptionTier): Boolean = this.ordinal >= required.ordinal
}

enum class BillingCycle(val id: String, val label: String) {
  MONTHLY("monthly", "Monthly"),
  ANNUAL("annual", "Annual")
}

enum class VpnProtocol(
  val displayName: String,
  val cipherSuite: String,
  val summary: String,
  val defaultPort: Int,
  val requiredTier: SubscriptionTier
) {
  DNS_SHIELD(
    displayName = "Local DNS Shield",
    cipherSuite = "Encrypted Resolver • Zero-Drop",
    summary = "Low-battery DNS threat firewall with Wi-Fi auto-fallback",
    defaultPort = 53,
    requiredTier = SubscriptionTier.FREE
  ),
  OPENVPN_UDP(
    displayName = "OpenVPN UDP",
    cipherSuite = "AES-256-GCM • RSA-4096",
    summary = "Battle-tested firewall traversal over UDP",
    defaultPort = 1194,
    requiredTier = SubscriptionTier.FREE
  ),
  WIREGUARD(
    displayName = "WireGuard-Sec",
    cipherSuite = "ChaCha20-Poly1305 • BLAKE2s",
    summary = "Ultra-fast kernel-grade handshake & modern cryptography",
    defaultPort = 51820,
    requiredTier = SubscriptionTier.PRO
  ),
  IKEV2(
    displayName = "IKEv2 / IPSec",
    cipherSuite = "AES-256-GCM • SHA-384",
    summary = "Resilient mobility switching between Wi-Fi and 5G",
    defaultPort = 500,
    requiredTier = SubscriptionTier.PRO
  )
}

enum class DnsResolverOption(
  val id: String,
  val displayName: String,
  val primaryIp: String,
  val secondaryIp: String,
  val description: String
) {
  CLOUDFLARE(
    id = "cloudflare",
    displayName = "Cloudflare Secure",
    primaryIp = "1.1.1.1",
    secondaryIp = "1.0.0.1",
    description = "Zero-log privacy-first global DNS resolver"
  ),
  QUAD9(
    id = "quad9",
    displayName = "Quad9 Threat Block",
    primaryIp = "9.9.9.9",
    secondaryIp = "149.112.112.112",
    description = "Upstream threat intelligence & malware blocking"
  ),
  ADGUARD(
    id = "adguard",
    displayName = "AdGuard Privacy DNS",
    primaryIp = "94.140.14.14",
    secondaryIp = "94.140.15.15",
    description = "Network-level ad, tracker & analytics filtering"
  ),
  OPENDNS(
    id = "opendns",
    displayName = "Cisco OpenDNS Shield",
    primaryIp = "208.67.222.222",
    secondaryIp = "208.67.220.220",
    description = "Phishing protection & enterprise DNS security"
  )
}

enum class ServerRegion(val label: String) {
  ALL("All"),
  FREE("Free"),
  AMERICAS("Americas"),
  EUROPE("Europe"),
  ASIA_PACIFIC("Asia-Pacific"),
  SPECIALTY("Security Core")
}

data class VpnServerNode(
  val id: String,
  val country: String,
  val city: String,
  val flagEmoji: String,
  val region: ServerRegion,
  val hostAddress: String,
  val pingPort: Int,
  val loadPercent: Int,
  val latencyMs: Int? = null,
  val isDoubleHop: Boolean = false,
  val isAntiMalware: Boolean = false,
  val isStreaming: Boolean = false,
  val isGaming: Boolean = false,
  val requiredTier: SubscriptionTier = SubscriptionTier.FREE,
  val suggestedDns: DnsResolverOption = DnsResolverOption.CLOUDFLARE
) {
  val fullName: String get() = "$country • $city"
}

enum class DnsAction {
  ALLOWED,
  BLOCKED_MALWARE,
  BLOCKED_PHISHING,
  BLOCKED_TRACKER
}

data class DnsLogEntry(
  val id: Long,
  val timestampMs: Long,
  val domain: String,
  val action: DnsAction,
  val resolverIp: String
)

data class VpnTelemetry(
  val downloadSpeedKbps: Float = 0f,
  val uploadSpeedKbps: Float = 0f,
  val totalRxBytes: Long = 0L,
  val totalTxBytes: Long = 0L,
  val dnsQueriesCount: Int = 0,
  val threatsBlockedCount: Int = 0,
  val connectedSinceMs: Long = 0L,
  val tunnelIp: String = "10.8.0.2",
  val activeDnsIp: String = "1.1.1.1",
  val speedHistoryRx: List<Float> = List(20) { 0f },
  val speedHistoryTx: List<Float> = List(20) { 0f }
)

data class VpnSettingsState(
  val selectedServerId: String = "in-mum-01",
  val protocol: VpnProtocol = VpnProtocol.DNS_SHIELD,
  val dnsResolver: DnsResolverOption = DnsResolverOption.QUAD9,
  val malwareShieldEnabled: Boolean = true,
  val adTrackerBlockerEnabled: Boolean = true,
  val phishingGuardEnabled: Boolean = true,
  val killSwitchEnabled: Boolean = false,
  val dnsLeakProtectionEnabled: Boolean = true,
  val ipv6LeakGuardEnabled: Boolean = true,
  val autoConnectOnLaunch: Boolean = false,
  val mtuSize: Int = 1400,
  val favoriteServerIds: Set<String> = setOf("in-mum-01", "us-sjc-01", "nl-ams-01"),
  val bypassedPackages: Set<String> = emptySet(),
  val customBlockedDomains: Set<String> = emptySet(),
  val designTheme: AppDesignTheme = AppDesignTheme.PREMIUM_NEON,
  val subscriptionTier: SubscriptionTier = SubscriptionTier.FREE,
  val billingCycle: BillingCycle = BillingCycle.MONTHLY
)

data class NetworkSecurityAudit(
  val transportLabel: String,
  val isWifiConnected: Boolean,
  val isInternetValidated: Boolean,
  val isVpnTransportActive: Boolean,
  val hasCaptivePortal: Boolean,
  val isMetered: Boolean,
  val underlyingDnsLabel: String,
  val interfaceName: String,
  val securityScore: Int,
  val activeProtectionsCount: Int,
  val totalProtectionsCount: Int,
  val statusMessage: String,
  val recommendations: List<String>
)

data class InstalledAppInfo(
  val packageName: String,
  val appName: String,
  val isBypassed: Boolean
)

data class VpnUserProfile(
  val email: String,
  val displayName: String,
  val createdAtMs: Long,
  val lastLoginAtMs: Long
)

data class AuthSessionState(
  val isInitialized: Boolean = false,
  val isLoggedIn: Boolean = false,
  val currentUser: VpnUserProfile? = null,
  val rememberedEmail: String = "",
  val registeredAccountCount: Int = 0,
  val isBusy: Boolean = false,
  val errorMessage: String? = null,
  val infoMessage: String? = null
)
