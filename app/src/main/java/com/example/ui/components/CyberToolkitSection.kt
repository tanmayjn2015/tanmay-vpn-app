package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CryptoHashReport
import com.example.model.DohLookupReport
import com.example.model.HostStabilityReport
import com.example.model.HttpSecurityHeaderReport
import com.example.model.LanGatewayInfo
import com.example.model.PassphraseAuditReport
import com.example.model.PortScanReport
import com.example.model.SubnetAnalysisReport
import com.example.model.TlsCertReport
import com.example.model.UrlSafetyReport
import com.example.ui.theme.LocalVpnColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CyberToolkitSection(
  lanGatewayInfo: LanGatewayInfo,
  portScanReport: PortScanReport?,
  isScanningPorts: Boolean,
  tlsCertReport: TlsCertReport?,
  isInspectingTls: Boolean,
  hostStabilityReport: HostStabilityReport?,
  isProbingStability: Boolean,
  generatedPassphrase: String,
  onRefreshLanGateway: () -> Unit,
  onScanHostPorts: (String) -> Unit,
  onInspectTlsCertificate: (String) -> Unit,
  onRunHostStabilityProbe: (String) -> Unit,
  onGeneratePassphrase: (Int, Boolean) -> Unit,
  passphraseAudit: PassphraseAuditReport? = null,
  onAuditCustomPassphrase: (String) -> Unit = {},
  subnetReport: SubnetAnalysisReport? = null,
  onAnalyzeSubnet: (String) -> Unit = {},
  dohLookupReport: DohLookupReport? = null,
  isLookingUpDoh: Boolean = false,
  onRunDohLookup: (String, String) -> Unit = { _, _ -> },
  httpHeaderReport: HttpSecurityHeaderReport? = null,
  isAuditingHeaders: Boolean = false,
  onInspectHttpHeaders: (String) -> Unit = {},
  urlSafetyReport: UrlSafetyReport? = null,
  onInspectUrlSafety: (String) -> Unit = {},
  cryptoHashReport: CryptoHashReport? = null,
  onComputeSecurityHashes: (String) -> Unit = {}
) {
  val vpnColors = LocalVpnColors.current
  val clipboardManager = LocalClipboardManager.current
  var portHostInput by remember { mutableStateOf("1.1.1.1") }
  var tlsHostInput by remember { mutableStateOf("cloudflare.com") }
  var stabilityHostInput by remember { mutableStateOf("1.1.1.1") }
  var customAuditPasswordInput by remember { mutableStateOf("") }
  var subnetInput by remember { mutableStateOf("10.8.0.0/24") }
  var dohDomainInput by remember { mutableStateOf("cloudflare.com") }
  var dohType by remember { mutableStateOf("A") }
  var httpHeaderHostInput by remember { mutableStateOf("cloudflare.com") }
  var urlSafetyInput by remember { mutableStateOf("https://cloudflare.com") }
  var hashStudioInput by remember { mutableStateOf("TANMAY-VPN-SHIELD") }
  var copiedSha256Notice by remember { mutableStateOf(false) }
  var keyLength by remember { mutableIntStateOf(24) }
  var includeSymbols by remember { mutableStateOf(true) }
  var copiedNotice by remember { mutableStateOf(false) }

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    // 1. Live LAN Gateway & Route Inspector
    NeonGlassCard(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      glowAccent = vpnColors.telemetryCyan,
      secondaryAccent = vpnColors.protectedGreen
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Rounded.Lan,
              contentDescription = null,
              tint = vpnColors.telemetryCyan,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "LAN & Gateway Route Inspector",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground
            )
          }
          IconButton(
            onClick = onRefreshLanGateway,
            modifier = Modifier.testTag("refresh_lan_button")
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Refresh LAN route telemetry",
              tint = vpnColors.telemetryCyan
            )
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Interface: ${lanGatewayInfo.interfaceName} • Gateway: ${lanGatewayInfo.gatewayAddress}",
          style = MaterialTheme.typography.bodyMedium,
          color = vpnColors.protectedGreen
        )
        if (lanGatewayInfo.localAddresses.isNotEmpty()) {
          Text(
            text = "Local IP(s): ${lanGatewayInfo.localAddresses.joinToString(", ")}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        if (lanGatewayInfo.dnsServers.isNotEmpty()) {
          Text(
            text = "DHCP / Underlying DNS: ${lanGatewayInfo.dnsServers.joinToString(", ")}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }

    // 2. TLS / SSL Certificate Inspector
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.VerifiedUser,
            contentDescription = null,
            tint = vpnColors.protectedGreen,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "TLS / SSL Certificate Inspector",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Verify live X.509 certificate issuer, cipher suite & expiry.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = tlsHostInput,
            onValueChange = { tlsHostInput = it },
            placeholder = { Text("cloudflare.com") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("tls_inspector_input"),
            shape = MaterialTheme.shapes.small
          )
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = { onInspectTlsCertificate(tlsHostInput) },
            enabled = !isInspectingTls && tlsHostInput.isNotBlank(),
            modifier = Modifier.testTag("inspect_tls_button")
          ) {
            if (isInspectingTls) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
              Text("Inspect")
            }
          }
        }
        if (tlsCertReport != null) {
          val okColor = if (tlsCertReport.isValidNow) vpnColors.protectedGreen else vpnColors.dangerCrimson
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = okColor.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, okColor.copy(alpha = 0.45f))
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(
                text = "${tlsCertReport.host} • ${tlsCertReport.protocolVersion}",
                style = MaterialTheme.typography.titleSmall,
                color = okColor
              )
              Text(
                text = "Issuer: ${tlsCertReport.issuer} • Subject: ${tlsCertReport.subject}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "Cipher: ${tlsCertReport.cipherSuite} • Expires in ${tlsCertReport.daysUntilExpiry}d",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    }

    // 3. TCP Port & Exposure Scanner
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Radar,
            contentDescription = null,
            tint = vpnColors.warningAmber,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "TCP Port & Service Scanner",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Audit common service ports (SSH, HTTP, HTTPS, SMB, RDP) on any host.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = portHostInput,
            onValueChange = { portHostInput = it },
            placeholder = { Text("1.1.1.1 or 192.168.1.1") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("port_scan_input"),
            shape = MaterialTheme.shapes.small
          )
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = { onScanHostPorts(portHostInput) },
            enabled = !isScanningPorts && portHostInput.isNotBlank(),
            modifier = Modifier.testTag("scan_ports_button")
          ) {
            if (isScanningPorts) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
              Text("Scan")
            }
          }
        }
        if (portScanReport != null) {
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "${portScanReport.targetHost}: ${portScanReport.openCount} open port(s) detected",
            style = MaterialTheme.typography.labelMedium,
            color = if (portScanReport.openCount > 2) vpnColors.warningAmber else vpnColors.telemetryCyan
          )
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            portScanReport.entries.forEach { entry ->
              val color = if (entry.isOpen) vpnColors.protectedGreen else MaterialTheme.colorScheme.onSurfaceVariant
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (entry.isOpen) vpnColors.protectedGreenContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
              ) {
                Text(
                  text = if (entry.isOpen) "${entry.port} ${entry.serviceName} (${entry.latencyMs}ms)"
                  else "${entry.port} ${entry.serviceName} Closed",
                  style = MaterialTheme.typography.labelSmall,
                  color = color,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
            }
          }
        }
      }
    }

    // 4. Host Stability Ping & Packet Loss Analyzer
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.NetworkCheck,
            contentDescription = null,
            tint = vpnColors.telemetryCyan,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Ping Jitter & Packet Loss Probe",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = stabilityHostInput,
            onValueChange = { stabilityHostInput = it },
            placeholder = { Text("1.1.1.1 or google.com") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("stability_host_input"),
            shape = MaterialTheme.shapes.small
          )
          Spacer(modifier = Modifier.width(8.dp))
          OutlinedButton(
            onClick = { onRunHostStabilityProbe(stabilityHostInput) },
            enabled = !isProbingStability && stabilityHostInput.isNotBlank(),
            modifier = Modifier.testTag("probe_stability_button")
          ) {
            if (isProbingStability) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
              Text("Probe 5x")
            }
          }
        }
        if (hostStabilityReport != null) {
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column {
              Text("MIN / AVG / MAX", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = "${hostStabilityReport.minMs}/${hostStabilityReport.avgMs}/${hostStabilityReport.maxMs} ms",
                style = MaterialTheme.typography.titleSmall,
                color = vpnColors.telemetryCyan
              )
            }
            Column {
              Text("JITTER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = "${hostStabilityReport.jitterMs} ms",
                style = MaterialTheme.typography.titleSmall,
                color = vpnColors.protectedGreen
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text("LOSS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = "${hostStabilityReport.packetLossPercent}%",
                style = MaterialTheme.typography.titleSmall,
                color = if (hostStabilityReport.packetLossPercent > 0) vpnColors.dangerCrimson else vpnColors.protectedGreen
              )
            }
          }
        }
      }
    }

    // 5. Cryptographic Key & Passphrase Generator
    NeonGlassCard(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      glowAccent = vpnColors.accentMagenta,
      secondaryAccent = vpnColors.telemetryCyan
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Key,
              contentDescription = null,
              tint = vpnColors.accentMagenta,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Crypto Key & Password Vault",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground
            )
          }
          Row {
            IconButton(
              onClick = {
                clipboardManager.setText(AnnotatedString(generatedPassphrase))
                copiedNotice = true
              },
              modifier = Modifier.testTag("copy_key_button")
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy generated key",
                tint = vpnColors.telemetryCyan
              )
            }
            IconButton(
              onClick = {
                copiedNotice = false
                onGeneratePassphrase(keyLength, includeSymbols)
              },
              modifier = Modifier.testTag("generate_key_button")
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Regenerate key",
                tint = vpnColors.protectedGreen
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.4f))
        ) {
          Text(
            text = generatedPassphrase,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = vpnColors.telemetryCyan,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .padding(12.dp)
              .testTag("generated_key_value")
          )
        }
        if (copiedNotice) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Copied securely to clipboard",
            style = MaterialTheme.typography.labelSmall,
            color = vpnColors.protectedGreen
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf(16, 24, 32).forEach { len ->
            FilterChip(
              selected = keyLength == len,
              onClick = {
                keyLength = len
                copiedNotice = false
                onGeneratePassphrase(len, includeSymbols)
              },
              label = { Text("${len} chars") }
            )
          }
          FilterChip(
            selected = includeSymbols,
            onClick = {
              includeSymbols = !includeSymbols
              copiedNotice = false
              onGeneratePassphrase(keyLength, includeSymbols)
            },
            label = { Text("Symbols") }
          )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = customAuditPasswordInput,
            onValueChange = {
              customAuditPasswordInput = it
              onAuditCustomPassphrase(it)
            },
            placeholder = { Text("Test your own password entropy...") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("password_audit_input"),
            shape = MaterialTheme.shapes.small
          )
        }
        if (passphraseAudit != null) {
          val strengthColor = when (passphraseAudit.strengthLabel) {
            "Fortress", "Strong" -> vpnColors.protectedGreen
            "Fair" -> vpnColors.warningAmber
            else -> vpnColors.dangerCrimson
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Strength: ${passphraseAudit.strengthLabel} • ${String.format(Locale.US, "%.0f", passphraseAudit.entropyBits)} bits entropy (${passphraseAudit.length} chars)",
            style = MaterialTheme.typography.labelMedium,
            color = strengthColor,
            modifier = Modifier.testTag("password_audit_result")
          )
          passphraseAudit.recommendations.firstOrNull()?.let { rec ->
            Text(
              text = rec,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }

    // 6. IPv4 Subnet & CIDR Network Calculator
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Calculate,
            contentDescription = null,
            tint = vpnColors.telemetryCyan,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "IPv4 Subnet & CIDR Calculator",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Calculate usable IP range, subnet mask, wildcard mask, and RFC scope.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf("10.8.0.0/24", "192.168.1.0/24", "172.16.0.0/16").forEach { preset ->
            FilterChip(
              selected = subnetInput.trim() == preset,
              onClick = {
                subnetInput = preset
                onAnalyzeSubnet(preset)
              },
              label = { Text(preset) },
              modifier = Modifier.testTag("subnet_preset_${preset.replace("/", "_").replace(".", "_")}")
            )
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = subnetInput,
            onValueChange = { subnetInput = it },
            placeholder = { Text("10.8.0.0/24") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("subnet_cidr_input"),
            shape = MaterialTheme.shapes.small
          )
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = { onAnalyzeSubnet(subnetInput) },
            enabled = subnetInput.isNotBlank(),
            modifier = Modifier.testTag("analyze_subnet_button")
          ) {
            Text("Calculate")
          }
        }
        if (subnetReport != null) {
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = vpnColors.telemetryCyanContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.4f))
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(
                text = "${subnetReport.inputCidr} • ${subnetReport.scopeLabel}",
                style = MaterialTheme.typography.titleSmall,
                color = vpnColors.telemetryCyan
              )
              Text(
                text = "Network: ${subnetReport.networkAddress} • Broadcast: ${subnetReport.broadcastAddress}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "Usable: ${subnetReport.firstUsableHost} - ${subnetReport.lastUsableHost} (${subnetReport.totalUsableHosts} hosts)",
                style = MaterialTheme.typography.labelSmall,
                color = vpnColors.protectedGreen
              )
              Text(
                text = "Mask: ${subnetReport.subnetMask} • Wildcard: ${subnetReport.wildcardMask}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    }

    // 7. Live DoH JSON Record Lookup Tester
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Dns,
            contentDescription = null,
            tint = vpnColors.protectedGreen,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Encrypted DoH DNS Record Lookup",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Query Cloudflare DoH JSON API for live A, AAAA, MX, or TXT records & DNSSEC state.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("A", "AAAA", "MX", "TXT").forEach { record ->
            FilterChip(
              selected = dohType == record,
              onClick = { dohType = record },
              label = { Text(record) },
              modifier = Modifier.testTag("doh_type_$record")
            )
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = dohDomainInput,
            onValueChange = { dohDomainInput = it },
            placeholder = { Text("cloudflare.com") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("doh_domain_input"),
            shape = MaterialTheme.shapes.small
          )
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = { onRunDohLookup(dohDomainInput, dohType) },
            enabled = !isLookingUpDoh && dohDomainInput.isNotBlank(),
            modifier = Modifier.testTag("doh_lookup_button")
          ) {
            if (isLookingUpDoh) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
              Text("Resolve")
            }
          }
        }
        if (dohLookupReport != null) {
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = vpnColors.protectedGreenContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, vpnColors.protectedGreen.copy(alpha = 0.45f))
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(
                text = "${dohLookupReport.domain} (${dohLookupReport.recordType}) • ${dohLookupReport.lookupMs}ms • TTL ${dohLookupReport.ttlSeconds}s • DNSSEC=${if (dohLookupReport.dnssecValidated) "Verified" else "Unsigned"}",
                style = MaterialTheme.typography.labelMedium,
                color = vpnColors.protectedGreen
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = if (dohLookupReport.resolvedRecords.isEmpty()) "No records returned"
                else dohLookupReport.resolvedRecords.joinToString("\n"),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onBackground
              )
            }
          }
        }
      }
    }

    // 8. HTTP Security Header Grade Auditor
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Http,
            contentDescription = null,
            tint = vpnColors.warningAmber,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "HTTP Security Header Grade Auditor",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Inspect HSTS, CSP, X-Frame-Options, X-Content-Type-Options & Referrer-Policy.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = httpHeaderHostInput,
            onValueChange = { httpHeaderHostInput = it },
            placeholder = { Text("cloudflare.com") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("http_header_input"),
            shape = MaterialTheme.shapes.small
          )
          Spacer(modifier = Modifier.width(8.dp))
          OutlinedButton(
            onClick = { onInspectHttpHeaders(httpHeaderHostInput) },
            enabled = !isAuditingHeaders && httpHeaderHostInput.isNotBlank(),
            modifier = Modifier.testTag("inspect_http_headers_button")
          ) {
            if (isAuditingHeaders) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
              Text("Audit")
            }
          }
        }
        if (httpHeaderReport != null) {
          val gradeColor = when (httpHeaderReport.grade) {
            "A+", "A" -> vpnColors.protectedGreen
            "B", "C" -> vpnColors.telemetryCyan
            else -> vpnColors.warningAmber
          }
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = gradeColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, gradeColor.copy(alpha = 0.45f))
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(
                text = "${httpHeaderReport.targetHost} • HTTP ${httpHeaderReport.statusCode} • Grade ${httpHeaderReport.grade}",
                style = MaterialTheme.typography.titleSmall,
                color = gradeColor
              )
              if (httpHeaderReport.presentHeaders.isNotEmpty()) {
                Text(
                  text = "Present: ${httpHeaderReport.presentHeaders.joinToString(", ")}",
                  style = MaterialTheme.typography.labelSmall,
                  color = vpnColors.protectedGreen
                )
              }
              if (httpHeaderReport.missingHeaders.isNotEmpty()) {
                Text(
                  text = "Missing: ${httpHeaderReport.missingHeaders.joinToString(", ")}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }
      }
    }

    // 9. URL Phishing & Redirect Safety Analyzer
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Link,
            contentDescription = null,
            tint = vpnColors.telemetryCyan,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "URL Phishing & Redirect Analyzer",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Inspect suspicious links for punycode spoofing, open redirects, insecure HTTP, and threat feeds.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = urlSafetyInput,
            onValueChange = { urlSafetyInput = it },
            placeholder = { Text("https://example.com/login") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("url_safety_input"),
            shape = MaterialTheme.shapes.small
          )
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = { onInspectUrlSafety(urlSafetyInput) },
            enabled = urlSafetyInput.isNotBlank(),
            modifier = Modifier.testTag("inspect_url_safety_button")
          ) {
            Text("Scan")
          }
        }
        if (urlSafetyReport != null) {
          val verdictColor = when (urlSafetyReport.verdictLabel) {
            "SAFE" -> vpnColors.protectedGreen
            "CAUTION" -> vpnColors.warningAmber
            else -> vpnColors.dangerCrimson
          }
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("url_safety_result_card"),
            shape = RoundedCornerShape(10.dp),
            color = verdictColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, verdictColor.copy(alpha = 0.45f))
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(
                text = "${urlSafetyReport.verdictLabel} • Risk ${urlSafetyReport.riskScore}/100 (${urlSafetyReport.scheme.uppercase(Locale.US)})",
                style = MaterialTheme.typography.titleSmall,
                color = verdictColor
              )
              Text(
                text = "Host: ${urlSafetyReport.normalizedHost}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground
              )
              Spacer(modifier = Modifier.height(4.dp))
              urlSafetyReport.flags.forEach { flag ->
                Text(
                  text = "• $flag",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }
      }
    }

    // 10. Cryptographic Hash Studio (SHA-256 / SHA-512 / MD5)
    NeonGlassCard(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      glowAccent = vpnColors.telemetryCyan,
      secondaryAccent = vpnColors.accentMagenta
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Fingerprint,
            contentDescription = null,
            tint = vpnColors.accentMagenta,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Cryptographic Hash Digest Studio",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Generate SHA-256, SHA-512, and MD5 integrity checksums locally without leaving device.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = hashStudioInput,
            onValueChange = {
              hashStudioInput = it
              copiedSha256Notice = false
            },
            placeholder = { Text("Enter text or secret token...") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("hash_studio_input"),
            shape = MaterialTheme.shapes.small
          )
          Spacer(modifier = Modifier.width(8.dp))
          OutlinedButton(
            onClick = {
              copiedSha256Notice = false
              onComputeSecurityHashes(hashStudioInput)
            },
            modifier = Modifier.testTag("compute_hash_button")
          ) {
            Text("Hash")
          }
        }
        if (cryptoHashReport != null) {
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("hash_studio_result_card"),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.4f))
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "SHA-256 (${cryptoHashReport.inputLength} chars)",
                  style = MaterialTheme.typography.labelMedium,
                  color = vpnColors.telemetryCyan
                )
                IconButton(
                  onClick = {
                    clipboardManager.setText(AnnotatedString(cryptoHashReport.sha256Hex))
                    copiedSha256Notice = true
                  },
                  modifier = Modifier.testTag("copy_sha256_button")
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy SHA-256 digest",
                    tint = vpnColors.telemetryCyan,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
              Text(
                text = cryptoHashReport.sha256Hex,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "MD5: ${cryptoHashReport.md5Hex}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "SHA-512: ${cryptoHashReport.sha512Hex.take(40)}...",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              if (copiedSha256Notice) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "SHA-256 copied to clipboard",
                  style = MaterialTheme.typography.labelSmall,
                  color = vpnColors.protectedGreen
                )
              }
            }
          }
        }
      }
    }
  }
}
