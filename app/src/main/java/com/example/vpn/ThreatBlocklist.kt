package com.example.vpn

import com.example.model.DnsAction

object ThreatBlocklist {

  private val malwareDomains = setOf(
    "malware.testing.google.test",
    "testsafebrowsing.appspot.com",
    "eicar.org",
    "coinhive.com",
    "coin-hive.com",
    "cryptoloot.pro",
    "minero.cc",
    "jsecoin.com",
    "authedmine.com",
    "webminepool.com",
    "badssl-revoked.com",
    "spyware-beacon.example",
    "c2-telemetry.invalid",
    "ransom-drop.example"
  )

  private val phishingDomains = setOf(
    "secure-login-verify-account.com",
    "account-security-update-now.com",
    "paypal-verify-identity.example",
    "bank-kyc-urgent-update.example",
    "icloud-unlock-support.example",
    "metamask-airdrop-claim.example",
    "wallet-sync-restore.example"
  )

  private val trackerAndAdDomains = setOf(
    "doubleclick.net",
    "googleadservices.com",
    "googlesyndication.com",
    "app-measurement.com",
    "ads.facebook.com",
    "an.facebook.com",
    "pixel.facebook.com",
    "analytics.tiktok.com",
    "ads.tiktok.com",
    "ads-api.twitter.com",
    "analytics.twitter.com",
    "scorecardresearch.com",
    "quantserve.com",
    "taboola.com",
    "outbrain.com",
    "criteo.com",
    "criteo.net",
    "rubiconproject.com",
    "pubmatic.com",
    "openx.net",
    "adnxs.com",
    "moatads.com",
    "chartboost.com",
    "applovin.com",
    "unityads.unity3d.com",
    "vungle.com",
    "inmobi.com",
    "flurry.com",
    "mixpanel.com",
    "branch.io",
    "adjust.com",
    "appsflyer.com",
    "crashlytics.com",
    "hotjar.com",
    "segment.io",
    "omtrdc.net",
    "demdex.net",
    "krxd.net",
    "bluekai.com",
    "adsymptotic.com",
    "advertising.com",
    "zedo.com",
    "adcolony.com"
  )

  private val suspiciousKeywords = listOf(
    "phish",
    "malware",
    "keylogger",
    "trojan",
    "spyware",
    "ransomware",
    "cryptojack"
  )

  fun evaluateDomain(
    rawDomain: String,
    malwareShieldEnabled: Boolean,
    phishingGuardEnabled: Boolean,
    adTrackerBlockerEnabled: Boolean,
    customBlockedDomains: Set<String>
  ): DnsAction {
    val domain = rawDomain.trim().trimEnd('.').lowercase()
    if (domain.isEmpty()) return DnsAction.ALLOWED

    if (customBlockedDomains.any { matchesDomainOrSubdomain(domain, it.lowercase()) }) {
      return DnsAction.BLOCKED_MALWARE
    }

    if (malwareShieldEnabled) {
      if (malwareDomains.any { matchesDomainOrSubdomain(domain, it) } ||
        suspiciousKeywords.any { domain.contains(it) }
      ) {
        return DnsAction.BLOCKED_MALWARE
      }
    }

    if (phishingGuardEnabled) {
      if (phishingDomains.any { matchesDomainOrSubdomain(domain, it) }) {
        return DnsAction.BLOCKED_PHISHING
      }
    }

    if (adTrackerBlockerEnabled) {
      if (trackerAndAdDomains.any { matchesDomainOrSubdomain(domain, it) } ||
        domain.startsWith("adservice.") ||
        domain.startsWith("adserver.") ||
        domain.startsWith("telemetry.") ||
        domain.startsWith("metrics.")
      ) {
        return DnsAction.BLOCKED_TRACKER
      }
    }

    return DnsAction.ALLOWED
  }

  private fun matchesDomainOrSubdomain(domain: String, rule: String): Boolean {
    return domain == rule || domain.endsWith(".$rule")
  }
}
