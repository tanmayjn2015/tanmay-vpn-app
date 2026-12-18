package com.example.data

import com.example.model.DnsResolverOption
import com.example.model.ServerRegion
import com.example.model.SubscriptionTier
import com.example.model.VpnServerNode
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object VpnServerCatalog {

  val defaultNodes: List<VpnServerNode> = listOf(
    VpnServerNode(
      id = "in-mum-01",
      country = "India",
      city = "Mumbai",
      flagEmoji = "🇮🇳",
      region = ServerRegion.ASIA_PACIFIC,
      hostAddress = "1.1.1.1",
      pingPort = 443,
      loadPercent = 24,
      isAntiMalware = true,
      isGaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.QUAD9
    ),
    VpnServerNode(
      id = "in-blr-02",
      country = "India",
      city = "Bengaluru",
      flagEmoji = "🇮🇳",
      region = ServerRegion.ASIA_PACIFIC,
      hostAddress = "9.9.9.9",
      pingPort = 443,
      loadPercent = 31,
      isStreaming = true,
      isGaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.CLOUDFLARE
    ),
    VpnServerNode(
      id = "us-sjc-01",
      country = "United States",
      city = "Silicon Valley",
      flagEmoji = "🇺🇸",
      region = ServerRegion.AMERICAS,
      hostAddress = "1.1.1.1",
      pingPort = 443,
      loadPercent = 41,
      isGaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.CLOUDFLARE
    ),
    VpnServerNode(
      id = "nl-ams-01",
      country = "Netherlands",
      city = "Amsterdam",
      flagEmoji = "🇳🇱",
      region = ServerRegion.EUROPE,
      hostAddress = "94.140.15.15",
      pingPort = 443,
      loadPercent = 33,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.ADGUARD
    ),
    VpnServerNode(
      id = "sg-sin-01",
      country = "Singapore",
      city = "Marina Core",
      flagEmoji = "🇸🇬",
      region = ServerRegion.ASIA_PACIFIC,
      hostAddress = "1.0.0.1",
      pingPort = 443,
      loadPercent = 28,
      isAntiMalware = true,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.QUAD9
    ),
    VpnServerNode(
      id = "jp-tyo-01",
      country = "Japan",
      city = "Tokyo",
      flagEmoji = "🇯🇵",
      region = ServerRegion.ASIA_PACIFIC,
      hostAddress = "8.8.8.8",
      pingPort = 443,
      loadPercent = 42,
      isGaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.CLOUDFLARE
    ),
    VpnServerNode(
      id = "au-syd-01",
      country = "Australia",
      city = "Sydney",
      flagEmoji = "🇦🇺",
      region = ServerRegion.ASIA_PACIFIC,
      hostAddress = "1.1.1.1",
      pingPort = 53,
      loadPercent = 36,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.CLOUDFLARE
    ),
    VpnServerNode(
      id = "de-fra-01",
      country = "Germany",
      city = "Frankfurt",
      flagEmoji = "🇩🇪",
      region = ServerRegion.EUROPE,
      hostAddress = "94.140.14.14",
      pingPort = 443,
      loadPercent = 38,
      isAntiMalware = true,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.ADGUARD
    ),
    VpnServerNode(
      id = "uk-lon-01",
      country = "United Kingdom",
      city = "London",
      flagEmoji = "🇬🇧",
      region = ServerRegion.EUROPE,
      hostAddress = "208.67.222.222",
      pingPort = 443,
      loadPercent = 49,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.OPENDNS
    ),
    VpnServerNode(
      id = "us-nyc-01",
      country = "United States",
      city = "New York",
      flagEmoji = "🇺🇸",
      region = ServerRegion.AMERICAS,
      hostAddress = "208.67.220.220",
      pingPort = 443,
      loadPercent = 54,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.OPENDNS
    ),
    VpnServerNode(
      id = "ca-tor-01",
      country = "Canada",
      city = "Toronto",
      flagEmoji = "🇨🇦",
      region = ServerRegion.AMERICAS,
      hostAddress = "9.9.9.9",
      pingPort = 443,
      loadPercent = 29,
      isAntiMalware = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.QUAD9
    ),
    VpnServerNode(
      id = "br-gru-01",
      country = "Brazil",
      city = "São Paulo",
      flagEmoji = "🇧🇷",
      region = ServerRegion.AMERICAS,
      hostAddress = "8.8.4.4",
      pingPort = 443,
      loadPercent = 47,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.CLOUDFLARE
    ),
    VpnServerNode(
      id = "ch-zrh-01",
      country = "Switzerland",
      city = "Zurich Vault",
      flagEmoji = "🇨🇭",
      region = ServerRegion.SPECIALTY,
      hostAddress = "9.9.9.9",
      pingPort = 443,
      loadPercent = 19,
      isDoubleHop = true,
      isAntiMalware = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.QUAD9
    ),
    VpnServerNode(
      id = "se-sto-sec",
      country = "Sweden",
      city = "Stockholm Core",
      flagEmoji = "🇸🇪",
      region = ServerRegion.SPECIALTY,
      hostAddress = "94.140.14.14",
      pingPort = 443,
      loadPercent = 16,
      isDoubleHop = true,
      isAntiMalware = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.ADGUARD
    ),
    VpnServerNode(
      id = "is-rek-sec",
      country = "Iceland",
      city = "Reykjavik Shield",
      flagEmoji = "🇮🇸",
      region = ServerRegion.SPECIALTY,
      hostAddress = "9.9.9.9",
      pingPort = 443,
      loadPercent = 14,
      isDoubleHop = true,
      isAntiMalware = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.QUAD9
    ),
    VpnServerNode(
      id = "in-del-03",
      country = "India",
      city = "New Delhi Edge",
      flagEmoji = "🇮🇳",
      region = ServerRegion.ASIA_PACIFIC,
      hostAddress = "1.0.0.1",
      pingPort = 443,
      loadPercent = 27,
      isAntiMalware = true,
      isGaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.CLOUDFLARE
    ),
    VpnServerNode(
      id = "fr-par-01",
      country = "France",
      city = "Paris",
      flagEmoji = "🇫🇷",
      region = ServerRegion.EUROPE,
      hostAddress = "94.140.14.14",
      pingPort = 443,
      loadPercent = 34,
      isStreaming = true,
      isAntiMalware = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.ADGUARD
    ),
    VpnServerNode(
      id = "es-mad-01",
      country = "Spain",
      city = "Madrid",
      flagEmoji = "🇪🇸",
      region = ServerRegion.EUROPE,
      hostAddress = "1.1.1.1",
      pingPort = 443,
      loadPercent = 29,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.CLOUDFLARE
    ),
    VpnServerNode(
      id = "it-mil-01",
      country = "Italy",
      city = "Milan",
      flagEmoji = "🇮🇹",
      region = ServerRegion.EUROPE,
      hostAddress = "208.67.222.222",
      pingPort = 443,
      loadPercent = 37,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.OPENDNS
    ),
    VpnServerNode(
      id = "kr-sel-01",
      country = "South Korea",
      city = "Seoul",
      flagEmoji = "🇰🇷",
      region = ServerRegion.ASIA_PACIFIC,
      hostAddress = "1.1.1.1",
      pingPort = 443,
      loadPercent = 31,
      isGaming = true,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.CLOUDFLARE
    ),
    VpnServerNode(
      id = "ae-dxb-01",
      country = "UAE",
      city = "Dubai",
      flagEmoji = "🇦🇪",
      region = ServerRegion.EUROPE,
      hostAddress = "9.9.9.9",
      pingPort = 443,
      loadPercent = 22,
      isAntiMalware = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.QUAD9
    ),
    VpnServerNode(
      id = "pl-waw-01",
      country = "Poland",
      city = "Warsaw",
      flagEmoji = "🇵🇱",
      region = ServerRegion.EUROPE,
      hostAddress = "94.140.15.15",
      pingPort = 443,
      loadPercent = 26,
      isGaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.ADGUARD
    ),
    VpnServerNode(
      id = "fi-hel-sec",
      country = "Finland",
      city = "Helsinki Citadel",
      flagEmoji = "🇫🇮",
      region = ServerRegion.SPECIALTY,
      hostAddress = "9.9.9.9",
      pingPort = 443,
      loadPercent = 12,
      isDoubleHop = true,
      isAntiMalware = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.QUAD9
    ),
    VpnServerNode(
      id = "no-osl-sec",
      country = "Norway",
      city = "Oslo Fortress",
      flagEmoji = "🇳🇴",
      region = ServerRegion.SPECIALTY,
      hostAddress = "94.140.14.14",
      pingPort = 443,
      loadPercent = 15,
      isDoubleHop = true,
      isAntiMalware = true,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.ADGUARD
    ),
    VpnServerNode(
      id = "ar-eze-01",
      country = "Argentina",
      city = "Buenos Aires",
      flagEmoji = "🇦🇷",
      region = ServerRegion.AMERICAS,
      hostAddress = "1.1.1.1",
      pingPort = 443,
      loadPercent = 23,
      isStreaming = true,
      isGaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.CLOUDFLARE
    ),
    VpnServerNode(
      id = "cl-scl-01",
      country = "Chile",
      city = "Santiago",
      flagEmoji = "🇨🇱",
      region = ServerRegion.AMERICAS,
      hostAddress = "9.9.9.9",
      pingPort = 443,
      loadPercent = 34,
      isGaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.QUAD9
    ),
    VpnServerNode(
      id = "mx-mex-01",
      country = "Mexico",
      city = "Mexico City",
      flagEmoji = "🇲🇽",
      region = ServerRegion.AMERICAS,
      hostAddress = "208.67.222.222",
      pingPort = 443,
      loadPercent = 29,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.OPENDNS
    ),
    VpnServerNode(
      id = "ie-dub-01",
      country = "Ireland",
      city = "Dublin",
      flagEmoji = "🇮🇪",
      region = ServerRegion.EUROPE,
      hostAddress = "1.0.0.1",
      pingPort = 443,
      loadPercent = 19,
      isAntiMalware = true,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.CLOUDFLARE
    ),
    VpnServerNode(
      id = "at-vie-01",
      country = "Austria",
      city = "Vienna",
      flagEmoji = "🇦🇹",
      region = ServerRegion.EUROPE,
      hostAddress = "94.140.14.14",
      pingPort = 443,
      loadPercent = 21,
      isAntiMalware = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.ADGUARD
    ),
    VpnServerNode(
      id = "cz-prg-01",
      country = "Czechia",
      city = "Prague",
      flagEmoji = "🇨🇿",
      region = ServerRegion.EUROPE,
      hostAddress = "9.9.9.9",
      pingPort = 443,
      loadPercent = 25,
      isGaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.QUAD9
    ),
    VpnServerNode(
      id = "pt-lis-01",
      country = "Portugal",
      city = "Lisbon",
      flagEmoji = "🇵🇹",
      region = ServerRegion.EUROPE,
      hostAddress = "1.1.1.1",
      pingPort = 443,
      loadPercent = 18,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.CLOUDFLARE
    ),
    VpnServerNode(
      id = "th-bkk-01",
      country = "Thailand",
      city = "Bangkok",
      flagEmoji = "🇹🇭",
      region = ServerRegion.ASIA_PACIFIC,
      hostAddress = "1.0.0.1",
      pingPort = 443,
      loadPercent = 33,
      isGaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.CLOUDFLARE
    ),
    VpnServerNode(
      id = "id-cgk-01",
      country = "Indonesia",
      city = "Jakarta",
      flagEmoji = "🇮🇩",
      region = ServerRegion.ASIA_PACIFIC,
      hostAddress = "9.9.9.9",
      pingPort = 443,
      loadPercent = 36,
      isAntiMalware = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.QUAD9
    ),
    VpnServerNode(
      id = "tw-tpe-01",
      country = "Taiwan",
      city = "Taipei",
      flagEmoji = "🇹🇼",
      region = ServerRegion.ASIA_PACIFIC,
      hostAddress = "1.1.1.1",
      pingPort = 443,
      loadPercent = 20,
      isGaming = true,
      isStreaming = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.CLOUDFLARE
    ),
    VpnServerNode(
      id = "ch-gva-sec",
      country = "Switzerland",
      city = "Geneva Quantum",
      flagEmoji = "🇨🇭",
      region = ServerRegion.SPECIALTY,
      hostAddress = "9.9.9.9",
      pingPort = 443,
      loadPercent = 11,
      isDoubleHop = true,
      isAntiMalware = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.QUAD9
    ),
    VpnServerNode(
      id = "bh-bah-sec",
      country = "Bahrain",
      city = "Manama Stealth",
      flagEmoji = "🇧🇭",
      region = ServerRegion.SPECIALTY,
      hostAddress = "94.140.15.15",
      pingPort = 443,
      loadPercent = 17,
      isDoubleHop = true,
      isAntiMalware = true,
      requiredTier = SubscriptionTier.FREE,
      suggestedDns = DnsResolverOption.ADGUARD
    )
  )

  suspend fun measureTcpLatencyMs(host: String, port: Int, timeoutMs: Int = 1500): Int? {
    return withContext(Dispatchers.IO) {
      val startNs = System.nanoTime()
      var socket: Socket? = null
      try {
        socket = Socket()
        socket.connect(InetSocketAddress(host, port), timeoutMs)
        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt()
        elapsedMs.coerceAtLeast(1)
      } catch (_: Exception) {
        null
      } finally {
        try {
          socket?.close()
        } catch (_: Exception) {
        }
      }
    }
  }
}
