package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiLock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.automation.AutoPilotProfile
import com.example.automation.AutoPilotUiState
import com.example.ui.theme.LocalVpnColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoPilotControlCard(
  state: AutoPilotUiState,
  onToggleEnabled: (Boolean) -> Unit,
  onSelectProfile: (AutoPilotProfile) -> Unit,
  onRunAutoSweepNow: () -> Unit,
  modifier: Modifier = Modifier
) {
  val vpnColors = LocalVpnColors.current
  val settings = state.settings
  val activeAccent = if (settings.enabled) vpnColors.protectedGreen else vpnColors.telemetryCyan

  NeonGlassCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("autopilot_control_card"),
    shape = MaterialTheme.shapes.large,
    glowAccent = activeAccent,
    secondaryAccent = vpnColors.telemetryCyan
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = "Automatic VPN System",
            tint = activeAccent,
            modifier = Modifier.size(22.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "Automatic System",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onBackground
            )
            Text(
              text = "${state.statusLabel} • Health ${state.automationHealthScore}%",
              style = MaterialTheme.typography.labelSmall,
              color = activeAccent,
              modifier = Modifier.testTag("autopilot_status_label")
            )
          }
        }
        Switch(
          checked = settings.enabled,
          onCheckedChange = onToggleEnabled,
          modifier = Modifier.testTag("autopilot_master_switch"),
          colors = SwitchDefaults.colors(
            checkedThumbColor = vpnColors.protectedGreen,
            checkedTrackColor = vpnColors.protectedGreenContainer
          )
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        AutoPilotProfile.entries.forEach { profile ->
          val selected = settings.profile == profile
          FilterChip(
            selected = selected,
            onClick = { onSelectProfile(profile) },
            modifier = Modifier.testTag("autopilot_profile_${profile.id}"),
            label = { Text(profile.label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = vpnColors.telemetryCyanContainer,
              selectedLabelColor = vpnColors.telemetryCyan
            )
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = settings.profile.summary,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Spacer(modifier = Modifier.height(12.dp))

      NeonGradientButton(
        onClick = onRunAutoSweepNow,
        enabled = !state.isSweeping,
        gradientColors = listOf(vpnColors.protectedGreen, vpnColors.telemetryCyan),
        glowColor = vpnColors.protectedGreen,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("autopilot_run_now_button")
      ) {
        if (state.isSweeping) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onBackground
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Optimizing Tunnel...", fontWeight = FontWeight.Bold)
        } else {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Run Smart Auto-Optimize Now (${state.totalAutomatedActions} runs)",
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoPilotRulesAndLogCard(
  state: AutoPilotUiState,
  onToggleWifiLock: (Boolean) -> Unit,
  onToggleFastestNode: (Boolean) -> Unit,
  onToggleDnsOptimize: (Boolean) -> Unit,
  onToggleAutoHeal: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  onSelectLatencyThreshold: (Int) -> Unit = {}
) {
  val vpnColors = LocalVpnColors.current
  val settings = state.settings

  NeonGlassCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("autopilot_rules_card"),
    shape = MaterialTheme.shapes.large,
    glowAccent = vpnColors.telemetryCyan,
    secondaryAccent = vpnColors.protectedGreen
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = "Automation Rules & Telemetry",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground
      )
      Spacer(modifier = Modifier.height(8.dp))

      AutoRuleSwitchRow(
        icon = Icons.Rounded.WifiLock,
        title = "Auto Wi-Fi Perimeter Lock",
        subtitle = "Auto-hardens DoH, Malware & Leak Guard on Wi-Fi networks",
        checked = settings.autoProtectUntrustedWifi,
        enabled = settings.enabled,
        tag = "autopilot_wifi_lock_switch",
        onCheckedChange = onToggleWifiLock
      )
      AutoRuleSwitchRow(
        icon = Icons.Rounded.Public,
        title = "Auto Fastest Node Failover",
        subtitle = "Switches away if latency exceeds ${settings.latencyThresholdMs}ms or load >= 80%",
        checked = settings.autoSwitchFastestNode,
        enabled = settings.enabled,
        tag = "autopilot_fastest_node_switch",
        onCheckedChange = onToggleFastestNode
      )
      AutoRuleSwitchRow(
        icon = Icons.Rounded.Dns,
        title = "Auto Privacy DNS Optimizer",
        subtitle = "Continuously selects fastest DoH resolver (Cloudflare/Quad9/AdGuard)",
        checked = settings.autoOptimizeDns,
        enabled = settings.enabled,
        tag = "autopilot_dns_opt_switch",
        onCheckedChange = onToggleDnsOptimize
      )
      AutoRuleSwitchRow(
        icon = Icons.Rounded.Bolt,
        title = "Auto Tunnel Self-Heal",
        subtitle = "Refreshes routes cleanly on Wi-Fi/5G handoff",
        checked = settings.autoHealOnNetworkDrop,
        enabled = settings.enabled,
        tag = "autopilot_auto_heal_switch",
        onCheckedChange = onToggleAutoHeal
      )

      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Failover Latency Threshold",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Spacer(modifier = Modifier.height(4.dp))
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        listOf(80, 140, 180, 250).forEach { threshold ->
          FilterChip(
            selected = settings.latencyThresholdMs == threshold,
            onClick = { onSelectLatencyThreshold(threshold) },
            enabled = settings.enabled,
            modifier = Modifier.testTag("autopilot_threshold_$threshold"),
            label = { Text("${threshold}ms") },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = vpnColors.telemetryCyanContainer,
              selectedLabelColor = vpnColors.telemetryCyan
            )
          )
        }
      }

      AnimatedVisibility(visible = state.recentEvents.isNotEmpty()) {
        Column(modifier = Modifier.padding(top = 10.dp)) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Recent Automation Activity",
            style = MaterialTheme.typography.labelMedium,
            color = vpnColors.telemetryCyan
          )
          Spacer(modifier = Modifier.height(6.dp))
          state.recentEvents.take(3).forEach { event ->
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
                .testTag("autopilot_event_${event.id}"),
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
              border = BorderStroke(
                1.dp,
                if (event.isAlert) vpnColors.warningAmber.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
              )
            ) {
              Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                Text(
                  text = "${event.title} • ${event.actionTag}",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = if (event.isAlert) vpnColors.warningAmber else vpnColors.protectedGreen,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = event.detail,
                  style = MaterialTheme.typography.bodySmall,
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
}

@Composable
private fun AutoRuleSwitchRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  enabled: Boolean,
  tag: String,
  onCheckedChange: (Boolean) -> Unit
) {
  val vpnColors = LocalVpnColors.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (checked && enabled) vpnColors.telemetryCyan else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(18.dp)
    )
    Spacer(modifier = Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
    }
    Spacer(modifier = Modifier.width(8.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      enabled = enabled,
      modifier = Modifier.testTag(tag),
      colors = SwitchDefaults.colors(
        checkedThumbColor = vpnColors.telemetryCyan,
        checkedTrackColor = vpnColors.telemetryCyanContainer
      )
    )
  }
}
