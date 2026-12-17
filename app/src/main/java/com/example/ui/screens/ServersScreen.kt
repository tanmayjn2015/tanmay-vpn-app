package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ServerFeatureFilter
import com.example.model.ServerRegion
import com.example.model.ServerSortMode
import com.example.model.SubscriptionTier
import com.example.model.VpnServerNode
import com.example.ui.components.NeonGlassCard
import com.example.ui.theme.LocalVpnColors
import kotlin.math.roundToInt

@Composable
fun ServersScreen(
  servers: List<VpnServerNode>,
  selectedServerId: String,
  currentTier: SubscriptionTier,
  favoriteIds: Set<String>,
  searchQuery: String,
  selectedRegion: ServerRegion,
  sortMode: ServerSortMode,
  isPinging: Boolean,
  onSearchChange: (String) -> Unit,
  onRegionSelected: (ServerRegion) -> Unit,
  onSortModeSelected: (ServerSortMode) -> Unit,
  onPingAll: () -> Unit,
  onSelectServer: (VpnServerNode) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onQuickestServer: () -> Unit,
  modifier: Modifier = Modifier,
  selectedFeatureFilter: ServerFeatureFilter = ServerFeatureFilter.ALL,
  onFeatureFilterSelected: (ServerFeatureFilter) -> Unit = {},
  onRandomPrivacyHop: () -> Unit = {}
) {
  val vpnColors = LocalVpnColors.current
  var showFavoritesOnly by remember { mutableStateOf(false) }

  val fleetStats = remember(servers) {
    val measured = servers.mapNotNull { it.latencyMs }
    val avgPing = if (measured.isNotEmpty()) "${measured.average().roundToInt()} ms" else "--"
    val fastest = servers.filter { it.latencyMs != null }.minByOrNull { it.latencyMs ?: Int.MAX_VALUE }
    Triple(servers.size, avgPing, fastest?.let { "${it.flagEmoji} ${it.latencyMs}ms" } ?: "--")
  }

  val filteredServers = remember(
    servers,
    searchQuery,
    selectedRegion,
    sortMode,
    showFavoritesOnly,
    favoriteIds,
    selectedFeatureFilter
  ) {
    val filtered = servers.filter { node ->
      val matchesSearch = searchQuery.isBlank() ||
        node.country.contains(searchQuery, ignoreCase = true) ||
        node.city.contains(searchQuery, ignoreCase = true)
      val matchesRegion = when (selectedRegion) {
        ServerRegion.ALL -> true
        ServerRegion.FREE -> node.requiredTier == SubscriptionTier.FREE
        else -> node.region == selectedRegion
      }
      val matchesFeature = when (selectedFeatureFilter) {
        ServerFeatureFilter.ALL -> true
        ServerFeatureFilter.DOUBLE_HOP -> node.isDoubleHop
        ServerFeatureFilter.ANTI_MALWARE -> node.isAntiMalware
        ServerFeatureFilter.LOW_PING -> node.isGaming
        ServerFeatureFilter.STREAMING -> node.isStreaming
      }
      val matchesFav = !showFavoritesOnly || favoriteIds.contains(node.id)
      matchesSearch && matchesRegion && matchesFeature && matchesFav
    }

    when (sortMode) {
      ServerSortMode.RECOMMENDED -> filtered.sortedWith(
        compareByDescending<VpnServerNode> { it.id == selectedServerId }
          .thenByDescending { favoriteIds.contains(it.id) }
          .thenBy { it.latencyMs ?: Int.MAX_VALUE }
      )
      ServerSortMode.LOWEST_PING -> filtered.sortedBy { it.latencyMs ?: Int.MAX_VALUE }
      ServerSortMode.LOWEST_LOAD -> filtered.sortedBy { it.loadPercent }
      ServerSortMode.ALPHABETICAL -> filtered.sortedBy { it.country.lowercase() }
    }
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 680.dp)
        .fillMaxSize()
    ) {
      // Search & Ping Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = onSearchChange,
          modifier = Modifier
            .weight(1f)
            .testTag("server_search_input"),
          placeholder = { Text("Search country or city...") },
          leadingIcon = {
            Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchChange("") }) {
                Icon(imageVector = Icons.Rounded.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = MaterialTheme.shapes.medium
        )
        Spacer(modifier = Modifier.width(10.dp))
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
          IconButton(
            onClick = onPingAll,
            enabled = !isPinging,
            modifier = Modifier
              .size(52.dp)
              .testTag("ping_all_button")
          ) {
            if (isPinging) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = vpnColors.telemetryCyan
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Measure latency to all nodes",
                tint = vpnColors.telemetryCyan
              )
            }
          }
        }
      }

      // Region Filter Chips
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        item {
          FilterChip(
            selected = showFavoritesOnly,
            onClick = { showFavoritesOnly = !showFavoritesOnly },
            label = { Text("Favorites") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = vpnColors.warningAmberContainer,
              selectedLabelColor = vpnColors.warningAmber,
              selectedLeadingIconColor = vpnColors.warningAmber
            )
          )
        }
        items(ServerRegion.entries) { region ->
          FilterChip(
            selected = selectedRegion == region && !showFavoritesOnly,
            onClick = {
              showFavoritesOnly = false
              onRegionSelected(region)
            },
            label = { Text(region.label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = vpnColors.telemetryCyanContainer,
              selectedLabelColor = vpnColors.telemetryCyan
            )
          )
        }
      }

      // Sort Mode Strip
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        item {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Sort,
            contentDescription = "Sort servers",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
          )
        }
        items(ServerSortMode.entries) { mode ->
          FilterChip(
            selected = sortMode == mode,
            onClick = { onSortModeSelected(mode) },
            modifier = Modifier.testTag("sort_mode_${mode.name}"),
            label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = vpnColors.protectedGreenContainer,
              selectedLabelColor = vpnColors.protectedGreen
            )
          )
        }
        items(ServerFeatureFilter.entries.drop(1)) { feature ->
          val active = selectedFeatureFilter == feature
          FilterChip(
            selected = active,
            onClick = {
              onFeatureFilterSelected(if (active) ServerFeatureFilter.ALL else feature)
            },
            modifier = Modifier.testTag("feature_filter_${feature.name}"),
            label = { Text(feature.label, style = MaterialTheme.typography.labelMedium) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = vpnColors.telemetryCyanContainer,
              selectedLabelColor = vpnColors.telemetryCyan
            )
          )
        }
      }

      LazyColumn(
        modifier = Modifier.testTag("servers_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Global Fleet Telemetry Summary Bar
        item {
          NeonGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            glowAccent = vpnColors.telemetryCyan,
            secondaryAccent = vpnColors.electricBlue
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column {
                Text("ONLINE NODES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${fleetStats.first} Relays", style = MaterialTheme.typography.titleMedium, color = vpnColors.protectedGreen)
              }
              Column {
                Text("FLEET AVG PING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(fleetStats.second, style = MaterialTheme.typography.titleMedium, color = vpnColors.telemetryCyan)
              }
              Column(horizontalAlignment = Alignment.End) {
                Text("FASTEST EDGE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(fleetStats.third, style = MaterialTheme.typography.titleMedium, color = vpnColors.warningAmber)
              }
            }
          }
        }

        // Fastest Auto-Route & Privacy Hop Action Row
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Surface(
              modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClick = onQuickestServer)
                .testTag("fastest_auto_route_card"),
              shape = MaterialTheme.shapes.medium,
              color = vpnColors.protectedGreenContainer.copy(alpha = 0.5f),
              border = BorderStroke(1.dp, vpnColors.protectedGreen.copy(alpha = 0.45f))
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Rounded.Bolt,
                  contentDescription = null,
                  tint = vpnColors.protectedGreen,
                  modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Quickest Node",
                    style = MaterialTheme.typography.titleSmall,
                    color = vpnColors.protectedGreen
                  )
                  Text(
                    text = "Lowest latency",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }

            Surface(
              modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClick = onRandomPrivacyHop)
                .testTag("servers_privacy_hop_card"),
              shape = MaterialTheme.shapes.medium,
              color = vpnColors.telemetryCyanContainer.copy(alpha = 0.5f),
              border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.45f))
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Rounded.Shuffle,
                  contentDescription = null,
                  tint = vpnColors.telemetryCyan,
                  modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Privacy Hop",
                    style = MaterialTheme.typography.titleSmall,
                    color = vpnColors.telemetryCyan
                  )
                  Text(
                    text = "Rotate IP node",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          }
        }

        if (filteredServers.isEmpty()) {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 40.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "No VPN nodes match your filter.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        } else {
          items(filteredServers, key = { it.id }) { node ->
            ServerNodeCard(
              node = node,
              isSelected = node.id == selectedServerId,
              isLocked = !currentTier.includes(node.requiredTier),
              isFavorite = favoriteIds.contains(node.id),
              onSelect = { onSelectServer(node) },
              onToggleFavorite = { onToggleFavorite(node.id) }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ServerNodeCard(
  node: VpnServerNode,
  isSelected: Boolean,
  isLocked: Boolean,
  isFavorite: Boolean,
  onSelect: () -> Unit,
  onToggleFavorite: () -> Unit
) {
  val vpnColors = LocalVpnColors.current
  val latencyColor: Color = when (val ms = node.latencyMs) {
    null -> MaterialTheme.colorScheme.onSurfaceVariant
    in 0..55 -> vpnColors.protectedGreen
    in 56..135 -> vpnColors.telemetryCyan
    else -> vpnColors.warningAmber
  }

  NeonGlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("server_card_${node.id}"),
    shape = MaterialTheme.shapes.medium,
    glowAccent = if (isSelected) vpnColors.protectedGreen else vpnColors.telemetryCyan,
    secondaryAccent = if (isSelected) vpnColors.telemetryCyan else vpnColors.electricBlue,
    borderWidth = if (isSelected) 1.5.dp else 1.dp,
    onClick = onSelect
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = node.flagEmoji,
        style = MaterialTheme.typography.headlineMedium
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = node.country,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "• ${node.city}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          val tierColor = when (node.requiredTier) {
            SubscriptionTier.FREE -> vpnColors.protectedGreen
            SubscriptionTier.PRO -> vpnColors.telemetryCyan
            SubscriptionTier.ULTRA -> vpnColors.warningAmber
          }
          NodeTagBadge(node.requiredTier.badgeLabel, tierColor)
          if (node.isDoubleHop) {
            NodeTagBadge("Double-Hop", vpnColors.telemetryCyan)
          }
          if (node.isAntiMalware) {
            NodeTagBadge("Malware-Block", vpnColors.protectedGreen)
          }
          if (node.isGaming) {
            NodeTagBadge("Low-Ping", vpnColors.warningAmber)
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
          LinearProgressIndicator(
            progress = { (node.loadPercent / 100f).coerceIn(0.05f, 1f) },
            modifier = Modifier
              .width(64.dp)
              .height(4.dp)
              .clip(RoundedCornerShape(4.dp)),
            color = if (node.loadPercent > 70) vpnColors.warningAmber else vpnColors.protectedGreen,
            trackColor = MaterialTheme.colorScheme.outline
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "${node.loadPercent}% load",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = node.latencyMs?.let { "${it} ms" } ?: "-- ms",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = latencyColor
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (isSelected) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = "Selected",
              tint = vpnColors.protectedGreen,
              modifier = Modifier.size(18.dp)
            )
          } else if (isLocked) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = "Requires ${node.requiredTier.displayName}",
              tint = vpnColors.warningAmber,
              modifier = Modifier.size(16.dp)
            )
          }
          IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.testTag("fav_btn_${node.id}")
          ) {
            Icon(
              imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
              contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
              tint = if (isFavorite) vpnColors.warningAmber else MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }
}

@Composable
private fun NodeTagBadge(label: String, color: Color) {
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = color.copy(alpha = 0.14f),
    border = BorderStroke(0.5.dp, color.copy(alpha = 0.4f))
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = Icons.Rounded.Shield,
        contentDescription = null,
        tint = color,
        modifier = Modifier.size(10.dp)
      )
      Spacer(modifier = Modifier.width(3.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = color
      )
    }
  }
}
