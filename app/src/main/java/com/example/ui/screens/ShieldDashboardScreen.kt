package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.DeviceAdminSecurity
import com.example.automation.AutoPilotProfile
import com.example.automation.AutoPilotUiState
import com.example.model.DnsAction
import com.example.model.DnsLogEntry
import com.example.model.NetworkSecurityAudit
import com.example.model.PublicIpReport
import com.example.model.SecurityPreset
import com.example.model.ServerFeatureFilter
import com.example.model.VpnConnectionState
import com.example.model.VpnServerNode
import com.example.model.VpnSettingsState
import com.example.model.VpnTelemetry
import com.example.music.MusicPlayerUiState
import com.example.vpn.ThreatBlocklist
import com.example.ui.components.AutoPilotControlCard
import com.example.ui.components.AutoPilotRulesAndLogCard
import com.example.ui.components.BandwidthSparklineChart
import com.example.ui.components.CyberPowerOrb
import com.example.ui.components.CyberRouteMapCanvas
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.formatBytes
import com.example.ui.components.formatDuration
import com.example.ui.components.formatSpeed
import com.example.ui.theme.LocalVpnColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShieldDashboardScreen(
  connectionState: VpnConnectionState,
  selectedServer: VpnServerNode,
  servers: List<VpnServerNode>,
  settings: VpnSettingsState,
  telemetry: VpnTelemetry,
  networkAudit: NetworkSecurityAudit,
  publicIpReport: PublicIpReport?,
  isCheckingIp: Boolean,
  activePreset: SecurityPreset?,
  lastError: String?,
  onToggleConnect: () -> Unit,
  onOpenServers: () -> Unit,
  onOpenSecurity: () -> Unit,
  onQuickestServer: () -> Unit,
  onSelectFavoriteServer: (VpnServerNode) -> Unit,
  onApplyPreset: (SecurityPreset) -> Unit,
  onCheckPublicIp: () -> Unit,
  onToggleMalwareShield: (Boolean) -> Unit,
  onToggleAdTracker: (Boolean) -> Unit,
  onToggleDohDns: (Boolean) -> Unit,
  onToggleCryptoGuard: (Boolean) -> Unit,
  onToggleKillSwitch: (Boolean) -> Unit,
  onCycleTheme: () -> Unit,
  onOpenPlans: () -> Unit,
  onRepairWifi: () -> Unit,
  onOpenSystemVpnSettings: () -> Unit,
  modifier: Modifier = Modifier,
  localModeBanner: String? = null,
  dnsLogs: List<DnsLogEntry> = emptyList(),
  onRandomPrivacyHop: () -> Unit = {},
  onShareDiagnosticReport: () -> Unit = {},
  userEmail: String = "",
  isFirebaseGoogleSignedIn: Boolean = false,
  onQuickSpecialtyMode: (ServerFeatureFilter) -> Unit = {},
  musicState: MusicPlayerUiState = MusicPlayerUiState(),
  onOpenMusicStudio: () -> Unit = {},
  onToggleMusicPlayPause: () -> Unit = {},
  onNextMusicSong: () -> Unit = {},
  autoPilotState: AutoPilotUiState = AutoPilotUiState(),
  onToggleAutoPilot: (Boolean) -> Unit = {},
  onSelectAutoPilotProfile: (AutoPilotProfile) -> Unit = {},
  onToggleAutoPilotWifiLock: (Boolean) -> Unit = {},
  onToggleAutoPilotFastestNode: (Boolean) -> Unit = {},
  onToggleAutoPilotDnsOpt: (Boolean) -> Unit = {},
  onToggleAutoPilotHeal: (Boolean) -> Unit = {},
  onRunAutoPilotSweep: () -> Unit = {},
  onSelectAutoPilotThreshold: (Int) -> Unit = {},
  onOpenPrivateDnsSettings: () -> Unit = {}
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
        .fillMaxSize()
        .testTag("shield_dashboard_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      if (!localModeBanner.isNullOrBlank()) {
        item {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("local_mode_notice_banner"),
            shape = MaterialTheme.shapes.medium,
            color = vpnColors.telemetryCyanContainer.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.5f))
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = "Local mode active",
                tint = vpnColors.telemetryCyan,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = localModeBanner,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground
              )
            }
          }
        }
      }

      if (settings.adminNoticeBanner.isNotBlank()) {
        item {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_broadcast_banner"),
            shape = MaterialTheme.shapes.medium,
            color = vpnColors.protectedGreenContainer.copy(alpha = 0.75f),
            border = BorderStroke(1.dp, vpnColors.protectedGreen.copy(alpha = 0.6f))
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Rounded.Campaign,
                contentDescription = "Admin broadcast notice",
                tint = vpnColors.protectedGreen,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = settings.adminNoticeBanner,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground
              )
            }
          }
        }
      }

      if (settings.maintenanceLockdown) {
        item {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("maintenance_lockdown_banner"),
            shape = MaterialTheme.shapes.medium,
            color = vpnColors.warningAmberContainer.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, vpnColors.warningAmber.copy(alpha = 0.65f))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenPlans)
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = "Maintenance lockdown notice",
                tint = vpnColors.warningAmber,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              val isOwnerAdmin = DeviceAdminSecurity.isAuthorizedAdminEmail(
                userEmail,
                isFirebaseGoogleSignedIn
              )
              Text(
                text = if (isOwnerAdmin) {
                  "Maintenance Lockdown is enabled by Admin. Tap to manage in Admin Console."
                } else {
                  "Maintenance Lockdown is active. Tap to view security status."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground
              )
            }
          }
        }
      }

      // Hero Tactical Orb & Neon Brand Card
      item {
        NeonGlassCard(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          glowAccent = if (isConnected) vpnColors.protectedGreen else vpnColors.telemetryCyan,
          secondaryAccent = vpnColors.accentMagenta,
          borderWidth = if (isConnected) 1.5.dp else 1.dp
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            Image(
              painter = painterResource(id = R.drawable.img_tanmay_neon_logo),
              contentDescription = "TANMAY VPN neon shield backdrop",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .matchParentSize()
                .alpha(if (isConnected) 0.22f else 0.14f)
            )
            Box(
              modifier = Modifier
                .matchParentSize()
                .background(
                  Brush.verticalGradient(
                    colors = listOf(
                      MaterialTheme.colorScheme.background.copy(alpha = 0.62f),
                      MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                      MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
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
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f)
                ) {
                  Image(
                    painter = painterResource(id = R.drawable.img_tanmay_neon_logo),
                    contentDescription = "TANMAY VPN Neon Shield Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .size(48.dp)
                      .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(14.dp),
                        ambientColor = vpnColors.telemetryCyan,
                        spotColor = vpnColors.accentMagenta
                      )
                      .clip(RoundedCornerShape(14.dp))
                      .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                          listOf(vpnColors.telemetryCyan, vpnColors.protectedGreen, vpnColors.accentMagenta)
                        ),
                        shape = RoundedCornerShape(14.dp)
                      )
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text(
                        text = "TANMAY VPN",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = vpnColors.protectedGreenContainer,
                        border = BorderStroke(1.dp, vpnColors.protectedGreen.copy(alpha = 0.55f)),
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .clip(RoundedCornerShape(6.dp))
                          .clickable(onClick = onOpenPlans)
                          .testTag("dashboard_plan_badge")
                      ) {
                        Text(
                          text = "ALL FREE",
                          style = MaterialTheme.typography.labelSmall,
                          color = vpnColors.protectedGreen,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                      }
                    }
                    Text(
                      text = stringResource(R.string.app_tagline),
                      style = MaterialTheme.typography.labelMedium,
                      color = vpnColors.telemetryCyan
                    )
                    Text(
                      text = "${settings.protocol.displayName}${if (settings.dohEncryptedDnsEnabled) " • DoH" else ""}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (userEmail.isNotBlank()) {
                      val isOwnerAdmin = DeviceAdminSecurity.isAuthorizedAdminEmail(
                        userEmail,
                        isFirebaseGoogleSignedIn
                      )
                      Text(
                        text = if (isOwnerAdmin) "Google: $userEmail • ADMIN" else userEmail,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOwnerAdmin) vpnColors.protectedGreen else vpnColors.telemetryCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("dashboard_google_account_label")
                      )
                    }
                  }
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                    border = BorderStroke(
                      1.dp,
                      if (musicState.isPlaying) {
                        vpnColors.protectedGreen.copy(alpha = 0.75f)
                      } else {
                        vpnColors.accentMagenta.copy(alpha = 0.55f)
                      }
                    ),
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(50))
                      .clickable(onClick = onOpenMusicStudio)
                      .testTag("open_music_button")
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.LibraryMusic,
                      contentDescription = "Open Music and Songs Studio",
                      tint = if (musicState.isPlaying) vpnColors.protectedGreen else vpnColors.accentMagenta,
                      modifier = Modifier
                        .padding(10.dp)
                        .size(20.dp)
                    )
                  }
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(50))
                      .clickable(onClick = onCycleTheme)
                      .testTag("cycle_theme_button")
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Palette,
                      contentDescription = "Switch visual theme",
                      tint = vpnColors.telemetryCyan,
                      modifier = Modifier
                        .padding(10.dp)
                        .size(20.dp)
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
              ) {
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
                      text = "${if (settings.dohEncryptedDnsEnabled) "DoH" else "DNS"} ${settings.dnsResolver.primaryIp}",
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

      // VPN Slot / Private DNS Conflict ("Clash") Notice Banner
      item {
        val hasVpnSlotClash = networkAudit.hasConflictingVpn
        val hasDnsClash = networkAudit.hasPrivateDnsConflict
        val hasClash = hasVpnSlotClash || hasDnsClash
        AnimatedVisibility(visible = hasClash) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("vpn_clash_banner"),
            shape = MaterialTheme.shapes.medium,
            color = vpnColors.warningAmberContainer.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, vpnColors.warningAmber.copy(alpha = 0.7f))
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
              ) {
                Icon(
                  imageVector = Icons.Rounded.WarningAmber,
                  contentDescription = "Network conflict alert",
                  tint = vpnColors.warningAmber,
                  modifier = Modifier.padding(top = 2.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Text(
                    text = when {
                      hasVpnSlotClash && hasDnsClash -> "VPN Slot & Private DNS Clash"
                      hasVpnSlotClash -> "VPN Slot Conflict Detected"
                      else -> "System Private DNS Override"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                  if (hasVpnSlotClash) {
                    Text(
                      text = "Another VPN holds Android's active tunnel slot. Disconnect or switch it in VPN Settings.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  if (hasDnsClash) {
                    Text(
                      text = "Private DNS (${networkAudit.privateDnsServer ?: "DoT"}) is active and can bypass local port-53 firewall filtering.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }

              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                NeonGradientButton(
                  onClick = onOpenSystemVpnSettings,
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  gradientColors = listOf(vpnColors.warningAmber, vpnColors.accentMagenta),
                  glowColor = vpnColors.warningAmber,
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("clash_vpn_settings_button")
                ) {
                  Text(
                    text = if (hasVpnSlotClash) "VPN Settings" else "Resolve",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                }

                if (hasDnsClash) {
                  OutlinedButton(
                    onClick = onOpenPrivateDnsSettings,
                    border = BorderStroke(1.dp, vpnColors.warningAmber.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                      contentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("clash_private_dns_button")
                  ) {
                    Text(
                      text = "Private DNS",
                      style = MaterialTheme.typography.labelLarge
                    )
                  }
                }

                OutlinedButton(
                  onClick = onRepairWifi,
                  border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.65f)),
                  colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = vpnColors.telemetryCyan
                  ),
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("clash_auto_fix_button")
                ) {
                  Text(
                    text = "Fix Clash",
                    style = MaterialTheme.typography.labelLarge
                  )
                }
              }
            }
          }
        }
      }

      // Quick Music & Song Studio Card
      item {
        val activeSong = musicState.currentSong
        NeonGlassCard(
          modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenMusicStudio)
            .testTag("dashboard_music_card"),
          shape = MaterialTheme.shapes.medium,
          glowAccent = if (musicState.isPlaying) vpnColors.protectedGreen else vpnColors.accentMagenta,
          secondaryAccent = vpnColors.telemetryCyan
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(vpnColors.accentMagenta.copy(alpha = 0.16f))
                .border(1.dp, vpnColors.accentMagenta.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = "Music player",
                tint = if (musicState.isPlaying) vpnColors.protectedGreen else vpnColors.accentMagenta,
                modifier = Modifier.size(24.dp)
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = activeSong?.title ?: "TANMAY Music & Songs",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = if (activeSong != null) {
                  "${activeSong.artist} • ${musicState.songs.size} songs • Tap to add song"
                } else {
                  "Play focus music or add your own songs"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            IconButton(
              onClick = onToggleMusicPlayPause,
              modifier = Modifier.testTag("dashboard_music_play_btn")
            ) {
              Icon(
                imageVector = if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (musicState.isPlaying) "Pause song" else "Play song",
                tint = vpnColors.protectedGreen
              )
            }
            IconButton(
              onClick = onNextMusicSong,
              modifier = Modifier.testTag("dashboard_music_next_btn")
            ) {
              Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next song",
                tint = vpnColors.telemetryCyan
              )
            }
          }
        }
      }

      // Autonomous Automatic System (Auto-Pilot) Primary Controls
      item {
        AutoPilotControlCard(
          state = autoPilotState,
          onToggleEnabled = onToggleAutoPilot,
          onSelectProfile = onSelectAutoPilotProfile,
          onRunAutoSweepNow = onRunAutoPilotSweep
        )
      }

      // Autonomous Automation Rules & Live Activity Card
      item {
        AutoPilotRulesAndLogCard(
          state = autoPilotState,
          onToggleWifiLock = onToggleAutoPilotWifiLock,
          onToggleFastestNode = onToggleAutoPilotFastestNode,
          onToggleDnsOptimize = onToggleAutoPilotDnsOpt,
          onToggleAutoHeal = onToggleAutoPilotHeal,
          onSelectLatencyThreshold = onSelectAutoPilotThreshold
        )
      }

      // 1-Tap Tactical Security Presets & Quick Actions
      item {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Tactical Security Presets",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground
            )
            Text(
              text = "${ThreatBlocklist.totalBuiltInRuleCount() + settings.customBlockedDomains.size} threat rules",
              style = MaterialTheme.typography.labelSmall,
              color = vpnColors.protectedGreen
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            items(SecurityPreset.entries) { preset ->
              val selected = activePreset == preset
              FilterChip(
                selected = selected,
                onClick = { onApplyPreset(preset) },
                modifier = Modifier.testTag("preset_chip_${preset.id}"),
                label = {
                  Text(
                    text = preset.title,
                    style = MaterialTheme.typography.labelLarge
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
                  selectedContainerColor = vpnColors.telemetryCyanContainer,
                  selectedLabelColor = vpnColors.telemetryCyan,
                  selectedLeadingIconColor = vpnColors.telemetryCyan
                )
              )
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Surface(
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onRandomPrivacyHop)
                .testTag("privacy_hop_button"),
              shape = RoundedCornerShape(10.dp),
              color = vpnColors.telemetryCyanContainer.copy(alpha = 0.55f),
              border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.45f))
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
              ) {
                Icon(
                  imageVector = Icons.Rounded.Shuffle,
                  contentDescription = null,
                  tint = vpnColors.telemetryCyan,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Privacy Hop",
                  style = MaterialTheme.typography.labelLarge,
                  color = vpnColors.telemetryCyan
                )
              }
            }
            Surface(
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onShareDiagnosticReport)
                .testTag("dashboard_export_report_button"),
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
              ) {
                Icon(
                  imageVector = Icons.Rounded.Share,
                  contentDescription = null,
                  tint = vpnColors.protectedGreen,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Share Audit",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "1-Tap Specialty Quick-Hop",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(6.dp))
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            items(
              listOf(
                ServerFeatureFilter.LOW_PING,
                ServerFeatureFilter.STREAMING,
                ServerFeatureFilter.DOUBLE_HOP,
                ServerFeatureFilter.ANTI_MALWARE
              )
            ) { mode ->
              FilterChip(
                selected = false,
                onClick = { onQuickSpecialtyMode(mode) },
                modifier = Modifier.testTag("quick_mode_${mode.name}"),
                label = {
                  Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelMedium
                  )
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = vpnColors.telemetryCyan,
                    modifier = Modifier.size(16.dp)
                  )
                }
              )
            }
          }
        }
      }

      // Selected Server Node Card + Glowing Fastest Button
      item {
        NeonGlassCard(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_server_selector"),
          shape = MaterialTheme.shapes.medium,
          glowAccent = vpnColors.telemetryCyan,
          secondaryAccent = vpnColors.electricBlue,
          onClick = onOpenServers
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
            NeonGradientButton(
              onClick = onQuickestServer,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              gradientColors = listOf(vpnColors.telemetryCyan, vpnColors.electricBlue),
              glowColor = vpnColors.telemetryCyan,
              modifier = Modifier.testTag("quickest_server_button")
            ) {
              Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = "Fastest node",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Fastest",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary
              )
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

      // 1-Tap Pinned Favorite Nodes Quick-Bar
      item {
        val favoriteNodes = remember(servers, settings.favoriteServerIds) {
          servers.filter { settings.favoriteServerIds.contains(it.id) }
        }
        if (favoriteNodes.isNotEmpty()) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "Pinned Favorite Nodes",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(bottom = 6.dp)
            )
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              items(favoriteNodes, key = { it.id }) { node ->
                val isSelected = node.id == selectedServer.id
                val pingSuffix = node.latencyMs?.let { " • ${it}ms" } ?: ""
                FilterChip(
                  selected = isSelected,
                  onClick = { onSelectFavoriteServer(node) },
                  modifier = Modifier.testTag("favorite_quick_chip_${node.id}"),
                  label = {
                    Text(
                      text = "${node.flagEmoji} ${node.city}$pingSuffix",
                      style = MaterialTheme.typography.labelLarge
                    )
                  },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = vpnColors.protectedGreenContainer,
                    selectedLabelColor = vpnColors.protectedGreen
                  )
                )
              }
            }
          }
        }
      }

      // Live Public IP, ASN & DNS Leak Inspector Card
      item {
        NeonGlassCard(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          glowAccent = vpnColors.electricBlue,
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
                  imageVector = Icons.Rounded.Public,
                  contentDescription = null,
                  tint = vpnColors.telemetryCyan,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Public IP & Leak Inspector",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
              NeonGradientButton(
                onClick = onCheckPublicIp,
                enabled = !isCheckingIp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                gradientColors = listOf(vpnColors.telemetryCyan, vpnColors.protectedGreen),
                glowColor = vpnColors.telemetryCyan,
                modifier = Modifier.testTag("check_ip_button")
              ) {
                if (isCheckingIp) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                  )
                } else {
                  Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                  )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (isCheckingIp) "Checking" else "Inspect IP",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onPrimary
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (publicIpReport == null) {
              Text(
                text = "Tap Inspect IP to verify your live external IP address, ISP/ASN location, and DNS/IPv6 leak status.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = publicIpReport.publicIp,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = vpnColors.telemetryCyan
                  )
                  Text(
                    text = "${publicIpReport.city}, ${publicIpReport.country} • ${publicIpReport.ispOrAsn}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                StatusPillBadge(
                  text = if (publicIpReport.dnsLeakSafe) "LEAK SHIELDED" else "EXPOSED",
                  accentColor = if (publicIpReport.dnsLeakSafe) vpnColors.protectedGreen else vpnColors.warningAmber,
                  containerColor = if (publicIpReport.dnsLeakSafe) vpnColors.protectedGreenContainer else vpnColors.warningAmberContainer
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = publicIpReport.leakSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = if (publicIpReport.dnsLeakSafe) vpnColors.protectedGreen else vpnColors.warningAmber
              )
            }
          }
        }
      }

      // Live Telemetry & Sparkline Card
      item {
        NeonGlassCard(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          glowAccent = vpnColors.protectedGreen,
          secondaryAccent = vpnColors.telemetryCyan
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
        NeonGlassCard(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          glowAccent = vpnColors.protectedGreen,
          secondaryAccent = vpnColors.accentMagenta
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
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(onClick = onOpenSecurity)
                  .padding(horizontal = 10.dp, vertical = 6.dp)
                  .testTag("open_security_link")
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              QuickGuardChip(
                label = "Malware",
                selected = settings.malwareShieldEnabled,
                onClick = { onToggleMalwareShield(!settings.malwareShieldEnabled) },
                modifier = Modifier.testTag("quick_malware_chip")
              )
              QuickGuardChip(
                label = "Ad/Tracker",
                selected = settings.adTrackerBlockerEnabled,
                onClick = { onToggleAdTracker(!settings.adTrackerBlockerEnabled) },
                modifier = Modifier.testTag("quick_tracker_chip")
              )
              QuickGuardChip(
                label = "DoH DNS",
                selected = settings.dohEncryptedDnsEnabled,
                onClick = { onToggleDohDns(!settings.dohEncryptedDnsEnabled) },
                modifier = Modifier.testTag("quick_doh_chip")
              )
              QuickGuardChip(
                label = "Crypto Guard",
                selected = settings.cryptoMinerGuardEnabled,
                onClick = { onToggleCryptoGuard(!settings.cryptoMinerGuardEnabled) },
                modifier = Modifier.testTag("quick_crypto_chip")
              )
              QuickGuardChip(
                label = "Kill Switch",
                selected = settings.killSwitchEnabled,
                onClick = { onToggleKillSwitch(!settings.killSwitchEnabled) },
                modifier = Modifier.testTag("quick_killswitch_chip")
              )
            }
          }
        }
      }

      // Live Network Security Audit Card
      item {
        val auditAlert = !isConnected || networkAudit.hasCaptivePortal
        NeonGlassCard(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("network_audit_banner"),
          shape = MaterialTheme.shapes.medium,
          glowAccent = if (auditAlert) vpnColors.warningAmber else vpnColors.protectedGreen,
          secondaryAccent = vpnColors.telemetryCyan,
          onClick = onOpenSecurity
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
            NeonGradientButton(
              onClick = onRepairWifi,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              gradientColors = listOf(vpnColors.electricBlue, vpnColors.accentMagenta),
              glowColor = vpnColors.accentMagenta,
              modifier = Modifier.testTag("repair_wifi_button")
            ) {
              Text(
                text = "Fix Wi-Fi",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground
              )
            }
          }
        }
      }

      // Recent Intercepted Threats Mini-Feed
      item {
        val recentBlocked = remember(dnsLogs) {
          dnsLogs.filter { it.action != DnsAction.ALLOWED }.take(3)
        }
        if (recentBlocked.isNotEmpty()) {
          NeonGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            glowAccent = vpnColors.dangerCrimson,
            secondaryAccent = vpnColors.warningAmber
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Recent Intercepted Threats",
                  style = MaterialTheme.typography.titleSmall,
                  color = vpnColors.dangerCrimson
                )
                Text(
                  text = "View All",
                  style = MaterialTheme.typography.labelMedium,
                  color = vpnColors.telemetryCyan,
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenSecurity)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              recentBlocked.forEach { entry ->
                Text(
                  text = "• ${entry.domain} (${entry.action.name.removePrefix("BLOCKED_")})",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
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
