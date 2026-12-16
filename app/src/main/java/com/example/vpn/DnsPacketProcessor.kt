package com.example.vpn

/**
 * Parses IPv4 and IPv6 UDP DNS query packets read from the Android VpnService TUN interface
 * and builds valid IPv4/IPv6 UDP DNS reply packets (either NXDOMAIN blocks or upstream replies).
 */
object DnsPacketProcessor {

  data class ParsedDnsPacket(
    val isIpv6: Boolean,
    val srcIp: ByteArray,
    val dstIp: ByteArray,
    val srcPort: Int,
    val dstPort: Int,
    val dnsPayload: ByteArray,
    val queriedDomain: String
  )

  fun parseUdpDns(packet: ByteArray, length: Int): ParsedDnsPacket? {
    val safeLen = minOf(length, packet.size)
    if (safeLen < 28) return null
    val version = (packet[0].toInt() ushr 4) and 0x0F
    return when (version) {
      4 -> parseIpv4UdpDns(packet, safeLen)
      6 -> parseIpv6UdpDns(packet, safeLen)
      else -> null
    }
  }

  fun parseIpv4UdpDns(packet: ByteArray, length: Int): ParsedDnsPacket? {
    val safeLen = minOf(length, packet.size)
    if (safeLen < 28) return null
    val version = (packet[0].toInt() ushr 4) and 0x0F
    if (version != 4) return null

    val ihl = (packet[0].toInt() and 0x0F) * 4
    if (ihl < 20 || safeLen < ihl + 8) return null

    val protocol = packet[9].toInt() and 0xFF
    if (protocol != 17) return null // UDP only

    val srcIp = packet.copyOfRange(12, 16)
    val dstIp = packet.copyOfRange(16, 20)

    val srcPort = ((packet[ihl].toInt() and 0xFF) shl 8) or (packet[ihl + 1].toInt() and 0xFF)
    val dstPort = ((packet[ihl + 2].toInt() and 0xFF) shl 8) or (packet[ihl + 3].toInt() and 0xFF)
    if (dstPort != 53) return null

    val udpLength = ((packet[ihl + 4].toInt() and 0xFF) shl 8) or (packet[ihl + 5].toInt() and 0xFF)
    if (udpLength < 8) return null
    val dnsStart = ihl + 8
    val dnsLength = minOf(udpLength - 8, safeLen - dnsStart)
    if (dnsLength < 12 || dnsStart + dnsLength > safeLen) return null

    val dnsPayload = packet.copyOfRange(dnsStart, dnsStart + dnsLength)
    val domain = extractQueryDomain(dnsPayload) ?: return null

    return ParsedDnsPacket(
      isIpv6 = false,
      srcIp = srcIp,
      dstIp = dstIp,
      srcPort = srcPort,
      dstPort = dstPort,
      dnsPayload = dnsPayload,
      queriedDomain = domain
    )
  }

  fun parseIpv6UdpDns(packet: ByteArray, length: Int): ParsedDnsPacket? {
    val safeLen = minOf(length, packet.size)
    if (safeLen < 48) return null
    val version = (packet[0].toInt() ushr 4) and 0x0F
    if (version != 6) return null

    val nextHeader = packet[6].toInt() and 0xFF
    if (nextHeader != 17) return null // UDP only

    val srcIp = packet.copyOfRange(8, 24)
    val dstIp = packet.copyOfRange(24, 40)

    val udpOffset = 40
    val srcPort = ((packet[udpOffset].toInt() and 0xFF) shl 8) or (packet[udpOffset + 1].toInt() and 0xFF)
    val dstPort = ((packet[udpOffset + 2].toInt() and 0xFF) shl 8) or (packet[udpOffset + 3].toInt() and 0xFF)
    if (dstPort != 53) return null

    val udpLength = ((packet[udpOffset + 4].toInt() and 0xFF) shl 8) or (packet[udpOffset + 5].toInt() and 0xFF)
    if (udpLength < 8) return null
    val dnsStart = udpOffset + 8
    val dnsLength = minOf(udpLength - 8, safeLen - dnsStart)
    if (dnsLength < 12 || dnsStart + dnsLength > safeLen) return null

    val dnsPayload = packet.copyOfRange(dnsStart, dnsStart + dnsLength)
    val domain = extractQueryDomain(dnsPayload) ?: return null

    return ParsedDnsPacket(
      isIpv6 = true,
      srcIp = srcIp,
      dstIp = dstIp,
      srcPort = srcPort,
      dstPort = dstPort,
      dnsPayload = dnsPayload,
      queriedDomain = domain
    )
  }

  fun extractQueryDomain(dnsPayload: ByteArray): String? {
    if (dnsPayload.size < 13) return null
    val qdCount = ((dnsPayload[4].toInt() and 0xFF) shl 8) or (dnsPayload[5].toInt() and 0xFF)
    if (qdCount <= 0) return null

    var index = 12
    val labels = mutableListOf<String>()
    while (index < dnsPayload.size) {
      val labelLen = dnsPayload[index].toInt() and 0xFF
      if (labelLen == 0) break
      if ((labelLen and 0xC0) != 0) break
      index++
      if (index + labelLen > dnsPayload.size) return null
      labels.add(String(dnsPayload, index, labelLen, Charsets.US_ASCII))
      index += labelLen
    }
    return if (labels.isEmpty()) null else labels.joinToString(".")
  }

  fun buildBlockedDnsPayload(queryPayload: ByteArray): ByteArray {
    val response = queryPayload.copyOf()
    if (response.size < 12) return response
    val flagsByte2 = response[2].toInt() and 0xFF
    response[2] = ((flagsByte2 or 0x80) and 0xFB).toByte()
    response[3] = 0x83.toByte() // RA=1, RCODE=3 (NXDOMAIN)
    response[6] = 0
    response[7] = 0
    response[8] = 0
    response[9] = 0
    response[10] = 0
    response[11] = 0
    return response
  }

  fun buildUdpResponsePacket(
    original: ParsedDnsPacket,
    dnsResponsePayload: ByteArray
  ): ByteArray {
    return if (original.isIpv6) {
      buildIpv6UdpResponsePacket(original, dnsResponsePayload)
    } else {
      buildIpv4UdpResponsePacket(original, dnsResponsePayload)
    }
  }

  fun buildIpv4UdpResponsePacket(
    original: ParsedDnsPacket,
    dnsResponsePayload: ByteArray
  ): ByteArray {
    val ipHeaderLen = 20
    val udpHeaderLen = 8
    val totalLen = ipHeaderLen + udpHeaderLen + dnsResponsePayload.size
    val packet = ByteArray(totalLen)

    packet[0] = 0x45.toByte()
    packet[1] = 0x00.toByte()
    packet[2] = ((totalLen ushr 8) and 0xFF).toByte()
    packet[3] = (totalLen and 0xFF).toByte()
    packet[4] = 0x00.toByte()
    packet[5] = 0x01.toByte()
    packet[6] = 0x40.toByte()
    packet[7] = 0x00.toByte()
    packet[8] = 64.toByte()
    packet[9] = 17.toByte()
    packet[10] = 0x00.toByte()
    packet[11] = 0x00.toByte()
    System.arraycopy(original.dstIp, 0, packet, 12, 4)
    System.arraycopy(original.srcIp, 0, packet, 16, 4)

    val ipChecksum = computeChecksum(packet, 0, ipHeaderLen)
    packet[10] = ((ipChecksum ushr 8) and 0xFF).toByte()
    packet[11] = (ipChecksum and 0xFF).toByte()

    val udpLen = udpHeaderLen + dnsResponsePayload.size
    packet[20] = ((original.dstPort ushr 8) and 0xFF).toByte()
    packet[21] = (original.dstPort and 0xFF).toByte()
    packet[22] = ((original.srcPort ushr 8) and 0xFF).toByte()
    packet[23] = (original.srcPort and 0xFF).toByte()
    packet[24] = ((udpLen ushr 8) and 0xFF).toByte()
    packet[25] = (udpLen and 0xFF).toByte()
    packet[26] = 0x00.toByte()
    packet[27] = 0x00.toByte()

    System.arraycopy(dnsResponsePayload, 0, packet, 28, dnsResponsePayload.size)

    val udpChecksum = computeUdpChecksum(packet, 12, 16, 4, 20, udpLen)
    packet[26] = ((udpChecksum ushr 8) and 0xFF).toByte()
    packet[27] = (udpChecksum and 0xFF).toByte()

    return packet
  }

  fun buildIpv6UdpResponsePacket(
    original: ParsedDnsPacket,
    dnsResponsePayload: ByteArray
  ): ByteArray {
    val ipHeaderLen = 40
    val udpHeaderLen = 8
    val udpLen = udpHeaderLen + dnsResponsePayload.size
    val totalLen = ipHeaderLen + udpLen
    val packet = ByteArray(totalLen)

    // IPv6 Header (40 bytes)
    packet[0] = 0x60.toByte() // Version 6
    packet[1] = 0x00.toByte()
    packet[2] = 0x00.toByte()
    packet[3] = 0x00.toByte()
    packet[4] = ((udpLen ushr 8) and 0xFF).toByte()
    packet[5] = (udpLen and 0xFF).toByte()
    packet[6] = 17.toByte() // Next Header = UDP
    packet[7] = 64.toByte() // Hop Limit
    // Swap 16-byte src & dst IPv6 addresses
    System.arraycopy(original.dstIp, 0, packet, 8, 16)
    System.arraycopy(original.srcIp, 0, packet, 24, 16)

    // UDP Header
    packet[40] = ((original.dstPort ushr 8) and 0xFF).toByte()
    packet[41] = (original.dstPort and 0xFF).toByte()
    packet[42] = ((original.srcPort ushr 8) and 0xFF).toByte()
    packet[43] = (original.srcPort and 0xFF).toByte()
    packet[44] = ((udpLen ushr 8) and 0xFF).toByte()
    packet[45] = (udpLen and 0xFF).toByte()
    packet[46] = 0x00.toByte()
    packet[47] = 0x00.toByte()

    System.arraycopy(dnsResponsePayload, 0, packet, 48, dnsResponsePayload.size)

    val udpChecksum = computeUdpChecksum(packet, 8, 24, 16, 40, udpLen)
    packet[46] = ((udpChecksum ushr 8) and 0xFF).toByte()
    packet[47] = (udpChecksum and 0xFF).toByte()

    return packet
  }

  private fun computeChecksum(data: ByteArray, offset: Int, length: Int): Int {
    var sum = 0L
    var i = offset
    val end = offset + length
    while (i + 1 < end) {
      val word = ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)
      sum += word
      i += 2
    }
    if (i < end) {
      sum += (data[i].toInt() and 0xFF) shl 8
    }
    while ((sum ushr 16) != 0L) {
      sum = (sum and 0xFFFF) + (sum ushr 16)
    }
    return (sum.inv() and 0xFFFF).toInt()
  }

  private fun computeUdpChecksum(
    packet: ByteArray,
    srcIpOffset: Int,
    dstIpOffset: Int,
    ipLenBytes: Int,
    udpOffset: Int,
    udpLen: Int
  ): Int {
    var sum = 0L
    for (i in 0 until ipLenBytes step 2) {
      sum += ((packet[srcIpOffset + i].toInt() and 0xFF) shl 8) or
        (packet[srcIpOffset + i + 1].toInt() and 0xFF)
      sum += ((packet[dstIpOffset + i].toInt() and 0xFF) shl 8) or
        (packet[dstIpOffset + i + 1].toInt() and 0xFF)
    }
    sum += 17L
    sum += udpLen.toLong()

    var i = udpOffset
    val end = udpOffset + udpLen
    while (i + 1 < end) {
      val word = ((packet[i].toInt() and 0xFF) shl 8) or (packet[i + 1].toInt() and 0xFF)
      sum += word
      i += 2
    }
    if (i < end) {
      sum += (packet[i].toInt() and 0xFF) shl 8
    }
    while ((sum ushr 16) != 0L) {
      sum = (sum and 0xFFFF) + (sum ushr 16)
    }
    val result = (sum.inv() and 0xFFFF).toInt()
    return if (result == 0) 0xFFFF else result
  }
}
