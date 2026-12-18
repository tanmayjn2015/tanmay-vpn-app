package com.example.auth

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest

data class DeviceHardwareInfo(
  val fingerprintHash: String,
  val shortSignature: String,
  val deviceLabel: String,
  val manufacturer: String,
  val model: String,
  val osVersion: String,
  val sdkInt: Int,
  val securityPatch: String,
  val hardwareBoard: String,
  val buildDisplay: String,
  val totalRamMb: Long,
  val isDebuggable: Boolean
)

/**
 * Hardware + ANDROID_ID cryptographic device binding and salted PBKDF2 Admin PIN protection.
 * Uses Android's privacy-safe Settings.Secure.ANDROID_ID combined with immutable Build properties
 * so Admin Panel access locks exclusively to a single physical device without requesting IMEI.
 */
object DeviceAdminSecurity {

  const val AUTHORIZED_ADMIN_EMAIL = "tanmayjn2015@gmail.com"
  private val PIN_REGEX = Regex("^\\d{4,8}$")

  fun isAuthorizedAdminEmail(email: String?, isFirebaseSignedIn: Boolean): Boolean {
    if (!isFirebaseSignedIn) return false
    val normalized = email?.trim()?.lowercase(java.util.Locale.US).orEmpty()
    return normalized == AUTHORIZED_ADMIN_EMAIL
  }

  fun inspectCurrentDevice(context: Context): DeviceHardwareInfo {
    val appContext = context.applicationContext ?: context
    val androidId = runCatching {
      Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
    }.getOrNull().orEmpty().ifBlank { "local-device-id" }

    val manufacturer = Build.MANUFACTURER.orEmpty().trim().ifBlank { "Android" }
    val model = Build.MODEL.orEmpty().trim().ifBlank { "Device" }
    val device = Build.DEVICE.orEmpty().trim()
    val board = Build.BOARD.orEmpty().trim()
    val hardware = Build.HARDWARE.orEmpty().trim()
    val brand = Build.BRAND.orEmpty().trim()
    val display = Build.DISPLAY.orEmpty().trim().ifBlank { Build.ID.orEmpty().trim() }
    val osVersion = Build.VERSION.RELEASE.orEmpty().trim().ifBlank { Build.VERSION.SDK_INT.toString() }
    val patch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      Build.VERSION.SECURITY_PATCH.orEmpty().ifBlank { "Unknown" }
    } else {
      "Legacy"
    }

    val rawComposite = listOf(
      androidId,
      manufacturer,
      model,
      device,
      board,
      hardware,
      brand,
      Build.FINGERPRINT.orEmpty()
    ).joinToString(separator = "|")

    val digestHex = sha256Hex(rawComposite)
    val shortSig = digestHex.take(12).uppercase().chunked(4).joinToString("-")
    val totalRamMb = readTotalRamMb(appContext)
    val isDebuggable = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    val cleanBoard = listOf(hardware, board).filter { it.isNotBlank() && !it.equals("unknown", true) }
      .distinct()
      .joinToString(" / ")
      .ifBlank { Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64" }

    val friendlyModel = when {
      model.equals("PD1911F", ignoreCase = true) ||
        display.contains("PD1911F", ignoreCase = true) -> "vivo Z1Pro (PD1911F)"
      model.startsWith(manufacturer, ignoreCase = true) -> model
      else -> "$manufacturer $model"
    }
    val label = "$friendlyModel • Android $osVersion"

    return DeviceHardwareInfo(
      fingerprintHash = digestHex,
      shortSignature = shortSig,
      deviceLabel = label,
      manufacturer = manufacturer,
      model = model,
      osVersion = osVersion,
      sdkInt = Build.VERSION.SDK_INT,
      securityPatch = patch,
      hardwareBoard = cleanBoard,
      buildDisplay = display,
      totalRamMb = totalRamMb,
      isDebuggable = isDebuggable
    )
  }

  fun validateAdminPin(pin: String): String? {
    val clean = pin.trim()
    return when {
      !PIN_REGEX.matches(clean) -> "Admin PIN must be 4 to 8 digits."
      clean.toSet().size == 1 -> "Choose a PIN that does not repeat a single digit."
      clean in setOf("1234", "12345", "123456", "0123", "9876", "987654") ->
        "Choose a non-sequential Admin PIN."
      else -> null
    }
  }

  fun hashAdminPin(pin: String): Pair<String, String> {
    val salt = AuthCrypto.generateSaltHex()
    val hash = AuthCrypto.hashPassword(pin.trim(), salt)
    return salt to hash
  }

  fun verifyAdminPin(attempt: String, saltHex: String, expectedHashHex: String): Boolean {
    val clean = attempt.trim()
    if (!PIN_REGEX.matches(clean)) return false
    return AuthCrypto.verifyPassword(clean, saltHex, expectedHashHex)
  }

  fun isDeviceAuthorized(currentDeviceHash: String, boundDeviceHash: String): Boolean {
    if (currentDeviceHash.isBlank() || boundDeviceHash.isBlank()) return false
    val a = currentDeviceHash.lowercase().toByteArray(Charsets.UTF_8)
    val b = boundDeviceHash.lowercase().toByteArray(Charsets.UTF_8)
    return a.size == b.size && MessageDigest.isEqual(a, b)
  }

  private fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  private fun readTotalRamMb(context: Context): Long {
    return runCatching {
      val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0L
      val info = ActivityManager.MemoryInfo()
      am.getMemoryInfo(info)
      (info.totalMem / (1024L * 1024L)).coerceAtLeast(0L)
    }.getOrDefault(0L)
  }
}
