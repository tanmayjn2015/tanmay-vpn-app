package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.billing.PlayBillingUiState
import com.example.model.BillingCycle
import com.example.model.SubscriptionTier
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.LocalVpnColors

@Composable
fun PlansScreen(
  currentTier: SubscriptionTier,
  billingCycle: BillingCycle,
  billingState: PlayBillingUiState,
  onSelectBillingCycle: (BillingCycle) -> Unit,
  onBuyViaGooglePlay: (SubscriptionTier) -> Unit,
  onRestorePurchases: () -> Unit,
  onManagePlaySubscriptions: () -> Unit,
  modifier: Modifier = Modifier
) {
  val vpnColors = LocalVpnColors.current

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 680.dp)
        .fillMaxSize()
        .testTag("plans_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Header + Neon Logo + Billing Toggle + Google Play Store Status
      item {
        NeonGlassCard(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          glowAccent = vpnColors.telemetryCyan,
          secondaryAccent = vpnColors.accentMagenta
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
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
                    .size(46.dp)
                    .shadow(
                      elevation = 8.dp,
                      shape = RoundedCornerShape(12.dp),
                      ambientColor = vpnColors.telemetryCyan,
                      spotColor = vpnColors.accentMagenta
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                      width = 1.5.dp,
                      brush = Brush.linearGradient(
                        listOf(vpnColors.telemetryCyan, vpnColors.protectedGreen, vpnColors.accentMagenta)
                      ),
                      shape = RoundedCornerShape(12.dp)
                    )
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = "TANMAY VPN Plans",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                  Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelMedium,
                    color = vpnColors.telemetryCyan
                  )
                }
              }
              Surface(
                shape = RoundedCornerShape(50),
                color = vpnColors.protectedGreenContainer,
                border = BorderStroke(1.dp, vpnColors.protectedGreen.copy(alpha = 0.5f))
              ) {
                Text(
                  text = "ACTIVE: ${currentTier.badgeLabel}",
                  style = MaterialTheme.typography.labelMedium,
                  color = vpnColors.protectedGreen,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Free everyday shield or upgrade via Google Play Store.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Google Play connection badge
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (billingState.isPlayStoreConnected) {
                vpnColors.telemetryCyanContainer.copy(alpha = 0.5f)
              } else {
                vpnColors.warningAmberContainer.copy(alpha = 0.45f)
              },
              border = BorderStroke(
                1.dp,
                if (billingState.isPlayStoreConnected) {
                  vpnColors.telemetryCyan.copy(alpha = 0.4f)
                } else {
                  vpnColors.warningAmber.copy(alpha = 0.4f)
                }
              )
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ShoppingBag,
                    contentDescription = null,
                    tint = if (billingState.isPlayStoreConnected) vpnColors.telemetryCyan else vpnColors.warningAmber,
                    modifier = Modifier.size(18.dp)
                  )
                  Text(
                    text = if (billingState.isPlayStoreConnected) {
                      "Google Play Billing Connected"
                    } else {
                      "Google Play Store Status"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                }
                if (!billingState.statusMessage.isNullOrBlank()) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = billingState.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                if (billingState.hasPendingPurchase) {
                  Spacer(modifier = Modifier.height(6.dp))
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Rounded.HourglassTop,
                      contentDescription = null,
                      tint = vpnColors.warningAmber,
                      modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "Pending Google Play payment confirmation.",
                      style = MaterialTheme.typography.labelSmall,
                      color = vpnColors.warningAmber
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              BillingCycle.entries.forEach { cycle ->
                val selected = billingCycle == cycle
                FilterChip(
                  selected = selected,
                  onClick = { onSelectBillingCycle(cycle) },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("billing_cycle_${cycle.id}"),
                  label = {
                    Text(
                      text = if (cycle == BillingCycle.ANNUAL) "Annual (Save 35%)" else "Monthly",
                      style = MaterialTheme.typography.labelLarge
                    )
                  },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = vpnColors.telemetryCyanContainer,
                    selectedLabelColor = vpnColors.telemetryCyan
                  )
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              OutlinedButton(
                onClick = onRestorePurchases,
                modifier = Modifier
                  .weight(1f)
                  .testTag("restore_play_purchases_button")
              ) {
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Restore Purchases")
              }

              OutlinedButton(
                onClick = onManagePlaySubscriptions,
                modifier = Modifier
                  .weight(1f)
                  .testTag("manage_play_subs_button")
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play Store Subs")
              }
            }
          }
        }
      }

      // Plan Cards: Free, Pro (Google Play), Ultra (Google Play)
      items(SubscriptionTier.entries) { tier ->
        val isActive = currentTier == tier
        val accentColor: Color = when (tier) {
          SubscriptionTier.FREE -> vpnColors.telemetryCyan
          SubscriptionTier.PRO -> vpnColors.protectedGreen
          SubscriptionTier.ULTRA -> vpnColors.warningAmber
        }

        val liveOfferPrice = when (tier) {
          SubscriptionTier.FREE -> "$0"
          SubscriptionTier.PRO -> if (billingCycle == BillingCycle.ANNUAL) {
            billingState.proAnnualOffer?.formattedPrice?.let { "$it/yr" } ?: tier.annualPrice
          } else {
            billingState.proMonthlyOffer?.formattedPrice?.let { "$it/mo" } ?: tier.monthlyPrice
          }
          SubscriptionTier.ULTRA -> if (billingCycle == BillingCycle.ANNUAL) {
            billingState.ultraAnnualOffer?.formattedPrice?.let { "$it/yr" } ?: tier.annualPrice
          } else {
            billingState.ultraMonthlyOffer?.formattedPrice?.let { "$it/mo" } ?: tier.monthlyPrice
          }
        }

        NeonGlassCard(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("plan_card_${tier.id}"),
          shape = MaterialTheme.shapes.large,
          glowAccent = accentColor,
          secondaryAccent = when (tier) {
            SubscriptionTier.FREE -> vpnColors.electricBlue
            SubscriptionTier.PRO -> vpnColors.telemetryCyan
            SubscriptionTier.ULTRA -> vpnColors.accentMagenta
          },
          borderWidth = if (isActive || tier == SubscriptionTier.PRO) 1.5.dp else 1.dp
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = when (tier) {
                  SubscriptionTier.FREE -> Icons.Rounded.Shield
                  SubscriptionTier.PRO -> Icons.Rounded.Star
                  SubscriptionTier.ULTRA -> Icons.Rounded.WorkspacePremium
                },
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(24.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = tier.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accentColor.copy(alpha = 0.16f)
                  ) {
                    Text(
                      text = if (tier == SubscriptionTier.FREE) "FREE PLAN" else "GOOGLE PLAY • ${tier.badgeLabel}",
                      style = MaterialTheme.typography.labelSmall,
                      color = accentColor,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                }
                Text(
                  text = tier.tagline,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
              verticalAlignment = Alignment.Bottom,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = liveOfferPrice,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
              )
              if (billingCycle == BillingCycle.ANNUAL && tier != SubscriptionTier.FREE) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = vpnColors.protectedGreenContainer
                ) {
                  Text(
                    text = tier.annualSavingsLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = vpnColors.protectedGreen,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            tier.features.forEach { feature ->
              Row(
                modifier = Modifier.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = accentColor,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = feature,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isActive) {
              OutlinedButton(
                onClick = {},
                enabled = false,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("plan_active_btn_${tier.id}")
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Current Active Plan")
              }
            } else if (tier == SubscriptionTier.FREE) {
              OutlinedButton(
                onClick = onManagePlaySubscriptions,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("manage_downgrade_free_btn")
              ) {
                Text("Manage Subscription in Google Play")
              }
            } else {
              val buttonGradient = when (tier) {
                SubscriptionTier.PRO -> listOf(vpnColors.telemetryCyan, vpnColors.electricBlue)
                SubscriptionTier.ULTRA -> listOf(vpnColors.electricBlue, vpnColors.accentMagenta)
                SubscriptionTier.FREE -> listOf(vpnColors.telemetryCyan, vpnColors.protectedGreen)
              }
              NeonGradientButton(
                onClick = { onBuyViaGooglePlay(tier) },
                gradientColors = buttonGradient,
                glowColor = accentColor,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("buy_google_play_btn_${tier.id}")
              ) {
                Icon(
                  imageVector = Icons.Rounded.ShoppingBag,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onBackground,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Buy on Google Play ($liveOfferPrice)",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(10.dp)) }
    }
  }
}
