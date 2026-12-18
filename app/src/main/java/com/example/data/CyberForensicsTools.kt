package com.example.data

import android.util.Base64
import com.example.model.DnsLogEntry
import java.io.ByteArrayInputStream
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class TotpCodeReport(
  val issuer: String,
  val accountLabel: String,
  val algorithm: String,
  val digits: Int,
  val periodSeconds: Int,
  val code: String,
  val secondsRemaining: Int,
  val keyBitStrength: Int
)

data class CspAuditReport(
  val score: Int,
  val grade: String,
  val directiveCount: Int,
  val warnings: List<String>,
  val strengths: List<String>,
  val recommendedPolicy: String
)

data class PemCertReport(
  val subjectDn: String,
  val issuerDn: String,
  val serialHex: String,
  val sigAlgName: String,
  val validFrom: String,
  val validUntil: String,
  val isCurrentlyValid: Boolean,
  val sha256Fingerprint: String,
  val sha1Fingerprint: String,
  val hpkpPinSha256: String
)

object CyberForensicsTools {

  fun generateTotpReport(
    rawSecretOrUri: String,
    epochSeconds: Long = System.currentTimeMillis() / 1000L
  ): Result<TotpCodeReport> {
    val trimmed = rawSecretOrUri.trim()
    if (trimmed.isBlank()) {
      return Result.failure(IllegalArgumentException("Enter a Base32 secret or otpauth://totp/... URI"))
    }

    var issuer = "TANMAY Vault"
    var account = "Account"
    var algorithm = "SHA1"
    var digits = 6
    var period = 30
    var base32Secret = trimmed

    if (trimmed.startsWith("otpauth://", ignoreCase = true)) {
      val uri = runCatching { java.net.URI(trimmed) }.getOrNull()
        ?: return Result.failure(IllegalArgumentException("Malformed otpauth:// URI"))
      val rawLabel = uri.path?.trimStart('/')?.takeIf { it.isNotBlank() } ?: "Account"
      if (rawLabel.contains(':')) {
        issuer = rawLabel.substringBefore(':').trim().ifBlank { issuer }
        account = rawLabel.substringAfter(':').trim().ifBlank { account }
      } else {
        account = rawLabel
      }
      val params = parseQueryParams(uri.rawQuery.orEmpty())
      base32Secret = params["secret"]?.trim().orEmpty()
      params["issuer"]?.takeIf { it.isNotBlank() }?.let { issuer = it }
      params["algorithm"]?.uppercase(Locale.US)?.takeIf {
        it == "SHA1" || it == "SHA256" || it == "SHA512"
      }?.let { algorithm = it }
      params["digits"]?.toIntOrNull()?.takeIf { it in listOf(6, 7, 8) }?.let { digits = it }
      params["period"]?.toIntOrNull()?.takeIf { it in 10..120 }?.let { period = it }
    }

    val keyBytes = decodeBase32(base32Secret)
      ?: return Result.failure(IllegalArgumentException("Invalid Base32 secret (use A-Z and 2-7)"))
    if (keyBytes.size < 10) {
      return Result.failure(IllegalArgumentException("Secret too short (minimum 80 bits / 16 Base32 chars)"))
    }

    val counter = (epochSeconds / period).coerceAtLeast(0L)
    val challenge = ByteArray(8)
    var value = counter
    for (i in 7 downTo 0) {
      challenge[i] = (value and 0xFFL).toByte()
      value = value ushr 8
    }

    val jcaAlg = when (algorithm) {
      "SHA256" -> "HmacSHA256"
      "SHA512" -> "HmacSHA512"
      else -> "HmacSHA1"
    }

    val mac = Mac.getInstance(jcaAlg)
    mac.init(SecretKeySpec(keyBytes, jcaAlg))
    val hmac = mac.doFinal(challenge)
    val offset = hmac.last().toInt() and 0x0F
    val binary = ((hmac[offset].toInt() and 0x7F) shl 24) or
      ((hmac[offset + 1].toInt() and 0xFF) shl 16) or
      ((hmac[offset + 2].toInt() and 0xFF) shl 8) or
      (hmac[offset + 3].toInt() and 0xFF)

    val modulus = Math.pow(10.0, digits.toDouble()).toInt()
    val otp = (binary % modulus).toString().padStart(digits, '0')
    val remaining = period - (epochSeconds % period).toInt()

    return Result.success(
      TotpCodeReport(
        issuer = issuer,
        accountLabel = account,
        algorithm = algorithm,
        digits = digits,
        periodSeconds = period,
        code = otp,
        secondsRemaining = remaining,
        keyBitStrength = keyBytes.size * 8
      )
    )
  }

  fun analyzeCspPolicy(rawCsp: String): CspAuditReport {
    val clean = rawCsp.trim()
    if (clean.isBlank()) {
      return CspAuditReport(
        score = 0,
        grade = "F",
        directiveCount = 0,
        warnings = listOf("Empty Content-Security-Policy exposes pages to XSS & script injection"),
        strengths = emptyList(),
        recommendedPolicy = STRICT_CSP_TEMPLATE
      )
    }

    val directives = clean.split(';')
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .associate { entry ->
        val parts = entry.split(Regex("\\s+")).filter { it.isNotBlank() }
        parts.first().lowercase(Locale.US) to parts.drop(1).map { it.lowercase(Locale.US) }
      }

    var score = 100
    val warnings = mutableListOf<String>()
    val strengths = mutableListOf<String>()

    val defaultSrc = directives["default-src"]
    val scriptSrc = directives["script-src"] ?: defaultSrc
    val objectSrc = directives["object-src"]
    val frameAncestors = directives["frame-ancestors"]

    if (defaultSrc == null) {
      score -= 20
      warnings.add("Missing default-src fallback directive")
    } else if (defaultSrc.contains("'self'") || defaultSrc.contains("'none'")) {
      strengths.add("Restrictive default-src (${defaultSrc.joinToString(" ")})")
    }

    if (scriptSrc == null) {
      score -= 20
      warnings.add("No script-src or default-src governing JavaScript execution")
    } else {
      if (scriptSrc.contains("'unsafe-inline'")) {
        score -= 25
        warnings.add("script-src permits 'unsafe-inline' (high XSS risk)")
      }
      if (scriptSrc.contains("'unsafe-eval'")) {
        score -= 20
        warnings.add("script-src permits 'unsafe-eval' (arbitrary string-to-code execution)")
      }
      if (scriptSrc.contains("*")) {
        score -= 25
        warnings.add("Wildcard '*' in script-src trusts every origin on the internet")
      }
    }

    if (directives.values.flatten().any { it.startsWith("http:") }) {
      score -= 15
      warnings.add("Plaintext http: source allowed (vulnerable to MITM injection)")
    }

    if (objectSrc == null || (!objectSrc.contains("'none'") && objectSrc.contains("*"))) {
      score -= 10
      warnings.add("Add object-src 'none' to block legacy Flash/plugin vectors")
    } else if (objectSrc.contains("'none'")) {
      strengths.add("Legacy plugins disabled via object-src 'none'")
    }

    if (frameAncestors == null) {
      score -= 10
      warnings.add("Missing frame-ancestors directive (clickjacking defense)")
    } else {
      strengths.add("Clickjacking defense active via frame-ancestors")
    }

    if (directives.containsKey("upgrade-insecure-requests")) {
      strengths.add("Automatically upgrades insecure subresource requests to HTTPS")
    }

    val bounded = score.coerceIn(0, 100)
    val grade = when {
      bounded >= 95 -> "A+"
      bounded >= 85 -> "A"
      bounded >= 70 -> "B"
      bounded >= 50 -> "C"
      bounded >= 30 -> "D"
      else -> "F"
    }

    if (warnings.isEmpty()) {
      warnings.add("Zero critical CSP weaknesses found")
    }

    return CspAuditReport(
      score = bounded,
      grade = grade,
      directiveCount = directives.size,
      warnings = warnings,
      strengths = strengths,
      recommendedPolicy = STRICT_CSP_TEMPLATE
    )
  }

  fun inspectPemCertificate(rawPem: String): Result<PemCertReport> {
    val clean = rawPem.trim()
    if (clean.isBlank()) {
      return Result.failure(IllegalArgumentException("Paste an X.509 certificate in PEM format"))
    }
    return try {
      val b64Body = clean
        .replace("-----BEGIN CERTIFICATE-----", "")
        .replace("-----END CERTIFICATE-----", "")
        .replace(Regex("\\s+"), "")
      if (b64Body.isBlank()) {
        return Result.failure(IllegalArgumentException("Missing base64 certificate payload"))
      }
      val der = Base64.decode(b64Body, Base64.DEFAULT)
      val factory = CertificateFactory.getInstance("X.509")
      val cert = factory.generateCertificate(ByteArrayInputStream(der)) as X509Certificate

      val sha256 = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
        .joinToString(":") { "%02X".format(it) }
      val sha1 = MessageDigest.getInstance("SHA-1").digest(cert.encoded)
        .joinToString(":") { "%02X".format(it) }
      val spkiPinBytes = MessageDigest.getInstance("SHA-256").digest(cert.publicKey.encoded)
      val pinSha256 = Base64.encodeToString(spkiPinBytes, Base64.NO_WRAP)

      val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US)
      val now = Date()
      val isValidNow = !now.before(cert.notBefore) && !now.after(cert.notAfter)

      Result.success(
        PemCertReport(
          subjectDn = cert.subjectX500Principal.name,
          issuerDn = cert.issuerX500Principal.name,
          serialHex = cert.serialNumber.toString(16).uppercase(Locale.US),
          sigAlgName = cert.sigAlgName,
          validFrom = fmt.format(cert.notBefore),
          validUntil = fmt.format(cert.notAfter),
          isCurrentlyValid = isValidNow,
          sha256Fingerprint = sha256,
          sha1Fingerprint = sha1,
          hpkpPinSha256 = "pin-sha256=\"$pinSha256\""
        )
      )
    } catch (e: Exception) {
      Result.failure(IllegalArgumentException("Invalid X.509 PEM certificate: ${e.message ?: "parse error"}"))
    }
  }

  fun exportDnsLogsToCsv(logs: List<DnsLogEntry>): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
    val sb = StringBuilder()
    sb.appendLine("id,timestamp_utc,domain,action,resolver_ip")
    logs.forEach { entry ->
      val ts = fmt.format(Date(entry.timestampMs))
      val safeDomain = entry.domain.replace("\"", "\"\"")
      val safeResolver = entry.resolverIp.replace("\"", "\"\"")
      sb.appendLine("${entry.id},\"$ts\",\"$safeDomain\",${entry.action.name},\"$safeResolver\"")
    }
    return sb.toString().trimEnd()
  }

  internal fun decodeBase32(input: String): ByteArray? {
    val cleaned = input.uppercase(Locale.US)
      .replace("=", "")
      .replace(Regex("\\s+"), "")
    if (cleaned.isEmpty()) return null

    val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    var buffer = 0
    var bitsLeft = 0
    val out = ArrayList<Byte>((cleaned.length * 5) / 8 + 1)
    for (ch in cleaned) {
      val idx = alphabet.indexOf(ch)
      if (idx < 0) return null
      buffer = (buffer shl 5) or idx
      bitsLeft += 5
      if (bitsLeft >= 8) {
        out.add(((buffer ushr (bitsLeft - 8)) and 0xFF).toByte())
        bitsLeft -= 8
      }
    }
    return out.toByteArray()
  }

  private fun parseQueryParams(query: String): Map<String, String> {
    if (query.isBlank()) return emptyMap()
    return query.split('&')
      .mapNotNull { part ->
        val idx = part.indexOf('=')
        if (idx <= 0) null
        else {
          val k = runCatching { java.net.URLDecoder.decode(part.substring(0, idx), "UTF-8") }
            .getOrDefault(part.substring(0, idx))
          val v = runCatching { java.net.URLDecoder.decode(part.substring(idx + 1), "UTF-8") }
            .getOrDefault(part.substring(idx + 1))
          k.lowercase(Locale.US) to v
        }
      }
      .toMap()
  }

  private const val STRICT_CSP_TEMPLATE =
    "default-src 'self'; script-src 'self' 'strict-dynamic'; object-src 'none'; frame-ancestors 'none'; base-uri 'self'; upgrade-insecure-requests"
}
