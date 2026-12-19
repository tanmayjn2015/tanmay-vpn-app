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
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import com.example.data.EmailDnsAuditReport
import com.example.data.HardeningSnippetsReport
import com.example.data.HyperCyberProTools
import com.example.data.IocExtractionReport
import com.example.data.Ipv6InspectorReport
import com.example.ui.theme.LocalVpnColors

@Composable
fun EmailDnsPolicySection() {
  val vpnColors = LocalVpnColors.current
  var spfInput by remember { mutableStateOf("v=spf1 include:_spf.google.com ~all") }
  var dmarcInput by remember { mutableStateOf("v=DMARC1; p=quarantine; rua=mailto:sec@example.com") }
  var dkimInput by remember { mutableStateOf("v=DKIM1; k=rsa; p=MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA0exampleKeyValueForTestingLengthOnly1234567890abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ") }
  var report by remember { mutableStateOf<EmailDnsAuditReport?>(null) }

  NeonGlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("email_dns_audit_card"),
    shape = MaterialTheme.shapes.medium,
    glowAccent = vpnColors.telemetryCyan,
    secondaryAccent = vpnColors.protectedGreen
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.MarkEmailRead, contentDescription = null, tint = vpnColors.telemetryCyan, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text("Email SPF / DMARC / DKIM Auditor", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
      }
      OutlinedTextField(
        value = spfInput,
        onValueChange = { spfInput = it },
        label = { Text("SPF TXT Record") },
        maxLines = 2,
        modifier = Modifier.fillMaxWidth().testTag("spf_record_input")
      )
      OutlinedTextField(
        value = dmarcInput,
        onValueChange = { dmarcInput = it },
        label = { Text("DMARC TXT Record") },
        maxLines = 2,
        modifier = Modifier.fillMaxWidth().testTag("dmarc_record_input")
      )
      OutlinedTextField(
        value = dkimInput,
        onValueChange = { dkimInput = it },
        label = { Text("DKIM TXT Record") },
        maxLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("dkim_record_input")
      )
      Button(
        onClick = { report = HyperCyberProTools.auditEmailDnsPolicy(spfInput, dmarcInput, dkimInput) },
        modifier = Modifier.fillMaxWidth().testTag("audit_email_dns_button")
      ) {
        Text("Audit Anti-Spoofing Defense")
      }
      report?.let { r ->
        val accent = when {
          r.defenseScore >= 80 -> vpnColors.protectedGreen
          r.defenseScore >= 50 -> vpnColors.warningAmber
          else -> vpnColors.dangerCrimson
        }
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("email_dns_result_box"),
          shape = RoundedCornerShape(10.dp),
          color = accent.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Spoofing Defense: ${r.defenseScore}/100", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accent)
            Text("SPF: ${r.spfStatus} • DMARC: ${r.dmarcStatus} • DKIM: ${r.dkimStatus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground)
            r.findings.forEach { f ->
              Text("• $f", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground)
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Ipv6InspectorSection() {
  val vpnColors = LocalVpnColors.current
  var ipInput by remember { mutableStateOf("2001:db8::1") }
  var report by remember { mutableStateOf<Ipv6InspectorReport?>(null) }
  var error by remember { mutableStateOf<String?>(null) }

  NeonGlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("ipv6_inspector_card"),
    shape = MaterialTheme.shapes.medium,
    glowAccent = vpnColors.electricBlue,
    secondaryAccent = vpnColors.telemetryCyan
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Lan, contentDescription = null, tint = vpnColors.electricBlue, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text("IPv6 Dual-Stack & Leak Inspector", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
      }
      OutlinedTextField(
        value = ipInput,
        onValueChange = { ipInput = it },
        label = { Text("IPv6 Address") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("ipv6_input")
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("2001:db8::1", "fe80::1", "fd00::42", "::1").forEach { sample ->
          FilterChip(selected = ipInput == sample, onClick = { ipInput = sample }, label = { Text(sample) })
        }
      }
      Button(
        onClick = {
          HyperCyberProTools.inspectIpv6Address(ipInput)
            .onSuccess {
              report = it
              error = null
            }.onFailure {
              report = null
              error = it.message
            }
        },
        modifier = Modifier.fillMaxWidth().testTag("inspect_ipv6_button")
      ) {
        Text("Expand & Check Leak Risk")
      }
      error?.let {
        Text(it, color = vpnColors.dangerCrimson, style = MaterialTheme.typography.bodySmall)
      }
      report?.let { r ->
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("ipv6_result_box"),
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.45f))
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Scope: ${r.scopeLabel} • Leak Risk: ${r.leakRisk}", style = MaterialTheme.typography.labelLarge, color = vpnColors.telemetryCyan)
            Text(r.expanded, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground)
            r.notes.forEach { n ->
              Text("• $n", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServerHardeningBuilderSection() {
  val vpnColors = LocalVpnColors.current
  val clipboard = LocalClipboardManager.current
  var domainInput by remember { mutableStateOf("example.com") }
  var selectedServer by remember { mutableStateOf("Nginx") }
  var copied by remember { mutableStateOf(false) }
  val report: HardeningSnippetsReport = remember(domainInput) {
    HyperCyberProTools.buildHardeningSnippets(domainInput)
  }
  val snippet = when (selectedServer) {
    "Apache" -> report.apacheSnippet
    "Cloudflare" -> report.cloudflareHeaders
    else -> report.nginxSnippet
  }

  NeonGlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("server_hardening_card"),
    shape = MaterialTheme.shapes.medium,
    glowAccent = vpnColors.protectedGreen,
    secondaryAccent = vpnColors.accentMagenta
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Code, contentDescription = null, tint = vpnColors.protectedGreen, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text("Security Header Hardening Builder", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
      }
      OutlinedTextField(
        value = domainInput,
        onValueChange = { domainInput = it; copied = false },
        label = { Text("Domain Name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("hardening_domain_input")
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("Nginx", "Apache", "Cloudflare").forEach { target ->
          FilterChip(
            selected = selectedServer == target,
            onClick = { selectedServer = target; copied = false },
            label = { Text(target) }
          )
        }
      }
      Surface(
        modifier = Modifier.fillMaxWidth().testTag("hardening_snippet_box"),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
      ) {
        Column(modifier = Modifier.padding(10.dp)) {
          Text(snippet, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground)
          Spacer(Modifier.height(8.dp))
          OutlinedButton(
            onClick = {
              clipboard.setText(AnnotatedString(snippet))
              copied = true
            },
            modifier = Modifier.fillMaxWidth().testTag("copy_hardening_snippet_button")
          ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy config snippet", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (copied) "Copied $selectedServer Config" else "Copy $selectedServer Config")
          }
        }
      }
    }
  }
}

@Composable
fun LogIocExtractorSection() {
  val vpnColors = LocalVpnColors.current
  var logInput by remember {
    mutableStateOf(
      "Blocked POST to 185.220.101.4 from admin@phish-check.org referencing evil-drop.xyz CVE-2024-3094 sha256=e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
    )
  }
  var report by remember { mutableStateOf<IocExtractionReport?>(null) }

  NeonGlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("ioc_extractor_card"),
    shape = MaterialTheme.shapes.medium,
    glowAccent = vpnColors.accentMagenta,
    secondaryAccent = vpnColors.dangerCrimson
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Radar, contentDescription = null, tint = vpnColors.accentMagenta, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text("Offline Threat Log IOC Extractor", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
      }
      OutlinedTextField(
        value = logInput,
        onValueChange = { logInput = it },
        label = { Text("Paste Firewall / Email / App Log") },
        minLines = 3,
        maxLines = 5,
        modifier = Modifier.fillMaxWidth().testTag("ioc_log_input")
      )
      Button(
        onClick = { report = HyperCyberProTools.extractIocsFromText(logInput) },
        modifier = Modifier.fillMaxWidth().testTag("extract_iocs_button")
      ) {
        Text("Extract IPs, Domains, Emails, Hashes & CVEs")
      }
      report?.let { r ->
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("ioc_result_box"),
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          border = BorderStroke(1.dp, vpnColors.accentMagenta.copy(alpha = 0.45f))
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Total IOCs Found: ${r.totalFound}", style = MaterialTheme.typography.labelLarge, color = vpnColors.accentMagenta)
            if (r.ipv4Addresses.isNotEmpty()) Text("IPv4 (${r.ipv4Addresses.size}): ${r.ipv4Addresses.joinToString()}", style = MaterialTheme.typography.labelSmall)
            if (r.domains.isNotEmpty()) Text("Domains (${r.domains.size}): ${r.domains.joinToString()}", style = MaterialTheme.typography.labelSmall)
            if (r.emails.isNotEmpty()) Text("Emails (${r.emails.size}): ${r.emails.joinToString()}", style = MaterialTheme.typography.labelSmall)
            if (r.cves.isNotEmpty()) Text("CVEs (${r.cves.size}): ${r.cves.joinToString()}", style = MaterialTheme.typography.labelSmall, color = vpnColors.dangerCrimson)
            if (r.hashes.isNotEmpty()) Text("Hashes (${r.hashes.size}): ${r.hashes.joinToString()}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    }
  }
}
