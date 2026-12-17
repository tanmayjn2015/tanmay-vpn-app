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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lan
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
import com.example.model.HostStabilityReport
import com.example.model.LanGatewayInfo
import com.example.model.PortScanReport
import com.example.model.TlsCertReport
import com.example.ui.theme.LocalVpnColors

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
  onGeneratePassphrase: (Int, Boolean) -> Unit
) {
  val vpnColors = LocalVpnColors.current
  val clipboardManager = LocalClipboardManager.current
  var portHostInput by remember { mutableStateOf("1.1.1.1") }
  var tlsHostInput by remember { mutableStateOf("cloudflare.com") }
  var stabilityHostInput by remember { mutableStateOf("1.1.1.1") }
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
      }
    }
  }
}
