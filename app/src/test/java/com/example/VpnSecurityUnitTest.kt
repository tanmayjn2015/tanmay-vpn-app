package com.example

import com.example.model.DnsAction
import com.example.vpn.DnsPacketProcessor
import com.example.vpn.ThreatBlocklist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnSecurityUnitTest {

  @Test
  fun `threat blocklist blocks malware crypto phishing social family trackers and honors whitelist`() {
    assertEquals(
      DnsAction.BLOCKED_CRYPTO,
      ThreatBlocklist.evaluateDomain(
        rawDomain = "sub.coinhive.com.",
        malwareShieldEnabled = true,
        phishingGuardEnabled = true,
        adTrackerBlockerEnabled = true,
        customBlockedDomains = emptySet(),
        cryptoMinerGuardEnabled = true
      )
    )

    assertEquals(
      DnsAction.BLOCKED_MALWARE,
      ThreatBlocklist.evaluateDomain(
        rawDomain = "eicar.org",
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
      DnsAction.BLOCKED_SOCIAL,
      ThreatBlocklist.evaluateDomain(
        rawDomain = "pixel.facebook.com",
        malwareShieldEnabled = true,
        phishingGuardEnabled = true,
        adTrackerBlockerEnabled = true,
        customBlockedDomains = emptySet(),
        socialTrackerBlockerEnabled = true
      )
    )

    assertEquals(
      DnsAction.BLOCKED_FAMILY,
      ThreatBlocklist.evaluateDomain(
        rawDomain = "bet365.com",
        malwareShieldEnabled = true,
        phishingGuardEnabled = true,
        adTrackerBlockerEnabled = true,
        customBlockedDomains = emptySet(),
        familySafeFilterEnabled = true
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
      DnsAction.ALLOWED,
      ThreatBlocklist.evaluateDomain(
        rawDomain = "pagead2.doubleclick.net",
        malwareShieldEnabled = true,
        phishingGuardEnabled = true,
        adTrackerBlockerEnabled = true,
        customBlockedDomains = setOf("doubleclick.net"),
        customAllowedDomains = setOf("doubleclick.net")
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
    packet[9] = 17
    packet[12] = 10; packet[13] = 8; packet[14] = 0; packet[15] = 2
    packet[16] = 10; packet[17] = 8; packet[18] = 0; packet[19] = 1
    packet[20] = ((54321 ushr 8) and 0xFF).toByte()
    packet[21] = (54321 and 0xFF).toByte()
    packet[22] = 0
    packet[23] = 53
    packet[24] = ((udpLen ushr 8) and 0xFF).toByte()
    packet[25] = (udpLen and 0xFF).toByte()
    System.arraycopy(dnsQuery, 0, packet, 28, dnsQuery.size)

    val parsed = DnsPacketProcessor.parseUdpDns(packet, packet.size)
    assertNotNull(parsed)
    assertEquals(false, parsed!!.isIpv6)
    assertEquals("example.com", parsed.queriedDomain)

    val blockedPayload = DnsPacketProcessor.buildBlockedDnsPayload(parsed.dnsPayload)
    assertEquals(0x83.toByte(), blockedPayload[3])

    val replyPacket = DnsPacketProcessor.buildUdpResponsePacket(parsed, blockedPayload)
    assertTrue(replyPacket.size == totalLen)
    assertEquals(1, replyPacket[15].toInt())
    assertEquals(2, replyPacket[19].toInt())
    assertEquals(53, ((replyPacket[20].toInt() and 0xFF) shl 8) or (replyPacket[21].toInt() and 0xFF))
    assertEquals(54321, ((replyPacket[22].toInt() and 0xFF) shl 8) or (replyPacket[23].toInt() and 0xFF))
  }

  @Test
  fun `dns packet processor parses ipv6 udp dns query and builds ipv6 reply`() {
    val dnsQuery = byteArrayOf(
      0x22, 0x44, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
      6, 'g'.code.toByte(), 'o'.code.toByte(), 'o'.code.toByte(), 'g'.code.toByte(),
      'l'.code.toByte(), 'e'.code.toByte(),
      3, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
      0,
      0x00, 0x1C, 0x00, 0x01
    )
    val udpLen = 8 + dnsQuery.size
    val totalLen = 40 + udpLen
    val packet = ByteArray(totalLen)
    packet[0] = 0x60.toByte()
    packet[4] = ((udpLen ushr 8) and 0xFF).toByte()
    packet[5] = (udpLen and 0xFF).toByte()
    packet[6] = 17
    packet[7] = 64
    // Src fd00:10:8::2, Dst fd00:10:8::1
    packet[8] = 0xFD.toByte(); packet[11] = 0x10; packet[13] = 0x08; packet[23] = 0x02
    packet[24] = 0xFD.toByte(); packet[27] = 0x10; packet[29] = 0x08; packet[39] = 0x01
    packet[40] = ((40000 ushr 8) and 0xFF).toByte()
    packet[41] = (40000 and 0xFF).toByte()
    packet[42] = 0
    packet[43] = 53
    packet[44] = ((udpLen ushr 8) and 0xFF).toByte()
    packet[45] = (udpLen and 0xFF).toByte()
    System.arraycopy(dnsQuery, 0, packet, 48, dnsQuery.size)

    val parsed = DnsPacketProcessor.parseUdpDns(packet, packet.size)
    assertNotNull(parsed)
    assertEquals(true, parsed!!.isIpv6)
    assertEquals("google.com", parsed.queriedDomain)

    val blockedPayload = DnsPacketProcessor.buildBlockedDnsPayload(parsed.dnsPayload)
    val replyPacket = DnsPacketProcessor.buildUdpResponsePacket(parsed, blockedPayload)
    assertEquals(totalLen, replyPacket.size)
    assertEquals(0x60.toByte(), replyPacket[0])
    assertEquals(1, replyPacket[23].toInt())
    assertEquals(2, replyPacket[39].toInt())
    assertEquals(53, ((replyPacket[40].toInt() and 0xFF) shl 8) or (replyPacket[41].toInt() and 0xFF))
    assertEquals(40000, ((replyPacket[42].toInt() and 0xFF) shl 8) or (replyPacket[43].toInt() and 0xFF))
  }

  @Test
  fun `dns packet processor safely rejects malformed and out of bounds packets`() {
    // Too short
    assertNull(DnsPacketProcessor.parseUdpDns(ByteArray(10), 10))

    // Declared length exceeds buffer
    val tinyIpv4 = ByteArray(28).apply { this[0] = 0x45 }
    assertNull(DnsPacketProcessor.parseUdpDns(tinyIpv4, 200))

    // Invalid IHL (< 20 bytes)
    val badIhl = ByteArray(64).apply {
      this[0] = 0x42
      this[9] = 17
    }
    assertNull(DnsPacketProcessor.parseIpv4UdpDns(badIhl, badIhl.size))

    // Malformed UDP length (< 8 bytes) on port 53
    val badUdpLen = ByteArray(64).apply {
      this[0] = 0x45
      this[9] = 17
      this[22] = 0
      this[23] = 53
      this[24] = 0
      this[25] = 4 // udpLength = 4 < 8
    }
    assertNull(DnsPacketProcessor.parseIpv4UdpDns(badUdpLen, badUdpLen.size))

    // IPv6 packet with length < 48 or udpLength < 8
    val shortV6 = ByteArray(40).apply { this[0] = 0x60 }
    assertNull(DnsPacketProcessor.parseUdpDns(shortV6, shortV6.size))

    val badV6Udp = ByteArray(64).apply {
      this[0] = 0x60
      this[6] = 17
      this[42] = 0
      this[43] = 53
      this[44] = 0
      this[45] = 2 // udpLength = 2 < 8
    }
    assertNull(DnsPacketProcessor.parseIpv6UdpDns(badV6Udp, badV6Udp.size))
  }

  @Test
  fun `auth crypto validates email password and verifies pbkdf2 salted hash`() {
    assertEquals(null, com.example.auth.AuthCrypto.validateEmail("tanmay@example.com"))
    assertNotNull(com.example.auth.AuthCrypto.validateEmail("invalid-email"))
    assertEquals(null, com.example.auth.AuthCrypto.validatePassword("Shield2026"))
    assertNotNull(com.example.auth.AuthCrypto.validatePassword("short"))
    assertNotNull(com.example.auth.AuthCrypto.validatePassword("onlyletters"))

    val salt1 = com.example.auth.AuthCrypto.generateSaltHex()
    val salt2 = com.example.auth.AuthCrypto.generateSaltHex()
    assertTrue(salt1 != salt2)

    val hash1 = com.example.auth.AuthCrypto.hashPassword("Shield2026", salt1)
    assertTrue(com.example.auth.AuthCrypto.verifyPassword("Shield2026", salt1, hash1))
    assertEquals(false, com.example.auth.AuthCrypto.verifyPassword("WrongPass1", salt1, hash1))
  }
}
