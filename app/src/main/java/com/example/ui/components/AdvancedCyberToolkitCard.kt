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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Token
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdvancedCyberTools
import com.example.data.CodecTransformReport
import com.example.data.IpClassificationReport
import com.example.data.JwtAuditReport
import com.example.data.MacInspectorReport
import com.example.data.TyposquatReport
import com.example.data.WireGuardKeyPairReport
import com.example.ui.theme.LocalVpnColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdvancedCyberToolkitCard(
  modifier: Modifier = Modifier
) {
  val vpnColors = LocalVpnColors.current
  val clipboardManager = LocalClipboardManager.current

  var codecInput by remember { mutableStateOf("TANMAY-VPN-ZERO-TRUST") }
  var codecReport by remember { mutableStateOf<CodecTransformReport?>(null) }

  var jwtInput by remember { mutableStateOf("") }
  var jwtReport by remember { mutableStateOf<JwtAuditReport?>(null) }
  var jwtError by remember { mutableStateOf<String?>(null) }

  var ipInput by remember { mutableStateOf("100.64.12.8") }
  var ipReport by remember { mutableStateOf<IpClassificationReport?>(null) }
  var ipError by remember { mutableStateOf<String?>(null) }

  var typoInput by remember { mutableStateOf("paypal-security-verify.top") }
  var typoReport by remember { mutableStateOf<TyposquatReport?>(null) }

  var macInput by remember { mutableStateOf("A4:83:E7:4F:92:10") }
  var macReport by remember { mutableStateOf<MacInspectorReport?>(null) }

  var wgKeyPair by remember { mutableStateOf<WireGuardKeyPairReport?>(null) }
  var wgCopiedNotice by remember { mutableStateOf(false) }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // 11. Base64, URL Codec & Hex Payload Inspector
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Code,
            contentDescription = null,
            tint = vpnColors.telemetryCyan,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Base64, URL & Hex Payload Inspector",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Encode or decode suspicious Base64, URL-encoded strings, and inspect UTF-8 hex bytes.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = codecInput,
            onValueChange = { codecInput = it },
            placeholder = { Text("Text or Base64 string") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("codec_input"),
            shape = MaterialTheme.shapes.small
          )
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = { codecReport = AdvancedCyberTools.analyzeAndTransformCodec(codecInput) },
            enabled = codecInput.isNotBlank(),
            modifier = Modifier.testTag("codec_inspect_button")
          ) {
            Text("Inspect")
          }
        }
        codecReport?.let { report ->
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("codec_result_card"),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.45f))
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Base64: ${report.base64Encoded}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = vpnColors.protectedGreen,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "Hex: ${report.hexPreview}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = report.decodedAttempt,
                style = MaterialTheme.typography.labelSmall,
                color = vpnColors.telemetryCyan,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }
    }

    // 12. JWT Token Decoder & Expiry Security Auditor
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Token,
            contentDescription = null,
            tint = vpnColors.accentMagenta,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "JWT Token Decoder & Auditor",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Decode JSON Web Tokens locally to audit signing algorithm, expiry, and alg=none risks.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = jwtInput,
            onValueChange = {
              jwtInput = it
              jwtError = null
            },
            placeholder = { Text("eyJhbGciOiJSUzI1NiJ9...") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("jwt_input"),
            shape = MaterialTheme.shapes.small
          )
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              AdvancedCyberTools.auditJwtToken(jwtInput)
                .onSuccess {
                  jwtReport = it
                  jwtError = null
                }
                .onFailure {
                  jwtReport = null
                  jwtError = it.message
                }
            },
            enabled = jwtInput.isNotBlank(),
            modifier = Modifier.testTag("jwt_audit_button")
          ) {
            Text("Audit")
          }
        }
        jwtError?.let { err ->
          Spacer(modifier = Modifier.height(6.dp))
          Text(text = err, style = MaterialTheme.typography.labelSmall, color = vpnColors.dangerCrimson)
        }
        jwtReport?.let { report ->
          val gradeColor = when (report.securityGrade) {
            "A+", "A" -> vpnColors.protectedGreen
            "C" -> vpnColors.warningAmber
            else -> vpnColors.dangerCrimson
          }
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("jwt_result_card"),
            shape = RoundedCornerShape(10.dp),
            color = gradeColor.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, gradeColor.copy(alpha = 0.45f))
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Grade ${report.securityGrade} • Alg: ${report.algorithm} • Exp: ${report.expiresAtLabel}",
                style = MaterialTheme.typography.titleSmall,
                color = gradeColor
              )
              Text(
                text = "Sub: ${report.subject} • Iss: ${report.issuer}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground
              )
              report.warnings.forEach { warn ->
                Text(
                  text = "• $warn",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }
      }
    }

    // 13. IPv4 / IPv6 Scope & CGNAT Classifier
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Public,
            contentDescription = null,
            tint = vpnColors.protectedGreen,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "IPv4 / IPv6 Scope & CGNAT Classifier",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Classify any IPv4 or IPv6 address (RFC1918, CGNAT 100.64/10, Loopback, Public) & reverse PTR.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = ipInput,
            onValueChange = {
              ipInput = it
              ipError = null
            },
            placeholder = { Text("100.64.12.8 or 2606:4700:4700::1111") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("ip_classify_input"),
            shape = MaterialTheme.shapes.small
          )
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              AdvancedCyberTools.classifyIpAddress(ipInput)
                .onSuccess {
                  ipReport = it
                  ipError = null
                }
                .onFailure {
                  ipReport = null
                  ipError = it.message
                }
            },
            enabled = ipInput.isNotBlank(),
            modifier = Modifier.testTag("ip_classify_button")
          ) {
            Text("Check")
          }
        }
        ipError?.let { err ->
          Spacer(modifier = Modifier.height(6.dp))
          Text(text = err, style = MaterialTheme.typography.labelSmall, color = vpnColors.dangerCrimson)
        }
        ipReport?.let { report ->
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("ip_classify_result_card"),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, vpnColors.protectedGreen.copy(alpha = 0.45f))
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "${report.versionLabel} • ${report.scopeLabel}",
                style = MaterialTheme.typography.titleSmall,
                color = if (report.isPrivateOrReserved) vpnColors.warningAmber else vpnColors.protectedGreen
              )
              Text(
                text = "Normalized: ${report.normalizedIp} • Hex: ${report.hexRepresentation}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "PTR: ${report.reverseHostname}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    }

    // 14. Domain Typosquatting & Brand Spoof Detector
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Security,
            contentDescription = null,
            tint = vpnColors.warningAmber,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Domain Typosquat & Brand Spoof Detector",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Detect homoglyph punycode, lookalike brand abuse, high-abuse TLDs, and spoof permutations.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = typoInput,
            onValueChange = { typoInput = it },
            placeholder = { Text("paypal-security-verify.top") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("typosquat_input"),
            shape = MaterialTheme.shapes.small
          )
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = { typoReport = AdvancedCyberTools.analyzeTyposquattingAndBrandRisk(typoInput) },
            enabled = typoInput.isNotBlank(),
            modifier = Modifier.testTag("typosquat_scan_button")
          ) {
            Text("Scan")
          }
        }
        typoReport?.let { report ->
          val riskColor = when {
            report.riskScore >= 60 -> vpnColors.dangerCrimson
            report.riskScore >= 30 -> vpnColors.warningAmber
            else -> vpnColors.protectedGreen
          }
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("typosquat_result_card"),
            shape = RoundedCornerShape(10.dp),
            color = riskColor.copy(alpha = 0.13f),
            border = BorderStroke(1.dp, riskColor.copy(alpha = 0.45f))
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "${report.verdict} • Score ${report.riskScore}/100 (${report.tld})",
                style = MaterialTheme.typography.titleSmall,
                color = riskColor
              )
              report.findings.forEach { finding ->
                Text(
                  text = "• $finding",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
              if (report.defensivePermutations.isNotEmpty()) {
                Text(
                  text = "Watchlist Lookalikes: ${report.defensivePermutations.joinToString(", ")}",
                  style = MaterialTheme.typography.labelSmall,
                  color = vpnColors.telemetryCyan
                )
              }
            }
          }
        }
      }
    }

    // 15. MAC Address OUI & Hardware Vendor Inspector
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Devices,
            contentDescription = null,
            tint = vpnColors.telemetryCyan,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "MAC OUI & Privacy Randomization Check",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Check if a Wi-Fi/BSSID MAC address is randomized or identify known hardware vendor OUIs.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = macInput,
            onValueChange = { macInput = it },
            placeholder = { Text("A4:83:E7:4F:92:10") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("mac_lookup_input"),
            shape = MaterialTheme.shapes.small
          )
          Spacer(modifier = Modifier.width(8.dp))
          OutlinedButton(
            onClick = { macReport = AdvancedCyberTools.inspectMacAddress(macInput) },
            enabled = macInput.isNotBlank(),
            modifier = Modifier.testTag("mac_lookup_button")
          ) {
            Text("Lookup")
          }
        }
        macReport?.let { report ->
          val accent = if (report.isValid) vpnColors.protectedGreen else vpnColors.dangerCrimson
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("mac_lookup_result_card"),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text = "${report.normalizedMac} • ${report.vendorName}",
                style = MaterialTheme.typography.titleSmall,
                color = accent
              )
              Text(
                text = "${report.addressScope} • ${report.transmissionType}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    }

    // 16. WireGuard Curve25519 Keypair Generator
    NeonGlassCard(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      glowAccent = vpnColors.protectedGreen,
      secondaryAccent = vpnColors.telemetryCyan
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Rounded.VpnKey,
              contentDescription = null,
              tint = vpnColors.protectedGreen,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "WireGuard Curve25519 Keypair Studio",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground
            )
          }
          OutlinedButton(
            onClick = {
              wgCopiedNotice = false
              wgKeyPair = AdvancedCyberTools.generateWireGuardKeyPair()
            },
            modifier = Modifier.testTag("wg_generate_keypair_button")
          ) {
            Icon(
              imageVector = Icons.Rounded.Key,
              contentDescription = "Generate WireGuard keypair",
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Generate")
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Generate genuine RFC 7748 X25519 Private/Public/PSK WireGuard keys locally on device.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        wgKeyPair?.let { pair ->
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("wg_keypair_result_card"),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, vpnColors.protectedGreen.copy(alpha = 0.45f))
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Public Key (Share with Peer)",
                  style = MaterialTheme.typography.labelMedium,
                  color = vpnColors.protectedGreen
                )
                IconButton(
                  onClick = {
                    clipboardManager.setText(AnnotatedString(pair.publicKeyBase64))
                    wgCopiedNotice = true
                  },
                  modifier = Modifier.testTag("wg_copy_pubkey_button")
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy WireGuard public key",
                    tint = vpnColors.telemetryCyan,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
              Text(
                text = "PUB: ${pair.publicKeyBase64}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "PRIV: ${pair.privateKeyBase64.take(18)}... (keep secret)",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = vpnColors.warningAmber
              )
              Text(
                text = "PSK: ${pair.presharedKeyBase64.take(18)}...",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              if (wgCopiedNotice) {
                Text(
                  text = "WireGuard public key copied",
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
