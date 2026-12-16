package com.example.vpn

/**
 * Parses IPv4 UDP DNS query packets read from the Android VpnService TUN interface
 * and builds valid IPv4/UDP DNS reply packets (either NXDOMAIN blocks or upstream replies).
 */
object DnsPacketProcessor {

  data class ParsedDnsPacket(
    val ipHeaderLength: Int,
    val srcIp: ByteArray,
    val dstIp: ByteArray,
    val srcPort: Int,
    val dstPort: Int,
    val dnsPayload: ByteArray,
    val queriedDomain: String
  )

  fun parseIpv4UdpDns(packet: ByteArray, length: Int): ParsedDnsPacket? {
    if (length < 28) return null
    val version = (packet[0].toInt() ushr 4) and 0x0F
    if (version != 4) return null

    val ihl = (packet[0].toInt() and 0x0F) * 4
    if (ihl < 20 || length < ihl + 8) return null

    val protocol = packet[9].toInt() and 0xFF
    if (protocol != 17) return null // UDP only

    val srcIp = packet.copyOfRange(12, 16)
    val dstIp = packet.copyOfRange(16, 20)

    val srcPort = ((packet[ihl].toInt() and 0xFF) shl 8) or (packet[ihl + 1].toInt() and 0xFF)
    val dstPort = ((packet[ihl + 2].toInt() and 0xFF) shl 8) or (packet[ihl + 3].toInt() and 0xFF)
    if (dstPort != 53) return null

    val udpLength = ((packet[ihl + 4].toInt() and 0xFF) shl 8) or (packet[ihl + 5].toInt() and 0xFF)
    val dnsStart = ihl + 8
    val dnsLength = minOf(udpLength - 8, length - dnsStart)
    if (dnsLength < 12) return null

    val dnsPayload = packet.copyOfRange(dnsStart, dnsStart + dnsLength)
    val domain = extractQueryDomain(dnsPayload) ?: return null

    return ParsedDnsPacket(
      ipHeaderLength = ihl,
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
      if ((labelLen and 0xC0) != 0) break // Compression pointer not expected in first QNAME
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
    // QR = 1 (Response), preserve Opcode, RD; set RA = 1, RCODE = 3 (NXDOMAIN)
    val flagsByte2 = response[2].toInt() and 0xFF
    response[2] = ((flagsByte2 or 0x80) and 0xFB).toByte()
    response[3] = 0x83.toByte() // RA=1, RCODE=3 (NXDOMAIN)
    // Zero answer/authority/additional counts
    response[6] = 0
    response[7] = 0
    response[8] = 0
    response[9] = 0
    response[10] = 0
    response[11] = 0
    return response
  }

  fun buildIpv4UdpResponsePacket(
    original: ParsedDnsPacket,
    dnsResponsePayload: ByteArray
  ): ByteArray {
    val ipHeaderLen = 20
    val udpHeaderLen = 8
    val totalLen = ipHeaderLen + udpHeaderLen + dnsResponsePayload.size
    val packet = ByteArray(totalLen)

    // IPv4 Header
    packet[0] = 0x45.toByte() // Version 4, IHL 5 (20 bytes)
    packet[1] = 0x00.toByte()
    packet[2] = ((totalLen ushr 8) and 0xFF).toByte()
    packet[3] = (totalLen and 0xFF).toByte()
    packet[4] = 0x00.toByte()
    packet[5] = 0x01.toByte()
    packet[6] = 0x40.toByte() // Don't fragment
    packet[7] = 0x00.toByte()
    packet[8] = 64.toByte() // TTL
    packet[9] = 17.toByte() // UDP
    packet[10] = 0x00.toByte()
    packet[11] = 0x00.toByte()
    // Swap source & destination IP
    System.arraycopy(original.dstIp, 0, packet, 12, 4)
    System.arraycopy(original.srcIp, 0, packet, 16, 4)

    val ipChecksum = computeChecksum(packet, 0, ipHeaderLen)
    packet[10] = ((ipChecksum ushr 8) and 0xFF).toByte()
    packet[11] = (ipChecksum and 0xFF).toByte()

    // UDP Header (swap src/dst ports)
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

    val udpChecksum = computeUdpChecksum(packet, 12, 16, 20, udpLen)
    packet[26] = ((udpChecksum ushr 8) and 0xFF).toByte()
    packet[27] = (udpChecksum and 0xFF).toByte()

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
    udpOffset: Int,
    udpLen: Int
  ): Int {
    var sum = 0L
    // Pseudo-header: srcIp + dstIp + zero + proto(17) + udpLen
    for (i in 0 until 4 step 2) {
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
