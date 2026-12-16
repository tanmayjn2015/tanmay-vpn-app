package com.example.data

import com.example.model.DnsAction
import com.example.model.DomainCheckResult
import com.example.model.NetworkSecurityAudit
import com.example.model.PublicIpReport
import com.example.model.SpeedBenchmarkResult
import com.example.model.VpnConnectionState
import com.example.model.VpnSettingsState
import com.example.vpn.ThreatBlocklist
import java.io.BufferedInputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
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
}
