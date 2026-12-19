package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.DeviceAdminSecurity
import com.example.auth.DeviceHardwareInfo
import com.example.model.AdminAuditEvent
import com.example.model.DnsAction
import com.example.model.NetworkSecurityAudit
import com.example.model.VpnConnectionState
import com.example.model.VpnServerNode
import com.example.model.VpnSettingsState
import com.example.model.VpnTelemetry
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.LocalVpnColors
import com.example.vpn.ThreatBlocklist
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPanelScreen(
  settings: VpnSettingsState,
  connectionState: VpnConnectionState,
  telemetry: VpnTelemetry,
  networkAudit: NetworkSecurityAudit,
  totalServerCount: Int,
  customRelays: List<VpnServerNode>,
  deviceInfo: DeviceHardwareInfo,
  isAdminUnlocked: Boolean,
  adminAuthError: String?,
  adminAuditLog: List<AdminAuditEvent>,
  wireGuardConfigTemplate: String,
  onRegisterAdminOnThisDevice: (String) -> Boolean,
  onVerifyPin: (String) -> Boolean,
  onLockAdmin: () -> Unit,
  onUpdateAdminPin: (currentPin: String, newPin: String) -> Boolean,
  onSetAdminOnlyThisDevice: (Boolean) -> Unit,
  onRebindDevice: () -> Unit,
  onSetAdminNoticeBanner: (String) -> Unit,
  onSetMaintenanceLockdown: (Boolean) -> Unit,
  onAddCustomRelay: (country: String, city: String, host: String, isDoubleHop: Boolean) -> Boolean,
  onRemoveCustomRelay: (String) -> Unit,
  onEnableEnterpriseLockdown: () -> Unit,
  onInstallAllStarterPacks: () -> Unit,
  onImportBulkDomains: (String) -> Int,
  onSimulateThreatProbe: (String, DnsAction) -> Unit,
  onForceDisconnectVpn: () -> Unit,
  onClearAllBypasses: () -> Unit,
  onClearDnsLogs: () -> Unit,
  onShareDiagnosticReport: () -> Unit,
  onResetAllSettings: () -> Unit,
  modifier: Modifier = Modifier,
  signedInEmail: String = "",
  isFirebaseGoogleSignedIn: Boolean = false,
  isAdminEmailAuthorized: Boolean = DeviceAdminSecurity.isAuthorizedAdminEmail(
    signedInEmail,
    isFirebaseGoogleSignedIn
  ),
  adminPolicyJsonBackup: String = "",
  onSwitchGoogleAccount: () -> Unit = {}
) {
  val vpnColors = LocalVpnColors.current
  val clipboardManager = LocalClipboardManager.current

  val isDeviceAuthorized = remember(
    settings.adminRegistered,
    settings.adminOnlyThisDevice,
    settings.boundAdminDeviceHash,
    deviceInfo.fingerprintHash
  ) {
    if (!settings.adminRegistered || !settings.adminOnlyThisDevice || settings.boundAdminDeviceHash.isBlank()) {
      true
    } else {
      DeviceAdminSecurity.isDeviceAuthorized(deviceInfo.fingerprintHash, settings.boundAdminDeviceHash)
    }
  }

  val canShowUnlockedControls = isAdminEmailAuthorized &&
    settings.adminRegistered &&
    isDeviceAuthorized &&
    isAdminUnlocked

  var setupPinInput by remember { mutableStateOf("") }
  var setupConfirmPinInput by remember { mutableStateOf("") }
  var localSetupError by remember { mutableStateOf<String?>(null) }

  var pinAttemptInput by remember { mutableStateOf("") }
  var currentPinChangeInput by remember { mutableStateOf("") }
  var newPinChangeInput by remember { mutableStateOf("") }

  var bannerDraft by remember(settings.adminNoticeBanner) { mutableStateOf(settings.adminNoticeBanner) }
  var relayCountryInput by remember { mutableStateOf("") }
  var relayCityInput by remember { mutableStateOf("") }
  var relayHostInput by remember { mutableStateOf("") }
  var relayDoubleHop by remember { mutableStateOf(true) }
  var bulkDomainsInput by remember { mutableStateOf("") }
  var probeDomainInput by remember { mutableStateOf("trojan-loader.invalid") }
  var copiedWgNotice by remember { mutableStateOf(false) }
  var copiedJsonNotice by remember { mutableStateOf(false) }

  val statusLabel = when {
    !isAdminEmailAuthorized -> "ADMIN EMAIL REQUIRED"
    !isDeviceAuthorized -> "DEVICE BLOCKED"
    !settings.adminRegistered -> "SETUP REQUIRED"
    !isAdminUnlocked -> "LOGIN REQUIRED"
    else -> "ADMIN VERIFIED"
  }
  val statusAccent = when {
    !isAdminEmailAuthorized || !isDeviceAuthorized -> vpnColors.dangerCrimson
    !settings.adminRegistered || !isAdminUnlocked -> vpnColors.warningAmber
    else -> vpnColors.protectedGreen
  }
  val statusContainer = when {
    !isAdminEmailAuthorized || !isDeviceAuthorized -> vpnColors.dangerCrimsonContainer
    !settings.adminRegistered || !isAdminUnlocked -> vpnColors.warningAmberContainer
    else -> vpnColors.protectedGreenContainer
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 680.dp)
        .fillMaxSize()
        .testTag("admin_panel_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Admin Hero Header & Hardware Device Binding Identity
      item {
        NeonGlassCard(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          glowAccent = vpnColors.telemetryCyan,
          secondaryAccent = vpnColors.accentMagenta
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Rounded.AdminPanelSettings,
                contentDescription = "Admin Control Center",
                tint = vpnColors.telemetryCyan,
                modifier = Modifier.size(28.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "TANMAY Admin Control",
                  style = MaterialTheme.typography.headlineSmall,
                  color = MaterialTheme.colorScheme.onBackground,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "This-Device-Only Cryptographic Guard • 100% Free",
                  style = MaterialTheme.typography.labelMedium,
                  color = vpnColors.protectedGreen,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            StatusPillBadge(
              text = statusLabel,
              accentColor = statusAccent,
              containerColor = statusContainer
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_device_identity_strip"),
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              border = BorderStroke(
                1.dp,
                if (isDeviceAuthorized) vpnColors.telemetryCyan.copy(alpha = 0.45f)
                else vpnColors.dangerCrimson.copy(alpha = 0.6f)
              )
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Rounded.PhoneAndroid,
                  contentDescription = "Current device hardware signature",
                  tint = if (isDeviceAuthorized) vpnColors.telemetryCyan else vpnColors.dangerCrimson,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "This Device: ${deviceInfo.deviceLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  val ramLabel = if (deviceInfo.totalRamMb > 0) {
                    " • ${String.format(Locale.US, "%.1f", deviceInfo.totalRamMb / 1024f)} GB RAM"
                  } else ""
                  Text(
                    text = "Sig ${deviceInfo.shortSignature} • HW ${deviceInfo.hardwareBoard}$ramLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "Google Auth: ${if (isFirebaseGoogleSignedIn && signedInEmail.isNotBlank()) signedInEmail else "Not Signed In"} • ${if (isAdminEmailAuthorized) "Owner Verified ✓" else "Requires ${DeviceAdminSecurity.AUTHORIZED_ADMIN_EMAIL}"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isAdminEmailAuthorized) vpnColors.protectedGreen else vpnColors.warningAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("admin_google_email_status")
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              AdminMetricBox(
                label = "TOTAL RELAYS",
                value = "$totalServerCount",
                accent = vpnColors.telemetryCyan
              )
              AdminMetricBox(
                label = "THREAT RULES",
                value = "${ThreatBlocklist.totalBuiltInRuleCount() + settings.customBlockedDomains.size}",
                accent = vpnColors.protectedGreen
              )
              AdminMetricBox(
                label = "BLOCKED",
                value = "${telemetry.threatsBlockedCount}",
                accent = vpnColors.dangerCrimson
              )
              AdminMetricBox(
                label = "SCORE",
                value = "${networkAudit.securityScore}%",
                accent = vpnColors.warningAmber
              )
            }
          }
        }
      }

      if (!isAdminEmailAuthorized) {
        // STATE 0: Strict Firebase Google Account Gate (tanmayjn2015@gmail.com only)
        item {
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_unauthorized_email_card"),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, vpnColors.dangerCrimson.copy(alpha = 0.75f))
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.GppBad,
                  contentDescription = "Google Admin verification required",
                  tint = vpnColors.dangerCrimson,
                  modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "Google Admin Verification Required",
                  style = MaterialTheme.typography.titleMedium,
                  color = vpnColors.dangerCrimson
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Only the verified Firebase Google account ${DeviceAdminSecurity.AUTHORIZED_ADMIN_EMAIL} on the owner device is allowed to open TANMAY Admin Control.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
              )
              Spacer(modifier = Modifier.height(10.dp))
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = vpnColors.dangerCrimsonContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, vpnColors.dangerCrimson.copy(alpha = 0.4f))
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(
                    text = "Authorized Admin Email: ${DeviceAdminSecurity.AUTHORIZED_ADMIN_EMAIL}",
                    style = MaterialTheme.typography.labelMedium,
                    color = vpnColors.protectedGreen
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = if (isFirebaseGoogleSignedIn && signedInEmail.isNotBlank()) {
                      "Current Signed-In Google Account: $signedInEmail"
                    } else {
                      "Current Status: Firebase Google Sign-In is unavailable in standalone local builds (add google-services.json)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = vpnColors.dangerCrimson
                  )
                }
              }
              if (isFirebaseGoogleSignedIn) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                  onClick = onSwitchGoogleAccount,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_switch_google_account_btn")
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Switch Google Account & Sign Out")
                }
              }
            }
          }
        }
      } else if (!isDeviceAuthorized) {
        // STATE A: Foreign / Unauthorized Device Block Screen
        item {
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_unauthorized_device_card"),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, vpnColors.dangerCrimson.copy(alpha = 0.75f))
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.GppBad,
                  contentDescription = "Access denied on this device",
                  tint = vpnColors.dangerCrimson,
                  modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "Unauthorized Device • Admin Locked",
                  style = MaterialTheme.typography.titleMedium,
                  color = vpnColors.dangerCrimson
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Only the bound owner device is allowed to log into TANMAY Admin Control. This hardware signature does not match.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
              )
              Spacer(modifier = Modifier.height(10.dp))
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = vpnColors.dangerCrimsonContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, vpnColors.dangerCrimson.copy(alpha = 0.4f))
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(
                    text = "Authorized Owner Device: ${settings.boundAdminDeviceLabel.ifBlank { "Registered Primary Phone" }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = vpnColors.protectedGreen
                  )
                  Text(
                    text = "Authorized Signature: ${settings.boundAdminShortSig.ifBlank { "Protected" }}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = "Current Device: ${deviceInfo.deviceLabel} [${deviceInfo.shortSignature}]",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = vpnColors.dangerCrimson
                  )
                }
              }
            }
          }
        }
      } else if (!settings.adminRegistered) {
        // STATE B: First-Time Admin Claim & Single-Device Enrollment
        item {
          NeonGlassCard(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_first_run_setup_card"),
            shape = MaterialTheme.shapes.medium,
            glowAccent = vpnColors.protectedGreen,
            secondaryAccent = vpnColors.telemetryCyan
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.VerifiedUser,
                  contentDescription = "First-time admin device lock setup",
                  tint = vpnColors.protectedGreen,
                  modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Admin Setup • Bind This Device Only",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Create your secret 4-8 digit Admin Login PIN. Admin access will lock cryptographically to this physical device (${deviceInfo.deviceLabel}).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.height(12.dp))
              OutlinedTextField(
                value = setupPinInput,
                onValueChange = {
                  setupPinInput = it.filter { ch -> ch.isDigit() }.take(8)
                  localSetupError = null
                },
                placeholder = { Text("Create 4-8 digit Admin PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_setup_pin_input"),
                shape = MaterialTheme.shapes.small
              )
              Spacer(modifier = Modifier.height(8.dp))
              OutlinedTextField(
                value = setupConfirmPinInput,
                onValueChange = {
                  setupConfirmPinInput = it.filter { ch -> ch.isDigit() }.take(8)
                  localSetupError = null
                },
                placeholder = { Text("Confirm Admin PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_setup_confirm_pin_input"),
                shape = MaterialTheme.shapes.small
              )

              val displayedSetupError = localSetupError ?: adminAuthError
              if (!displayedSetupError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = displayedSetupError,
                  style = MaterialTheme.typography.labelMedium,
                  color = vpnColors.dangerCrimson,
                  modifier = Modifier.testTag("admin_auth_error_text")
                )
              }

              Spacer(modifier = Modifier.height(12.dp))
              NeonGradientButton(
                onClick = {
                  if (setupPinInput != setupConfirmPinInput) {
                    localSetupError = "Admin PIN confirmation does not match."
                  } else if (onRegisterAdminOnThisDevice(setupPinInput)) {
                    setupPinInput = ""
                    setupConfirmPinInput = ""
                    localSetupError = null
                  }
                },
                gradientColors = listOf(vpnColors.protectedGreen, vpnColors.telemetryCyan),
                glowColor = vpnColors.protectedGreen,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_claim_device_btn")
              ) {
                Icon(
                  imageVector = Icons.Rounded.Lock,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Register Admin & Lock to This Device",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onPrimary
                )
              }
            }
          }
        }
      } else if (!canShowUnlockedControls) {
        // STATE C: Admin Login Required (Bound Device Verified)
        item {
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_login_card"),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, vpnColors.warningAmber.copy(alpha = 0.65f))
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.VerifiedUser,
                  contentDescription = "Bound device verified",
                  tint = vpnColors.protectedGreen,
                  modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Admin Login • Authorized Device Verified",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = if (settings.adminOnlyThisDevice) {
                  "Bound strictly to ${settings.boundAdminDeviceLabel.ifBlank { deviceInfo.deviceLabel }} [${settings.boundAdminShortSig.ifBlank { deviceInfo.shortSignature }}]."
                } else {
                  "Enter your Admin PIN to unlock fleet provisioning and firewall policy controls."
                },
                style = MaterialTheme.typography.bodySmall,
                color = vpnColors.protectedGreen
              )
              Spacer(modifier = Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
              ) {
                OutlinedTextField(
                  value = pinAttemptInput,
                  onValueChange = { pinAttemptInput = it.filter { ch -> ch.isDigit() }.take(8) },
                  placeholder = { Text("Enter Admin PIN") },
                  visualTransformation = PasswordVisualTransformation(),
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                  singleLine = true,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("admin_unlock_pin_input"),
                  shape = MaterialTheme.shapes.small
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                  onClick = {
                    if (onVerifyPin(pinAttemptInput)) {
                      pinAttemptInput = ""
                    }
                  },
                  modifier = Modifier.testTag("admin_unlock_button")
                ) {
                  Icon(imageVector = Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Login")
                }
              }
              if (!adminAuthError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = adminAuthError,
                  style = MaterialTheme.typography.labelMedium,
                  color = vpnColors.dangerCrimson,
                  modifier = Modifier.testTag("admin_auth_error_text")
                )
              }
            }
          }
        }
      } else {
        // STATE D: Unlocked Admin Console (Authenticated on Authorized Device)

        // 0. Session Lock & Single-Device Guard Controls
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, vpnColors.protectedGreen.copy(alpha = 0.55f))
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                  Icon(
                    imageVector = Icons.Rounded.Key,
                    contentDescription = "Admin device binding",
                    tint = vpnColors.protectedGreen,
                    modifier = Modifier.size(20.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Admin Session & Device Lock",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                }
                OutlinedButton(
                  onClick = onLockAdmin,
                  modifier = Modifier.testTag("lock_admin_now_btn")
                ) {
                  Icon(imageVector = Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Lock")
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Only This Device Can Open Admin Panel",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                  Text(
                    text = "Bound to ${settings.boundAdminDeviceLabel.ifBlank { deviceInfo.deviceLabel }} [${settings.boundAdminShortSig.ifBlank { deviceInfo.shortSignature }}]",
                    style = MaterialTheme.typography.bodySmall,
                    color = vpnColors.telemetryCyan
                  )
                }
                Switch(
                  checked = settings.adminOnlyThisDevice,
                  onCheckedChange = onSetAdminOnlyThisDevice,
                  modifier = Modifier.testTag("switch_admin_device_lock")
                )
              }

              Spacer(modifier = Modifier.height(8.dp))
              OutlinedButton(
                onClick = onRebindDevice,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_rebind_device_btn")
              ) {
                Text("Refresh Cryptographic Lock on This Device")
              }

              Spacer(modifier = Modifier.height(12.dp))
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
              Spacer(modifier = Modifier.height(10.dp))

              Text(
                text = "Rotate Admin Login PIN",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground
              )
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                OutlinedTextField(
                  value = currentPinChangeInput,
                  onValueChange = { currentPinChangeInput = it.filter { ch -> ch.isDigit() }.take(8) },
                  placeholder = { Text("Current PIN") },
                  visualTransformation = PasswordVisualTransformation(),
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                  singleLine = true,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("admin_current_pin_input"),
                  shape = MaterialTheme.shapes.small
                )
                OutlinedTextField(
                  value = newPinChangeInput,
                  onValueChange = { newPinChangeInput = it.filter { ch -> ch.isDigit() }.take(8) },
                  placeholder = { Text("New 4-8 PIN") },
                  visualTransformation = PasswordVisualTransformation(),
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                  singleLine = true,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("admin_new_pin_input"),
                  shape = MaterialTheme.shapes.small
                )
                OutlinedButton(
                  onClick = {
                    if (onUpdateAdminPin(currentPinChangeInput, newPinChangeInput)) {
                      currentPinChangeInput = ""
                      newPinChangeInput = ""
                    }
                  },
                  enabled = currentPinChangeInput.length >= 4 && newPinChangeInput.length >= 4,
                  modifier = Modifier.testTag("save_admin_pin_btn")
                ) {
                  Text("Update")
                }
              }
            }
          }
        }

        // 1. Broadcast Banner & Maintenance Controls
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.Campaign,
                  contentDescription = null,
                  tint = vpnColors.telemetryCyan,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Admin Broadcast & Maintenance Policy",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              OutlinedTextField(
                value = bannerDraft,
                onValueChange = { bannerDraft = it },
                placeholder = { Text("Broadcast notice shown on Shield Dashboard...") },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_banner_input"),
                shape = MaterialTheme.shapes.small
              )
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Button(
                  onClick = { onSetAdminNoticeBanner(bannerDraft) },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("save_admin_banner_btn")
                ) {
                  Text("Publish Notice")
                }
                OutlinedButton(
                  onClick = {
                    bannerDraft = ""
                    onSetAdminNoticeBanner("")
                  },
                  modifier = Modifier.testTag("clear_admin_banner_btn")
                ) {
                  Text("Clear")
                }
              }

              Spacer(modifier = Modifier.height(12.dp))
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
              Spacer(modifier = Modifier.height(10.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Maintenance Lockdown",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (settings.maintenanceLockdown) vpnColors.warningAmber else MaterialTheme.colorScheme.onBackground
                  )
                  Text(
                    text = "Disconnects tunnel & pauses new VPN connections for maintenance",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Switch(
                  checked = settings.maintenanceLockdown,
                  onCheckedChange = onSetMaintenanceLockdown,
                  modifier = Modifier.testTag("switch_maintenance_lockdown")
                )
              }
            }
          }
        }

        // 2. Enterprise Security & Policy Engine
        item {
          NeonGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            glowAccent = vpnColors.protectedGreen,
            secondaryAccent = vpnColors.telemetryCyan
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.Security,
                  contentDescription = null,
                  tint = vpnColors.protectedGreen,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Enterprise Policy & Firewall Automation",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
              Spacer(modifier = Modifier.height(10.dp))

              NeonGradientButton(
                onClick = onEnableEnterpriseLockdown,
                gradientColors = listOf(vpnColors.protectedGreen, vpnColors.telemetryCyan),
                glowColor = vpnColors.protectedGreen,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_enterprise_lockdown_btn")
              ) {
                Icon(
                  imageVector = Icons.Rounded.Shield,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Activate 10/10 Enterprise Lockdown (WireGuard)",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onPrimary
                )
              }

              Spacer(modifier = Modifier.height(8.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                OutlinedButton(
                  onClick = onInstallAllStarterPacks,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("admin_install_all_packs_btn")
                ) {
                  Text("Install All Threat Packs")
                }
                OutlinedButton(
                  onClick = onClearAllBypasses,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("admin_clear_bypasses_btn")
                ) {
                  Text("Clear App Bypasses")
                }
              }

              Spacer(modifier = Modifier.height(10.dp))
              OutlinedTextField(
                value = bulkDomainsInput,
                onValueChange = { bulkDomainsInput = it },
                placeholder = { Text("Bulk block domains (comma/newline separated)...") },
                maxLines = 3,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_bulk_domains_input"),
                shape = MaterialTheme.shapes.small
              )
              Spacer(modifier = Modifier.height(8.dp))
              Button(
                onClick = {
                  if (onImportBulkDomains(bulkDomainsInput) > 0) {
                    bulkDomainsInput = ""
                  }
                },
                enabled = bulkDomainsInput.isNotBlank(),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_bulk_block_btn")
              ) {
                Text("Import Bulk Blocklist Rules")
              }
            }
          }
        }

        // 3. Custom VPN Relay Node Provisioner
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = null,
                  tint = vpnColors.telemetryCyan,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Custom Relay Node Provisioning",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                OutlinedTextField(
                  value = relayCountryInput,
                  onValueChange = { relayCountryInput = it },
                  placeholder = { Text("Country") },
                  singleLine = true,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("admin_relay_country_input"),
                  shape = MaterialTheme.shapes.small
                )
                OutlinedTextField(
                  value = relayCityInput,
                  onValueChange = { relayCityInput = it },
                  placeholder = { Text("City / Hub") },
                  singleLine = true,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("admin_relay_city_input"),
                  shape = MaterialTheme.shapes.small
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
              ) {
                OutlinedTextField(
                  value = relayHostInput,
                  onValueChange = { relayHostInput = it },
                  placeholder = { Text("Host / IP (e.g. 1.1.1.1)") },
                  singleLine = true,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("admin_relay_host_input"),
                  shape = MaterialTheme.shapes.small
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilterChip(
                  selected = relayDoubleHop,
                  onClick = { relayDoubleHop = !relayDoubleHop },
                  label = { Text("Double-Hop") },
                  modifier = Modifier.testTag("admin_relay_doublehop_chip")
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Button(
                onClick = {
                  if (onAddCustomRelay(relayCountryInput, relayCityInput, relayHostInput, relayDoubleHop)) {
                    relayCountryInput = ""
                    relayCityInput = ""
                    relayHostInput = ""
                  }
                },
                enabled = relayCountryInput.isNotBlank() && relayCityInput.isNotBlank() && relayHostInput.isNotBlank(),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("add_custom_relay_btn")
              ) {
                Text("Add Custom Free Relay")
              }

              if (customRelays.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = "Active Custom Relays (${customRelays.size})",
                  style = MaterialTheme.typography.labelMedium,
                  color = vpnColors.protectedGreen
                )
                Spacer(modifier = Modifier.height(6.dp))
                customRelays.forEach { relay ->
                  Surface(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(vertical = 3.dp),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.35f))
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = "${relay.flagEmoji} ${relay.fullName}",
                          style = MaterialTheme.typography.labelLarge,
                          color = MaterialTheme.colorScheme.onBackground,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                        Text(
                          text = "${relay.hostAddress}:${relay.pingPort} • ${if (relay.isDoubleHop) "Double-Hop" else "Direct"}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                      IconButton(
                        onClick = { onRemoveCustomRelay(relay.id) },
                        modifier = Modifier.testTag("delete_custom_relay_${relay.id}")
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.DeleteOutline,
                          contentDescription = "Delete custom relay",
                          tint = vpnColors.dangerCrimson
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // 4. WireGuard Client Config Exporter
        item {
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_wireguard_config_card"),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "WireGuard Tunnel Config Export",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground,
                  modifier = Modifier.weight(1f)
                )
                IconButton(
                  onClick = {
                    clipboardManager.setText(AnnotatedString(wireGuardConfigTemplate))
                    copiedWgNotice = true
                  },
                  modifier = Modifier.testTag("admin_copy_wg_config_btn")
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy WireGuard configuration",
                    tint = vpnColors.telemetryCyan
                  )
                }
              }
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.35f))
              ) {
                Text(
                  text = wireGuardConfigTemplate,
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = FontFamily.Monospace,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(10.dp)
                )
              }
              if (copiedWgNotice) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Copied WireGuard profile to clipboard",
                  style = MaterialTheme.typography.labelSmall,
                  color = vpnColors.protectedGreen
                )
              }
              if (adminPolicyJsonBackup.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                  onClick = {
                    clipboardManager.setText(AnnotatedString(adminPolicyJsonBackup))
                    copiedJsonNotice = true
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_export_json_backup_btn")
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Copy Full Admin JSON Policy Backup")
                }
                if (copiedJsonNotice) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "Copied JSON Admin Policy backup to clipboard",
                    style = MaterialTheme.typography.labelSmall,
                    color = vpnColors.protectedGreen
                  )
                }
              }
            }
          }
        }

        // 5. Threat Simulator & System Actions
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.BugReport,
                  contentDescription = null,
                  tint = vpnColors.warningAmber,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Firewall Telemetry Simulator & Reset",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              OutlinedTextField(
                value = probeDomainInput,
                onValueChange = { probeDomainInput = it },
                placeholder = { Text("Domain for firewall probe test...") },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_probe_domain_input"),
                shape = MaterialTheme.shapes.small
              )
              Spacer(modifier = Modifier.height(8.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                OutlinedButton(
                  onClick = { onSimulateThreatProbe(probeDomainInput, DnsAction.BLOCKED_MALWARE) },
                  modifier = Modifier.testTag("admin_simulate_threat_btn")
                ) {
                  Icon(imageVector = Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Simulate Malware Block")
                }
                OutlinedButton(
                  onClick = onClearDnsLogs,
                  modifier = Modifier.testTag("admin_clear_logs_btn")
                ) {
                  Text("Clear DNS Logs")
                }
                OutlinedButton(
                  onClick = onShareDiagnosticReport,
                  modifier = Modifier.testTag("admin_export_report_btn")
                ) {
                  Icon(imageVector = Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Export Audit")
                }
                if (connectionState == VpnConnectionState.CONNECTED) {
                  OutlinedButton(
                    onClick = onForceDisconnectVpn,
                    modifier = Modifier.testTag("admin_force_disconnect_btn")
                  ) {
                    Icon(imageVector = Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Force Disconnect")
                  }
                }
                OutlinedButton(
                  onClick = onResetAllSettings,
                  modifier = Modifier.testTag("admin_reset_defaults_btn")
                ) {
                  Icon(imageVector = Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Factory Reset")
                }
              }
            }
          }
        }

        // 6. Admin Security Audit Trail
        if (adminAuditLog.isNotEmpty()) {
          item {
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_audit_log_card"),
              shape = MaterialTheme.shapes.medium,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = "Admin audit history",
                    tint = vpnColors.telemetryCyan,
                    modifier = Modifier.size(20.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Admin Security Audit Trail",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                }
                Spacer(modifier = Modifier.height(8.dp))
                adminAuditLog.take(8).forEach { event ->
                  val timeText = remember(event.timestampMs) {
                    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(event.timestampMs))
                  }
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = event.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (event.isAlert) vpnColors.dangerCrimson else vpnColors.protectedGreen
                      )
                      Text(
                        text = event.detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                    Text(
                      text = timeText,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun AdminMetricBox(
  label: String,
  value: String,
  accent: androidx.compose.ui.graphics.Color
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      color = accent
    )
  }
}
