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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPanelScreen(
  settings: VpnSettingsState,
  connectionState: VpnConnectionState,
  telemetry: VpnTelemetry,
  networkAudit: NetworkSecurityAudit,
  totalServerCount: Int,
  customRelays: List<VpnServerNode>,
  isAdminUnlocked: Boolean,
  onVerifyPin: (String) -> Boolean,
  onLockAdmin: () -> Unit,
  onSetAdminPinLock: (Boolean, String) -> Unit,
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
  modifier: Modifier = Modifier
) {
  val vpnColors = LocalVpnColors.current
  val pinGateActive = settings.adminPinEnabled && !isAdminUnlocked

  var pinAttemptInput by remember { mutableStateOf("") }
  var bannerDraft by remember(settings.adminNoticeBanner) { mutableStateOf(settings.adminNoticeBanner) }
  var adminPinDraft by remember(settings.adminPinCode) { mutableStateOf(settings.adminPinCode) }
  var relayCountryInput by remember { mutableStateOf("") }
  var relayCityInput by remember { mutableStateOf("") }
  var relayHostInput by remember { mutableStateOf("") }
  var relayDoubleHop by remember { mutableStateOf(true) }
  var bulkDomainsInput by remember { mutableStateOf("") }
  var probeDomainInput by remember { mutableStateOf("trojan-loader.invalid") }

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
      // Admin Hero Header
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
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                  imageVector = Icons.Rounded.AdminPanelSettings,
                  contentDescription = "Admin Control Center",
                  tint = vpnColors.telemetryCyan,
                  modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text(
                    text = "TANMAY Admin Control",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                  Text(
                    text = "100% Free Unlimited • Fleet, Policy & Security Console",
                    style = MaterialTheme.typography.labelMedium,
                    color = vpnColors.protectedGreen
                  )
                }
              }
              StatusPillBadge(
                text = if (pinGateActive) "LOCKED" else "ROOT ACTIVE",
                accentColor = if (pinGateActive) vpnColors.warningAmber else vpnColors.protectedGreen,
                containerColor = if (pinGateActive) vpnColors.warningAmberContainer else vpnColors.protectedGreenContainer
              )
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

      if (pinGateActive) {
        // Admin PIN Gate Card
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, vpnColors.warningAmber.copy(alpha = 0.6f))
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.Lock,
                  contentDescription = null,
                  tint = vpnColors.warningAmber,
                  modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Admin Console PIN Required",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Enter your Admin PIN to access fleet provisioning and firewall policy controls.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
              ) {
                OutlinedTextField(
                  value = pinAttemptInput,
                  onValueChange = { pinAttemptInput = it },
                  placeholder = { Text("Enter PIN") },
                  visualTransformation = PasswordVisualTransformation(),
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
                  Text("Unlock")
                }
              }
            }
          }
        }
      } else {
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
                  text = "Admin Broadcast & Access Control",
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

              Spacer(modifier = Modifier.height(10.dp))
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
              Spacer(modifier = Modifier.height(10.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Admin Console PIN Protection",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                  Text(
                    text = "Require PIN code before opening Admin controls",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Switch(
                  checked = settings.adminPinEnabled,
                  onCheckedChange = { enabled -> onSetAdminPinLock(enabled, adminPinDraft) },
                  modifier = Modifier.testTag("switch_admin_pin")
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
              ) {
                OutlinedTextField(
                  value = adminPinDraft,
                  onValueChange = { adminPinDraft = it.filter { ch -> ch.isDigit() }.take(8) },
                  placeholder = { Text("4-8 digit Admin PIN") },
                  singleLine = true,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("admin_pin_input"),
                  shape = MaterialTheme.shapes.small
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                  onClick = { onSetAdminPinLock(settings.adminPinEnabled, adminPinDraft) },
                  modifier = Modifier.testTag("save_admin_pin_btn")
                ) {
                  Text("Set PIN")
                }
                if (settings.adminPinEnabled) {
                  Spacer(modifier = Modifier.width(6.dp))
                  OutlinedButton(
                    onClick = onLockAdmin,
                    modifier = Modifier.testTag("lock_admin_now_btn")
                  ) {
                    Text("Lock")
                  }
                }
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

        // 4. Threat Simulator & System Actions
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
