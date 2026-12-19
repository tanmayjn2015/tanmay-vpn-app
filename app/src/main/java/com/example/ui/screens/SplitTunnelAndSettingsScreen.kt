package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.DeviceAdminSecurity
import com.example.model.AppDesignTheme
import com.example.model.InstalledAppInfo
import com.example.model.VpnSettingsState
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.LocalVpnColors
import com.example.ui.theme.themeAccentPreviewColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SplitTunnelAndSettingsScreen(
  settings: VpnSettingsState,
  userDisplayName: String,
  userEmail: String,
  isCloudSynced: Boolean,
  installedApps: List<InstalledAppInfo>,
  appSearchQuery: String,
  onAppSearchChange: (String) -> Unit,
  onToggleAppBypass: (String) -> Unit,
  onSetAutoConnect: (Boolean) -> Unit,
  onSetMtuSize: (Int) -> Unit,
  onSetDesignTheme: (AppDesignTheme) -> Unit,
  onOpenSystemVpnSettings: () -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
  isLocalOnlyMode: Boolean = false,
  onClearAllBypasses: () -> Unit = {}
) {
  val vpnColors = LocalVpnColors.current
  var showBypassedOnly by remember { mutableStateOf(false) }
  val filteredApps = remember(installedApps, appSearchQuery, showBypassedOnly) {
    installedApps.filter { app ->
      val matchesSearch = appSearchQuery.isBlank() ||
        app.appName.contains(appSearchQuery, ignoreCase = true) ||
        app.packageName.contains(appSearchQuery, ignoreCase = true)
      val matchesBypass = !showBypassedOnly || app.isBypassed
      matchesSearch && matchesBypass
    }
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 680.dp)
        .fillMaxSize()
        .testTag("split_tunnel_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Account & Cloud Sync Card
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
              verticalAlignment = Alignment.CenterVertically
            ) {
              Surface(
                shape = CircleShape,
                color = vpnColors.telemetryCyanContainer,
                border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.6f)),
                modifier = Modifier.size(44.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.AccountCircle,
                    contentDescription = null,
                    tint = vpnColors.telemetryCyan,
                    modifier = Modifier.size(28.dp)
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = userDisplayName.ifBlank { "Tanmay VPN User" },
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground
                )
                if (userEmail.isNotBlank()) {
                  Text(
                    text = userEmail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = vpnColors.telemetryCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
              val isOwnerAdmin = DeviceAdminSecurity.isAuthorizedAdminEmail(userEmail, !isLocalOnlyMode)
              Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = vpnColors.protectedGreenContainer,
                  border = BorderStroke(1.dp, vpnColors.protectedGreen.copy(alpha = 0.5f))
                ) {
                  Text(
                    text = "ALL FREE",
                    style = MaterialTheme.typography.labelSmall,
                    color = vpnColors.protectedGreen,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                  )
                }
                if (isOwnerAdmin) {
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = vpnColors.telemetryCyanContainer,
                    border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("settings_admin_owner_badge")
                  ) {
                    Text(
                      text = "ADMIN OWNER",
                      style = MaterialTheme.typography.labelSmall,
                      color = vpnColors.telemetryCyan,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isCloudSynced) vpnColors.protectedGreenContainer.copy(alpha = 0.5f)
                else vpnColors.telemetryCyanContainer.copy(alpha = 0.5f),
                border = BorderStroke(
                  1.dp,
                  if (isCloudSynced) vpnColors.protectedGreen.copy(alpha = 0.45f)
                  else vpnColors.telemetryCyan.copy(alpha = 0.45f)
                ),
                modifier = Modifier.weight(1f)
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = if (isCloudSynced) vpnColors.protectedGreen else vpnColors.telemetryCyan,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = when {
                      isLocalOnlyMode -> "Local Device Storage Mode"
                      isCloudSynced -> "Firebase Google Synced"
                      else -> "Connecting Firebase..."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }

              if (!isLocalOnlyMode) {
                NeonGradientButton(
                  onClick = onSignOut,
                  gradientColors = listOf(vpnColors.electricBlue, vpnColors.accentMagenta),
                  glowColor = vpnColors.accentMagenta,
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                  modifier = Modifier.testTag("sign_out_button")
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Sign Out",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                }
              }
            }

            if (isLocalOnlyMode) {
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Google Account Sign-In is disabled in standalone local builds. Bundle google-services.json to enable Google login and cloud sync.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("local_mode_google_login_note")
              )
            }
          }
        }
      }

      // Visual Design Theme Studio Card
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
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = vpnColors.protectedGreen,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "App Visual Design & Theme",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Switch between tactical dark palettes across the entire interface.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              AppDesignTheme.entries.forEach { themeOption ->
                val selected = settings.designTheme == themeOption
                val swatchColor = themeAccentPreviewColor(themeOption)
                Surface(
                  modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onSetDesignTheme(themeOption) }
                    .testTag("theme_option_${themeOption.id}"),
                  shape = MaterialTheme.shapes.small,
                  color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                  border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) swatchColor else MaterialTheme.colorScheme.outline
                  )
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Box(
                      modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = themeOption.displayName,
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onBackground
                    )
                    if (selected) {
                      Spacer(modifier = Modifier.width(6.dp))
                      Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Active theme",
                        tint = swatchColor,
                        modifier = Modifier.size(15.dp)
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Tunnel Preferences Card
      item {
        NeonGlassCard(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          glowAccent = vpnColors.telemetryCyan,
          secondaryAccent = vpnColors.electricBlue
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = vpnColors.telemetryCyan,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Tunnel & Network Config",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onSetAutoConnect(!settings.autoConnectOnLaunch) }
                .padding(vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Auto-Connect Shield on Launch",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                  text = "Automatically start VPN protection when opening TANMAY VPN APP",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Switch(
                checked = settings.autoConnectOnLaunch,
                onCheckedChange = onSetAutoConnect,
                modifier = Modifier.testTag("switch_auto_connect")
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(10.dp))

            Text(
              text = "TUN Packet MTU Size",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              listOf(1200, 1280, 1360, 1400, 1500).forEach { mtu ->
                FilterChip(
                  selected = settings.mtuSize == mtu,
                  onClick = { onSetMtuSize(mtu) },
                  label = { Text("$mtu B", style = MaterialTheme.typography.labelMedium) },
                  modifier = Modifier.testTag("mtu_chip_$mtu")
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = onOpenSystemVpnSettings,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("open_android_vpn_settings")
            ) {
              Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Open Android Always-On VPN Settings")
            }
          }
        }
      }

      // Architecture & Zero-Log Transparency Card
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          color = vpnColors.telemetryCyanContainer.copy(alpha = 0.45f),
          border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.35f))
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = null,
              tint = vpnColors.telemetryCyan,
              modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "On-Device Privacy Architecture",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "TANMAY VPN APP runs a real Android VpnService tunnel locally with encrypted DNS routing, zero cloud telemetry, and real per-app split tunneling.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }

      // Split Tunneling Header + Search
      item {
        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = vpnColors.protectedGreen,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Split Tunneling (Bypass Apps)",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
              )
            }
            Text(
              text = "${settings.bypassedPackages.size} bypassed",
              style = MaterialTheme.typography.labelMedium,
              color = vpnColors.warningAmber
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Unlimited Free: Toggle ON to allow any app to bypass the VPN tunnel (e.g. local banking or LAN tools).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = appSearchQuery,
            onValueChange = onAppSearchChange,
            placeholder = { Text("Search installed apps...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
              if (appSearchQuery.isNotEmpty()) {
                IconButton(onClick = { onAppSearchChange("") }) {
                  Icon(Icons.Rounded.Close, contentDescription = "Clear app search")
                }
              }
            },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("split_tunnel_search"),
            shape = MaterialTheme.shapes.medium
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            FilterChip(
              selected = showBypassedOnly,
              onClick = { showBypassedOnly = !showBypassedOnly },
              label = { Text("Bypassed Only (${settings.bypassedPackages.size})") },
              modifier = Modifier.testTag("split_bypassed_filter_chip")
            )
            if (settings.bypassedPackages.isNotEmpty()) {
              OutlinedButton(
                onClick = onClearAllBypasses,
                modifier = Modifier.testTag("clear_all_bypasses_button")
              ) {
                Text("Clear All")
              }
            }
          }
        }
      }

      if (filteredApps.isEmpty()) {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "No matching apps found on device.",
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      } else {
        items(filteredApps, key = { it.packageName }) { app ->
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onToggleAppBypass(app.packageName) }
              .testTag("split_app_${app.packageName}"),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
              1.dp,
              if (app.isBypassed) vpnColors.warningAmber.copy(alpha = 0.5f)
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            )
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = app.appName,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = app.packageName,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              Switch(
                checked = app.isBypassed,
                onCheckedChange = { onToggleAppBypass(app.packageName) }
              )
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}
