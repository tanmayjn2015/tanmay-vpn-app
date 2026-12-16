package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.model.NetworkSecurityAudit
import com.example.model.VpnConnectionState
import com.example.model.VpnServerNode
import com.example.model.VpnSettingsState
import com.example.model.VpnTelemetry
import com.example.ui.components.BandwidthSparklineChart
import com.example.ui.components.CyberPowerOrb
import com.example.ui.components.CyberRouteMapCanvas
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.formatBytes
import com.example.ui.components.formatDuration
import com.example.ui.components.formatSpeed
import com.example.ui.theme.LocalVpnColors
import kotlinx.coroutines.delay

@Composable
fun ShieldDashboardScreen(
  connectionState: VpnConnectionState,
  selectedServer: VpnServerNode,
  settings: VpnSettingsState,
  telemetry: VpnTelemetry,
  networkAudit: NetworkSecurityAudit,
  lastError: String?,
  onToggleConnect: () -> Unit,
  onOpenServers: () -> Unit,
  onOpenSecurity: () -> Unit,
  onQuickestServer: () -> Unit,
  onToggleMalwareShield: (Boolean) -> Unit,
  onToggleAdTracker: (Boolean) -> Unit,
  onToggleKillSwitch: (Boolean) -> Unit,
  onCycleTheme: () -> Unit,
  onOpenPlans: () -> Unit,
  onRepairWifi: () -> Unit,
  modifier: Modifier = Modifier
) {
  val vpnColors = LocalVpnColors.current
  var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

  LaunchedEffect(connectionState, telemetry.connectedSinceMs) {
    while (connectionState == VpnConnectionState.CONNECTED) {
      nowMs = System.currentTimeMillis()
      delay(1000L)
    }
  }

  val isConnected = connectionState == VpnConnectionState.CONNECTED
  val statusColor = when (connectionState) {
    VpnConnectionState.CONNECTED -> vpnColors.protectedGreen
    VpnConnectionState.CONNECTING, VpnConnectionState.DISCONNECTING -> vpnColors.telemetryCyan
    VpnConnectionState.ERROR -> vpnColors.dangerCrimson
    VpnConnectionState.DISCONNECTED -> vpnColors.warningAmber
  }
  val statusContainer = when (connectionState) {
    VpnConnectionState.CONNECTED -> vpnColors.protectedGreenContainer
    VpnConnectionState.CONNECTING, VpnConnectionState.DISCONNECTING -> vpnColors.telemetryCyanContainer
    VpnConnectionState.ERROR -> vpnColors.dangerCrimsonContainer
    VpnConnectionState.DISCONNECTED -> vpnColors.warningAmberContainer
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 680.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Hero Tactical Orb & Globe Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(
            1.dp,
            if (isConnected) vpnColors.protectedGreen.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline
          )
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            Image(
              painter = painterResource(id = R.drawable.img_cyber_globe_bg),
              contentDescription = "Global VPN encrypted mesh background",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .matchParentSize()
                .alpha(if (isConnected) 0.34f else 0.18f)
            )
            Box(
              modifier = Modifier
                .matchParentSize()
                .background(
                  Brush.verticalGradient(
                    colors = listOf(
                      MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                      MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                      MaterialTheme.colorScheme.surface
                    )
                  )
                )
            )

            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = "TANMAY VPN",
                      style = MaterialTheme.typography.titleLarge,
                      color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                      shape = RoundedCornerShape(6.dp),
                      color = vpnColors.telemetryCyanContainer,
                      border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.45f)),
                      modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenPlans)
                        .testTag("dashboard_plan_badge")
                    ) {
                      Text(
                        text = settings.subscriptionTier.badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = vpnColors.telemetryCyan,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                      )
                    }
                  }
                  Text(
                    text = settings.protocol.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = vpnColors.telemetryCyan
                  )
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                      .clip(RoundedCornerShape(50))
                      .clickable(onClick = onCycleTheme)
                      .testTag("cycle_theme_button")
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Palette,
                      contentDescription = "Switch visual theme",
                      tint = vpnColors.telemetryCyan,
                      modifier = Modifier
                        .padding(8.dp)
                        .size(18.dp)
                    )
                  }
                  StatusPillBadge(
                    text = when (connectionState) {
                      VpnConnectionState.CONNECTED -> "TUNNEL SECURED"
                      VpnConnectionState.CONNECTING -> "HANDSHAKE..."
                      VpnConnectionState.DISCONNECTING -> "CLOSING..."
                      VpnConnectionState.ERROR -> "TUNNEL ERROR"
                      VpnConnectionState.DISCONNECTED -> "UNPROTECTED"
                    },
                    accentColor = statusColor,
                    containerColor = statusContainer
                  )
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              CyberRouteMapCanvas(
                selectedServerId = selectedServer.id,
                connectionState = connectionState
              )

              Spacer(modifier = Modifier.height(4.dp))

              CyberPowerOrb(
                connectionState = connectionState,
                onClick = onToggleConnect
              )

              Spacer(modifier = Modifier.height(10.dp))

              Text(
                text = if (isConnected) {
                  formatDuration(telemetry.connectedSinceMs, nowMs)
                } else {
                  "Tap orb to activate encrypted VPN & DNS shield"
                },
                style = if (isConnected) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyMedium,
                color = if (isConnected) vpnColors.protectedGreen else MaterialTheme.colorScheme.onSurfaceVariant
              )

              Spacer(modifier = Modifier.height(12.dp))

              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Lock,
                      contentDescription = null,
                      tint = vpnColors.telemetryCyan,
                      modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "TUN ${telemetry.tunnelIp}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurface
                    )
                  }
                }
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Dns,
                      contentDescription = null,
                      tint = vpnColors.protectedGreen,
                      modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "DNS ${settings.dnsResolver.primaryIp}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurface
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Error notice if VPN permission failed or revoked
      item {
        AnimatedVisibility(visible = !lastError.isNullOrBlank()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = vpnColors.dangerCrimsonContainer,
            border = BorderStroke(1.dp, vpnColors.dangerCrimson.copy(alpha = 0.5f))
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Rounded.GppBad,
                contentDescription = "Error",
                tint = vpnColors.dangerCrimson
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = lastError.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
              )
            }
          }
        }
      }

      // Selected Server Node Card + Fastest Button
      item {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenServers)
            .testTag("dashboard_server_selector"),
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = selectedServer.flagEmoji,
              style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = selectedServer.fullName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Spacer(modifier = Modifier.height(2.dp))
              val latencyLabel = selectedServer.latencyMs?.let { "${it} ms" } ?: "Measuring..."
              Text(
                text = "$latencyLabel • Load ${selectedServer.loadPercent}% • ${selectedServer.suggestedDns.displayName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            FilledTonalButton(
              onClick = onQuickestServer,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              modifier = Modifier.testTag("quickest_server_button")
            ) {
              Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = "Fastest node",
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Fastest", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = "Select server",
              tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      // Live Telemetry & Sparkline Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Live Tunnel Telemetry",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = settings.protocol.cipherSuite,
                style = MaterialTheme.typography.labelSmall,
                color = vpnColors.telemetryCyan
              )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              TelemetryStatBox(
                icon = Icons.Rounded.Download,
                label = "DOWNLOAD",
                value = formatSpeed(telemetry.downloadSpeedKbps),
                subValue = "Total ${formatBytes(telemetry.totalRxBytes)}",
                accentColor = vpnColors.protectedGreen,
                modifier = Modifier.weight(1f)
              )
              TelemetryStatBox(
                icon = Icons.Rounded.Upload,
                label = "UPLOAD",
                value = formatSpeed(telemetry.uploadSpeedKbps),
                subValue = "Total ${formatBytes(telemetry.totalTxBytes)}",
                accentColor = vpnColors.telemetryCyan,
                modifier = Modifier.weight(1f)
              )
            }

            Spacer(modifier = Modifier.height(12.dp))

            BandwidthSparklineChart(
              rxHistory = telemetry.speedHistoryRx,
              txHistory = telemetry.speedHistoryTx
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              MiniMetricItem(
                label = "DNS Inspected",
                value = telemetry.dnsQueriesCount.toString(),
                accent = MaterialTheme.colorScheme.onBackground
              )
              MiniMetricItem(
                label = "Threats Blocked",
                value = telemetry.threatsBlockedCount.toString(),
                accent = vpnColors.protectedGreen
              )
              MiniMetricItem(
                label = "Security Score",
                value = "${networkAudit.securityScore}%",
                accent = if (networkAudit.securityScore >= 80) vpnColors.protectedGreen else vpnColors.warningAmber
              )
            }
          }
        }
      }

      // Quick Security Guards Strip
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
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.Security,
                  contentDescription = null,
                  tint = vpnColors.protectedGreen,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Quick Security Shields",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
              Text(
                text = "All Controls",
                style = MaterialTheme.typography.labelLarge,
                color = vpnColors.telemetryCyan,
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(onClick = onOpenSecurity)
                  .padding(horizontal = 8.dp, vertical = 4.dp)
                  .testTag("open_security_link")
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              QuickGuardChip(
                label = "Malware",
                selected = settings.malwareShieldEnabled,
                onClick = { onToggleMalwareShield(!settings.malwareShieldEnabled) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("quick_malware_chip")
              )
              QuickGuardChip(
                label = "Ad/Tracker",
                selected = settings.adTrackerBlockerEnabled,
                onClick = { onToggleAdTracker(!settings.adTrackerBlockerEnabled) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("quick_tracker_chip")
              )
              QuickGuardChip(
                label = "Kill Switch",
                selected = settings.killSwitchEnabled,
                onClick = { onToggleKillSwitch(!settings.killSwitchEnabled) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("quick_killswitch_chip")
              )
            }
          }
        }
      }

      // Live Network Security Audit Card
      item {
        val auditAlert = !isConnected || networkAudit.hasCaptivePortal
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenSecurity)
            .testTag("network_audit_banner"),
          shape = MaterialTheme.shapes.medium,
          color = if (auditAlert) vpnColors.warningAmberContainer.copy(alpha = 0.55f)
          else vpnColors.protectedGreenContainer.copy(alpha = 0.5f),
          border = BorderStroke(
            1.dp,
            if (auditAlert) vpnColors.warningAmber.copy(alpha = 0.45f)
            else vpnColors.protectedGreen.copy(alpha = 0.45f)
          )
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = if (auditAlert) Icons.Rounded.WarningAmber else Icons.Rounded.Wifi,
              contentDescription = "Network audit status",
              tint = if (auditAlert) vpnColors.warningAmber else vpnColors.protectedGreen
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${networkAudit.transportLabel} (${networkAudit.interfaceName})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "${networkAudit.statusMessage} • DNS ${networkAudit.underlyingDnsLabel}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            FilledTonalButton(
              onClick = onRepairWifi,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              modifier = Modifier.testTag("repair_wifi_button")
            ) {
              Text("Fix Wi-Fi", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(8.dp)) }
    }
  }
}

@Composable
private fun TelemetryStatBox(
  icon: ImageVector,
  label: String,
  value: String,
  subValue: String,
  accentColor: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = subValue,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun MiniMetricItem(
  label: String,
  value: String,
  accent: Color
) {
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleLarge,
      color = accent
    )
  }
}

@Composable
private fun QuickGuardChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val vpnColors = LocalVpnColors.current
  FilterChip(
    selected = selected,
    onClick = onClick,
    modifier = modifier,
    label = {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    },
    leadingIcon = {
      Icon(
        imageVector = Icons.Rounded.Shield,
        contentDescription = null,
        modifier = Modifier.size(16.dp)
      )
    },
    colors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = vpnColors.protectedGreenContainer,
      selectedLabelColor = vpnColors.protectedGreen,
      selectedLeadingIconColor = vpnColors.protectedGreen
    )
  )
}
