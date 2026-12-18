package com.example.vpn

import com.example.model.DnsAction

object ThreatBlocklist {

  private val cryptoMinerDomains = setOf(
    "coinhive.com",
    "coin-hive.com",
    "cryptoloot.pro",
    "minero.cc",
    "jsecoin.com",
    "authedmine.com",
    "webminepool.com",
    "crypto-webminer.com",
    "moneroocean.stream",
    "miner.pr0gramm.com",
    "hashunited.com",
    "minexmr.com",
    "nanopool.org",
    "supportxmr.com"
  )

  private val malwareDomains = setOf(
    "malware.testing.google.test",
    "testsafebrowsing.appspot.com",
    "eicar.org",
    "badssl-revoked.com",
    "spyware-beacon.example",
    "c2-telemetry.invalid",
    "ransom-drop.example",
    "trojan-loader.invalid",
    "payload-dropper.example",
    "stalker-sync.invalid",
    "exfil-gate.example"
  )

  private val phishingDomains = setOf(
    "secure-login-verify-account.com",
    "account-security-update-now.com",
    "paypal-verify-identity.example",
    "bank-kyc-urgent-update.example",
    "icloud-unlock-support.example",
    "metamask-airdrop-claim.example",
    "wallet-sync-restore.example",
    "office365-auth-reset.example",
    "google-drive-share-login.example",
    "upi-refund-claim.example"
  )

  private val socialTrackerDomains = setOf(
    "pixel.facebook.com",
    "graph.facebook.com",
    "connect.facebook.net",
    "ads.facebook.com",
    "an.facebook.com",
    "analytics.tiktok.com",
    "ads.tiktok.com",
    "tr.snapchat.com",
    "sc-static.net",
    "ads-api.twitter.com",
    "analytics.twitter.com",
    "t.co",
    "px.ads.linkedin.com",
    "ct.pinterest.com",
    "events.redditmedia.com",
    "alb.reddit.com"
  )

  private val familyRestrictedDomains = setOf(
    "pornhub.com",
    "xvideos.com",
    "xnxx.com",
    "xhamster.com",
    "redtube.com",
    "bet365.com",
    "draftkings.com",
    "1xbet.com",
    "stake.com"
  )

  private val trackerAndAdDomains = setOf(
    "doubleclick.net",
    "googleadservices.com",
    "googlesyndication.com",
    "app-measurement.com",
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
    "adcolony.com",
    "amplitude.com",
    "heap.io",
    "fullstory.com",
    "braze.com",
    "onesignal.com"
  )

  private val suspiciousKeywords = listOf(
    "phish",
    "malware",
    "keylogger",
    "trojan",
    "spyware",
    "ransomware",
    "stealer",
    "botnet",
    "infostealer",
    "exfil"
  )

  private val cryptoKeywords = listOf(
    "cryptojack",
    "coinhive",
    "webminer",
    "xmrig",
    "stratum",
    "moneroocean"
  )

  val telemetryStarterPack: List<String> = listOf(
    "doubleclick.net",
    "app-measurement.com",
    "scorecardresearch.com",
    "appsflyer.com",
    "adjust.com",
    "amplitude.com"
  )

  val webminerStarterPack: List<String> = listOf(
    "coinhive.com",
    "cryptoloot.pro",
    "webminepool.com",
    "moneroocean.stream",
    "minexmr.com"
  )

  val malwareStarterPack: List<String> = listOf(
    "eicar.org",
    "malware.testing.google.test",
    "testsafebrowsing.appspot.com",
    "badssl-revoked.com",
    "spyware-beacon.example"
  )

  val socialStarterPack: List<String> = listOf(
    "pixel.facebook.com",
    "analytics.tiktok.com",
    "tr.snapchat.com",
    "px.ads.linkedin.com",
    "events.redditmedia.com"
  )

  fun totalBuiltInRuleCount(): Int =
    cryptoMinerDomains.size +
      malwareDomains.size +
      phishingDomains.size +
      socialTrackerDomains.size +
      familyRestrictedDomains.size +
      trackerAndAdDomains.size +
      suspiciousKeywords.size +
      cryptoKeywords.size

  fun evaluateDomain(
    rawDomain: String,
    malwareShieldEnabled: Boolean,
    phishingGuardEnabled: Boolean,
    adTrackerBlockerEnabled: Boolean,
    customBlockedDomains: Set<String>,
    cryptoMinerGuardEnabled: Boolean = true,
    socialTrackerBlockerEnabled: Boolean = false,
    familySafeFilterEnabled: Boolean = false,
    customAllowedDomains: Set<String> = emptySet()
  ): DnsAction {
    val domain = rawDomain.trim().trimEnd('.').lowercase()
    if (domain.isEmpty()) return DnsAction.ALLOWED

    if (customAllowedDomains.any { matchesDomainOrSubdomain(domain, it.lowercase()) }) {
      return DnsAction.ALLOWED
    }

    if (customBlockedDomains.any { matchesDomainOrSubdomain(domain, it.lowercase()) }) {
      return DnsAction.BLOCKED_MALWARE
    }

    if (cryptoMinerGuardEnabled) {
      if (cryptoMinerDomains.any { matchesDomainOrSubdomain(domain, it) } ||
        cryptoKeywords.any { domain.contains(it) }
      ) {
        return DnsAction.BLOCKED_CRYPTO
      }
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

    if (socialTrackerBlockerEnabled) {
      if (socialTrackerDomains.any { matchesDomainOrSubdomain(domain, it) }) {
        return DnsAction.BLOCKED_SOCIAL
      }
    }

    if (familySafeFilterEnabled) {
      if (familyRestrictedDomains.any { matchesDomainOrSubdomain(domain, it) }) {
        return DnsAction.BLOCKED_FAMILY
      }
    }

    if (adTrackerBlockerEnabled) {
      if (trackerAndAdDomains.any { matchesDomainOrSubdomain(domain, it) } ||
        domain.startsWith("adservice.") ||
        domain.startsWith("adserver.") ||
        domain.startsWith("telemetry.") ||
        domain.startsWith("metrics.") ||
        domain.startsWith("pixel.") ||
        domain.startsWith("analytics.")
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
