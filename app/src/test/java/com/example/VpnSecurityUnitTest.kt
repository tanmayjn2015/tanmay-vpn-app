package com.example

import com.example.model.DnsAction
import com.example.vpn.DnsPacketProcessor
import com.example.vpn.ThreatBlocklist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnSecurityUnitTest {

  @Test
  fun `threat blocklist blocks malware phishing trackers and custom domains`() {
    assertEquals(
      DnsAction.BLOCKED_MALWARE,
      ThreatBlocklist.evaluateDomain(
        rawDomain = "sub.coinhive.com.",
        malwareShieldEnabled = true,
        phishingGuardEnabled = true,
        adTrackerBlockerEnabled = true,
        customBlockedDomains = emptySet()
      )
    )

    assertEquals(
      DnsAction.BLOCKED_PHISHING,
      ThreatBlocklist.evaluateDomain(
        rawDomain = "secure-login-verify-account.com",
        malwareShieldEnabled = true,
        phishingGuardEnabled = true,
        adTrackerBlockerEnabled = true,
        customBlockedDomains = emptySet()
      )
    )

    assertEquals(
      DnsAction.BLOCKED_TRACKER,
      ThreatBlocklist.evaluateDomain(
        rawDomain = "pagead2.doubleclick.net",
        malwareShieldEnabled = true,
        phishingGuardEnabled = true,
        adTrackerBlockerEnabled = true,
        customBlockedDomains = emptySet()
      )
    )

    assertEquals(
      DnsAction.BLOCKED_MALWARE,
      ThreatBlocklist.evaluateDomain(
        rawDomain = "blocked-custom.org",
        malwareShieldEnabled = false,
        phishingGuardEnabled = false,
        adTrackerBlockerEnabled = false,
        customBlockedDomains = setOf("blocked-custom.org")
      )
    )

    assertEquals(
      DnsAction.ALLOWED,
      ThreatBlocklist.evaluateDomain(
        rawDomain = "developer.android.com",
        malwareShieldEnabled = true,
        phishingGuardEnabled = true,
        adTrackerBlockerEnabled = true,
        customBlockedDomains = emptySet()
      )
    )
  }

  @Test
  fun `dns packet processor parses ipv4 udp dns query and builds nxdomain reply`() {
    // Minimal DNS query for example.com (ID=0x1234, RD=1, QDCOUNT=1)
    val dnsQuery = byteArrayOf(
      0x12, 0x34, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
      7, 'e'.code.toByte(), 'x'.code.toByte(), 'a'.code.toByte(), 'm'.code.toByte(),
      'p'.code.toByte(), 'l'.code.toByte(), 'e'.code.toByte(),
      3, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
      0,
      0x00, 0x01, 0x00, 0x01
    )

    val totalLen = 20 + 8 + dnsQuery.size
    val udpLen = 8 + dnsQuery.size
    val packet = ByteArray(totalLen)
    packet[0] = 0x45
    packet[2] = ((totalLen ushr 8) and 0xFF).toByte()
    packet[3] = (totalLen and 0xFF).toByte()
    packet[8] = 64
    packet[9] = 17 // UDP
    // Src IP 10.8.0.2, Dst IP 10.8.0.1
    packet[12] = 10; packet[13] = 8; packet[14] = 0; packet[15] = 2
    packet[16] = 10; packet[17] = 8; packet[18] = 0; packet[19] = 1
    // Src port 54321, Dst port 53
    packet[20] = ((54321 ushr 8) and 0xFF).toByte()
    packet[21] = (54321 and 0xFF).toByte()
    packet[22] = 0
    packet[23] = 53
    packet[24] = ((udpLen ushr 8) and 0xFF).toByte()
    packet[25] = (udpLen and 0xFF).toByte()
    System.arraycopy(dnsQuery, 0, packet, 28, dnsQuery.size)

    val parsed = DnsPacketProcessor.parseIpv4UdpDns(packet, packet.size)
    assertNotNull(parsed)
    assertEquals("example.com", parsed!!.queriedDomain)
    assertEquals(54321, parsed.srcPort)

    val blockedPayload = DnsPacketProcessor.buildBlockedDnsPayload(parsed.dnsPayload)
    assertEquals(0x83.toByte(), blockedPayload[3]) // RA=1, RCODE=3 (NXDOMAIN)

    val replyPacket = DnsPacketProcessor.buildIpv4UdpResponsePacket(parsed, blockedPayload)
    assertTrue(replyPacket.size == totalLen)
    // Swapped src IP is 10.8.0.1, dst IP is 10.8.0.2
    assertEquals(1, replyPacket[15].toInt())
    assertEquals(2, replyPacket[19].toInt())
    // Swapped src port 53, dst port 54321
    assertEquals(53, ((replyPacket[20].toInt() and 0xFF) shl 8) or (replyPacket[21].toInt() and 0xFF))
    assertEquals(54321, ((replyPacket[22].toInt() and 0xFF) shl 8) or (replyPacket[23].toInt() and 0xFF))
  }
}
