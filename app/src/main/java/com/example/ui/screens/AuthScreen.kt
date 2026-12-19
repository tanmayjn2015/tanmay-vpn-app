package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.LocalVpnColors

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val vpnColors = LocalVpnColors.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) {
    runCatching { CredentialManager.create(context) }.getOrNull()
  }

  var isCheckingAutoSignIn by remember { mutableStateOf(credentialManager != null) }
  var isSigningIn by remember { mutableStateOf(false) }
  var errorMessage by remember {
    mutableStateOf(
      if (credentialManager == null) {
        "Google Credential Manager is unavailable on this device. Update Google Play Services to sign in."
      } else {
        null
      }
    )
  }

  LaunchedEffect(credentialManager) {
    val cm = credentialManager ?: return@LaunchedEffect
    attemptAutoSignIn(
      context = context,
      credentialManager = cm,
      onAuthSuccess = {
        isCheckingAutoSignIn = false
        onAuthSuccess()
      },
      onUnauthenticated = {
        isCheckingAutoSignIn = false
      },
      scope = scope
    )
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 500.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_tanmay_neon_logo),
        contentDescription = "TANMAY VPN Neon Shield Logo",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(104.dp)
          .shadow(
            elevation = 22.dp,
            shape = RoundedCornerShape(26.dp),
            ambientColor = vpnColors.telemetryCyan,
            spotColor = vpnColors.accentMagenta
          )
          .clip(RoundedCornerShape(26.dp))
          .border(
            width = 2.dp,
            brush = Brush.linearGradient(
              listOf(vpnColors.telemetryCyan, vpnColors.protectedGreen, vpnColors.accentMagenta)
            ),
            shape = RoundedCornerShape(26.dp)
          )
      )

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = "TANMAY VPN",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = stringResource(R.string.app_tagline),
        style = MaterialTheme.typography.labelLarge,
        color = vpnColors.telemetryCyan,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(22.dp))

      NeonGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        glowAccent = vpnColors.telemetryCyan,
        secondaryAccent = vpnColors.accentMagenta
      ) {
        Column(modifier = Modifier.padding(22.dp)) {
          Text(
            text = "Firebase Google Account Login",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Sign in with your Google account via Firebase to sync your free VPN servers, custom DNS blocklists, and Wi-Fi security audits across devices.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Spacer(modifier = Modifier.height(16.dp))

          AuthFeatureBullet(
            icon = Icons.Rounded.CloudSync,
            title = "100% Free VPN & Firestore Sync",
            subtitle = "All global WireGuard nodes, 10 threat shields & 27 cyber tools synced free",
            tint = vpnColors.telemetryCyan
          )
          Spacer(modifier = Modifier.height(10.dp))
          AuthFeatureBullet(
            icon = Icons.Rounded.VerifiedUser,
            title = "Private Zero-Log Protection",
            subtitle = "Encrypted DNS-over-HTTPS, Kill Switch & Wi-Fi threat guard on every network",
            tint = vpnColors.protectedGreen
          )
          Spacer(modifier = Modifier.height(10.dp))
          AuthFeatureBullet(
            icon = Icons.Rounded.Lock,
            title = "One-Tap Google Credential Login",
            subtitle = "Passwordless Jetpack Credential Manager + Firebase Authentication",
            tint = vpnColors.accentMagenta
          )

          Spacer(modifier = Modifier.height(16.dp))

          AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("auth_error_banner"),
              shape = RoundedCornerShape(12.dp),
              color = vpnColors.dangerCrimsonContainer.copy(alpha = 0.78f),
              border = BorderStroke(1.dp, vpnColors.dangerCrimson.copy(alpha = 0.6f))
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Rounded.ErrorOutline,
                  contentDescription = null,
                  tint = vpnColors.dangerCrimson,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = errorMessage.orEmpty(),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onBackground
                )
              }
            }
          }

          val busy = isSigningIn || isCheckingAutoSignIn
          NeonGradientButton(
            onClick = {
              val cm = credentialManager
              if (cm == null) {
                errorMessage = "Google Credential Manager is unavailable on this device."
                return@NeonGradientButton
              }
              errorMessage = null
              isSigningIn = true
              onGoogleSignInClicked(
                context = context,
                credentialManager = cm,
                onAuthSuccess = {
                  isSigningIn = false
                  onAuthSuccess()
                },
                onAuthError = { msg ->
                  isSigningIn = false
                  errorMessage = msg
                },
                scope = scope,
                onAuthCancelled = {
                  isSigningIn = false
                }
              )
            },
            enabled = !busy && credentialManager != null,
            gradientColors = listOf(
              vpnColors.telemetryCyan,
              vpnColors.electricBlue,
              vpnColors.accentMagenta
            ),
            glowColor = vpnColors.telemetryCyan,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("google_sign_in_button")
          ) {
            if (busy) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onBackground
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = if (isCheckingAutoSignIn) "Checking Session..." else "Signing in...",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Sign in with Google",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = "Secured by Firebase Authentication & Cloud Firestore",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )
    }
  }
}

@Composable
private fun AuthFeatureBullet(
  icon: ImageVector,
  title: String,
  subtitle: String,
  tint: androidx.compose.ui.graphics.Color
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top
  ) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = tint.copy(alpha = 0.14f),
      border = BorderStroke(1.dp, tint.copy(alpha = 0.4f)),
      modifier = Modifier.size(34.dp)
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = tint,
          modifier = Modifier.size(18.dp)
        )
      }
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}
