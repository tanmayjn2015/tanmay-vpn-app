package com.example.data

import android.util.Base64
import com.example.vpn.ThreatBlocklist
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONObject

data class CodecTransformReport(
  val originalText: String,
  val base64Encoded: String,
  val urlEncoded: String,
  val hexPreview: String,
  val decodedAttempt: String
)

data class JwtAuditReport(
  val algorithm: String,
  val tokenType: String,
  val subject: String,
  val issuer: String,
  val expiresAtLabel: String,
  val isExpired: Boolean,
  val securityGrade: String,
  val warnings: List<String>,
  val payloadPrettyJson: String
)

data class IpClassificationReport(
  val inputIp: String,
  val normalizedIp: String,
  val versionLabel: String,
  val scopeLabel: String,
  val isPrivateOrReserved: Boolean,
  val reverseHostname: String,
  val hexRepresentation: String
)

data class TyposquatReport(
  val domain: String,
  val tld: String,
  val riskScore: Int,
  val verdict: String,
  val findings: List<String>,
  val defensivePermutations: List<String>
)

data class MacInspectorReport(
  val normalizedMac: String,
  val vendorName: String,
  val addressScope: String,
  val transmissionType: String,
  val isValid: Boolean
)

data class WireGuardKeyPairReport(
  val privateKeyBase64: String,
  val publicKeyBase64: String,
  val presharedKeyBase64: String,
  val createdAtMs: Long
)

object AdvancedCyberTools {

  private val secureRandom = SecureRandom()

  private val riskyTlds = setOf(
    "zip", "mov", "top", "xyz", "tk", "ml", "ga", "cf", "gq", "click", "link", "work", "support", "cam"
  )

  private val highValueBrands = listOf(
    "google", "paypal", "apple", "microsoft", "amazon", "meta", "facebook",
    "instagram", "netflix", "binance", "coinbase", "chase", "hdfc", "sbi", "icici"
  )

  private val knownMacVendors = mapOf(
    "00:1A:11" to "Google LLC",
    "3C:5A:B4" to "Google Nest / Hardware",
    "A4:83:E7" to "Apple Inc.",
    "F0:18:98" to "Apple Inc.",
    "28:6A:BA" to "Apple Inc.",
    "00:17:F2" to "Apple Inc.",
    "34:23:BA" to "Samsung Electronics",
    "BC:14:85" to "Samsung Electronics",
    "8C:85:90" to "Apple Inc.",
    "00:50:56" to "VMware Virtual Adapter",
    "08:00:27" to "Oracle VirtualBox",
    "B8:27:EB" to "Raspberry Pi Foundation",
    "DC:A6:32" to "Raspberry Pi Trading",
    "00:1B:63" to "Cisco Systems",
    "C8:3A:35" to "Tenda Technology",
    "50:C7:BF" to "TP-Link Technologies",
    "F4:F5:D8" to "Google Hardware",
    "00:0C:29" to "VMware ESXi",
    "98:DA:C4" to "TP-Link Corporation",
    "48:2C:A0" to "Xiaomi Communications"
  )

  fun analyzeAndTransformCodec(input: String): CodecTransformReport {
    val clean = input.trim()
    val rawBytes = clean.toByteArray(Charsets.UTF_8)
    val b64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
    val urlEnc = try {
      URLEncoder.encode(clean, "UTF-8")
    } catch (_: Exception) {
      clean
    }
    val hex = rawBytes.take(32).joinToString(" ") { "%02X".format(it) }

    val decodedAttempt = try {
      val candidate = clean.replace('-', '+').replace('_', '/')
      val padded = when (candidate.length % 4) {
        2 -> "$candidate=="
        3 -> "$candidate="
        else -> candidate
      }
      val decodedBytes = Base64.decode(padded, Base64.DEFAULT)
      val decodedStr = String(decodedBytes, Charsets.UTF_8)
      if (decodedBytes.isNotEmpty() && decodedStr.none { it.code < 9 || (it.code in 14..31) }) {
        "Base64 -> $decodedStr"
      } else {
        "URL-Decode -> ${URLDecoder.decode(clean, "UTF-8")}"
      }
    } catch (_: Exception) {
      try {
        "URL-Decode -> ${URLDecoder.decode(clean, "UTF-8")}"
      } catch (_: Exception) {
        "Plain UTF-8 (${rawBytes.size} bytes)"
      }
    }

    return CodecTransformReport(
      originalText = clean,
      base64Encoded = b64,
      urlEncoded = urlEnc,
      hexPreview = hex.ifBlank { "00" },
      decodedAttempt = decodedAttempt
    )
  }

  fun auditJwtToken(rawToken: String): Result<JwtAuditReport> {
    val token = rawToken.trim().removePrefix("Bearer ").trim()
    val parts = token.split('.')
    if (parts.size < 2 || parts[0].isBlank() || parts[1].isBlank()) {
      return Result.failure(IllegalArgumentException("Enter a valid JWT token (header.payload.signature)"))
    }
    return try {
      val headerJson = JSONObject(decodeBase64Url(parts[0]))
      val payloadJson = JSONObject(decodeBase64Url(parts[1]))

      val alg = headerJson.optString("alg", "unknown")
      val typ = headerJson.optString("typ", "JWT")
      val sub = payloadJson.optString("sub").ifBlank { "(none)" }
      val iss = payloadJson.optString("iss").ifBlank { "(unspecified)" }
      val expEpochSec = payloadJson.optLong("exp", -1L)
      val nowSec = System.currentTimeMillis() / 1000L

      val warnings = mutableListOf<String>()
      if (alg.equals("none", ignoreCase = true)) {
        warnings.add("CRITICAL: Unsigned token (alg=none) allows trivial forgery")
      } else if (alg.startsWith("HS", ignoreCase = true)) {
        warnings.add("Symmetric HMAC ($alg): ensure high-entropy signing key")
      }
      if (parts.size < 3 || parts[2].isBlank()) {
        warnings.add("Missing JWS cryptographic signature segment")
      }

      val isExpired = expEpochSec > 0L && expEpochSec < nowSec
      val expLabel = if (expEpochSec > 0L) {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US).format(Date(expEpochSec * 1000L))
        if (isExpired) "$fmt (EXPIRED)" else "$fmt (ACTIVE)"
      } else {
        warnings.add("No 'exp' claim present — token never expires automatically")
        "No expiry claim"
      }

      if (isExpired) {
        warnings.add("Token has expired — reject on authentication boundaries")
      }

      val grade = when {
        alg.equals("none", ignoreCase = true) || parts.size < 3 || parts[2].isBlank() -> "F"
        isExpired || expEpochSec <= 0L -> "C"
        alg.startsWith("RS") || alg.startsWith("ES") || alg.startsWith("Ed") -> "A+"
        else -> "A"
      }

      Result.success(
        JwtAuditReport(
          algorithm = alg,
          tokenType = typ,
          subject = sub,
          issuer = iss,
          expiresAtLabel = expLabel,
          isExpired = isExpired,
          securityGrade = grade,
          warnings = if (warnings.isEmpty()) listOf("Signed JWT structure & expiry claim look healthy") else warnings,
          payloadPrettyJson = payloadJson.toString(2)
        )
      )
    } catch (e: Exception) {
      Result.failure(IllegalArgumentException("Unable to decode JWT payload: ${e.message ?: "Malformed Base64URL JSON"}"))
    }
  }

  fun classifyIpAddress(rawIp: String): Result<IpClassificationReport> {
    val clean = rawIp.trim()
    if (clean.isBlank()) {
      return Result.failure(IllegalArgumentException("Enter an IPv4 or IPv6 address"))
    }
    return try {
      val inet = InetAddress.getByName(clean)
      val normalized = inet.hostAddress?.substringBefore('%') ?: clean
      val bytes = inet.address
      val hexRep = bytes.joinToString(":") { "%02X".format(it) }

      val version = when (inet) {
        is Inet4Address -> "IPv4 (32-bit)"
        is Inet6Address -> "IPv6 (128-bit)"
        else -> "IP Address"
      }

      val isCgnat = bytes.size == 4 &&
        (bytes[0].toInt() and 0xFF) == 100 &&
        (bytes[1].toInt() and 0xFF) in 64..127

      val scope = when {
        inet.isLoopbackAddress -> "Loopback (Host-Local)"
        inet.isLinkLocalAddress -> "Link-Local (APIPA / Neighbour)"
        inet.isSiteLocalAddress -> "Private RFC1918 / Site-Local LAN"
        isCgnat -> "Carrier-Grade NAT (RFC 6598 100.64.0.0/10)"
        inet.isMulticastAddress -> "Multicast Group"
        inet.isAnyLocalAddress -> "Unspecified / Wildcard"
        else -> "Public Globally Routable"
      }

      val isPrivate = inet.isLoopbackAddress ||
        inet.isLinkLocalAddress ||
        inet.isSiteLocalAddress ||
        inet.isMulticastAddress ||
        isCgnat

      val rdns = try {
        val host = inet.canonicalHostName
        if (host == normalized) "No PTR record resolved locally" else host
      } catch (_: Exception) {
        "Unavailable offline"
      }

      Result.success(
        IpClassificationReport(
          inputIp = clean,
          normalizedIp = normalized,
          versionLabel = version,
          scopeLabel = scope,
          isPrivateOrReserved = isPrivate,
          reverseHostname = rdns,
          hexRepresentation = hexRep
        )
      )
    } catch (_: Exception) {
      Result.failure(IllegalArgumentException("Invalid IPv4/IPv6 format"))
    }
  }

  fun analyzeTyposquattingAndBrandRisk(rawDomain: String): TyposquatReport {
    val domain = rawDomain.trim()
      .lowercase()
      .removePrefix("https://")
      .removePrefix("http://")
      .substringBefore("/")
      .substringBefore(":")
      .trimEnd('.')

    val tld = domain.substringAfterLast('.', "")
    val sld = domain.substringBeforeLast('.', domain)
    val findings = mutableListOf<String>()
    var risk = 5

    if (domain.contains("xn--")) {
      risk += 45
      findings.add("IDN Punycode detected (possible homoglyph lookalike attack)")
    }
    if (tld in riskyTlds) {
      risk += 25
      findings.add("High-abuse TLD .$tld frequently observed in phishing campaigns")
    }
    if (domain.count { it == '-' } >= 2) {
      risk += 18
      findings.add("Multiple hyphens in hostname (common credential-lure pattern)")
    }
    if (domain.count { it == '.' } >= 3) {
      risk += 15
      findings.add("Deep subdomain nesting that may obscure true registrable domain")
    }

    val matchedBrand = highValueBrands.firstOrNull { brand ->
      sld.contains(brand) && domain != "$brand.com" && !domain.endsWith(".$brand.com")
    }
    if (matchedBrand != null) {
      risk += 40
      findings.add("References protected brand '$matchedBrand' outside official .$matchedBrand.com root")
    }

    val threatAction = ThreatBlocklist.evaluateDomain(
      rawDomain = domain,
      malwareShieldEnabled = true,
      phishingGuardEnabled = true,
      adTrackerBlockerEnabled = true,
      customBlockedDomains = emptySet()
    )
    if (threatAction != com.example.model.DnsAction.ALLOWED) {
      risk += 50
      findings.add("Matched TANMAY Threat Blocklist (${threatAction.name})")
    }

    if (findings.isEmpty()) {
      findings.add("No punycode, lookalike brand abuse, or risky TLD anomalies detected")
    }

    val baseLabel = sld.substringAfterLast('.').ifBlank { "example" }
    val permutations = buildList {
      if (baseLabel.length >= 3) {
        add("${baseLabel}-security.${tld.ifBlank { "com" }}")
        add("${baseLabel}login.${tld.ifBlank { "com" }}")
        add("${baseLabel.replace('o', '0').replace('l', '1')}.${tld.ifBlank { "com" }}")
        add("${baseLabel}verify.top")
      }
    }.distinct().take(4)

    val boundedRisk = risk.coerceIn(0, 100)
    val verdict = when {
      boundedRisk >= 60 -> "HIGH SPOOF RISK"
      boundedRisk >= 30 -> "SUSPICIOUS"
      else -> "LOW RISK"
    }

    return TyposquatReport(
      domain = domain.ifBlank { "(empty)" },
      tld = if (tld.isBlank()) "none" else ".$tld",
      riskScore = boundedRisk,
      verdict = verdict,
      findings = findings,
      defensivePermutations = permutations
    )
  }

  fun inspectMacAddress(rawMac: String): MacInspectorReport {
    val hexOnly = rawMac.trim().uppercase(Locale.US).replace(Regex("[^0-9A-F]"), "")
    if (hexOnly.length != 12) {
      return MacInspectorReport(
        normalizedMac = rawMac.trim(),
        vendorName = "Invalid EUI-48 MAC",
        addressScope = "Expected 12 hex digits (e.g. A4:83:E7:12:34:56)",
        transmissionType = "Invalid",
        isValid = false
      )
    }

    val pairs = hexOnly.chunked(2)
    val normalized = pairs.joinToString(":")
    val oui = pairs.take(3).joinToString(":")
    val firstByte = pairs[0].toInt(16)
    val isLocallyAdministered = (firstByte and 0x02) != 0
    val isMulticast = (firstByte and 0x01) != 0

    val vendor = when {
      isLocallyAdministered -> "Randomized / Locally Administered Private MAC"
      else -> knownMacVendors[oui] ?: "Registered IEEE OUI ($oui)"
    }

    return MacInspectorReport(
      normalizedMac = normalized,
      vendorName = vendor,
      addressScope = if (isLocallyAdministered) {
        "Locally Administered (Android Privacy Randomization)"
      } else {
        "Universally Administered (Burned-In Hardware OUI)"
      },
      transmissionType = if (isMulticast) "Multicast / Group" else "Unicast",
      isValid = true
    )
  }

  fun generateWireGuardKeyPair(): WireGuardKeyPairReport {
    val priv = ByteArray(32)
    secureRandom.nextBytes(priv)
    // RFC 7748 Curve25519 clamping
    priv[0] = (priv[0].toInt() and 248).toByte()
    priv[31] = ((priv[31].toInt() and 127) or 64).toByte()

    val pub = curve25519BasePointScalarMult(priv)
    val psk = ByteArray(32)
    secureRandom.nextBytes(psk)

    return WireGuardKeyPairReport(
      privateKeyBase64 = Base64.encodeToString(priv, Base64.NO_WRAP),
      publicKeyBase64 = Base64.encodeToString(pub, Base64.NO_WRAP),
      presharedKeyBase64 = Base64.encodeToString(psk, Base64.NO_WRAP),
      createdAtMs = System.currentTimeMillis()
    )
  }

  private fun decodeBase64Url(segment: String): String {
    val normalized = segment.replace('-', '+').replace('_', '/')
    val padded = when (normalized.length % 4) {
      2 -> "$normalized=="
      3 -> "$normalized="
      else -> normalized
    }
    return String(Base64.decode(padded, Base64.DEFAULT), Charsets.UTF_8)
  }

  // Pure-Kotlin RFC 7748 X25519 Montgomery ladder (no external crypto dependency required)
  private fun curve25519BasePointScalarMult(scalar: ByteArray): ByteArray {
    val p = java.math.BigInteger.ONE.shiftLeft(255).subtract(java.math.BigInteger.valueOf(19))
    val a24 = java.math.BigInteger.valueOf(121665)

    val kBytes = scalar.clone()
    kBytes[0] = (kBytes[0].toInt() and 248).toByte()
    kBytes[31] = ((kBytes[31].toInt() and 127) or 64).toByte()

    val u = java.math.BigInteger.valueOf(9)
    var x1 = u
    var x2 = java.math.BigInteger.ONE
    var z2 = java.math.BigInteger.ZERO
    var x3 = u
    var z3 = java.math.BigInteger.ONE
    var swap = 0

    for (t in 254 downTo 0) {
      val byteIndex = t / 8
      val bitIndex = t % 8
      val kT = (kBytes[byteIndex].toInt() ushr bitIndex) and 1
      swap = swap xor kT
      if (swap != 0) {
        val tx = x2; x2 = x3; x3 = tx
        val tz = z2; z2 = z3; z3 = tz
      }
      swap = kT

      val a = x2.add(z2).mod(p)
      val aa = a.multiply(a).mod(p)
      val b = x2.subtract(z2).mod(p)
      val bb = b.multiply(b).mod(p)
      val e = aa.subtract(bb).mod(p)
      val c = x3.add(z3).mod(p)
      val d = x3.subtract(z3).mod(p)
      val da = d.multiply(a).mod(p)
      val cb = c.multiply(b).mod(p)

      x3 = da.add(cb).mod(p).let { it.multiply(it).mod(p) }
      z3 = x1.multiply(da.subtract(cb).mod(p).let { it.multiply(it).mod(p) }).mod(p)
      x2 = aa.multiply(bb).mod(p)
      z2 = e.multiply(aa.add(a24.multiply(e)).mod(p)).mod(p)
    }

    if (swap != 0) {
      x2 = x3
      z2 = z3
    }

    val result = x2.multiply(z2.modInverse(p)).mod(p)
    val bigBytes = result.toByteArray()
    val out = ByteArray(32)
    // Convert big-endian BigInteger to 32-byte little-endian RFC 7748 output
    for (i in 0 until 32) {
      val srcIdx = bigBytes.size - 1 - i
      out[i] = if (srcIdx >= 0) bigBytes[srcIdx] else 0
    }
    return out
  }
}
