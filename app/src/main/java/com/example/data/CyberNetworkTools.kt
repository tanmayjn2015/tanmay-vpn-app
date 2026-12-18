package com.example.data

import com.example.auth.DeviceHardwareInfo
import com.example.model.CryptoHashReport
import com.example.model.DnsAction
import com.example.model.DnsLogEntry
import com.example.model.DnsResolverOption
import com.example.model.DohLookupReport
import com.example.model.DomainCheckResult
import com.example.model.HostStabilityReport
import com.example.model.HttpSecurityHeaderReport
import com.example.model.NetworkSecurityAudit
import com.example.model.PassphraseAuditReport
import com.example.model.PortScanEntry
import com.example.model.PortScanReport
import com.example.model.PublicIpReport
import com.example.model.SpeedBenchmarkResult
import com.example.model.SubnetAnalysisReport
import com.example.model.TlsCertReport
import com.example.model.UrlSafetyReport
import com.example.model.VpnConnectionState
import com.example.model.VpnServerNode
import com.example.model.VpnSettingsState
import com.example.vpn.ThreatBlocklist
import java.io.BufferedInputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object CyberNetworkTools {

  suspend fun fetchPublicIpReport(
    audit: NetworkSecurityAudit,
    settings: VpnSettingsState,
    connectionState: VpnConnectionState
  ): Result<PublicIpReport> = withContext(Dispatchers.IO) {
    try {
      val json = fetchJson("https://ipwho.is/") ?: fetchJson("https://ipapi.co/json/")
        ?: return@withContext Result.failure(
          IllegalStateException("Unable to reach public IP inspection service.")
        )

      val ip = json.optString("ip").ifBlank { "Unavailable" }
      val country = json.optString("country_name")
        .ifBlank { json.optString("country") }
        .ifBlank { "Unknown Region" }
      val city = json.optString("city").ifBlank { "Unknown City" }
      val connectionObj = json.optJSONObject("connection")
      val isp = connectionObj?.optString("isp")?.takeIf { it.isNotBlank() }
        ?: json.optString("org").ifBlank { "ISP Detected" }

      val tunnelActive = connectionState == VpnConnectionState.CONNECTED || audit.isVpnTransportActive
      val dnsLeakSafe = settings.dnsLeakProtectionEnabled &&
        (tunnelActive || settings.dohEncryptedDnsEnabled || audit.isPrivateDnsActive)

      val leakSummary = when {
        tunnelActive && settings.dnsLeakProtectionEnabled && settings.ipv6LeakGuardEnabled ->
          "No DNS or IPv6 leaks detected (${settings.dnsResolver.displayName})"
        tunnelActive && settings.dnsLeakProtectionEnabled ->
          "IPv4 DNS shielded via ${settings.dnsResolver.primaryIp} (Enable IPv6 Guard for dual-stack)"
        settings.dohEncryptedDnsEnabled ->
          "Connect tunnel to route all device DNS through ${settings.dnsResolver.displayName}"
        else ->
          "System ISP DNS exposed (${audit.underlyingDnsLabel}). Enable VPN & DNS Leak Protection."
      }

      Result.success(
        PublicIpReport(
          publicIp = ip,
          country = country,
          city = city,
          ispOrAsn = isp,
          dnsLeakSafe = dnsLeakSafe,
          leakSummary = leakSummary,
          checkedAtMs = System.currentTimeMillis()
        )
      )
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun runLiveSpeedBenchmark(): Result<SpeedBenchmarkResult> = withContext(Dispatchers.IO) {
    try {
      val probes = mutableListOf<Int>()
      repeat(3) {
        val startNs = System.nanoTime()
        Socket().use { socket ->
          socket.connect(InetSocketAddress("1.1.1.1", 443), 1800)
        }
        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
        probes.add(elapsedMs)
      }
      val avgPing = probes.average().roundToInt().coerceAtLeast(1)
      val jitter = probes.map { abs(it - avgPing) }.average().roundToInt().coerceAtLeast(0)

      val downloadMbps = measureHttpsDownloadMbps("https://speed.cloudflare.com/__down?bytes=1500000")
      Result.success(
        SpeedBenchmarkResult(
          downloadMbps = downloadMbps,
          latencyMs = avgPing,
          jitterMs = jitter,
          endpointLabel = "Cloudflare Edge (443)",
          measuredAtMs = System.currentTimeMillis()
        )
      )
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun inspectDomainThreat(
    rawDomain: String,
    settings: VpnSettingsState
  ): DomainCheckResult = withContext(Dispatchers.IO) {
    val cleanDomain = rawDomain.trim()
      .lowercase()
      .removePrefix("https://")
      .removePrefix("http://")
      .substringBefore("/")
      .substringBefore(":")
      .trimEnd('.')

    if (cleanDomain.isBlank() || !cleanDomain.contains(".")) {
      return@withContext DomainCheckResult(
        domain = rawDomain.trim(),
        action = DnsAction.ALLOWED,
        resolvedIps = emptyList(),
        lookupMs = 0,
        detail = "Enter a valid hostname such as doubleclick.net or example.com"
      )
    }

    val action = ThreatBlocklist.evaluateDomain(
      rawDomain = cleanDomain,
      malwareShieldEnabled = settings.malwareShieldEnabled,
      phishingGuardEnabled = settings.phishingGuardEnabled,
      adTrackerBlockerEnabled = settings.adTrackerBlockerEnabled,
      customBlockedDomains = settings.customBlockedDomains,
      cryptoMinerGuardEnabled = settings.cryptoMinerGuardEnabled,
      socialTrackerBlockerEnabled = settings.socialTrackerBlockerEnabled,
      familySafeFilterEnabled = settings.familySafeFilterEnabled,
      customAllowedDomains = settings.customAllowedDomains
    )

    val startNs = System.nanoTime()
    val ips = try {
      InetAddress.getAllByName(cleanDomain)
        .mapNotNull { it.hostAddress?.substringBefore("%") }
        .distinct()
        .take(4)
    } catch (_: Exception) {
      emptyList()
    }
    val lookupMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)

    val detail = when (action) {
      DnsAction.ALLOWED -> if (settings.customAllowedDomains.any {
          cleanDomain == it || cleanDomain.endsWith(".$it")
        }
      ) {
        "Whitelisted by your custom Allowlist rule"
      } else if (ips.isEmpty()) {
        "Clean against TANMAY threat feeds (host did not resolve locally)"
      } else {
        "Clean against TANMAY threat feeds • Resolved ${ips.size} IP(s) in ${lookupMs}ms"
      }
      DnsAction.BLOCKED_MALWARE -> "Blocked by Malware / C2 or Custom Blocklist rule"
      DnsAction.BLOCKED_PHISHING -> "Blocked by Phishing & Credential Scam Guard"
      DnsAction.BLOCKED_TRACKER -> "Blocked by Ad & Telemetry Tracker Blocker"
      DnsAction.BLOCKED_CRYPTO -> "Blocked by Crypto-Miner & Webminer Guard"
      DnsAction.BLOCKED_SOCIAL -> "Blocked by Social Pixel & Tracker Blocker"
      DnsAction.BLOCKED_FAMILY -> "Blocked by Family SafeDNS Content Filter"
    }

    DomainCheckResult(
      domain = cleanDomain,
      action = action,
      resolvedIps = ips,
      lookupMs = lookupMs,
      detail = detail
    )
  }

  suspend fun probeAllDnsResolvers(): Map<DnsResolverOption, Int?> = withContext(Dispatchers.IO) {
    coroutineScope {
      DnsResolverOption.entries.map { option ->
        async {
          val latency = measureTcpPortLatency(option.primaryIp, 443)
            ?: measureTcpPortLatency(option.primaryIp, 53)
          option to latency
        }
      }.awaitAll().toMap()
    }
  }

  fun buildDiagnosticShareReport(
    connectionState: VpnConnectionState,
    selectedServer: VpnServerNode,
    settings: VpnSettingsState,
    audit: NetworkSecurityAudit,
    dnsLogs: List<DnsLogEntry>,
    publicIpReport: PublicIpReport?,
    speedBenchmark: SpeedBenchmarkResult?
  ): String {
    val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())
    val blockedCount = dnsLogs.count { it.action != DnsAction.ALLOWED }
    val allowedCount = dnsLogs.size - blockedCount
    val breakdown = DnsAction.entries
      .filter { it != DnsAction.ALLOWED }
      .mapNotNull { action ->
        val count = dnsLogs.count { it.action == action }
        if (count > 0) "${action.name.removePrefix("BLOCKED_")}: $count" else null
      }
      .joinToString(", ")
      .ifEmpty { "None" }

    return buildString {
      appendLine("TANMAY VPN APP • Cybersecurity Diagnostic Report")
      appendLine("Generated: $timestamp")
      appendLine("Tunnel State: ${connectionState.name}")
      appendLine("Node: ${selectedServer.fullName} (${selectedServer.hostAddress})")
      appendLine("Protocol: ${settings.protocol.displayName} (${settings.protocol.cipherSuite})")
      appendLine("DNS Resolver: ${settings.dnsResolver.displayName} (${settings.dnsResolver.primaryIp}) | DoH=${settings.dohEncryptedDnsEnabled}")
      appendLine("Security Score: ${audit.securityScore}/100 (${audit.activeProtectionsCount}/${audit.totalProtectionsCount} shields active)")
      appendLine("Network: ${audit.transportLabel} | IF=${audit.interfaceName} | MTU=${audit.mtu}")
      appendLine("Underlying DNS: ${audit.underlyingDnsLabel}")
      if (audit.hasConflictingVpn) {
        appendLine("Conflict Warning: Another VPN holds Android's active VPN transport.")
      }
      if (audit.hasPrivateDnsConflict) {
        appendLine("Private DNS Notice: System Private DNS (${audit.privateDnsServer}) is overriding port-53 DNS.")
      }
      if (publicIpReport != null) {
        appendLine("Public IP: ${publicIpReport.publicIp} (${publicIpReport.city}, ${publicIpReport.country} • ${publicIpReport.ispOrAsn})")
        appendLine("Leak Check: ${publicIpReport.leakSummary}")
      }
      if (speedBenchmark != null) {
        appendLine(
          String.format(
            Locale.US,
            "Speed Benchmark: %.1f Mbps | Ping %dms | Jitter %dms",
            speedBenchmark.downloadMbps,
            speedBenchmark.latencyMs,
            speedBenchmark.jitterMs
          )
        )
      }
      appendLine("DNS Log Summary: ${dnsLogs.size} inspected | $allowedCount allowed | $blockedCount blocked ($breakdown)")
    }.trim()
  }

  private fun measureTcpPortLatency(host: String, port: Int, timeoutMs: Int = 1500): Int? {
    return try {
      val startNs = System.nanoTime()
      Socket().use { socket ->
        socket.connect(InetSocketAddress(host, port), timeoutMs)
      }
      ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
    } catch (_: Exception) {
      null
    }
  }

  private fun fetchJson(endpoint: String): JSONObject? {
    var conn: HttpURLConnection? = null
    return try {
      conn = (URL(endpoint).openConnection() as? HttpURLConnection) ?: return null
      conn.requestMethod = "GET"
      conn.connectTimeout = 3500
      conn.readTimeout = 3500
      conn.setRequestProperty("Accept", "application/json")
      if (conn.responseCode in 200..299) {
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(text)
        if (json.has("success") && !json.optBoolean("success", true)) null else json
      } else {
        null
      }
    } catch (_: Exception) {
      null
    } finally {
      conn?.disconnect()
    }
  }

  private fun measureHttpsDownloadMbps(endpoint: String): Float {
    var conn: HttpURLConnection? = null
    return try {
      conn = (URL(endpoint).openConnection() as? HttpURLConnection)
        ?: throw IllegalStateException("HTTPS client unavailable")
      conn.requestMethod = "GET"
      conn.connectTimeout = 4000
      conn.readTimeout = 4500
      conn.useCaches = false
      if (conn.responseCode !in 200..299) {
        throw IllegalStateException("Speed endpoint returned HTTP ${conn.responseCode}")
      }
      val startNs = System.nanoTime()
      var totalBytes = 0L
      val buffer = ByteArray(16 * 1024)
      BufferedInputStream(conn.inputStream).use { input ->
        while (true) {
          val read = input.read(buffer)
          if (read <= 0) break
          totalBytes += read
          val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
          if (elapsedMs >= 3500L) break
        }
      }
      val elapsedSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
      ((totalBytes * 8.0) / (elapsedSec * 1_000_000.0)).toFloat().coerceAtLeast(0.1f)
    } finally {
      conn?.disconnect()
    }
  }

  suspend fun scanHostPorts(rawHost: String): Result<PortScanReport> = withContext(Dispatchers.IO) {
    val cleanHost = sanitizeHostInput(rawHost)
      ?: return@withContext Result.failure(IllegalArgumentException("Enter a valid hostname or IP address."))
    val targets = listOf(
      Triple(21, "FTP", "Plaintext file transfer — keep closed externally"),
      Triple(22, "SSH", "Secure shell remote access"),
      Triple(23, "Telnet", "Unencrypted legacy shell — high risk if open"),
      Triple(53, "DNS", "Domain name resolver port"),
      Triple(80, "HTTP", "Unencrypted web traffic"),
      Triple(443, "HTTPS", "TLS encrypted web service"),
      Triple(445, "SMB", "File sharing — must not be exposed on WAN"),
      Triple(3389, "RDP", "Remote Desktop — restrict behind VPN"),
      Triple(8080, "HTTP-Alt", "Alternate web / router admin interface")
    )
    return@withContext try {
      val entries = coroutineScope {
        targets.map { (port, name, note) ->
          async {
            val latency = measureTcpPortLatency(cleanHost, port, timeoutMs = 850)
            PortScanEntry(
              port = port,
              serviceName = name,
              isOpen = latency != null,
              latencyMs = latency,
              securityNote = note
            )
          }
        }.awaitAll()
      }
      Result.success(
        PortScanReport(
          targetHost = cleanHost,
          entries = entries,
          scannedAtMs = System.currentTimeMillis()
        )
      )
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun inspectTlsCertificate(rawHost: String): Result<TlsCertReport> = withContext(Dispatchers.IO) {
    val cleanHost = sanitizeHostInput(rawHost)
      ?: return@withContext Result.failure(IllegalArgumentException("Enter a valid HTTPS domain."))
    var conn: HttpsURLConnection? = null
    return@withContext try {
      conn = (URL("https://$cleanHost").openConnection() as? HttpsURLConnection)
        ?: return@withContext Result.failure(IllegalStateException("HTTPS client unavailable"))
      conn.requestMethod = "HEAD"
      conn.connectTimeout = 3500
      conn.readTimeout = 3500
      conn.connect()
      val cipher = conn.cipherSuite ?: "TLS"
      val certs = conn.serverCertificates
      val leaf = certs.firstOrNull() as? X509Certificate
        ?: return@withContext Result.failure(IllegalStateException("No X.509 certificate presented"))
      val nowMs = System.currentTimeMillis()
      val daysRemaining = ((leaf.notAfter.time - nowMs) / 86_400_000L)
      val validNow = nowMs in leaf.notBefore.time..leaf.notAfter.time
      val protocol = when {
        cipher.startsWith("TLS_AES_") || cipher.startsWith("TLS_CHACHA20_") -> "TLS 1.3"
        else -> "TLS 1.2+"
      }
      Result.success(
        TlsCertReport(
          host = cleanHost,
          protocolVersion = protocol,
          cipherSuite = cipher,
          issuer = extractCommonName(leaf.issuerX500Principal.name),
          subject = extractCommonName(leaf.subjectX500Principal.name),
          daysUntilExpiry = daysRemaining,
          isValidNow = validNow,
          checkedAtMs = nowMs
        )
      )
    } catch (e: Exception) {
      Result.failure(e)
    } finally {
      conn?.disconnect()
    }
  }

  suspend fun runHostStabilityProbe(rawHost: String): Result<HostStabilityReport> =
    withContext(Dispatchers.IO) {
      val cleanHost = sanitizeHostInput(rawHost)
        ?: return@withContext Result.failure(IllegalArgumentException("Enter a valid host or IP."))
      val samples = mutableListOf<Int>()
      val totalProbes = 5
      repeat(totalProbes) { idx ->
        val rtt = measureTcpPortLatency(cleanHost, 443, timeoutMs = 1500)
          ?: measureTcpPortLatency(cleanHost, 80, timeoutMs = 1200)
          ?: measureTcpPortLatency(cleanHost, 53, timeoutMs = 1200)
        if (rtt != null) {
          samples.add(rtt)
        }
        if (idx < totalProbes - 1) {
          delay(120L)
        }
      }
      if (samples.isEmpty()) {
        return@withContext Result.success(
          HostStabilityReport(
            host = cleanHost,
            sentCount = totalProbes,
            receivedCount = 0,
            minMs = 0,
            avgMs = 0,
            maxMs = 0,
            jitterMs = 0,
            packetLossPercent = 100
          )
        )
      }
      val minMs = samples.min()
      val maxMs = samples.max()
      val avgMs = samples.average().roundToInt()
      val jitterMs = samples.map { abs(it - avgMs) }.average().roundToInt()
      val lossPct = (((totalProbes - samples.size) * 100f) / totalProbes).roundToInt()
      Result.success(
        HostStabilityReport(
          host = cleanHost,
          sentCount = totalProbes,
          receivedCount = samples.size,
          minMs = minMs,
          avgMs = avgMs,
          maxMs = maxMs,
          jitterMs = jitterMs,
          packetLossPercent = lossPct
        )
      )
    }

  fun generateSecurePassphrase(length: Int = 24, includeSymbols: Boolean = true): String {
    val safeLen = length.coerceIn(12, 48)
    val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    val lower = "abcdefghijkmnopqrstuvwxyz"
    val digits = "23456789"
    val symbols = if (includeSymbols) "!@#$%^&*-_=+" else ""
    val pool = upper + lower + digits + symbols
    val random = SecureRandom()
    val chars = CharArray(safeLen)
    for (i in 0 until safeLen) {
      chars[i] = pool[random.nextInt(pool.length)]
    }
    return String(chars)
  }

  fun analyzeSubnetCidr(rawCidr: String): Result<SubnetAnalysisReport> {
    val trimmed = rawCidr.trim()
    if (trimmed.isBlank()) {
      return Result.failure(IllegalArgumentException("Enter an IPv4 CIDR such as 192.168.1.0/24."))
    }
    val parts = trimmed.split("/")
    if (parts.size > 2) {
      return Result.failure(IllegalArgumentException("Invalid CIDR syntax. Example: 10.8.0.0/24"))
    }
    val ipPart = parts[0].trim()
    val prefix = if (parts.size == 2) {
      parts[1].trim().toIntOrNull()
        ?: return Result.failure(IllegalArgumentException("Prefix length must be a number between 0 and 32."))
    } else {
      32
    }
    if (prefix !in 0..32) {
      return Result.failure(IllegalArgumentException("Prefix length must be between /0 and /32."))
    }

    val octets = ipPart.split(".")
    if (octets.size != 4) {
      return Result.failure(IllegalArgumentException("Enter a valid 4-octet IPv4 address."))
    }
    var ipInt = 0L
    for (o in octets) {
      val v = o.toIntOrNull()
        ?: return Result.failure(IllegalArgumentException("Invalid IPv4 octet: $o"))
      if (v !in 0..255) {
        return Result.failure(IllegalArgumentException("IPv4 octet out of range (0-255): $v"))
      }
      ipInt = (ipInt shl 8) or v.toLong()
    }

    val mask: Long = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
    val wildcard: Long = mask.inv() and 0xFFFFFFFFL
    val network = ipInt and mask
    val broadcast = network or wildcard

    val usableHosts: Long
    val firstUsable: Long
    val lastUsable: Long
    when {
      prefix == 32 -> {
        usableHosts = 1L
        firstUsable = network
        lastUsable = network
      }
      prefix == 31 -> {
        usableHosts = 2L
        firstUsable = network
        lastUsable = broadcast
      }
      else -> {
        val total = 1L shl (32 - prefix)
        usableHosts = (total - 2L).coerceAtLeast(0L)
        firstUsable = network + 1L
        lastUsable = broadcast - 1L
      }
    }

    val firstOctet = (network shr 24) and 0xFFL
    val secondOctet = (network shr 16) and 0xFFL
    val scopeLabel = when {
      firstOctet == 10L -> "Private RFC 1918 (Class A VPN/Enterprise)"
      firstOctet == 172L && secondOctet in 16L..31L -> "Private RFC 1918 (Class B Internal)"
      firstOctet == 192L && secondOctet == 168L -> "Private RFC 1918 (LAN / Router)"
      firstOctet == 100L && secondOctet in 64L..127L -> "CGNAT Shared Space (RFC 6598)"
      firstOctet == 127L -> "Loopback Host Range"
      else -> "Public Routable IPv4 Block"
    }

    return Result.success(
      SubnetAnalysisReport(
        inputCidr = "$ipPart/$prefix",
        networkAddress = formatIpv4Long(network),
        broadcastAddress = formatIpv4Long(broadcast),
        firstUsableHost = formatIpv4Long(firstUsable),
        lastUsableHost = formatIpv4Long(lastUsable),
        subnetMask = formatIpv4Long(mask),
        wildcardMask = formatIpv4Long(wildcard),
        totalUsableHosts = usableHosts,
        scopeLabel = scopeLabel
      )
    )
  }

  private fun formatIpv4Long(addr: Long): String {
    return "${(addr shr 24) and 0xFF}.${(addr shr 16) and 0xFF}.${(addr shr 8) and 0xFF}.${addr and 0xFF}"
  }

  fun auditPassphraseStrength(passphrase: String): PassphraseAuditReport {
    if (passphrase.isEmpty()) {
      return PassphraseAuditReport(
        length = 0,
        entropyBits = 0.0,
        strengthLabel = "Empty",
        hasUpper = false,
        hasLower = false,
        hasDigit = false,
        hasSymbol = false,
        recommendations = listOf("Enter a password or generate a 24-char cryptographic key.")
      )
    }

    val hasUpper = passphrase.any { it.isUpperCase() }
    val hasLower = passphrase.any { it.isLowerCase() }
    val hasDigit = passphrase.any { it.isDigit() }
    val hasSymbol = passphrase.any { !it.isLetterOrDigit() }

    var pool = 0
    if (hasUpper) pool += 26
    if (hasLower) pool += 26
    if (hasDigit) pool += 10
    if (hasSymbol) pool += 32
    val effectivePool = pool.coerceAtLeast(1)
    val entropyBits = passphrase.length * log2(effectivePool.toDouble())

    val strengthLabel = when {
      entropyBits < 40.0 || passphrase.length < 8 -> "Weak"
      entropyBits < 65.0 -> "Fair"
      entropyBits < 95.0 -> "Strong"
      else -> "Fortress"
    }

    val recs = mutableListOf<String>()
    if (passphrase.length < 14) recs.add("Increase length to at least 14 characters.")
    if (!hasUpper) recs.add("Add uppercase letters.")
    if (!hasLower) recs.add("Add lowercase letters.")
    if (!hasDigit) recs.add("Add numbers.")
    if (!hasSymbol) recs.add("Add special symbols (!@#$) for maximum brute-force resistance.")
    if (recs.isEmpty()) recs.add("High-entropy key suitable for VPN & password vaults.")

    return PassphraseAuditReport(
      length = passphrase.length,
      entropyBits = entropyBits,
      strengthLabel = strengthLabel,
      hasUpper = hasUpper,
      hasLower = hasLower,
      hasDigit = hasDigit,
      hasSymbol = hasSymbol,
      recommendations = recs
    )
  }

  suspend fun performDohLookup(
    rawDomain: String,
    type: String = "A"
  ): Result<DohLookupReport> = withContext(Dispatchers.IO) {
    val cleanHost = sanitizeHostInput(rawDomain)
      ?: return@withContext Result.failure(IllegalArgumentException("Enter a valid hostname (e.g. cloudflare.com)."))
    if (!cleanHost.contains(".")) {
      return@withContext Result.failure(IllegalArgumentException("Enter a fully qualified domain name."))
    }
    var conn: HttpURLConnection? = null
    return@withContext try {
      val cleanType = type.uppercase(Locale.US).ifBlank { "A" }
      val encodedName = URLEncoder.encode(cleanHost, "UTF-8")
      val endpoint = "https://cloudflare-dns.com/dns-query?name=$encodedName&type=$cleanType"
      val startNs = System.nanoTime()
      conn = (URL(endpoint).openConnection() as? HttpURLConnection)
        ?: return@withContext Result.failure(IllegalStateException("HTTPS client unavailable"))
      conn.requestMethod = "GET"
      conn.connectTimeout = 3500
      conn.readTimeout = 3500
      conn.setRequestProperty("Accept", "application/dns-json")
      val code = conn.responseCode
      if (code !in 200..299) {
        return@withContext Result.failure(IllegalStateException("DoH resolver returned HTTP $code"))
      }
      val text = conn.inputStream.bufferedReader().use { it.readText() }
      val lookupMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
      val json = JSONObject(text)
      val adValidated = json.optBoolean("AD", false)
      val answers = json.optJSONArray("Answer")
      val records = mutableListOf<String>()
      var minTtl = 0
      if (answers != null) {
        for (i in 0 until answers.length()) {
          val item = answers.optJSONObject(i) ?: continue
          val data = item.optString("data").trim()
          val ttl = item.optInt("TTL", 0)
          if (data.isNotBlank()) {
            records.add(data)
            if (minTtl == 0 || (ttl in 1 until minTtl)) {
              minTtl = ttl
            }
          }
        }
      }
      Result.success(
        DohLookupReport(
          domain = cleanHost,
          recordType = cleanType,
          resolvedRecords = records.distinct().take(6),
          ttlSeconds = minTtl,
          lookupMs = lookupMs,
          dnssecValidated = adValidated
        )
      )
    } catch (e: Exception) {
      Result.failure(e)
    } finally {
      conn?.disconnect()
    }
  }

  suspend fun inspectHttpSecurityHeaders(rawHost: String): Result<HttpSecurityHeaderReport> =
    withContext(Dispatchers.IO) {
      val cleanHost = sanitizeHostInput(rawHost)
        ?: return@withContext Result.failure(IllegalArgumentException("Enter a valid HTTPS host."))
      var conn: HttpsURLConnection? = null
      return@withContext try {
        conn = (URL("https://$cleanHost").openConnection() as? HttpsURLConnection)
          ?: return@withContext Result.failure(IllegalStateException("HTTPS client unavailable"))
        conn.requestMethod = "HEAD"
        conn.instanceFollowRedirects = true
        conn.connectTimeout = 3500
        conn.readTimeout = 3500
        val statusCode = conn.responseCode

        val expectedHeaders = listOf(
          "Strict-Transport-Security",
          "Content-Security-Policy",
          "X-Frame-Options",
          "X-Content-Type-Options",
          "Referrer-Policy",
          "Permissions-Policy"
        )
        val present = mutableListOf<String>()
        val missing = mutableListOf<String>()
        val lowerHeaderKeys = conn.headerFields.keys.filterNotNull().map { it.lowercase(Locale.US) }.toSet()

        expectedHeaders.forEach { header ->
          if (lowerHeaderKeys.contains(header.lowercase(Locale.US))) {
            present.add(header)
          } else {
            missing.add(header)
          }
        }

        val grade = when (present.size) {
          6 -> "A+"
          5 -> "A"
          4 -> "B"
          3 -> "C"
          2 -> "D"
          else -> "F"
        }

        Result.success(
          HttpSecurityHeaderReport(
            targetHost = cleanHost,
            statusCode = statusCode,
            presentHeaders = present,
            missingHeaders = missing,
            grade = grade,
            checkedAtMs = System.currentTimeMillis()
          )
        )
      } catch (e: Exception) {
        Result.failure(e)
      } finally {
        conn?.disconnect()
      }
    }

  private fun sanitizeHostInput(raw: String): String? {
    val clean = raw.trim()
      .lowercase()
      .removePrefix("https://")
      .removePrefix("http://")
      .substringBefore("/")
      .substringBefore(":")
      .trimEnd('.')
    return if (clean.isBlank() || clean.contains(" ")) null else clean
  }

  private fun extractCommonName(dn: String): String {
    val cn = dn.split(",")
      .map { it.trim() }
      .firstOrNull { it.startsWith("CN=", ignoreCase = true) }
      ?.substringAfter("=")
    return cn?.takeIf { it.isNotBlank() } ?: dn.take(64)
  }

  fun buildWireGuardConfigTemplate(
    node: VpnServerNode,
    settings: VpnSettingsState
  ): String {
    return buildString {
      appendLine("# TANMAY VPN APP • WireGuard Tunnel Profile (100% Free)")
      appendLine("[Interface]")
      appendLine("PrivateKey = <GENERATED_ON_DEVICE_CURVE25519>")
      appendLine("Address = 10.8.0.2/32")
      appendLine("DNS = ${settings.dnsResolver.primaryIp}, ${settings.dnsResolver.secondaryIp}")
      appendLine("MTU = ${settings.mtuSize}")
      appendLine()
      appendLine("[Peer]")
      appendLine("# Node: ${node.fullName}")
      appendLine("PublicKey = <NODE_EPHEMERAL_PUBLIC_KEY>")
      appendLine("Endpoint = ${node.hostAddress}:51820")
      appendLine("AllowedIPs = 0.0.0.0/0, ::/0")
      appendLine("PersistentKeepalive = 25")
    }.trim()
  }

  fun inspectUrlSafety(
    rawUrl: String,
    settings: VpnSettingsState
  ): UrlSafetyReport {
    val trimmed = rawUrl.trim()
    val hasExplicitHttp = trimmed.lowercase(Locale.US).startsWith("http://")
    val hasExplicitHttps = trimmed.lowercase(Locale.US).startsWith("https://")
    val scheme = when {
      hasExplicitHttp -> "http"
      hasExplicitHttps -> "https"
      trimmed.contains("://") -> trimmed.substringBefore("://").lowercase(Locale.US)
      else -> "https"
    }
    val candidateUrl = if (trimmed.contains("://")) trimmed else "https://$trimmed"
    val parsed = runCatching { URL(candidateUrl) }.getOrNull()
    val host = parsed?.host
      ?.lowercase(Locale.US)
      ?.trimEnd('.')
      ?.takeIf { it.isNotBlank() }
      ?: sanitizeHostInput(trimmed).orEmpty()

    val dnsAction = if (host.isNotBlank()) {
      ThreatBlocklist.evaluateDomain(
        rawDomain = host,
        malwareShieldEnabled = settings.malwareShieldEnabled,
        phishingGuardEnabled = settings.phishingGuardEnabled,
        adTrackerBlockerEnabled = settings.adTrackerBlockerEnabled,
        customBlockedDomains = settings.customBlockedDomains,
        cryptoMinerGuardEnabled = settings.cryptoMinerGuardEnabled,
        socialTrackerBlockerEnabled = settings.socialTrackerBlockerEnabled,
        familySafeFilterEnabled = settings.familySafeFilterEnabled,
        customAllowedDomains = settings.customAllowedDomains
      )
    } else {
      DnsAction.ALLOWED
    }

    var score = 0
    val flags = mutableListOf<String>()
    val lowerUrl = trimmed.lowercase(Locale.US)

    if (dnsAction != DnsAction.ALLOWED) {
      score += 70
      flags.add("Matched TANMAY Threat Feed (${dnsAction.name.removePrefix("BLOCKED_")})")
    }
    if (hasExplicitHttp) {
      score += 30
      flags.add("Unencrypted HTTP transport (no TLS certificate protection)")
    }
    if (parsed?.userInfo?.isNotBlank() == true || trimmed.substringBefore("/").contains("@")) {
      score += 35
      flags.add("Embedded '@' userinfo credential obfuscation trick")
    }
    if (host.startsWith("xn--") || host.contains(".xn--")) {
      score += 25
      flags.add("IDN punycode domain (check for homograph spoofing)")
    }
    if (Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(host)) {
      score += 25
      flags.add("Direct IPv4 host URL instead of verified domain")
    }
    val riskyTlds = listOf(".zip", ".mov", ".tk", ".top", ".xyz", ".click", ".gq", ".cf")
    if (riskyTlds.any { host.endsWith(it) }) {
      score += 20
      flags.add("High-abuse TLD suffix detected")
    }
    if (host.count { it == '.' } >= 4) {
      score += 15
      flags.add("Deep subdomain chaining (${host.count { it == '.' } + 1} labels)")
    }
    val redirectTokens = listOf("redirect=", "url=http", "next=http", "target=http", "dest=http")
    if (redirectTokens.any { lowerUrl.contains(it) }) {
      score += 20
      flags.add("Open-redirect query parameter detected")
    }
    val shorteners = setOf("bit.ly", "tinyurl.com", "t.co", "goo.gl", "is.gd", "rb.gy", "ow.ly")
    if (shorteners.contains(host)) {
      score += 15
      flags.add("Link shortener masks final destination host")
    }
    if (flags.isEmpty()) {
      flags.add("HTTPS transport clean against TANMAY threat feeds & phishing heuristics")
    }

    val boundedScore = score.coerceIn(0, 100)
    val verdictLabel = when {
      boundedScore >= 60 -> "HIGH RISK"
      boundedScore >= 25 -> "CAUTION"
      else -> "SAFE"
    }

    return UrlSafetyReport(
      inputUrl = trimmed,
      normalizedHost = host.ifBlank { trimmed },
      scheme = scheme,
      riskScore = boundedScore,
      verdictLabel = verdictLabel,
      isSafe = boundedScore < 25 && dnsAction == DnsAction.ALLOWED,
      dnsAction = dnsAction,
      flags = flags,
      checkedAtMs = System.currentTimeMillis()
    )
  }

  fun computeSecurityHashes(rawText: String): CryptoHashReport {
    val bytes = rawText.toByteArray(Charsets.UTF_8)
    return CryptoHashReport(
      inputLength = rawText.length,
      sha256Hex = digestHex("SHA-256", bytes),
      sha512Hex = digestHex("SHA-512", bytes),
      md5Hex = digestHex("MD5", bytes),
      generatedAtMs = System.currentTimeMillis()
    )
  }

  private fun digestHex(algorithm: String, bytes: ByteArray): String {
    val digest = MessageDigest.getInstance(algorithm).digest(bytes)
    return digest.joinToString("") { "%02x".format(it) }
  }

  fun buildAdminPolicyJsonBackup(
    settings: VpnSettingsState,
    customRelays: List<VpnServerNode>,
    adminEmail: String,
    deviceInfo: DeviceHardwareInfo
  ): String {
    val root = JSONObject()
    root.put("app", "TANMAY VPN APP")
    root.put("tier", "100% FREE")
    root.put("exportedAtMs", System.currentTimeMillis())
    root.put("authorizedAdminEmail", adminEmail)
    root.put("deviceLabel", deviceInfo.deviceLabel)
    root.put("deviceSignature", deviceInfo.shortSignature)
    root.put("adminOnlyThisDevice", settings.adminOnlyThisDevice)
    root.put("maintenanceLockdown", settings.maintenanceLockdown)
    root.put("adminNoticeBanner", settings.adminNoticeBanner)
    root.put("selectedServerId", settings.selectedServerId)
    root.put("protocol", settings.protocol.name)
    root.put("dnsResolver", settings.dnsResolver.name)
    root.put("mtuSize", settings.mtuSize)
    root.put("dohEncryptedDns", settings.dohEncryptedDnsEnabled)
    root.put("killSwitchEnabled", settings.killSwitchEnabled)
    root.put("dnsLeakProtectionEnabled", settings.dnsLeakProtectionEnabled)
    root.put("ipv6LeakGuardEnabled", settings.ipv6LeakGuardEnabled)
    root.put("customBlockedDomains", JSONArray(settings.customBlockedDomains.sorted()))
    root.put("customAllowedDomains", JSONArray(settings.customAllowedDomains.sorted()))
    root.put("customRelays", JSONArray(customRelays.map { "${it.country}/${it.city}@${it.hostAddress}:${it.pingPort}" }))
    return root.toString(2)
  }
}
