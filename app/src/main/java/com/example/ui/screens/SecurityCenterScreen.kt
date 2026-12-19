package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyBitcoin
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Https
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phishing
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.firebase.CloudSecurityAudit
import com.example.firebase.CloudSpeedBenchmark
import com.example.firebase.UiState
import com.example.model.CryptoHashReport
import com.example.model.DnsAction
import com.example.model.DnsLogEntry
import com.example.model.DnsResolverOption
import com.example.model.DohLookupReport
import com.example.model.DomainCheckResult
import com.example.model.HostStabilityReport
import com.example.model.HttpSecurityHeaderReport
import com.example.model.LanGatewayInfo
import com.example.model.NetworkSecurityAudit
import com.example.model.PassphraseAuditReport
import com.example.model.PortScanReport
import com.example.model.SpeedBenchmarkResult
import com.example.model.SubnetAnalysisReport
import com.example.model.SubscriptionTier
import com.example.model.TlsCertReport
import com.example.model.UrlSafetyReport
import com.example.model.VpnProtocol
import com.example.model.VpnSettingsState
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.example.data.CyberForensicsTools
import com.example.ui.components.AdvancedCyberToolkitCard
import com.example.ui.components.CyberForensicsCard
import com.example.ui.components.CyberToolkitSection
import com.example.ui.components.HyperCyberProCard
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.SecurityScoreGauge
import com.example.ui.theme.LocalVpnColors
import com.example.vpn.ThreatBlocklist
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecurityCenterScreen(
  settings: VpnSettingsState,
  networkAudit: NetworkSecurityAudit,
  dnsLogs: List<DnsLogEntry>,
  diagnosticResult: String?,
  isRunningDiagnostic: Boolean,
  speedBenchmark: SpeedBenchmarkResult?,
  isRunningSpeedTest: Boolean,
  domainCheckResult: DomainCheckResult?,
  isInspectingDomain: Boolean,
  dnsLatencies: Map<DnsResolverOption, Int?>,
  isProbingDns: Boolean,
  cloudAuditsState: UiState<List<CloudSecurityAudit>>,
  cloudSpeedTestsState: UiState<List<CloudSpeedBenchmark>>,
  onRunDiagnostic: () -> Unit,
  onRunSpeedTest: () -> Unit,
  onDeleteCloudSpeedTest: (String) -> Unit,
  onInspectDomain: (String) -> Unit,
  onProbeDnsResolvers: () -> Unit,
  onShareDiagnosticReport: () -> Unit,
  onSaveCloudAudit: () -> Unit,
  onDeleteCloudAudit: (String) -> Unit,
  onRepairWifi: () -> Unit,
  onOpenSystemVpnSettings: () -> Unit,
  onSetMalwareShield: (Boolean) -> Unit,
  onSetPhishingGuard: (Boolean) -> Unit,
  onSetAdTrackerBlocker: (Boolean) -> Unit,
  onSetCryptoMinerGuard: (Boolean) -> Unit,
  onSetSocialTrackerBlocker: (Boolean) -> Unit,
  onSetFamilySafeFilter: (Boolean) -> Unit,
  onSetDohEncryptedDns: (Boolean) -> Unit,
  onSetKillSwitch: (Boolean) -> Unit,
  onSetDnsLeakProtection: (Boolean) -> Unit,
  onSetIpv6LeakGuard: (Boolean) -> Unit,
  onSetProtocol: (VpnProtocol) -> Unit,
  onSetDnsResolver: (DnsResolverOption) -> Unit,
  onAddBlockedDomain: (String) -> Unit,
  onRemoveBlockedDomain: (String) -> Unit,
  onAddAllowedDomain: (String) -> Unit,
  onRemoveAllowedDomain: (String) -> Unit,
  onClearLogs: () -> Unit,
  modifier: Modifier = Modifier,
  lanGatewayInfo: LanGatewayInfo = LanGatewayInfo("none", emptyList(), "Auto", emptyList(), "None"),
  portScanReport: PortScanReport? = null,
  isScanningPorts: Boolean = false,
  tlsCertReport: TlsCertReport? = null,
  isInspectingTls: Boolean = false,
  hostStabilityReport: HostStabilityReport? = null,
  isProbingStability: Boolean = false,
  generatedPassphrase: String = "",
  onRefreshLanGateway: () -> Unit = {},
  onScanHostPorts: (String) -> Unit = {},
  onInspectTlsCertificate: (String) -> Unit = {},
  onRunHostStabilityProbe: (String) -> Unit = {},
  onGeneratePassphrase: (Int, Boolean) -> Unit = { _, _ -> },
  onAddStarterBlocklistPack: (List<String>, String) -> Unit = { _, _ -> },
  isCloudEnabled: Boolean = true,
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
  var customDomainInput by remember { mutableStateOf("") }
  var domainInspectorInput by remember { mutableStateOf("") }
  var showBlockedLogsOnly by remember { mutableStateOf(false) }
  var dnsLogSearchQuery by remember { mutableStateOf("") }
  var csvExportedNotice by remember { mutableStateOf(false) }

  val displayedLogs = remember(dnsLogs, showBlockedLogsOnly, dnsLogSearchQuery) {
    val cleanQuery = dnsLogSearchQuery.trim().lowercase()
    dnsLogs
      .asSequence()
      .filter { !showBlockedLogsOnly || it.action != DnsAction.ALLOWED }
      .filter { cleanQuery.isEmpty() || it.domain.lowercase().contains(cleanQuery) }
      .take(40)
      .toList()
  }

  val firewallStats = remember(dnsLogs) {
    val blocked = dnsLogs.count { it.action != DnsAction.ALLOWED }
    val allowed = dnsLogs.size - blocked
    val malware = dnsLogs.count { it.action == DnsAction.BLOCKED_MALWARE }
    val phishing = dnsLogs.count { it.action == DnsAction.BLOCKED_PHISHING }
    val trackers = dnsLogs.count {
      it.action == DnsAction.BLOCKED_TRACKER || it.action == DnsAction.BLOCKED_SOCIAL
    }
    val crypto = dnsLogs.count { it.action == DnsAction.BLOCKED_CRYPTO }
    listOf(allowed, blocked, malware, phishing, trackers, crypto)
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 680.dp)
        .fillMaxSize()
        .testTag("security_center_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Hero Security Vault Score & Deep Forensics Card
      item {
        NeonGlassCard(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          glowAccent = vpnColors.protectedGreen,
          secondaryAccent = vpnColors.telemetryCyan
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            Image(
              painter = painterResource(id = R.drawable.img_security_shield),
              contentDescription = "Security Shield Vault",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .matchParentSize()
                .alpha(0.24f)
            )
            Box(
              modifier = Modifier
                .matchParentSize()
                .background(
                  Brush.horizontalGradient(
                    colors = listOf(
                      MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                      MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                    )
                  )
                )
            )

            Column(modifier = Modifier.padding(18.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
              ) {
                SecurityScoreGauge(score = networkAudit.securityScore)
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Security Perimeter",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = networkAudit.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = vpnColors.telemetryCyan
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = "${networkAudit.activeProtectionsCount}/${networkAudit.totalProtectionsCount} active shields • ${networkAudit.transportLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    text = "IF: ${networkAudit.interfaceName} • MTU ${networkAudit.mtu} • DNS: ${networkAudit.underlyingDnsLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  if (networkAudit.linkDownstreamMbps > 0 || networkAudit.isPrivateDnsActive) {
                    val pDns = if (networkAudit.isPrivateDnsActive) {
                      " • PrivateDNS: ${networkAudit.privateDnsServer ?: "Auto"}"
                    } else ""
                    Text(
                      text = "Link: ↓${networkAudit.linkDownstreamMbps}Mbps / ↑${networkAudit.linkUpstreamMbps}Mbps$pDns",
                      style = MaterialTheme.typography.labelSmall,
                      color = vpnColors.protectedGreen
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(14.dp))

              networkAudit.recommendations.forEach { rec ->
                Row(
                  modifier = Modifier.padding(vertical = 3.dp),
                  verticalAlignment = Alignment.Top
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (networkAudit.securityScore >= 85) vpnColors.protectedGreen else vpnColors.warningAmber,
                    modifier = Modifier
                      .padding(top = 2.dp)
                      .size(14.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = rec,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }

              Spacer(modifier = Modifier.height(12.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                NeonGradientButton(
                  onClick = onRunDiagnostic,
                  enabled = !isRunningDiagnostic,
                  gradientColors = listOf(vpnColors.telemetryCyan, vpnColors.electricBlue),
                  glowColor = vpnColors.telemetryCyan,
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("run_security_audit_button")
                ) {
                  if (isRunningDiagnostic) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(16.dp),
                      strokeWidth = 2.dp,
                      color = MaterialTheme.colorScheme.onPrimary
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Rounded.Security,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onPrimary,
                      modifier = Modifier.size(18.dp)
                    )
                  }
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Live Audit",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary
                  )
                }

                OutlinedButton(
                  onClick = onRepairWifi,
                  modifier = Modifier.testTag("repair_wifi_security_button")
                ) {
                  Text("Fix Wi-Fi")
                }

                OutlinedButton(
                  onClick = onOpenSystemVpnSettings,
                  modifier = Modifier.testTag("system_vpn_settings_button")
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Always-On")
                }
              }

              Spacer(modifier = Modifier.height(8.dp))

              OutlinedButton(
                onClick = onShareDiagnosticReport,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("export_security_report_button")
              ) {
                Icon(
                  imageVector = Icons.Rounded.Share,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export Security & Telemetry Report")
              }

              if (!diagnosticResult.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = vpnColors.telemetryCyanContainer,
                  border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.45f))
                ) {
                  Text(
                    text = diagnosticResult,
                    style = MaterialTheme.typography.labelMedium,
                    color = vpnColors.telemetryCyan,
                    modifier = Modifier.padding(10.dp)
                  )
                }
              }
            }
          }
        }
      }

      // Live HTTPS Speed, Latency & Jitter Benchmark + Cloud History
      item {
        NeonGlassCard(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          glowAccent = vpnColors.telemetryCyan,
          secondaryAccent = vpnColors.accentMagenta
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
              ) {
                Icon(
                  imageVector = Icons.Rounded.Speed,
                  contentDescription = null,
                  tint = vpnColors.telemetryCyan,
                  modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                  Text(
                    text = "Live Speed & Jitter Benchmark",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                  Text(
                    text = "Real HTTPS throughput & TCP handshake jitter synced to Cloud",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
              NeonGradientButton(
                onClick = onRunSpeedTest,
                enabled = !isRunningSpeedTest,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                gradientColors = listOf(vpnColors.telemetryCyan, vpnColors.electricBlue),
                glowColor = vpnColors.telemetryCyan,
                modifier = Modifier.testTag("run_speed_test_button")
              ) {
                if (isRunningSpeedTest) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                  )
                } else {
                  Text(
                    text = "Run Test",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary
                  )
                }
              }
            }

            if (speedBenchmark != null) {
              Spacer(modifier = Modifier.height(12.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column {
                  Text("THROUGHPUT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(
                    text = String.format(Locale.US, "%.1f Mbps", speedBenchmark.downloadMbps),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = vpnColors.protectedGreen
                  )
                }
                Column {
                  Text("PING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(
                    text = "${speedBenchmark.latencyMs} ms",
                    style = MaterialTheme.typography.titleLarge,
                    color = vpnColors.telemetryCyan
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text("JITTER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(
                    text = "${speedBenchmark.jitterMs} ms",
                    style = MaterialTheme.typography.titleLarge,
                    color = vpnColors.warningAmber
                  )
                }
              }
            }

            if (cloudSpeedTestsState is UiState.Success && cloudSpeedTestsState.data.isNotEmpty()) {
              Spacer(modifier = Modifier.height(10.dp))
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Recent Cloud Speed History",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.height(6.dp))
              cloudSpeedTestsState.data.take(3).forEach { bench ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "${String.format(Locale.US, "%.1f", bench.downloadMbps)} Mbps • ${bench.latencyMs}ms (jit ${bench.jitterMs}ms) • ${bench.serverLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  IconButton(
                    onClick = { onDeleteCloudSpeedTest(bench.id) },
                    modifier = Modifier.testTag("delete_speed_${bench.id}")
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = "Delete speed test",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp)
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Interactive Domain Threat Inspector & Live Firewall Tester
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
                imageVector = Icons.AutoMirrored.Rounded.ManageSearch,
                contentDescription = null,
                tint = vpnColors.telemetryCyan,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Domain Threat Inspector & DNS Lookup",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Test any domain against TANMAY threat feeds & live DNS resolution.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedTextField(
                value = domainInspectorInput,
                onValueChange = { domainInspectorInput = it },
                placeholder = { Text("e.g. coinhive.com or doubleclick.net") },
                singleLine = true,
                modifier = Modifier
                  .weight(1f)
                  .testTag("domain_inspector_input"),
                shape = MaterialTheme.shapes.small
              )
              Spacer(modifier = Modifier.width(8.dp))
              Button(
                onClick = { onInspectDomain(domainInspectorInput) },
                enabled = !isInspectingDomain && domainInspectorInput.isNotBlank(),
                modifier = Modifier.testTag("inspect_domain_button")
              ) {
                if (isInspectingDomain) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                  Text("Test")
                }
              }
            }

            if (domainCheckResult != null) {
              val isAllowed = domainCheckResult.action == DnsAction.ALLOWED
              val badgeColor = if (isAllowed) vpnColors.protectedGreen else vpnColors.dangerCrimson
              Spacer(modifier = Modifier.height(10.dp))
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = badgeColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = domainCheckResult.domain,
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onBackground,
                      modifier = Modifier.weight(1f)
                    )
                    Text(
                      text = domainCheckResult.action.name,
                      style = MaterialTheme.typography.labelSmall,
                      color = badgeColor
                    )
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = domainCheckResult.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  if (domainCheckResult.resolvedIps.isNotEmpty()) {
                    Text(
                      text = "IPs (${domainCheckResult.lookupMs}ms): ${domainCheckResult.resolvedIps.joinToString(", ")}",
                      style = MaterialTheme.typography.labelSmall,
                      color = vpnColors.telemetryCyan
                    )
                  }
                  Spacer(modifier = Modifier.height(8.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                      onClick = { onAddBlockedDomain(domainCheckResult.domain) },
                      modifier = Modifier.testTag("inspector_block_btn")
                    ) {
                      Text("Block Rule")
                    }
                    OutlinedButton(
                      onClick = { onAddAllowedDomain(domainCheckResult.domain) },
                      modifier = Modifier.testTag("inspector_allow_btn")
                    ) {
                      Text("Whitelist")
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 10-Layer Active Threat & Leak Shields
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = "10-Layer Threat & Leak Protection",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))

            SecurityToggleRow(
              icon = Icons.Rounded.Https,
              title = "DNS-over-HTTPS (DoH RFC 8484)",
              subtitle = "Encrypts DNS lookups inside HTTPS TLS requests via ${settings.dnsResolver.displayName}",
              checked = settings.dohEncryptedDnsEnabled,
              onCheckedChange = onSetDohEncryptedDns,
              accent = vpnColors.telemetryCyan,
              testTag = "switch_doh_dns"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            SecurityToggleRow(
              icon = Icons.Rounded.BugReport,
              title = "Malware & C2 Guard",
              subtitle = "Blocks malicious hosts, ransomware drops, and C2 beacons",
              checked = settings.malwareShieldEnabled,
              onCheckedChange = onSetMalwareShield,
              accent = vpnColors.protectedGreen,
              testTag = "switch_malware_shield"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            SecurityToggleRow(
              icon = Icons.Rounded.CurrencyBitcoin,
              title = "Crypto-Miner & Webminer Guard",
              subtitle = "Drops browser cryptojacking and unauthorized mining pools",
              checked = settings.cryptoMinerGuardEnabled,
              onCheckedChange = onSetCryptoMinerGuard,
              accent = vpnColors.warningAmber,
              testTag = "switch_crypto_miner"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            SecurityToggleRow(
              icon = Icons.Rounded.Phishing,
              title = "Phishing & Scam Guard",
              subtitle = "Intercepts credential harvesting and deceptive domains",
              checked = settings.phishingGuardEnabled,
              onCheckedChange = onSetPhishingGuard,
              accent = vpnColors.protectedGreen,
              testTag = "switch_phishing_guard"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            SecurityToggleRow(
              icon = Icons.Rounded.VisibilityOff,
              title = "Ad & Tracker Blocker",
              subtitle = "Strips third-party telemetry, ad networks, and analytics pixels",
              checked = settings.adTrackerBlockerEnabled,
              onCheckedChange = onSetAdTrackerBlocker,
              accent = vpnColors.telemetryCyan,
              testTag = "switch_ad_blocker"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            SecurityToggleRow(
              icon = Icons.Rounded.Share,
              title = "Social Pixel & SDK Blocker",
              subtitle = "Blocks cross-site social tracking beacons (Meta, TikTok, Snap, X)",
              checked = settings.socialTrackerBlockerEnabled,
              onCheckedChange = onSetSocialTrackerBlocker,
              accent = vpnColors.accentMagenta,
              testTag = "switch_social_blocker"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            SecurityToggleRow(
              icon = Icons.Rounded.FamilyRestroom,
              title = "Family SafeDNS Content Filter",
              subtitle = "Blocks adult & gambling domains across device apps",
              checked = settings.familySafeFilterEnabled,
              onCheckedChange = onSetFamilySafeFilter,
              accent = vpnColors.protectedGreen,
              testTag = "switch_family_filter"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            SecurityToggleRow(
              icon = Icons.Rounded.Block,
              title = "VPN Kill Switch",
              subtitle = "Disables bypass routing so apps cannot evade the active VPN tunnel",
              checked = settings.killSwitchEnabled,
              onCheckedChange = onSetKillSwitch,
              accent = vpnColors.warningAmber,
              testTag = "switch_kill_switch"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            SecurityToggleRow(
              icon = Icons.Rounded.Dns,
              title = "DNS Leak Protection",
              subtitle = "Forces all device DNS queries inside the protected 10.8.0.1 tunnel",
              checked = settings.dnsLeakProtectionEnabled,
              onCheckedChange = onSetDnsLeakProtection,
              accent = vpnColors.telemetryCyan,
              testTag = "switch_dns_leak"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            SecurityToggleRow(
              icon = Icons.Rounded.Policy,
              title = "IPv6 Leak Guard",
              subtitle = "Captures IPv6 DNS routes inside the VPN tunnel to stop dual-stack leaks",
              checked = settings.ipv6LeakGuardEnabled,
              onCheckedChange = onSetIpv6LeakGuard,
              accent = vpnColors.telemetryCyan,
              testTag = "switch_ipv6_guard"
            )
          }
        }
      }

      // Protocol & Cipher Selector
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
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = vpnColors.telemetryCyan,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "VPN Tunnel Protocol",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
              )
            }
            Spacer(modifier = Modifier.height(10.dp))

            VpnProtocol.entries.forEach { proto ->
              val selected = settings.protocol == proto
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 4.dp)
                  .clip(MaterialTheme.shapes.small)
                  .clickable { onSetProtocol(proto) }
                  .testTag("protocol_option_${proto.name}"),
                shape = MaterialTheme.shapes.small,
                color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(
                  1.dp,
                  if (selected) vpnColors.telemetryCyan else MaterialTheme.colorScheme.outline
                )
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  RadioButton(selected = selected, onClick = { onSetProtocol(proto) })
                  Spacer(modifier = Modifier.width(8.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Text(
                        text = proto.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                      )
                      Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = vpnColors.protectedGreen.copy(alpha = 0.16f)
                      ) {
                        Text(
                          text = "FREE",
                          style = MaterialTheme.typography.labelSmall,
                          color = vpnColors.protectedGreen,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                      }
                    }
                    Text(
                      text = "${proto.cipherSuite} • Port ${proto.defaultPort}",
                      style = MaterialTheme.typography.labelSmall,
                      color = vpnColors.telemetryCyan
                    )
                    Text(
                      text = proto.summary,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Encrypted Upstream DNS Resolver
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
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
                text = "Upstream Security DNS & DoH Resolver",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
              )
              OutlinedButton(
                onClick = onProbeDnsResolvers,
                enabled = !isProbingDns,
                modifier = Modifier.testTag("probe_dns_button")
              ) {
                if (isProbingDns) {
                  CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                } else {
                  Text("Ping DNS")
                }
              }
            }
            Spacer(modifier = Modifier.height(8.dp))

            DnsResolverOption.entries.forEach { resolver ->
              val selected = settings.dnsResolver == resolver
              val latencyMs = dnsLatencies[resolver]
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 4.dp)
                  .clip(MaterialTheme.shapes.small)
                  .clickable { onSetDnsResolver(resolver) }
                  .testTag("dns_option_${resolver.id}"),
                shape = MaterialTheme.shapes.small,
                color = if (selected) vpnColors.protectedGreenContainer.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(
                  1.dp,
                  if (selected) vpnColors.protectedGreen else MaterialTheme.colorScheme.outline
                )
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  RadioButton(selected = selected, onClick = { onSetDnsResolver(resolver) })
                  Spacer(modifier = Modifier.width(8.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Text(
                        text = resolver.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                      )
                      Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        if (latencyMs != null) {
                          val pingColor = when {
                            latencyMs < 60 -> vpnColors.protectedGreen
                            latencyMs < 140 -> vpnColors.telemetryCyan
                            else -> vpnColors.warningAmber
                          }
                          Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = pingColor.copy(alpha = 0.16f)
                          ) {
                            Text(
                              text = "${latencyMs}ms",
                              style = MaterialTheme.typography.labelSmall,
                              color = pingColor,
                              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                          }
                        }
                        Text(
                          text = resolver.primaryIp,
                          style = MaterialTheme.typography.labelMedium,
                          color = vpnColors.protectedGreen
                        )
                      }
                    }
                    Text(
                      text = resolver.description,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Custom Firewall Blocklist & Whitelist Rules
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = "Custom Firewall Blocklist & Whitelist",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Add any hostname to explicitly block or whitelist inside the DNS tunnel.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
              value = customDomainInput,
              onValueChange = { customDomainInput = it },
              placeholder = { Text("domain-rule.com") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_domain_input"),
              shape = MaterialTheme.shapes.small
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Button(
                onClick = {
                  onAddBlockedDomain(customDomainInput)
                  customDomainInput = ""
                },
                modifier = Modifier
                  .weight(1f)
                  .testTag("add_custom_domain_button")
              ) {
                Icon(imageVector = Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Block Host")
              }
              OutlinedButton(
                onClick = {
                  onAddAllowedDomain(customDomainInput)
                  customDomainInput = ""
                },
                modifier = Modifier
                  .weight(1f)
                  .testTag("add_allowed_domain_button")
              ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Whitelist")
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              OutlinedButton(
                onClick = {
                  onAddStarterBlocklistPack(
                    ThreatBlocklist.telemetryStarterPack,
                    "Telemetry Starter Pack"
                  )
                },
                modifier = Modifier.testTag("add_telemetry_pack_btn")
              ) {
                Text("+ Telemetry Pack")
              }
              OutlinedButton(
                onClick = {
                  onAddStarterBlocklistPack(
                    ThreatBlocklist.webminerStarterPack,
                    "Webminer Starter Pack"
                  )
                },
                modifier = Modifier.testTag("add_webminer_pack_btn")
              ) {
                Text("+ Webminer Pack")
              }
              OutlinedButton(
                onClick = {
                  onAddStarterBlocklistPack(
                    ThreatBlocklist.malwareStarterPack,
                    "Malware & C2 Starter Pack"
                  )
                },
                modifier = Modifier.testTag("add_malware_pack_btn")
              ) {
                Text("+ Malware Pack")
              }
              OutlinedButton(
                onClick = {
                  onAddStarterBlocklistPack(
                    ThreatBlocklist.socialStarterPack,
                    "Social Pixel Starter Pack"
                  )
                },
                modifier = Modifier.testTag("add_social_pack_btn")
              ) {
                Text("+ Social Pack")
              }
            }

            if (settings.customBlockedDomains.isNotEmpty()) {
              Spacer(modifier = Modifier.height(10.dp))
              Text("Blocked Hosts", style = MaterialTheme.typography.labelMedium, color = vpnColors.dangerCrimson)
              Spacer(modifier = Modifier.height(4.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                settings.customBlockedDomains.sorted().forEach { domain ->
                  InputChip(
                    selected = true,
                    onClick = { onRemoveBlockedDomain(domain) },
                    label = { Text(domain, style = MaterialTheme.typography.labelSmall) },
                    trailingIcon = {
                      Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove $domain",
                        modifier = Modifier.size(16.dp)
                      )
                    }
                  )
                }
              }
            }

            if (settings.customAllowedDomains.isNotEmpty()) {
              Spacer(modifier = Modifier.height(10.dp))
              Text("Whitelisted Hosts", style = MaterialTheme.typography.labelMedium, color = vpnColors.protectedGreen)
              Spacer(modifier = Modifier.height(4.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                settings.customAllowedDomains.sorted().forEach { domain ->
                  InputChip(
                    selected = true,
                    onClick = { onRemoveAllowedDomain(domain) },
                    label = { Text(domain, style = MaterialTheme.typography.labelSmall) },
                    trailingIcon = {
                      Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove $domain",
                        modifier = Modifier.size(16.dp)
                      )
                    }
                  )
                }
              }
            }
          }
        }
      }

      // Cyber Security Toolkit
      item {
        CyberToolkitSection(
          lanGatewayInfo = lanGatewayInfo,
          portScanReport = portScanReport,
          isScanningPorts = isScanningPorts,
          tlsCertReport = tlsCertReport,
          isInspectingTls = isInspectingTls,
          hostStabilityReport = hostStabilityReport,
          isProbingStability = isProbingStability,
          generatedPassphrase = generatedPassphrase,
          onRefreshLanGateway = onRefreshLanGateway,
          onScanHostPorts = onScanHostPorts,
          onInspectTlsCertificate = onInspectTlsCertificate,
          onRunHostStabilityProbe = onRunHostStabilityProbe,
          onGeneratePassphrase = onGeneratePassphrase,
          passphraseAudit = passphraseAudit,
          onAuditCustomPassphrase = onAuditCustomPassphrase,
          subnetReport = subnetReport,
          onAnalyzeSubnet = onAnalyzeSubnet,
          dohLookupReport = dohLookupReport,
          isLookingUpDoh = isLookingUpDoh,
          onRunDohLookup = onRunDohLookup,
          httpHeaderReport = httpHeaderReport,
          isAuditingHeaders = isAuditingHeaders,
          onInspectHttpHeaders = onInspectHttpHeaders,
          urlSafetyReport = urlSafetyReport,
          onInspectUrlSafety = onInspectUrlSafety,
          cryptoHashReport = cryptoHashReport,
          onComputeSecurityHashes = onComputeSecurityHashes
        )
      }

      // Extended Security Engineering Toolkit (Tools 11-16)
      item {
        AdvancedCyberToolkitCard()
      }

      // Forensics, 2FA TOTP, CSP & X.509 Inspector (Tools 17-19)
      item {
        CyberForensicsCard()
      }

      // Hyper Cyber Pro Suite (Tools 20-27)
      item {
        HyperCyberProCard()
      }

      if (isCloudEnabled) {
        // Cloud Security Audit History (Firestore)
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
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
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Cloud Security Audit Log",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                  Text(
                    text = "Synced per-device Wi-Fi & tunnel checks in Firestore",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                OutlinedButton(
                  onClick = onSaveCloudAudit,
                  modifier = Modifier.testTag("save_cloud_audit_button")
                ) {
                  Text("Save Snapshot")
                }
              }
              Spacer(modifier = Modifier.height(10.dp))

            when (cloudAuditsState) {
              is UiState.Loading -> {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(vertical = 8.dp)
                ) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Syncing cloud security audits...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }

              is UiState.Error -> {
                Text(
                  text = cloudAuditsState.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = vpnColors.dangerCrimson
                )
              }

              is UiState.Success -> {
                val audits = cloudAuditsState.data
                if (audits.isEmpty()) {
                  Text(
                    text = "No cloud audit snapshots yet. Tap Save Snapshot or Live Audit to record one.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                } else {
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    audits.take(5).forEach { audit ->
                      val dateText = remember(audit.createdAt, audit.updatedAt) {
                        val ts = audit.createdAt ?: audit.updatedAt
                        if (ts != null) {
                          SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(ts.toDate())
                        } else {
                          "Syncing..."
                        }
                      }
                      Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                      ) {
                        Row(
                          modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                          verticalAlignment = Alignment.CenterVertically
                        ) {
                          Column(modifier = Modifier.weight(1f)) {
                            Text(
                              text = "${audit.transportLabel} • Score ${audit.securityScore}/100",
                              style = MaterialTheme.typography.labelLarge,
                              color = if (audit.securityScore >= 85) vpnColors.protectedGreen else vpnColors.warningAmber
                            )
                            Text(
                              text = "$dateText • DNS: ${audit.underlyingDnsLabel}",
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis
                            )
                          }
                          IconButton(
                            onClick = { onDeleteCloudAudit(audit.id) },
                            modifier = Modifier.testTag("delete_cloud_audit_${audit.id}")
                          ) {
                            Icon(
                              imageVector = Icons.Rounded.DeleteOutline,
                              contentDescription = "Delete cloud audit",
                              tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
        }
      }

      // Live DNS & Threat Inspection Analytics + Log Search Header
      item {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "Live DNS & Threat Log",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "${dnsLogs.size} recent queries • ${firewallStats[1]} blocked • ${firewallStats[0]} allowed",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              FilterChip(
                selected = showBlockedLogsOnly,
                onClick = { showBlockedLogsOnly = !showBlockedLogsOnly },
                modifier = Modifier.testTag("blocked_logs_only_chip"),
                label = { Text("Blocked Only") }
              )
              if (dnsLogs.isNotEmpty()) {
                IconButton(
                  onClick = {
                    val csv = CyberForensicsTools.exportDnsLogsToCsv(dnsLogs)
                    clipboardManager.setText(AnnotatedString(csv))
                    csvExportedNotice = true
                  },
                  modifier = Modifier.testTag("export_dns_csv_button")
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Export DNS logs as CSV",
                    tint = vpnColors.telemetryCyan
                  )
                }
              }
              IconButton(
                onClick = onClearLogs,
                modifier = Modifier.testTag("clear_logs_button")
              ) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "Clear logs",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }

          if (csvExportedNotice) {
            Text(
              text = "Copied ${dnsLogs.size} DNS log row(s) as CSV to clipboard.",
              style = MaterialTheme.typography.labelSmall,
              color = vpnColors.protectedGreen,
              modifier = Modifier.testTag("dns_csv_exported_label")
            )
          }

          if (dnsLogs.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Surface(shape = RoundedCornerShape(8.dp), color = vpnColors.dangerCrimsonContainer) {
                Text(
                  text = "Malware ${firewallStats[2]}",
                  style = MaterialTheme.typography.labelSmall,
                  color = vpnColors.dangerCrimson,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
              Surface(shape = RoundedCornerShape(8.dp), color = vpnColors.warningAmberContainer) {
                Text(
                  text = "Phishing ${firewallStats[3]}",
                  style = MaterialTheme.typography.labelSmall,
                  color = vpnColors.warningAmber,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
              Surface(shape = RoundedCornerShape(8.dp), color = vpnColors.telemetryCyanContainer) {
                Text(
                  text = "Trackers ${firewallStats[4]}",
                  style = MaterialTheme.typography.labelSmall,
                  color = vpnColors.telemetryCyan,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
              Surface(shape = RoundedCornerShape(8.dp), color = vpnColors.protectedGreenContainer) {
                Text(
                  text = "Crypto ${firewallStats[5]}",
                  style = MaterialTheme.typography.labelSmall,
                  color = vpnColors.protectedGreen,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = dnsLogSearchQuery,
            onValueChange = { dnsLogSearchQuery = it },
            placeholder = { Text("Filter DNS log by domain...") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("dns_log_search_input"),
            shape = MaterialTheme.shapes.small
          )
        }
      }

      if (displayedLogs.isEmpty()) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Connect the VPN Shield and browse to see live DNS security inspections here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      } else {
        items(displayedLogs, key = { it.id }) { entry ->
          DnsLogRow(entry = entry)
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun SecurityToggleRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  accent: Color,
  testTag: String
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = accent.copy(alpha = 0.14f),
      modifier = Modifier.size(40.dp)
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(20.dp)
        )
      }
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
    Spacer(modifier = Modifier.width(8.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag)
    )
  }
}

@Composable
private fun DnsLogRow(entry: DnsLogEntry) {
  val vpnColors = LocalVpnColors.current
  val isBlocked = entry.action != DnsAction.ALLOWED
  val badgeColor = if (isBlocked) vpnColors.dangerCrimson else vpnColors.protectedGreen
  val badgeLabel = when (entry.action) {
    DnsAction.ALLOWED -> "ALLOWED"
    DnsAction.BLOCKED_MALWARE -> "MALWARE"
    DnsAction.BLOCKED_PHISHING -> "PHISHING"
    DnsAction.BLOCKED_TRACKER -> "TRACKER"
    DnsAction.BLOCKED_CRYPTO -> "CRYPTO"
    DnsAction.BLOCKED_SOCIAL -> "SOCIAL"
    DnsAction.BLOCKED_FAMILY -> "FAMILY"
  }
  val timeText = remember(entry.timestampMs) {
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(entry.timestampMs))
  }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      1.dp,
      if (isBlocked) vpnColors.dangerCrimson.copy(alpha = 0.35f)
      else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    )
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = entry.domain,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "$timeText • via ${entry.resolverIp}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = badgeColor.copy(alpha = 0.16f)
      ) {
        Text(
          text = badgeLabel,
          style = MaterialTheme.typography.labelSmall,
          color = badgeColor,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
      }
    }
  }
}
