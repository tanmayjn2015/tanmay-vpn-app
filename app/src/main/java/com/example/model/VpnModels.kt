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
      "Local DNS Shield, DoH & OpenVPN UDP",
      "Malware, Phishing, Crypto-Miner & Tracker Blocker",
      "Wi-Fi Security Audit, IP Leak Check & Speed Test",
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
      "Unlimited Split Tunneling, Blocklist & Whitelist",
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
      "Priority DoH Encrypted Threat Intelligence DNS",
      "Protected Multi-Device License (up to 10 devices)"
    )
  );

  fun includes(required: SubscriptionTier): Boolean = true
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
    summary = "Low-battery DNS & DoH threat firewall with Wi-Fi auto-fallback",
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
    requiredTier = SubscriptionTier.FREE
  ),
  IKEV2(
    displayName = "IKEv2 / IPSec",
    cipherSuite = "AES-256-GCM • SHA-384",
    summary = "Resilient mobility switching between Wi-Fi and 5G",
    defaultPort = 500,
    requiredTier = SubscriptionTier.FREE
  )
}

enum class DnsResolverOption(
  val id: String,
  val displayName: String,
  val primaryIp: String,
  val secondaryIp: String,
  val dohEndpoint: String,
  val description: String
) {
  CLOUDFLARE(
    id = "cloudflare",
    displayName = "Cloudflare Secure",
    primaryIp = "1.1.1.1",
    secondaryIp = "1.0.0.1",
    dohEndpoint = "https://cloudflare-dns.com/dns-query",
    description = "Zero-log privacy-first global DNS & DoH resolver"
  ),
  QUAD9(
    id = "quad9",
    displayName = "Quad9 Threat Block",
    primaryIp = "9.9.9.9",
    secondaryIp = "149.112.112.112",
    dohEndpoint = "https://dns.quad9.net/dns-query",
    description = "Upstream threat intelligence & malware blocking"
  ),
  ADGUARD(
    id = "adguard",
    displayName = "AdGuard Privacy DNS",
    primaryIp = "94.140.14.14",
    secondaryIp = "94.140.15.15",
    dohEndpoint = "https://dns.adguard-dns.com/dns-query",
    description = "Network-level ad, tracker & analytics filtering"
  ),
  OPENDNS(
    id = "opendns",
    displayName = "Cisco OpenDNS Shield",
    primaryIp = "208.67.222.222",
    secondaryIp = "208.67.220.220",
    dohEndpoint = "https://doh.opendns.com/dns-query",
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

enum class ServerSortMode(val label: String) {
  RECOMMENDED("Recommended"),
  LOWEST_PING("Lowest Ping"),
  LOWEST_LOAD("Lowest Load"),
  ALPHABETICAL("Country A-Z")
}

enum class SecurityPreset(
  val id: String,
  val title: String,
  val subtitle: String
) {
  BALANCED("balanced", "Balanced Shield", "Everyday malware, phishing & tracker blocking"),
  STEALTH_FORTRESS("stealth", "Stealth Fortress", "DoH + Anti-Malware + Crypto + Social Guard"),
  GAMING_LOW_PING("gaming", "Gaming Turbo", "Lowest-latency node + 1400B MTU + Cloudflare"),
  PUBLIC_WIFI_LOCKDOWN("wifi_lockdown", "Public Wi-Fi", "Strict Kill Switch + IPv6/DNS Leak + DoH")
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
  BLOCKED_TRACKER,
  BLOCKED_CRYPTO,
  BLOCKED_SOCIAL,
  BLOCKED_FAMILY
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
  val cryptoMinerGuardEnabled: Boolean = true,
  val socialTrackerBlockerEnabled: Boolean = false,
  val familySafeFilterEnabled: Boolean = false,
  val dohEncryptedDnsEnabled: Boolean = true,
  val killSwitchEnabled: Boolean = false,
  val dnsLeakProtectionEnabled: Boolean = true,
  val ipv6LeakGuardEnabled: Boolean = true,
  val autoConnectOnLaunch: Boolean = false,
  val mtuSize: Int = 1400,
  val favoriteServerIds: Set<String> = setOf("in-mum-01", "us-sjc-01", "nl-ams-01"),
  val bypassedPackages: Set<String> = emptySet(),
  val customBlockedDomains: Set<String> = emptySet(),
  val customAllowedDomains: Set<String> = emptySet(),
  val designTheme: AppDesignTheme = AppDesignTheme.PREMIUM_NEON,
  val subscriptionTier: SubscriptionTier = SubscriptionTier.ULTRA,
  val billingCycle: BillingCycle = BillingCycle.MONTHLY,
  val adminNoticeBanner: String = "",
  val adminPinEnabled: Boolean = true,
  val adminRegistered: Boolean = false,
  val adminPinHash: String = "",
  val adminPinSalt: String = "",
  val boundAdminDeviceHash: String = "",
  val boundAdminDeviceLabel: String = "",
  val boundAdminShortSig: String = "",
  val adminOnlyThisDevice: Boolean = true,
  val maintenanceLockdown: Boolean = false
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
  val recommendations: List<String>,
  val linkDownstreamMbps: Int = 0,
  val linkUpstreamMbps: Int = 0,
  val mtu: Int = 0,
  val isPrivateDnsActive: Boolean = false,
  val privateDnsServer: String? = null,
  val hasConflictingVpn: Boolean = false,
  val hasPrivateDnsConflict: Boolean = false
)

data class PublicIpReport(
  val publicIp: String,
  val country: String,
  val city: String,
  val ispOrAsn: String,
  val dnsLeakSafe: Boolean,
  val leakSummary: String,
  val checkedAtMs: Long
)

data class SpeedBenchmarkResult(
  val downloadMbps: Float,
  val latencyMs: Int,
  val jitterMs: Int,
  val endpointLabel: String,
  val measuredAtMs: Long
)

data class DomainCheckResult(
  val domain: String,
  val action: DnsAction,
  val resolvedIps: List<String>,
  val lookupMs: Int,
  val detail: String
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

enum class ServerFeatureFilter(val label: String) {
  ALL("All Features"),
  DOUBLE_HOP("Double-Hop"),
  ANTI_MALWARE("Malware Block"),
  LOW_PING("Low-Ping Gaming"),
  STREAMING("Streaming")
}

data class PortScanEntry(
  val port: Int,
  val serviceName: String,
  val isOpen: Boolean,
  val latencyMs: Int?,
  val securityNote: String
)

data class PortScanReport(
  val targetHost: String,
  val entries: List<PortScanEntry>,
  val scannedAtMs: Long
) {
  val openCount: Int get() = entries.count { it.isOpen }
}

data class TlsCertReport(
  val host: String,
  val protocolVersion: String,
  val cipherSuite: String,
  val issuer: String,
  val subject: String,
  val daysUntilExpiry: Long,
  val isValidNow: Boolean,
  val checkedAtMs: Long
)

data class HostStabilityReport(
  val host: String,
  val sentCount: Int,
  val receivedCount: Int,
  val minMs: Int,
  val avgMs: Int,
  val maxMs: Int,
  val jitterMs: Int,
  val packetLossPercent: Int
)

data class LanGatewayInfo(
  val interfaceName: String,
  val localAddresses: List<String>,
  val gatewayAddress: String,
  val dnsServers: List<String>,
  val domains: String
)

data class SubnetAnalysisReport(
  val inputCidr: String,
  val networkAddress: String,
  val broadcastAddress: String,
  val firstUsableHost: String,
  val lastUsableHost: String,
  val subnetMask: String,
  val wildcardMask: String,
  val totalUsableHosts: Long,
  val scopeLabel: String
)

data class PassphraseAuditReport(
  val length: Int,
  val entropyBits: Double,
  val strengthLabel: String,
  val hasUpper: Boolean,
  val hasLower: Boolean,
  val hasDigit: Boolean,
  val hasSymbol: Boolean,
  val recommendations: List<String>
)

data class DohLookupReport(
  val domain: String,
  val recordType: String,
  val resolvedRecords: List<String>,
  val ttlSeconds: Int,
  val lookupMs: Int,
  val dnssecValidated: Boolean
)

data class HttpSecurityHeaderReport(
  val targetHost: String,
  val statusCode: Int,
  val presentHeaders: List<String>,
  val missingHeaders: List<String>,
  val grade: String,
  val checkedAtMs: Long
)

data class AdminAuditEvent(
  val id: Long,
  val timestampMs: Long,
  val title: String,
  val detail: String,
  val isAlert: Boolean = false
)

data class UrlSafetyReport(
  val inputUrl: String,
  val normalizedHost: String,
  val scheme: String,
  val riskScore: Int,
  val verdictLabel: String,
  val isSafe: Boolean,
  val dnsAction: DnsAction,
  val flags: List<String>,
  val checkedAtMs: Long
)

data class CryptoHashReport(
  val inputLength: Int,
  val sha256Hex: String,
  val sha512Hex: String,
  val md5Hex: String,
  val generatedAtMs: Long
)
