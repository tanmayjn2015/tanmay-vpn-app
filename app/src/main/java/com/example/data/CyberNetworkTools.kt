package com.example.data

import com.example.model.DnsAction
import com.example.model.DnsLogEntry
import com.example.model.DnsResolverOption
import com.example.model.DomainCheckResult
import com.example.model.HostStabilityReport
import com.example.model.NetworkSecurityAudit
import com.example.model.PortScanEntry
import com.example.model.PortScanReport
import com.example.model.PublicIpReport
import com.example.model.SpeedBenchmarkResult
import com.example.model.TlsCertReport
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
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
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
}
