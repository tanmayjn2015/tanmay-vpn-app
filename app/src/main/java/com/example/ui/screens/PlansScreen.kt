package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BillingCycle
import com.example.model.SubscriptionTier
import com.example.ui.theme.LocalVpnColors

@Composable
fun PlansScreen(
  currentTier: SubscriptionTier,
  billingCycle: BillingCycle,
  onSelectBillingCycle: (BillingCycle) -> Unit,
  onActivatePlan: (SubscriptionTier) -> Unit,
  modifier: Modifier = Modifier
) {
  val vpnColors = LocalVpnColors.current
  var pendingPlanConfirmation by remember { mutableStateOf<SubscriptionTier?>(null) }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 680.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Header + Billing Toggle
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "TANMAY VPN Plans",
                  style = MaterialTheme.typography.headlineSmall,
                  color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Free everyday protection or Paid high-speed global tiers.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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

            Spacer(modifier = Modifier.height(14.dp))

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
          }
        }
      }

      // Plan Cards: Free, Pro (Paid), Ultra (Paid)
      items(SubscriptionTier.entries) { tier ->
        val isActive = currentTier == tier
        val accentColor: Color = when (tier) {
          SubscriptionTier.FREE -> vpnColors.telemetryCyan
          SubscriptionTier.PRO -> vpnColors.protectedGreen
          SubscriptionTier.ULTRA -> vpnColors.warningAmber
        }
        val priceText = if (billingCycle == BillingCycle.ANNUAL) {
          tier.annualPrice
        } else {
          tier.monthlyPrice
        }

        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("plan_card_${tier.id}"),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(
            containerColor = if (isActive) MaterialTheme.colorScheme.surfaceContainerHigh
            else MaterialTheme.colorScheme.surface
          ),
          border = BorderStroke(
            width = if (isActive || tier == SubscriptionTier.PRO) 1.5.dp else 1.dp,
            color = if (isActive) accentColor else accentColor.copy(alpha = 0.45f)
          )
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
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
                        text = if (tier == SubscriptionTier.FREE) "FREE PLAN" else "PAID • ${tier.badgeLabel}",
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
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
              verticalAlignment = Alignment.Bottom,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = priceText,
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
            } else {
              Button(
                onClick = { pendingPlanConfirmation = tier },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("select_plan_btn_${tier.id}"),
                colors = ButtonDefaults.buttonColors(
                  containerColor = accentColor,
                  contentColor = MaterialTheme.colorScheme.onPrimary
                )
              ) {
                Text(
                  text = if (tier == SubscriptionTier.FREE) {
                    "Switch to Free Plan"
                  } else {
                    "Activate ${tier.displayName} ($priceText)"
                  },
                  style = MaterialTheme.typography.labelLarge
                )
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(10.dp)) }
    }
  }

  pendingPlanConfirmation?.let { chosenTier ->
    val price = if (billingCycle == BillingCycle.ANNUAL) chosenTier.annualPrice else chosenTier.monthlyPrice
    AlertDialog(
      onDismissRequest = { pendingPlanConfirmation = null },
      title = {
        Text(
          text = if (chosenTier == SubscriptionTier.FREE) {
            "Switch to Free Shield"
          } else {
            "Activate ${chosenTier.displayName}"
          }
        )
      },
      text = {
        Text(
          text = if (chosenTier == SubscriptionTier.FREE) {
            "You will keep unlimited local DNS Threat Shield, Wi-Fi Security Audit, and 4 Free global VPN servers."
          } else {
            "Unlock ${chosenTier.displayName} ($price) immediately on this device, including premium servers, high-speed protocols, and full security controls."
          }
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onActivatePlan(chosenTier)
            pendingPlanConfirmation = null
          },
          modifier = Modifier.testTag("confirm_plan_button")
        ) {
          Text("Confirm")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingPlanConfirmation = null }) {
          Text("Cancel")
        }
      }
    )
  }
}
