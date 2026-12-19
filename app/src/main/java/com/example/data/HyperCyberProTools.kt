package com.example.data

import java.net.Inet6Address
import java.net.InetAddress
import java.util.Locale
import kotlin.math.log2
import kotlin.math.pow

enum class WifiSecurityMode(val label: String, val baseRisk: Int) {
  OPEN("Open (No Password)", 90),
  WEP("WEP (Broken)", 82),
  WPA("WPA (Legacy TKIP)", 58),
  WPA2("WPA2-PSK (Standard)", 24),
  WPA3("WPA3-SAE (Modern)", 8)
}

data class WifiRiskReport(
  val riskScore: Int,
  val riskLevel: String,
  val recommendations: List<String>
)

data class VpnTransferReport(
  val rawTransferSeconds: Double,
  val wireGuardSeconds: Double,
  val openVpnSeconds: Double,
  val wireGuardOverheadMb: Double,
  val openVpnOverheadMb: Double,
  val estimatedMonthlyGb: Double,
  val recommendedProtocol: String
)

enum class FirewallAction(val label: String) {
  DROP("DROP"),
  REJECT("REJECT"),
  ALLOW("ALLOW")
}

enum class FirewallProtocol(val label: String) {
  TCP("tcp"),
  UDP("udp"),
  BOTH("both")
}

data class FirewallRulesReport(
  val target: String,
  val port: Int,
  val iptablesCmd: String,
  val nftablesCmd: String,
  val ufwCmd: String
)

data class CrackTimeEstimate(
  val attackerLabel: String,
  val guessesPerSecond: String,
  val durationText: String
)

data class CrackTimeMatrixReport(
  val length: Int,
  val charsetSize: Int,
  val entropyBits: Double,
  val grade: String,
  val estimates: List<CrackTimeEstimate>
)

data class EmailDnsAuditReport(
  val defenseScore: Int,
  val spfStatus: String,
  val dmarcStatus: String,
  val dkimStatus: String,
  val findings: List<String>
)

data class Ipv6InspectorReport(
  val original: String,
  val expanded: String,
  val scopeLabel: String,
  val leakRisk: String,
  val notes: List<String>
)

data class HardeningSnippetsReport(
  val domain: String,
  val nginxSnippet: String,
  val apacheSnippet: String,
  val cloudflareHeaders: String
)

data class IocExtractionReport(
  val ipv4Addresses: List<String>,
  val domains: List<String>,
  val emails: List<String>,
  val hashes: List<String>,
  val cves: List<String>,
  val totalFound: Int
)

object HyperCyberProTools {

  // Tool 20: Wi-Fi Evil-Twin & Encryption Risk Evaluator
  fun evaluateWifiSecurityProfile(
    mode: WifiSecurityMode,
    isPublicNetwork: Boolean,
    hasCaptivePortal: Boolean,
    isHiddenSsid: Boolean
  ): WifiRiskReport {
    var score = mode.baseRisk
    val recs = mutableListOf<String>()

    if (mode == WifiSecurityMode.OPEN || mode == WifiSecurityMode.WEP) {
      recs += "Enable WireGuard + Kill Switch immediately before sending any traffic."
    }
    if (mode == WifiSecurityMode.WPA) {
      recs += "Avoid sensitive logins on TKIP networks; enforce DNS-over-HTTPS (DoH)."
    }
    if (isPublicNetwork) {
      score += 22
      recs += "Public Wi-Fi detected: turn on Auto-Pilot Wi-Fi Lock & Block Untracked Apps."
    }
    if (hasCaptivePortal) {
      score += 14
      recs += "Complete captive portal first, then reconnect VPN with MTU 1280 for stability."
    }
    if (isHiddenSsid) {
      score += 6
      recs += "Hidden SSIDs still leak probe requests—disable auto-reconnect in phone Wi-Fi settings."
    }
    if (recs.isEmpty()) {
      recs += "WPA3 private network looks solid. Keep DoH + Malware Shield enabled for defense-in-depth."
    }

    val clamped = score.coerceIn(0, 100)
    val level = when {
      clamped >= 70 -> "CRITICAL"
      clamped >= 45 -> "HIGH"
      clamped >= 25 -> "MODERATE"
      else -> "LOW"
    }
    return WifiRiskReport(riskScore = clamped, riskLevel = level, recommendations = recs)
  }

  // Tool 21: Real VPN Transfer & Protocol Overhead Calculator
  fun calculateTransferAndDataPlan(
    fileSizeMb: Double,
    linkSpeedMbps: Double,
    dailyVpnHours: Double = 4.0
  ): Result<VpnTransferReport> {
    if (!fileSizeMb.isFinite() || fileSizeMb <= 0.0) {
      return Result.failure(IllegalArgumentException("Enter a file size greater than 0 MB."))
    }
    if (!linkSpeedMbps.isFinite() || linkSpeedMbps <= 0.0) {
      return Result.failure(IllegalArgumentException("Enter a link speed greater than 0 Mbps."))
    }
    val safeHours = dailyVpnHours.coerceIn(0.0, 24.0)
    val rawMbps = linkSpeedMbps / 8.0 // MB/s
    val rawSec = fileSizeMb / rawMbps
    val wgOverheadFactor = 0.048
    val ovpnOverheadFactor = 0.142
    val wgSec = rawSec * (1.0 + wgOverheadFactor)
    val ovpnSec = rawSec * (1.0 + ovpnOverheadFactor)
    val monthlyGb = ((rawMbps * 0.20) * 3600.0 * safeHours * 30.0) / 1024.0

    return Result.success(
      VpnTransferReport(
        rawTransferSeconds = rawSec,
        wireGuardSeconds = wgSec,
        openVpnSeconds = ovpnSec,
        wireGuardOverheadMb = fileSizeMb * wgOverheadFactor,
        openVpnOverheadMb = fileSizeMb * ovpnOverheadFactor,
        estimatedMonthlyGb = monthlyGb,
        recommendedProtocol = if (linkSpeedMbps >= 40.0) "WireGuard (Fastest)" else "WireGuard / IKEv2"
      )
    )
  }

  fun formatDurationSeconds(seconds: Double): String {
    if (!seconds.isFinite() || seconds < 0.0) return "—"
    return when {
      seconds < 60.0 -> String.format(Locale.US, "%.1f sec", seconds)
      seconds < 3600.0 -> {
        val m = (seconds / 60.0).toInt()
        val s = (seconds % 60.0).toInt()
        "${m}m ${s}s"
      }
      seconds < 86400.0 -> {
        val h = (seconds / 3600.0).toInt()
        val m = ((seconds % 3600.0) / 60.0).toInt()
        "${h}h ${m}m"
      }
      else -> {
        val days = seconds / 86400.0
        when {
          days < 365.0 -> String.format(Locale.US, "%.1f days", days)
          days < 365.0 * 1000.0 -> String.format(Locale.US, "%.1f years", days / 365.0)
          days < 365.0 * 1_000_000.0 -> String.format(Locale.US, "%.1fK years", days / 365_000.0)
          days < 365.0 * 1_000_000_000.0 -> String.format(Locale.US, "%.1fM years", days / 365_000_000.0)
          else -> String.format(Locale.US, "%.2e years", days / 365.0)
        }
      }
    }
  }

  // Tool 22: Firewall Rule Generator (iptables / nftables / UFW)
  private val cidrRegex = Regex("^([0-9]{1,3}\\.){3}[0-9]{1,3}(/(?:[0-9]|[12][0-9]|3[0-2]))?$")

  fun generateFirewallRules(
    rawTarget: String,
    rawPort: String,
    protocol: FirewallProtocol,
    action: FirewallAction
  ): Result<FirewallRulesReport> {
    val target = rawTarget.trim()
    if (!cidrRegex.matches(target)) {
      return Result.failure(IllegalArgumentException("Use a valid IPv4 or CIDR like 203.0.113.10 or 10.0.0.0/8."))
    }
    val octets = target.substringBefore("/").split(".")
    if (octets.any { (it.toIntOrNull() ?: 999) > 255 }) {
      return Result.failure(IllegalArgumentException("IPv4 octets must be between 0 and 255."))
    }
    val port = rawPort.trim().toIntOrNull()
    if (port == null || port !in 1..65535) {
      return Result.failure(IllegalArgumentException("Port must be between 1 and 65535."))
    }

    val iptablesAction = action.name
    val nftAction = action.name.lowercase(Locale.US)
    val ufwAction = when (action) {
      FirewallAction.DROP -> "deny"
      FirewallAction.REJECT -> "reject"
      FirewallAction.ALLOW -> "allow"
    }

    val iptablesCmd = if (protocol == FirewallProtocol.BOTH) {
      "iptables -A INPUT -s $target -p tcp --dport $port -j $iptablesAction\n" +
        "iptables -A INPUT -s $target -p udp --dport $port -j $iptablesAction"
    } else {
      "iptables -A INPUT -s $target -p ${protocol.label} --dport $port -j $iptablesAction"
    }

    val nftProtoExpr = if (protocol == FirewallProtocol.BOTH) {
      "meta l4proto { tcp, udp } th dport $port"
    } else {
      "${protocol.label} dport $port"
    }
    val nftablesCmd = "nft add rule inet filter input ip saddr $target $nftProtoExpr $nftAction"

    val ufwCmd = if (protocol == FirewallProtocol.BOTH) {
      "ufw $ufwAction from $target to any port $port"
    } else {
      "ufw $ufwAction from $target to any port $port proto ${protocol.label}"
    }

    return Result.success(
      FirewallRulesReport(
        target = target,
        port = port,
        iptablesCmd = iptablesCmd,
        nftablesCmd = nftablesCmd,
        ufwCmd = ufwCmd
      )
    )
  }

  // Tool 23: Password Entropy & Brute-Force Crack-Time Matrix
  fun calculateCrackTimeMatrix(password: String): CrackTimeMatrixReport {
    var charset = 0
    if (password.any { it.isLowerCase() }) charset += 26
    if (password.any { it.isUpperCase() }) charset += 26
    if (password.any { it.isDigit() }) charset += 10
    if (password.any { !it.isLetterOrDigit() && !it.isWhitespace() }) charset += 32
    if (password.any { it.isWhitespace() }) charset += 1

    val entropy = if (password.isEmpty() || charset == 0) 0.0 else password.length * log2(charset.toDouble())
    val combinations = if (entropy <= 0.0) 0.0 else 2.0.pow(entropy.coerceAtMost(1000.0))
    val avgGuesses = combinations / 2.0

    val profiles = listOf(
      "Online Throttled API" to 100.0,
      "Offline CPU Hash" to 100_000.0,
      "Single Modern GPU" to 10_000_000_000.0,
      "Massive GPU Cluster" to 1_000_000_000_000.0
    )

    val estimates = profiles.map { (label, rate) ->
      val rateText = when (rate) {
        100.0 -> "100 / sec"
        100_000.0 -> "100K / sec"
        10_000_000_000.0 -> "10B / sec"
        else -> "1T / sec"
      }
      val duration = if (password.isEmpty()) "Instant" else if (entropy > 500.0) "Heat Death+" else formatDurationSeconds(avgGuesses / rate)
      CrackTimeEstimate(label, rateText, duration)
    }

    val grade = when {
      entropy >= 100.0 -> "ELITE"
      entropy >= 75.0 -> "STRONG"
      entropy >= 50.0 -> "FAIR"
      entropy >= 30.0 -> "WEAK"
      else -> "CRITICAL"
    }

    return CrackTimeMatrixReport(
      length = password.length,
      charsetSize = charset,
      entropyBits = entropy,
      grade = grade,
      estimates = estimates
    )
  }

  // Tool 24: Email SPF / DMARC / DKIM DNS Policy Auditor
  fun auditEmailDnsPolicy(
    rawSpf: String,
    rawDmarc: String,
    rawDkim: String
  ): EmailDnsAuditReport {
    val spf = rawSpf.trim()
    val dmarc = rawDmarc.trim()
    val dkim = rawDkim.trim()
    val findings = mutableListOf<String>()
    var score = 100

    val spfStatus = when {
      spf.isBlank() || !spf.contains("v=spf1", ignoreCase = true) -> {
        score -= 35
        findings += "SPF missing or invalid (expected v=spf1 record)."
        "MISSING"
      }
      spf.contains("+all", ignoreCase = true) -> {
        score -= 40
        findings += "CRITICAL: SPF uses '+all', allowing any server to spoof your domain!"
        "UNSAFE (+all)"
      }
      spf.contains("-all", ignoreCase = true) -> {
        findings += "SPF uses strict HardFail (-all)."
        "STRICT (-all)"
      }
      spf.contains("~all", ignoreCase = true) -> {
        score -= 10
        findings += "SPF uses SoftFail (~all). Upgrade to -all after testing senders."
        "SOFTFAIL (~all)"
      }
      else -> {
        score -= 20
        findings += "SPF lacks an explicit terminator (~all or -all)."
        "INCOMPLETE"
      }
    }

    val dmarcStatus = when {
      dmarc.isBlank() || !dmarc.contains("v=DMARC1", ignoreCase = true) -> {
        score -= 35
        findings += "DMARC record missing (add _dmarc TXT record)."
        "MISSING"
      }
      dmarc.contains("p=reject", ignoreCase = true) -> {
        findings += "DMARC enforces p=reject against spoofing."
        "ENFORCED (reject)"
      }
      dmarc.contains("p=quarantine", ignoreCase = true) -> {
        score -= 10
        findings += "DMARC uses p=quarantine. Promote to p=reject for maximum safety."
        "QUARANTINE"
      }
      dmarc.contains("p=none", ignoreCase = true) -> {
        score -= 22
        findings += "DMARC is in monitor-only mode (p=none); spoofed mail is still delivered."
        "MONITOR (none)"
      }
      else -> {
        score -= 20
        findings += "DMARC missing valid policy tag (p=none|quarantine|reject)."
        "INVALID"
      }
    }
    if (dmarc.contains("v=DMARC1", ignoreCase = true) && !dmarc.contains("rua=", ignoreCase = true)) {
      score -= 8
      findings += "Add rua=mailto:... to DMARC to receive aggregate spoofing reports."
    }

    val dkimStatus = when {
      dkim.isBlank() -> {
        score -= 20
        findings += "DKIM public key missing—add a 2048-bit RSA selector key."
        "MISSING"
      }
      dkim.contains("v=DKIM1", ignoreCase = true) && dkim.contains("p=", ignoreCase = true) -> {
        val keyLen = dkim.substringAfter("p=").substringBefore(";").trim().length
        if (keyLen < 120) {
          score -= 12
          findings += "DKIM key looks short (<1024 bits). Rotate to 2048-bit."
          "WEAK KEY"
        } else {
          findings += "DKIM record looks valid with a strong key."
          "VALID"
        }
      }
      else -> {
        score -= 15
        findings += "DKIM record should include v=DKIM1; p=<public-key>."
        "INVALID"
      }
    }

    return EmailDnsAuditReport(
      defenseScore = score.coerceIn(0, 100),
      spfStatus = spfStatus,
      dmarcStatus = dmarcStatus,
      dkimStatus = dkimStatus,
      findings = findings
    )
  }

  // Tool 25: IPv6 Dual-Stack & Leak Scope Inspector
  fun inspectIpv6Address(rawIp: String): Result<Ipv6InspectorReport> {
    val clean = rawIp.trim().removeSurrounding("[", "]")
    if (clean.isBlank() || !clean.contains(":")) {
      return Result.failure(IllegalArgumentException("Enter a valid IPv6 address like 2001:db8::1 or fe80::1."))
    }
    return runCatching {
      val parsed = InetAddress.getByName(clean)
      require(parsed is Inet6Address) { "Address is not an IPv6 address." }
      val bytes = parsed.address
      val hextets = (0 until 8).map { i ->
        val hi = bytes[i * 2].toInt() and 0xFF
        val lo = bytes[i * 2 + 1].toInt() and 0xFF
        String.format(Locale.US, "%04x", (hi shl 8) or lo)
      }
      val expanded = hextets.joinToString(":")
      val firstByte = bytes[0].toInt() and 0xFF
      val isIpv4Mapped = (0 until 10).all { bytes[it] == 0.toByte() } &&
        bytes[10] == 0xFF.toByte() && bytes[11] == 0xFF.toByte()

      val (scope, risk, note) = when {
        parsed.isLoopbackAddress -> Triple("Loopback (::1)", "NONE", "Stays strictly inside this device.")
        parsed.isLinkLocalAddress -> Triple("Link-Local (fe80::/10)", "LOW", "Non-routable LAN address; cannot leak to the public internet.")
        parsed.isMulticastAddress -> Triple("Multicast (ff00::/8)", "LOW", "Local/group broadcast scope.")
        isIpv4Mapped -> Triple("IPv4-Mapped (::ffff:0:0/96)", "MODERATE", "Embeds an IPv4 address inside IPv6 dual-stack sockets.")
        (firstByte and 0xFE) == 0xFC -> Triple("Unique Local / ULA (fc00::/7)", "LOW", "Private internal IPv6 range (like 10.0.0.0/8).")
        (firstByte and 0xE0) == 0x20 -> Triple("Global Unicast (2000::/3)", "HIGH", "Publicly routable IPv6! Keep IPv6 Leak Guard enabled in VPN.")
        else -> Triple("Reserved / Special", "MODERATE", "Check routing table before whitelisting.")
      }

      Ipv6InspectorReport(
        original = clean,
        expanded = expanded,
        scopeLabel = scope,
        leakRisk = risk,
        notes = listOf(note, "Canonical length: 128 bits (8 × 16-bit hextets).")
      )
    }
  }

  // Tool 26: Nginx / Apache / Cloudflare Security Header Hardening Builder
  fun buildHardeningSnippets(rawDomain: String): HardeningSnippetsReport {
    val domain = rawDomain.trim()
      .removePrefix("https://")
      .removePrefix("http://")
      .substringBefore("/")
      .ifBlank { "example.com" }

    val nginx = """
      # Security Headers for $domain
      add_header Strict-Transport-Security "max-age=63072000; includeSubDomains; preload" always;
      add_header X-Frame-Options "DENY" always;
      add_header X-Content-Type-Options "nosniff" always;
      add_header Referrer-Policy "strict-origin-when-cross-origin" always;
      add_header Permissions-Policy "camera=(), microphone=(), geolocation=()" always;
      add_header Content-Security-Policy "default-src 'self'; frame-ancestors 'none';" always;
    """.trimIndent()

    val apache = """
      # Security Headers for $domain
      Header always set Strict-Transport-Security "max-age=63072000; includeSubDomains; preload"
      Header always set X-Frame-Options "DENY"
      Header always set X-Content-Type-Options "nosniff"
      Header always set Referrer-Policy "strict-origin-when-cross-origin"
      Header always set Permissions-Policy "camera=(), microphone=(), geolocation=()"
      Header always set Content-Security-Policy "default-src 'self'; frame-ancestors 'none';"
    """.trimIndent()

    val cf = """
      /*
        Strict-Transport-Security: max-age=63072000; includeSubDomains; preload
        X-Frame-Options: DENY
        X-Content-Type-Options: nosniff
        Referrer-Policy: strict-origin-when-cross-origin
        Permissions-Policy: camera=(), microphone=(), geolocation=()
        Content-Security-Policy: default-src 'self'; frame-ancestors 'none';
    """.trimIndent()

    return HardeningSnippetsReport(domain, nginx, apache, cf)
  }

  // Tool 27: Offline Threat Log IOC Extractor
  private val ipv4Regex = Regex("\\b(?:(?:25[0-5]|2[0-4]\\d|1?\\d?\\d)\\.){3}(?:25[0-5]|2[0-4]\\d|1?\\d?\\d)\\b")
  private val emailRegex = Regex("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b")
  private val cveRegex = Regex("\\bCVE-\\d{4}-\\d{4,7}\\b", RegexOption.IGNORE_CASE)
  private val hashRegex = Regex("\\b(?:[a-fA-F0-9]{64}|[a-fA-F0-9]{40}|[a-fA-F0-9]{32})\\b")
  private val domainRegex = Regex("\\b(?:[a-zA-Z0-9-]+\\.)+(?:com|net|org|io|dev|xyz|ru|cn|info|top|biz|cc|app|co|me|gov|edu)\\b", RegexOption.IGNORE_CASE)

  fun extractIocsFromText(rawText: String): IocExtractionReport {
    val ips = ipv4Regex.findAll(rawText).map { it.value }.distinct().toList()
    val emails = emailRegex.findAll(rawText).map { it.value.lowercase(Locale.US) }.distinct().toList()
    val cves = cveRegex.findAll(rawText).map { it.value.uppercase(Locale.US) }.distinct().toList()
    val hashes = hashRegex.findAll(rawText).map { it.value.lowercase(Locale.US) }.distinct().toList()
    val emailDomains = emails.map { it.substringAfter("@") }.toSet()
    val domains = domainRegex.findAll(rawText)
      .map { it.value.lowercase(Locale.US) }
      .filterNot { it in emailDomains }
      .distinct()
      .toList()

    val total = ips.size + domains.size + emails.size + hashes.size + cves.size
    return IocExtractionReport(
      ipv4Addresses = ips,
      domains = domains,
      emails = emails,
      hashes = hashes,
      cves = cves,
      totalFound = total
    )
  }
}
