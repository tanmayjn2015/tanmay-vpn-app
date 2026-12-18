package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CspAuditReport
import com.example.data.CyberForensicsTools
import com.example.data.PemCertReport
import com.example.data.TotpCodeReport
import com.example.ui.theme.LocalVpnColors

@Composable
fun CyberForensicsCard(
  modifier: Modifier = Modifier
) {
  val vpnColors = LocalVpnColors.current
  val clipboard = LocalClipboardManager.current

  var totpInput by remember { mutableStateOf("JBSWY3DPEHPK3PXP") }
  var totpReport by remember { mutableStateOf<TotpCodeReport?>(null) }
  var totpError by remember { mutableStateOf<String?>(null) }
  var totpCopied by remember { mutableStateOf(false) }

  var cspInput by remember {
    mutableStateOf("default-src 'self'; script-src 'self' 'unsafe-inline'; img-src https: *")
  }
  var cspReport by remember { mutableStateOf<CspAuditReport?>(null) }

  var pemInput by remember { mutableStateOf("") }
  var pemReport by remember { mutableStateOf<PemCertReport?>(null) }
  var pemError by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // 17. TOTP 2FA Authenticator & otpauth:// URI Verifier
    NeonGlassCard(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      glowAccent = vpnColors.telemetryCyan,
      secondaryAccent = vpnColors.protectedGreen
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.LockClock,
            contentDescription = null,
            tint = vpnColors.telemetryCyan,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "2FA TOTP Authenticator & Key Verifier",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Verify RFC 6238 TOTP Base32 secrets or otpauth://totp URIs completely offline.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = totpInput,
            onValueChange = {
              totpInput = it
              totpError = null
              totpCopied = false
            },
            placeholder = { Text("Base32 secret or otpauth://totp/...") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("totp_secret_input"),
            shape = MaterialTheme.shapes.small
          )
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              totpCopied = false
              CyberForensicsTools.generateTotpReport(totpInput)
                .onSuccess {
                  totpReport = it
                  totpError = null
                }
                .onFailure {
                  totpReport = null
                  totpError = it.message
                }
            },
            enabled = totpInput.isNotBlank(),
            modifier = Modifier.testTag("totp_generate_button")
          ) {
            Text("Generate")
          }
        }
        totpError?.let { err ->
          Spacer(modifier = Modifier.height(6.dp))
          Text(text = err, style = MaterialTheme.typography.labelSmall, color = vpnColors.dangerCrimson)
        }
        totpReport?.let { report ->
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("totp_result_card"),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, vpnColors.protectedGreen.copy(alpha = 0.5f))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${report.issuer} (${report.accountLabel})",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onBackground,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = report.code.chunked(3).joinToString(" "),
                  style = MaterialTheme.typography.headlineSmall,
                  fontFamily = FontFamily.Monospace,
                  fontWeight = FontWeight.Bold,
                  color = vpnColors.protectedGreen
                )
                Text(
                  text = "${report.algorithm} • ${report.keyBitStrength}-bit • ${report.secondsRemaining}s left${if (totpCopied) " • Copied" else ""}",
                  style = MaterialTheme.typography.labelSmall,
                  color = vpnColors.telemetryCyan
                )
              }
              IconButton(
                onClick = {
                  clipboard.setText(AnnotatedString(report.code))
                  totpCopied = true
                },
                modifier = Modifier.testTag("totp_copy_button")
              ) {
                Icon(
                  imageVector = Icons.Rounded.ContentCopy,
                  contentDescription = "Copy TOTP code",
                  tint = vpnColors.telemetryCyan,
                  modifier = Modifier.size(20.dp)
                )
              }
            }
          }
        }
      }
    }

    // 18. Content-Security-Policy (CSP) Hardening Grader
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Policy,
            contentDescription = null,
            tint = vpnColors.warningAmber,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "CSP Policy & XSS Posture Grader",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Audit web Content-Security-Policy headers for unsafe-inline, unsafe-eval, and clickjacking gaps.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = cspInput,
          onValueChange = { cspInput = it },
          placeholder = { Text("default-src 'self'; script-src 'self'") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("csp_policy_input"),
          shape = MaterialTheme.shapes.small
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
          onClick = { cspReport = CyberForensicsTools.analyzeCspPolicy(cspInput) },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("csp_grade_button")
        ) {
          Text("Audit CSP Policy")
        }
        cspReport?.let { report ->
          val accent = when {
            report.score >= 85 -> vpnColors.protectedGreen
            report.score >= 60 -> vpnColors.warningAmber
            else -> vpnColors.dangerCrimson
          }
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("csp_result_card"),
            shape = RoundedCornerShape(10.dp),
            color = accent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Grade ${report.grade} (${report.score}/100) • ${report.directiveCount} directives",
                style = MaterialTheme.typography.titleSmall,
                color = accent
              )
              report.warnings.forEach { warn ->
                Text(
                  text = "• $warn",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
              report.strengths.forEach { ok ->
                Text(
                  text = "✓ $ok",
                  style = MaterialTheme.typography.labelSmall,
                  color = vpnColors.protectedGreen
                )
              }
            }
          }
        }
      }
    }

    // 19. X.509 / PEM Certificate Decoder & HPKP Pin Inspector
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
            text = "X.509 / PEM Certificate & Pin Inspector",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Decode any Base64 PEM certificate locally to extract Subject, Validity, and SHA-256 SPKI pins.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = pemInput,
          onValueChange = {
            pemInput = it
            pemError = null
          },
          placeholder = { Text("-----BEGIN CERTIFICATE-----...") },
          maxLines = 4,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("pem_cert_input"),
          shape = MaterialTheme.shapes.small
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
          onClick = {
            CyberForensicsTools.inspectPemCertificate(pemInput)
              .onSuccess {
                pemReport = it
                pemError = null
              }
              .onFailure {
                pemReport = null
                pemError = it.message
              }
          },
          enabled = pemInput.isNotBlank(),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("pem_inspect_button")
        ) {
          Text("Decode Certificate")
        }
        pemError?.let { err ->
          Spacer(modifier = Modifier.height(6.dp))
          Text(text = err, style = MaterialTheme.typography.labelSmall, color = vpnColors.dangerCrimson)
        }
        pemReport?.let { cert ->
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("pem_result_card"),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
              1.dp,
              if (cert.isCurrentlyValid) vpnColors.protectedGreen.copy(alpha = 0.45f)
              else vpnColors.warningAmber.copy(alpha = 0.55f)
            )
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Subject: ${cert.subjectDn}",
                style = MaterialTheme.typography.labelMedium,
                color = vpnColors.protectedGreen
              )
              Text(
                text = "Issuer: ${cert.issuerDn} • ${cert.sigAlgName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "Valid: ${cert.validFrom} -> ${cert.validUntil}",
                style = MaterialTheme.typography.labelSmall,
                color = vpnColors.telemetryCyan
              )
              Text(
                text = "Pin: ${cert.hpkpPinSha256}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }
    }
  }
}
