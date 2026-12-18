package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CyberNetworkTools
import com.example.data.NetworkSecurityAuditor
import com.example.data.VpnServerCatalog
import com.example.model.DnsAction
import com.example.model.DnsLogEntry
import com.example.model.DnsResolverOption
import com.example.model.NetworkSecurityAudit
import com.example.model.PublicIpReport
import com.example.model.SpeedBenchmarkResult
import com.example.model.VpnConnectionState
import com.example.model.VpnProtocol
import com.example.model.VpnSettingsState
import com.example.vpn.ThreatBlocklist
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CyberNetworkToolsTest {

  @Test
  fun `inspectDomainThreat normalizes urls and applies allowlist and blocklist verdicts`() = runTest {
    val settings = VpnSettingsState(
      malwareShieldEnabled = true,
      phishingGuardEnabled = true,
      adTrackerBlockerEnabled = true,
      cryptoMinerGuardEnabled = true,
      customAllowedDomains = setOf("trusted-telemetry.local")
    )

    val minerResult = CyberNetworkTools.inspectDomainThreat(
      rawDomain = "https://Sub.Coinhive.COM/miner.js",
      settings = settings
    )
    assertEquals("sub.coinhive.com", minerResult.domain)
    assertEquals(DnsAction.BLOCKED_CRYPTO, minerResult.action)
    assertTrue(minerResult.detail.contains("Crypto-Miner", ignoreCase = true))

    val allowedResult = CyberNetworkTools.inspectDomainThreat(
      rawDomain = "metrics.trusted-telemetry.local",
      settings = settings
    )
    assertEquals(DnsAction.ALLOWED, allowedResult.action)
    assertTrue(allowedResult.detail.contains("Whitelisted", ignoreCase = true))

    val invalidResult = CyberNetworkTools.inspectDomainThreat(
      rawDomain = "localhost",
      settings = settings
    )
    assertEquals(DnsAction.ALLOWED, invalidResult.action)
    assertTrue(invalidResult.detail.contains("valid hostname", ignoreCase = true))

    val pixelTracker = ThreatBlocklist.evaluateDomain(
      rawDomain = "pixel.tracker-example.com",
      malwareShieldEnabled = settings.malwareShieldEnabled,
      phishingGuardEnabled = settings.phishingGuardEnabled,
      adTrackerBlockerEnabled = settings.adTrackerBlockerEnabled,
      customBlockedDomains = settings.customBlockedDomains
    )
    assertEquals(DnsAction.BLOCKED_TRACKER, pixelTracker)

    val analyticsTracker = ThreatBlocklist.evaluateDomain(
      rawDomain = "analytics.metrics-example.net",
      malwareShieldEnabled = settings.malwareShieldEnabled,
      phishingGuardEnabled = settings.phishingGuardEnabled,
      adTrackerBlockerEnabled = settings.adTrackerBlockerEnabled,
      customBlockedDomains = settings.customBlockedDomains
    )
    assertEquals(DnsAction.BLOCKED_TRACKER, analyticsTracker)
  }

  @Test
  fun `expanded server fleet and blocklist starter packs meet integrity requirements`() {
    val nodes = VpnServerCatalog.defaultNodes
    assertTrue(nodes.size >= 24)
    assertEquals(nodes.size, nodes.map { it.id }.toSet().size)
    assertTrue(nodes.any { it.isDoubleHop })
    assertTrue(nodes.any { it.isAntiMalware })
    assertTrue(nodes.any { it.isStreaming })
    assertTrue(nodes.any { it.isGaming })

    assertTrue(ThreatBlocklist.totalBuiltInRuleCount() > 30)
    assertTrue(ThreatBlocklist.telemetryStarterPack.isNotEmpty())
    assertTrue(ThreatBlocklist.webminerStarterPack.isNotEmpty())
  }

  @Test
  fun `secure passphrase generator respects length and symbol toggles`() {
    val withSymbols = CyberNetworkTools.generateSecurePassphrase(length = 32, includeSymbols = true)
    assertEquals(32, withSymbols.length)

    val alphanumeric = CyberNetworkTools.generateSecurePassphrase(length = 16, includeSymbols = false)
    assertEquals(16, alphanumeric.length)
    assertTrue(alphanumeric.all { it.isLetterOrDigit() })

    val minClamped = CyberNetworkTools.generateSecurePassphrase(length = 4, includeSymbols = false)
    assertEquals(12, minClamped.length)

    val maxClamped = CyberNetworkTools.generateSecurePassphrase(length = 99, includeSymbols = false)
    assertEquals(48, maxClamped.length)

    assertNotEquals(
      CyberNetworkTools.generateSecurePassphrase(24, true),
      CyberNetworkTools.generateSecurePassphrase(24, true)
    )
  }

  @Test
  fun `buildDiagnosticShareReport summarizes audit conflicts benchmarks and firewall categories`() {
    val node = VpnServerCatalog.defaultNodes.first()
    val settings = VpnSettingsState(
      selectedServerId = node.id,
      protocol = VpnProtocol.WIREGUARD,
      dnsResolver = DnsResolverOption.QUAD9,
      dohEncryptedDnsEnabled = true
    )
    val audit = NetworkSecurityAudit(
      transportLabel = "Wi-Fi + VPN Tunnel",
      isWifiConnected = true,
      isInternetValidated = true,
      isVpnTransportActive = true,
      hasCaptivePortal = false,
      isMetered = false,
      underlyingDnsLabel = "9.9.9.9",
      interfaceName = "tun0",
      securityScore = 92,
      activeProtectionsCount = 9,
      totalProtectionsCount = 10,
      statusMessage = "Hardened Perimeter",
      recommendations = listOf("All shields active"),
      mtu = 1400,
      isPrivateDnsActive = true,
      privateDnsServer = "dns.google",
      hasConflictingVpn = true,
      hasPrivateDnsConflict = true
    )
    val logs = listOf(
      DnsLogEntry(1L, 1000L, "eicar.org", DnsAction.BLOCKED_MALWARE, "Firewall"),
      DnsLogEntry(2L, 2000L, "coinhive.com", DnsAction.BLOCKED_CRYPTO, "Firewall"),
      DnsLogEntry(3L, 3000L, "wikipedia.org", DnsAction.ALLOWED, "9.9.9.9")
    )
    val ipReport = PublicIpReport(
      publicIp = "203.0.113.42",
      country = "Switzerland",
      city = "Zurich",
      ispOrAsn = "Proton Vault",
      dnsLeakSafe = true,
      leakSummary = "No DNS or IPv6 leaks detected",
      checkedAtMs = 5000L
    )
    val speed = SpeedBenchmarkResult(
      downloadMbps = 145.6f,
      latencyMs = 22,
      jitterMs = 3,
      endpointLabel = "Cloudflare Edge (443)",
      measuredAtMs = 6000L
    )

    val report = CyberNetworkTools.buildDiagnosticShareReport(
      connectionState = VpnConnectionState.CONNECTED,
      selectedServer = node,
      settings = settings,
      audit = audit,
      dnsLogs = logs,
      publicIpReport = ipReport,
      speedBenchmark = speed
    )

    assertTrue(report.contains("TANMAY VPN APP"))
    assertTrue(report.contains("92/100"))
    assertTrue(report.contains("Conflict Warning"))
    assertTrue(report.contains("dns.google"))
    assertTrue(report.contains("203.0.113.42"))
    assertTrue(report.contains("145.6 Mbps"))
    assertTrue(report.contains("3 inspected | 1 allowed | 2 blocked"))
    assertTrue(report.contains("MALWARE: 1"))
    assertTrue(report.contains("CRYPTO: 1"))
  }

  @Test
  fun `network security auditor and lan gateway inspector work safely under robolectric`() {
    val context: Context = ApplicationProvider.getApplicationContext()
    val hardenedSettings = VpnSettingsState(
      malwareShieldEnabled = true,
      phishingGuardEnabled = true,
      adTrackerBlockerEnabled = true,
      cryptoMinerGuardEnabled = true,
      dohEncryptedDnsEnabled = true,
      killSwitchEnabled = true,
      dnsLeakProtectionEnabled = true,
      ipv6LeakGuardEnabled = true,
      socialTrackerBlockerEnabled = true
    )

    val connectedAudit = NetworkSecurityAuditor.inspectCurrentNetwork(
      context = context,
      connectionState = VpnConnectionState.CONNECTED,
      settings = hardenedSettings
    )
    val disconnectedAudit = NetworkSecurityAuditor.inspectCurrentNetwork(
      context = context,
      connectionState = VpnConnectionState.DISCONNECTED,
      settings = hardenedSettings.copy(killSwitchEnabled = false)
    )
    val lanInfo = NetworkSecurityAuditor.inspectLanGateway(context)

    assertTrue(connectedAudit.securityScore > disconnectedAudit.securityScore)
    assertEquals(10, connectedAudit.activeProtectionsCount)
    assertFalse(connectedAudit.hasConflictingVpn)
    assertTrue(lanInfo.interfaceName.isNotBlank())
    assertTrue(lanInfo.gatewayAddress.isNotBlank())
  }

  @Test
  fun `subnet cidr calculator passphrase auditor and wireguard exporter produce accurate output`() {
    val lanResult = CyberNetworkTools.analyzeSubnetCidr("10.8.0.0/24").getOrThrow()
    assertEquals("10.8.0.0", lanResult.networkAddress)
    assertEquals("10.8.0.255", lanResult.broadcastAddress)
    assertEquals("10.8.0.1", lanResult.firstUsableHost)
    assertEquals("10.8.0.254", lanResult.lastUsableHost)
    assertEquals(254L, lanResult.totalUsableHosts)
    assertEquals("255.255.255.0", lanResult.subnetMask)
    assertTrue(lanResult.scopeLabel.contains("RFC 1918"))

    val pointToPoint = CyberNetworkTools.analyzeSubnetCidr("192.168.10.4/31").getOrThrow()
    assertEquals(2L, pointToPoint.totalUsableHosts)
    assertTrue(CyberNetworkTools.analyzeSubnetCidr("999.1.1.1/24").isFailure)

    val weakAudit = CyberNetworkTools.auditPassphraseStrength("abc")
    assertEquals("Weak", weakAudit.strengthLabel)
    val fortressAudit = CyberNetworkTools.auditPassphraseStrength("StrongVpn#9876!CryptoGuard")
    assertEquals("Fortress", fortressAudit.strengthLabel)
    assertTrue(fortressAudit.entropyBits > 95.0)

    val node = VpnServerCatalog.defaultNodes.first()
    val settings = VpnSettingsState(mtuSize = 1380, dnsResolver = DnsResolverOption.CLOUDFLARE)
    val wg = CyberNetworkTools.buildWireGuardConfigTemplate(node, settings)
    assertTrue(wg.contains("[Interface]"))
    assertTrue(wg.contains("MTU = 1380"))
    assertTrue(wg.contains("Endpoint = ${node.hostAddress}:51820"))
    assertTrue(wg.contains("DNS = 1.1.1.1, 1.0.0.1"))
  }

  @Test
  fun `url safety analyzer crypto hash studio and admin json backup work accurately`() {
    val context: Context = ApplicationProvider.getApplicationContext()
    val settings = VpnSettingsState(
      customBlockedDomains = setOf("phishing-test.example"),
      adminOnlyThisDevice = true
    )

    val safeReport = CyberNetworkTools.inspectUrlSafety("https://cloudflare.com/dns", settings)
    assertTrue(safeReport.isSafe)
    assertEquals("SAFE", safeReport.verdictLabel)
    assertEquals(0, safeReport.riskScore)

    val riskyReport = CyberNetworkTools.inspectUrlSafety(
      "http://login@xn--paypa1-99a.zip/auth?redirect=http://evil.tk",
      settings
    )
    assertFalse(riskyReport.isSafe)
    assertEquals("HIGH RISK", riskyReport.verdictLabel)
    assertTrue(riskyReport.riskScore >= 60)

    val hashes = CyberNetworkTools.computeSecurityHashes("abc")
    assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", hashes.sha256Hex)
    assertEquals("900150983cd24fb0d6963f7d28e17f72", hashes.md5Hex)
    assertEquals(128, hashes.sha512Hex.length)

    val deviceInfo = com.example.auth.DeviceAdminSecurity.inspectCurrentDevice(context)
    val jsonBackup = CyberNetworkTools.buildAdminPolicyJsonBackup(
      settings = settings,
      customRelays = emptyList(),
      adminEmail = "tanmayjn2015@gmail.com",
      deviceInfo = deviceInfo
    )
    assertTrue(jsonBackup.contains("tanmayjn2015@gmail.com"))
    assertTrue(jsonBackup.contains("phishing-test.example"))
    assertTrue(jsonBackup.contains("100% FREE"))
  }
}
