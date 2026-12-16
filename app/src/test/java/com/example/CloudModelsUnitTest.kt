package com.example

import com.example.firebase.CloudSecurityAudit
import com.example.firebase.CloudSpeedBenchmark
import com.example.firebase.CloudUserProfile
import com.example.firebase.CloudVpnConfig
import com.example.model.AppDesignTheme
import com.example.model.BillingCycle
import com.example.model.DnsResolverOption
import com.example.model.NetworkSecurityAudit
import com.example.model.SpeedBenchmarkResult
import com.example.model.SubscriptionTier
import com.example.model.VpnProtocol
import com.example.model.VpnSettingsState
import com.google.firebase.firestore.FieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudModelsUnitTest {

  @Test
  fun `cloud user profile omits null email and excludes DocumentId id key`() {
    val profile = CloudUserProfile(
      id = "doc_ignored",
      userId = "uid_123",
      displayName = "  Tanmay  ",
      email = null,
      subscriptionTier = "pro",
      billingCycle = "annual",
      designTheme = "premium_neon"
    )

    val map = profile.toCreateMap()
    assertFalse(map.containsKey("id"))
    assertFalse(map.containsKey("email"))
    assertEquals("uid_123", map["userId"])
    assertEquals("Tanmay", map["displayName"])
    assertEquals("pro", map["subscriptionTier"])
    assertEquals("annual", map["billingCycle"])
    assertEquals("premium_neon", map["designTheme"])
    assertEquals(FieldValue.serverTimestamp(), map["createdAt"])
    assertEquals(FieldValue.serverTimestamp(), map["updatedAt"])
  }

  @Test
  fun `cloud user profile safely falls back on unknown enums`() {
    val profile = CloudUserProfile(
      userId = "uid_123",
      subscriptionTier = "legacy_unknown",
      billingCycle = "weekly_unknown",
      designTheme = "unknown_theme"
    )
    assertEquals(SubscriptionTier.FREE, profile.resolvedTier())
    assertEquals(BillingCycle.MONTHLY, profile.resolvedBillingCycle())
    assertEquals(AppDesignTheme.PREMIUM_NEON, profile.resolvedTheme())
  }

  @Test
  fun `cloud vpn config mirrors expanded VpnSettingsState and clamps bounds without id`() {
    val settings = VpnSettingsState(
      selectedServerId = "ch-zrh-01",
      protocol = VpnProtocol.WIREGUARD,
      dnsResolver = DnsResolverOption.CLOUDFLARE,
      malwareShieldEnabled = true,
      adTrackerBlockerEnabled = false,
      phishingGuardEnabled = true,
      cryptoMinerGuardEnabled = true,
      socialTrackerBlockerEnabled = true,
      familySafeFilterEnabled = false,
      dohEncryptedDnsEnabled = true,
      killSwitchEnabled = true,
      dnsLeakProtectionEnabled = true,
      ipv6LeakGuardEnabled = true,
      autoConnectOnLaunch = true,
      mtuSize = 9999,
      favoriteServerIds = setOf("in-mum-01", "ch-zrh-01"),
      bypassedPackages = setOf("com.example.bank"),
      customBlockedDomains = setOf("tracker.example.com"),
      customAllowedDomains = setOf("trusted.example.com")
    )

    val config = CloudVpnConfig.fromSettings("uid_123", settings)
    val map = config.toCreateMap()

    assertFalse(map.containsKey("id"))
    assertEquals("uid_123", map["userId"])
    assertEquals("ch-zrh-01", map["selectedServerId"])
    assertEquals("WIREGUARD", map["protocol"])
    assertEquals("cloudflare", map["dnsResolver"])
    assertEquals(true, map["cryptoMinerGuardEnabled"])
    assertEquals(true, map["socialTrackerBlockerEnabled"])
    assertEquals(false, map["familySafeFilterEnabled"])
    assertEquals(true, map["dohEncryptedDnsEnabled"])
    assertEquals(1500, map["mtuSize"])
    assertTrue((map["favoriteServerIds"] as List<*>).containsAll(listOf("in-mum-01", "ch-zrh-01")))
    assertTrue((map["customAllowedDomains"] as List<*>).contains("trusted.example.com"))
    assertEquals(FieldValue.serverTimestamp(), map["createdAt"])
    assertEquals(FieldValue.serverTimestamp(), map["updatedAt"])
  }

  @Test
  fun `cloud security audit maps NetworkSecurityAudit without is-prefix keys or id`() {
    val audit = NetworkSecurityAudit(
      transportLabel = "Wi-Fi",
      isWifiConnected = true,
      isInternetValidated = true,
      isVpnTransportActive = true,
      hasCaptivePortal = false,
      isMetered = false,
      underlyingDnsLabel = "9.9.9.9",
      interfaceName = "wlan0",
      securityScore = 120,
      activeProtectionsCount = 8,
      totalProtectionsCount = 10,
      statusMessage = "Protected",
      recommendations = emptyList()
    )

    val map = CloudSecurityAudit.fromNetworkAudit("uid_123", audit).toCreateMap()
    assertFalse(map.containsKey("id"))
    assertEquals(100, map["securityScore"])
    assertEquals(true, map["wifiConnected"])
    assertEquals(true, map["vpnActive"])
    assertEquals(true, map["internetValidated"])
    assertEquals(false, map["captivePortal"])
    assertEquals("9.9.9.9", map["underlyingDnsLabel"])
  }

  @Test
  fun `cloud speed benchmark clamps values and excludes id`() {
    val result = SpeedBenchmarkResult(
      downloadMbps = 185.4f,
      latencyMs = 0,
      jitterMs = -5,
      endpointLabel = "Cloudflare Edge (443)",
      measuredAtMs = 123456L
    )

    val map = CloudSpeedBenchmark.fromResult(
      userId = "uid_123",
      result = result,
      serverLabel = "India • Mumbai",
      protocol = VpnProtocol.WIREGUARD
    ).toCreateMap()

    assertFalse(map.containsKey("id"))
    assertEquals("uid_123", map["userId"])
    assertEquals(1, map["latencyMs"])
    assertEquals(0, map["jitterMs"])
    assertEquals("WIREGUARD", map["protocol"])
    assertEquals(FieldValue.serverTimestamp(), map["createdAt"])
    assertEquals(FieldValue.serverTimestamp(), map["updatedAt"])
  }
}
