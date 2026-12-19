package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WifiProtectedSetup
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CrackTimeMatrixReport
import com.example.data.FirewallAction
import com.example.data.FirewallProtocol
import com.example.data.FirewallRulesReport
import com.example.data.HyperCyberProTools
import com.example.data.VpnTransferReport
import com.example.data.WifiRiskReport
import com.example.data.WifiSecurityMode
import com.example.ui.theme.LocalVpnColors
import java.util.Locale

private enum class ProSuiteCategory(val label: String, val tag: String) {
  WIFI("Wi-Fi Risk", "wifi"),
  SPEED("Data Calc", "speed"),
  FIREWALL("Firewall", "firewall"),
  CRACK("Crack Time", "crack"),
  EMAIL("SPF/DMARC", "email"),
  IPV6("IPv6 Audit", "ipv6"),
  HEADERS("Hardening", "headers"),
  IOC("IOC Scanner", "ioc")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HyperCyberProCard(
  modifier: Modifier = Modifier
) {
  val vpnColors = LocalVpnColors.current
  var selectedTool by remember { mutableStateOf(ProSuiteCategory.WIFI) }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("hyper_cyber_pro_suite"),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    NeonGlassCard(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      glowAccent = vpnColors.accentMagenta,
      secondaryAccent = vpnColors.telemetryCyan
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = "Hyper Cyber Pro Suite",
            tint = vpnColors.accentMagenta,
            modifier = Modifier.size(22.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Hyper Cyber Pro Suite (Tools 20–27)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "8 real offline security engineering tools — tap any module below to launch.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          ProSuiteCategory.entries.forEach { cat ->
            FilterChip(
              selected = selectedTool == cat,
              onClick = { selectedTool = cat },
              modifier = Modifier.testTag("pro_tool_chip_${cat.tag}"),
              label = {
                Text(
                  text = cat.label,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis
                )
              }
            )
          }
        }
      }
    }

    when (selectedTool) {
      ProSuiteCategory.WIFI -> WifiRiskEvaluatorSection()
      ProSuiteCategory.SPEED -> VpnTransferCalculatorSection()
      ProSuiteCategory.FIREWALL -> FirewallRuleGeneratorSection()
      ProSuiteCategory.CRACK -> CrackTimeMatrixSection()
      ProSuiteCategory.EMAIL -> EmailDnsPolicySection()
      ProSuiteCategory.IPV6 -> Ipv6InspectorSection()
      ProSuiteCategory.HEADERS -> ServerHardeningBuilderSection()
      ProSuiteCategory.IOC -> LogIocExtractorSection()
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WifiRiskEvaluatorSection() {
  val vpnColors = LocalVpnColors.current
  var mode by remember { mutableStateOf(WifiSecurityMode.WPA2) }
  var isPublic by remember { mutableStateOf(true) }
  var hasCaptive by remember { mutableStateOf(false) }
  var isHidden by remember { mutableStateOf(false) }
  val report: WifiRiskReport = remember(mode, isPublic, hasCaptive, isHidden) {
    HyperCyberProTools.evaluateWifiSecurityProfile(mode, isPublic, hasCaptive, isHidden)
  }

  NeonGlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("wifi_risk_evaluator_card"),
    shape = MaterialTheme.shapes.medium,
    glowAccent = vpnColors.telemetryCyan,
    secondaryAccent = vpnColors.protectedGreen
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.WifiProtectedSetup,
          contentDescription = null,
          tint = vpnColors.telemetryCyan,
          modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Wi-Fi Evil-Twin & Encryption Evaluator",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        WifiSecurityMode.entries.forEach { entry ->
          FilterChip(
            selected = mode == entry,
            onClick = { mode = entry },
            modifier = Modifier.testTag("wifi_mode_${entry.name}"),
            label = { Text(entry.name, maxLines = 1) }
          )
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
      CompactToggleRow("Public / Cafe / Airport Wi-Fi", isPublic) { isPublic = it }
      CompactToggleRow("Captive Portal Login Page", hasCaptive) { hasCaptive = it }
      CompactToggleRow("Hidden SSID Network", isHidden) { isHidden = it }

      Spacer(modifier = Modifier.height(8.dp))
      val accent = when (report.riskLevel) {
        "CRITICAL", "HIGH" -> vpnColors.dangerCrimson
        "MODERATE" -> vpnColors.warningAmber
        else -> vpnColors.protectedGreen
      }
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("wifi_risk_result_box"),
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Text(
            text = "Risk Score: ${report.riskScore}/100 • ${report.riskLevel}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accent
          )
          Spacer(modifier = Modifier.height(4.dp))
          report.recommendations.forEach { rec ->
            Text(
              text = "• $rec",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onBackground
            )
          }
        }
      }
    }
  }
}

@Composable
private fun VpnTransferCalculatorSection() {
  val vpnColors = LocalVpnColors.current
  var fileSizeInput by remember { mutableStateOf("2048") }
  var speedInput by remember { mutableStateOf("100") }
  var hoursInput by remember { mutableStateOf("4") }
  var report by remember { mutableStateOf<VpnTransferReport?>(null) }
  var error by remember { mutableStateOf<String?>(null) }

  NeonGlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("vpn_transfer_calc_card"),
    shape = MaterialTheme.shapes.medium,
    glowAccent = vpnColors.protectedGreen,
    secondaryAccent = vpnColors.telemetryCyan
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.Bolt,
          contentDescription = null,
          tint = vpnColors.protectedGreen,
          modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "VPN Speed, Overhead & Data Quota Calc",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = fileSizeInput,
          onValueChange = { fileSizeInput = it },
          label = { Text("Size (MB)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier
            .weight(1f)
            .testTag("calc_file_size_input")
        )
        OutlinedTextField(
          value = speedInput,
          onValueChange = { speedInput = it },
          label = { Text("Speed (Mbps)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier
            .weight(1f)
            .testTag("calc_speed_input")
        )
        OutlinedTextField(
          value = hoursInput,
          onValueChange = { hoursInput = it },
          label = { Text("Hrs/day") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier
            .weight(0.85f)
            .testTag("calc_hours_input")
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Button(
        onClick = {
          val res = HyperCyberProTools.calculateTransferAndDataPlan(
            fileSizeMb = fileSizeInput.toDoubleOrNull() ?: -1.0,
            linkSpeedMbps = speedInput.toDoubleOrNull() ?: -1.0,
            dailyVpnHours = hoursInput.toDoubleOrNull() ?: 4.0
          )
          res.onSuccess {
            report = it
            error = null
          }.onFailure {
            report = null
            error = it.message
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("calc_transfer_button")
      ) {
        Text("Calculate WireGuard vs OpenVPN")
      }
      error?.let {
        Spacer(modifier = Modifier.height(6.dp))
        Text(it, color = vpnColors.dangerCrimson, style = MaterialTheme.typography.bodySmall)
      }
      report?.let { r ->
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("calc_transfer_result_box"),
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          border = BorderStroke(1.dp, vpnColors.protectedGreen.copy(alpha = 0.45f))
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              "Direct (No VPN): ${HyperCyberProTools.formatDurationSeconds(r.rawTransferSeconds)}",
              style = MaterialTheme.typography.bodySmall
            )
            Text(
              "WireGuard: ${HyperCyberProTools.formatDurationSeconds(r.wireGuardSeconds)} (+${String.format(Locale.US, "%.1f", r.wireGuardOverheadMb)} MB overhead)",
              style = MaterialTheme.typography.labelMedium,
              color = vpnColors.protectedGreen
            )
            Text(
              "OpenVPN: ${HyperCyberProTools.formatDurationSeconds(r.openVpnSeconds)} (+${String.format(Locale.US, "%.1f", r.openVpnOverheadMb)} MB overhead)",
              style = MaterialTheme.typography.bodySmall,
              color = vpnColors.warningAmber
            )
            Text(
              "Est. Monthly VPN Data: ${String.format(Locale.US, "%.1f", r.estimatedMonthlyGb)} GB • Best: ${r.recommendedProtocol}",
              style = MaterialTheme.typography.labelSmall,
              color = vpnColors.telemetryCyan
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FirewallRuleGeneratorSection() {
  val vpnColors = LocalVpnColors.current
  val clipboard = LocalClipboardManager.current
  var targetInput by remember { mutableStateOf("203.0.113.0/24") }
  var portInput by remember { mutableStateOf("443") }
  var proto by remember { mutableStateOf(FirewallProtocol.TCP) }
  var action by remember { mutableStateOf(FirewallAction.DROP) }
  var report by remember { mutableStateOf<FirewallRulesReport?>(null) }
  var error by remember { mutableStateOf<String?>(null) }
  var copiedLabel by remember { mutableStateOf<String?>(null) }

  NeonGlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("firewall_generator_card"),
    shape = MaterialTheme.shapes.medium,
    glowAccent = vpnColors.dangerCrimson,
    secondaryAccent = vpnColors.telemetryCyan
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.Security,
          contentDescription = null,
          tint = vpnColors.dangerCrimson,
          modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Firewall Rule Generator (iptables / nft / UFW)",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = targetInput,
          onValueChange = { targetInput = it },
          label = { Text("IPv4 / CIDR") },
          singleLine = true,
          modifier = Modifier
            .weight(1.5f)
            .testTag("fw_target_input")
        )
        OutlinedTextField(
          value = portInput,
          onValueChange = { portInput = it },
          label = { Text("Port") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier
            .weight(0.7f)
            .testTag("fw_port_input")
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FirewallProtocol.entries.forEach { p ->
          FilterChip(selected = proto == p, onClick = { proto = p }, label = { Text(p.name) })
        }
        FirewallAction.entries.forEach { a ->
          FilterChip(selected = action == a, onClick = { action = a }, label = { Text(a.name) })
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      Button(
        onClick = {
          HyperCyberProTools.generateFirewallRules(targetInput, portInput, proto, action)
            .onSuccess {
              report = it
              error = null
              copiedLabel = null
            }.onFailure {
              report = null
              error = it.message
            }
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("fw_generate_button")
      ) {
        Text("Generate Firewall Commands")
      }
      error?.let {
        Spacer(modifier = Modifier.height(6.dp))
        Text(it, color = vpnColors.dangerCrimson, style = MaterialTheme.typography.bodySmall)
      }
      report?.let { r ->
        Spacer(modifier = Modifier.height(10.dp))
        Column(
          modifier = Modifier.testTag("fw_result_box"),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          listOf("iptables" to r.iptablesCmd, "nftables" to r.nftablesCmd, "UFW" to r.ufwCmd).forEach { (name, cmd) ->
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(name, style = MaterialTheme.typography.labelMedium, color = vpnColors.telemetryCyan)
                  OutlinedButton(
                    onClick = {
                      clipboard.setText(AnnotatedString(cmd))
                      copiedLabel = name
                    }
                  ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $name command", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (copiedLabel == name) "Copied" else "Copy")
                  }
                }
                Text(
                  text = cmd,
                  fontFamily = FontFamily.Monospace,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CrackTimeMatrixSection() {
  val vpnColors = LocalVpnColors.current
  var passwordInput by remember { mutableStateOf("Tanmay#VPN2026!") }
  val report: CrackTimeMatrixReport = remember(passwordInput) {
    HyperCyberProTools.calculateCrackTimeMatrix(passwordInput)
  }

  NeonGlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("crack_time_matrix_card"),
    shape = MaterialTheme.shapes.medium,
    glowAccent = vpnColors.warningAmber,
    secondaryAccent = vpnColors.protectedGreen
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.Password,
          contentDescription = null,
          tint = vpnColors.warningAmber,
          modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Password Crack-Time Matrix",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      OutlinedTextField(
        value = passwordInput,
        onValueChange = { passwordInput = it },
        label = { Text("Test Password (Stays Offline)") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("crack_password_input")
      )
      Spacer(modifier = Modifier.height(10.dp))
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("crack_matrix_result_box"),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, vpnColors.warningAmber.copy(alpha = 0.45f))
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
          Text(
            text = "Grade: ${report.grade} • ${String.format(Locale.US, "%.1f", report.entropyBits)} bits (Pool ${report.charsetSize})",
            style = MaterialTheme.typography.labelLarge,
            color = if (report.grade == "ELITE" || report.grade == "STRONG") vpnColors.protectedGreen else vpnColors.warningAmber
          )
          report.estimates.forEach { est ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                "${est.attackerLabel} (${est.guessesPerSecond})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Spacer(Modifier.width(8.dp))
              Text(
                est.durationText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CompactToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onBackground,
      modifier = Modifier.weight(1f)
    )
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
