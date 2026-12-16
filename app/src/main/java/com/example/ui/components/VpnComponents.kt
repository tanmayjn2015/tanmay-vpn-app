package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.VpnConnectionState
import com.example.ui.theme.LocalVpnColors

@Composable
fun NeonGlassCard(
  modifier: Modifier = Modifier,
  shape: Shape = MaterialTheme.shapes.medium,
  glowAccent: Color = LocalVpnColors.current.telemetryCyan,
  secondaryAccent: Color = LocalVpnColors.current.accentMagenta,
  borderWidth: Dp = 1.dp,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit
) {
  val vpnColors = LocalVpnColors.current
  val glassBase = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
  val glassSheen = Brush.linearGradient(
    colors = listOf(
      glowAccent.copy(alpha = 0.11f),
      MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.38f),
      secondaryAccent.copy(alpha = 0.07f)
    )
  )
  val borderBrush = Brush.linearGradient(
    colors = listOf(
      glowAccent.copy(alpha = 0.65f),
      vpnColors.electricBlue.copy(alpha = 0.45f),
      secondaryAccent.copy(alpha = 0.55f)
    )
  )

  val clickableModifier = if (onClick != null) {
    Modifier.clickable(onClick = onClick)
  } else {
    Modifier
  }

  Surface(
    modifier = modifier
      .shadow(
        elevation = 10.dp,
        shape = shape,
        ambientColor = glowAccent.copy(alpha = 0.25f),
        spotColor = secondaryAccent.copy(alpha = 0.22f)
      )
      .clip(shape)
      .then(clickableModifier),
    shape = shape,
    color = glassBase,
    border = BorderStroke(borderWidth, borderBrush)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(glassSheen),
      content = content
    )
  }
}

@Composable
fun NeonGradientButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  gradientColors: List<Color>? = null,
  glowColor: Color = LocalVpnColors.current.telemetryCyan,
  contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
  shape: Shape = RoundedCornerShape(14.dp),
  content: @Composable RowScope.() -> Unit
) {
  val vpnColors = LocalVpnColors.current
  val colors = gradientColors ?: listOf(
    vpnColors.telemetryCyan,
    vpnColors.electricBlue,
    vpnColors.accentMagenta
  )
  val activeBrush = if (enabled) {
    Brush.horizontalGradient(colors = colors)
  } else {
    Brush.horizontalGradient(
      colors = colors.map { it.copy(alpha = 0.35f) }
    )
  }
  val rimBrush = Brush.horizontalGradient(
    colors = listOf(
      MaterialTheme.colorScheme.onBackground.copy(alpha = if (enabled) 0.55f else 0.2f),
      glowColor.copy(alpha = if (enabled) 0.75f else 0.25f)
    )
  )

  Box(
    modifier = modifier
      .defaultMinSize(minHeight = 48.dp)
      .shadow(
        elevation = if (enabled) 14.dp else 0.dp,
        shape = shape,
        ambientColor = glowColor.copy(alpha = 0.55f),
        spotColor = vpnColors.accentMagenta.copy(alpha = 0.45f)
      )
      .clip(shape)
      .background(activeBrush)
      .border(width = 1.dp, brush = rimBrush, shape = shape)
      .clickable(
        enabled = enabled,
        role = Role.Button,
        interactionSource = remember { MutableInteractionSource() },
        indication = androidx.compose.material3.ripple(color = MaterialTheme.colorScheme.onBackground),
        onClick = onClick
      )
      .padding(contentPadding),
    contentAlignment = Alignment.Center
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      content = content
    )
  }
}

@Composable
fun CyberPowerOrb(
  connectionState: VpnConnectionState,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val haptic = LocalHapticFeedback.current
  val vpnColors = LocalVpnColors.current
  val infiniteTransition = rememberInfiniteTransition(label = "orb_pulse")

  val pulseProgress by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(
        durationMillis = if (connectionState == VpnConnectionState.CONNECTING) 1100 else 2200,
        easing = LinearEasing
      ),
      repeatMode = RepeatMode.Restart
    ),
    label = "pulse_ring"
  )

  val sweepRotation by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2600, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "sweep_arc"
  )

  val accentColor by animateColorAsState(
    targetValue = when (connectionState) {
      VpnConnectionState.CONNECTED -> vpnColors.protectedGreen
      VpnConnectionState.CONNECTING, VpnConnectionState.DISCONNECTING -> vpnColors.telemetryCyan
      VpnConnectionState.ERROR -> vpnColors.dangerCrimson
      VpnConnectionState.DISCONNECTED -> vpnColors.telemetryCyan
    },
    animationSpec = tween(300),
    label = "accent_color"
  )

  val orbScale by animateFloatAsState(
    targetValue = if (connectionState == VpnConnectionState.CONNECTED) 1.03f else 1.0f,
    animationSpec = spring(dampingRatio = 0.6f, stiffness = 350f),
    label = "orb_scale"
  )

  val actionLabel = when (connectionState) {
    VpnConnectionState.CONNECTED -> "Disconnect VPN"
    VpnConnectionState.CONNECTING -> "Connecting VPN"
    VpnConnectionState.DISCONNECTING -> "Disconnecting VPN"
    VpnConnectionState.DISCONNECTED, VpnConnectionState.ERROR -> "Connect VPN"
  }

  Box(
    modifier = modifier
      .size(214.dp)
      .scale(orbScale)
      .testTag("vpn_power_button")
      .semantics { contentDescription = actionLabel },
    contentAlignment = Alignment.Center
  ) {
    // Animated sonar rings, ambient neon glow & rotating security arc
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val baseRadius = size.minDimension * 0.34f
      val maxPulseRadius = size.minDimension * 0.49f

      // Ambient neon halo behind orb
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            accentColor.copy(alpha = if (connectionState == VpnConnectionState.CONNECTED) 0.28f else 0.14f),
            vpnColors.electricBlue.copy(alpha = 0.12f),
            vpnColors.accentMagenta.copy(alpha = 0.05f),
            Color.Transparent
          ),
          center = center,
          radius = maxPulseRadius
        ),
        radius = maxPulseRadius,
        center = center
      )

      if (connectionState == VpnConnectionState.CONNECTED ||
        connectionState == VpnConnectionState.CONNECTING
      ) {
        val r1 = baseRadius + (maxPulseRadius - baseRadius) * pulseProgress
        val a1 = (1f - pulseProgress) * 0.55f
        drawCircle(
          color = accentColor.copy(alpha = a1),
          radius = r1,
          center = center,
          style = Stroke(width = 2.dp.toPx())
        )

        val p2 = (pulseProgress + 0.5f) % 1f
        val r2 = baseRadius + (maxPulseRadius - baseRadius) * p2
        val a2 = (1f - p2) * 0.42f
        drawCircle(
          color = vpnColors.accentMagenta.copy(alpha = a2),
          radius = r2,
          center = center,
          style = Stroke(width = 1.5.dp.toPx())
        )
      }

      // Outer static neon track
      drawCircle(
        color = accentColor.copy(alpha = 0.28f),
        radius = size.minDimension * 0.40f,
        center = center,
        style = Stroke(width = 3.dp.toPx())
      )

      // Rotating multi-neon arc when connecting, connected, or idle subtle scan
      val arcRadius = size.minDimension * 0.40f
      drawArc(
        brush = Brush.sweepGradient(
          colors = listOf(
            Color.Transparent,
            vpnColors.telemetryCyan,
            accentColor,
            vpnColors.accentMagenta,
            Color.Transparent
          ),
          center = center
        ),
        startAngle = sweepRotation,
        sweepAngle = when (connectionState) {
          VpnConnectionState.CONNECTING -> 160f
          VpnConnectionState.CONNECTED -> 260f
          else -> 95f
        },
        useCenter = false,
        topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
        size = Size(arcRadius * 2f, arcRadius * 2f),
        style = Stroke(
          width = if (connectionState == VpnConnectionState.DISCONNECTED) 2.5.dp.toPx() else 4.dp.toPx(),
          cap = StrokeCap.Round
        )
      )
    }

    // Core tappable shield button with neon gradient rim
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val innerGlow = Brush.radialGradient(
      colors = listOf(
        accentColor.copy(alpha = if (connectionState == VpnConnectionState.CONNECTED) 0.28f else 0.14f),
        vpnColors.electricBlue.copy(alpha = 0.10f),
        surfaceColor
      )
    )
    val rimGradient = Brush.linearGradient(
      colors = if (connectionState == VpnConnectionState.CONNECTED) {
        listOf(vpnColors.protectedGreen, vpnColors.telemetryCyan, vpnColors.accentMagenta)
      } else {
        listOf(vpnColors.telemetryCyan, vpnColors.electricBlue, vpnColors.accentMagenta)
      }
    )

    Surface(
      modifier = Modifier
        .size(138.dp)
        .shadow(
          elevation = 18.dp,
          shape = CircleShape,
          ambientColor = accentColor.copy(alpha = 0.55f),
          spotColor = vpnColors.accentMagenta.copy(alpha = 0.45f)
        )
        .clip(CircleShape)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = androidx.compose.material3.ripple(color = accentColor),
          role = Role.Button
        ) {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onClick()
        },
      shape = CircleShape,
      color = Color.Transparent,
      border = BorderStroke(
        width = if (connectionState == VpnConnectionState.CONNECTED) 2.dp else 1.5.dp,
        brush = rimGradient
      )
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(innerGlow),
        contentAlignment = Alignment.Center
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center
        ) {
          Icon(
            imageVector = when (connectionState) {
              VpnConnectionState.CONNECTED -> Icons.Rounded.Lock
              VpnConnectionState.CONNECTING -> Icons.Rounded.Shield
              else -> Icons.Rounded.PowerSettingsNew
            },
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(38.dp)
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = when (connectionState) {
              VpnConnectionState.CONNECTED -> "PROTECTED"
              VpnConnectionState.CONNECTING -> "LINKING"
              VpnConnectionState.DISCONNECTING -> "CLOSING"
              VpnConnectionState.ERROR -> "RETRY"
              VpnConnectionState.DISCONNECTED -> "CONNECT"
            },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accentColor
          )
        }
      }
    }
  }
}

@Composable
fun StatusPillBadge(
  text: String,
  accentColor: Color,
  containerColor: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = containerColor,
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f))
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .clip(CircleShape)
          .background(accentColor)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = accentColor
      )
    }
  }
}

@Composable
fun BandwidthSparklineChart(
  rxHistory: List<Float>,
  txHistory: List<Float>,
  modifier: Modifier = Modifier
) {
  val vpnColors = LocalVpnColors.current
  val rxColor = vpnColors.protectedGreen
  val txColor = vpnColors.telemetryCyan
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(68.dp)
  ) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@Canvas

    // Subtle horizontal grid lines
    listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
      drawLine(
        color = gridColor,
        start = Offset(0f, h * frac),
        end = Offset(w, h * frac),
        strokeWidth = 1.dp.toPx()
      )
    }

    val maxVal = maxOf(
      rxHistory.maxOrNull() ?: 0f,
      txHistory.maxOrNull() ?: 0f,
      10f
    )

    fun buildLinePath(values: List<Float>): Path {
      val path = Path()
      if (values.isEmpty()) return path
      val stepX = if (values.size > 1) w / (values.size - 1) else w
      values.forEachIndexed { idx, value ->
        val x = idx * stepX
        val normalized = (value / maxVal).coerceIn(0f, 1f)
        val y = h - (normalized * (h - 8.dp.toPx())) - 4.dp.toPx()
        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
      }
      return path
    }

    val rxPath = buildLinePath(rxHistory)
    val txPath = buildLinePath(txHistory)

    // Fill area under Rx line
    if (rxHistory.size > 1) {
      val fillPath = Path().apply {
        addPath(rxPath)
        lineTo(w, h)
        lineTo(0f, h)
        close()
      }
      drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
          colors = listOf(rxColor.copy(alpha = 0.25f), Color.Transparent)
        )
      )
    }

    drawPath(
      path = txPath,
      color = txColor,
      style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    )
    drawPath(
      path = rxPath,
      color = rxColor,
      style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
    )
  }
}

@Composable
fun SecurityScoreGauge(
  score: Int,
  modifier: Modifier = Modifier
) {
  val vpnColors = LocalVpnColors.current
  val animatedSweep by animateFloatAsState(
    targetValue = (score.coerceIn(0, 100) / 100f) * 260f,
    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
    label = "score_sweep"
  )

  val scoreColor = when {
    score >= 85 -> vpnColors.protectedGreen
    score >= 60 -> vpnColors.telemetryCyan
    score >= 40 -> vpnColors.warningAmber
    else -> vpnColors.dangerCrimson
  }

  val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

  Box(
    modifier = modifier.size(112.dp),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokeWidth = 10.dp.toPx()
      val inset = strokeWidth / 2f
      val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
      drawArc(
        color = trackColor,
        startAngle = 140f,
        sweepAngle = 260f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
      )
      drawArc(
        color = scoreColor,
        startAngle = 140f,
        sweepAngle = animatedSweep,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
      )
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "$score%",
        style = MaterialTheme.typography.headlineMedium,
        color = scoreColor
      )
      Text(
        text = "SCORE",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

fun formatDuration(connectedSinceMs: Long, nowMs: Long): String {
  if (connectedSinceMs <= 0L || nowMs <= connectedSinceMs) return "00:00:00"
  val totalSec = (nowMs - connectedSinceMs) / 1000L
  val hrs = totalSec / 3600L
  val mins = (totalSec % 3600L) / 60L
  val secs = totalSec % 60L
  return "%02d:%02d:%02d".format(hrs, mins, secs)
}

fun formatBytes(bytes: Long): String {
  if (bytes < 1024L) return "$bytes B"
  val kb = bytes / 1024.0
  if (kb < 1024.0) return "%.1f KB".format(kb)
  val mb = kb / 1024.0
  if (mb < 1024.0) return "%.2f MB".format(mb)
  val gb = mb / 1024.0
  return "%.2f GB".format(gb)
}

fun formatSpeed(kbps: Float): String {
  return if (kbps >= 1000f) {
    "%.2f Mbps".format(kbps / 1000f)
  } else {
    "%.1f Kbps".format(kbps)
  }
}

private data class MapPin(val serverId: String, val nx: Float, val ny: Float)

private val worldNodePins = listOf(
  MapPin("us-sjc-01", 0.16f, 0.41f),
  MapPin("us-nyc-01", 0.27f, 0.39f),
  MapPin("ca-tor-01", 0.25f, 0.33f),
  MapPin("br-gru-01", 0.34f, 0.72f),
  MapPin("is-rek-sec", 0.42f, 0.20f),
  MapPin("uk-lon-01", 0.47f, 0.30f),
  MapPin("nl-ams-01", 0.50f, 0.31f),
  MapPin("de-fra-01", 0.52f, 0.33f),
  MapPin("ch-zrh-01", 0.51f, 0.36f),
  MapPin("se-sto-sec", 0.54f, 0.22f),
  MapPin("in-mum-01", 0.69f, 0.50f),
  MapPin("in-blr-02", 0.71f, 0.55f),
  MapPin("sg-sin-01", 0.78f, 0.60f),
  MapPin("jp-tyo-01", 0.87f, 0.40f),
  MapPin("au-syd-01", 0.88f, 0.76f)
)

@Composable
fun CyberRouteMapCanvas(
  selectedServerId: String,
  connectionState: VpnConnectionState,
  modifier: Modifier = Modifier
) {
  val vpnColors = LocalVpnColors.current
  val primaryColor = vpnColors.protectedGreen
  val secondaryColor = vpnColors.telemetryCyan
  val dotGridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
  val pulseCoreColor = MaterialTheme.colorScheme.onBackground
  val isConnected = connectionState == VpnConnectionState.CONNECTED
  val isConnecting = connectionState == VpnConnectionState.CONNECTING

  val transition = rememberInfiniteTransition(label = "route_pulse")
  val travelProgress by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1900, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "packet_travel"
  )

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(126.dp)
  ) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@Canvas

    // Dot-matrix tactical world grid
    val cols = 28
    val rows = 10
    for (c in 0..cols) {
      for (r in 0..rows) {
        val gx = (c / cols.toFloat()) * w
        val gy = (r / rows.toFloat()) * h
        // Keep stylized continent density bands
        val nx = c / cols.toFloat()
        val ny = r / rows.toFloat()
        val inBand = (nx in 0.10f..0.38f && ny in 0.22f..0.82f) ||
          (nx in 0.41f..0.60f && ny in 0.16f..0.68f) ||
          (nx in 0.62f..0.92f && ny in 0.24f..0.84f)
        if (inBand) {
          drawCircle(
            color = dotGridColor,
            radius = 1.6.dp.toPx(),
            center = Offset(gx, gy)
          )
        }
      }
    }

    val origin = Offset(w * 0.66f, h * 0.52f)
    val targetPin = worldNodePins.firstOrNull { it.serverId == selectedServerId } ?: worldNodePins.first()
    val target = Offset(w * targetPin.nx, h * targetPin.ny)

    // Draw inactive global relay nodes
    worldNodePins.forEach { pin ->
      val pos = Offset(w * pin.nx, h * pin.ny)
      val active = pin.serverId == selectedServerId
      drawCircle(
        color = if (active) primaryColor.copy(alpha = 0.28f) else secondaryColor.copy(alpha = 0.18f),
        radius = if (active) 10.dp.toPx() else 4.dp.toPx(),
        center = pos
      )
      drawCircle(
        color = if (active) primaryColor else secondaryColor.copy(alpha = 0.6f),
        radius = if (active) 4.dp.toPx() else 2.dp.toPx(),
        center = pos
      )
    }

    // Draw origin device node
    drawCircle(
      color = secondaryColor.copy(alpha = 0.25f),
      radius = 8.dp.toPx(),
      center = origin
    )
    drawCircle(
      color = secondaryColor,
      radius = 3.5.dp.toPx(),
      center = origin
    )

    // Draw animated encrypted tunnel arc between device and selected node
    val midX = (origin.x + target.x) / 2f
    val arcLift = kotlin.math.abs(origin.x - target.x) * 0.24f + 16.dp.toPx()
    val control = Offset(midX, minOf(origin.y, target.y) - arcLift)

    val arcPath = Path().apply {
      moveTo(origin.x, origin.y)
      quadraticTo(control.x, control.y, target.x, target.y)
    }

    drawPath(
      path = arcPath,
      brush = Brush.linearGradient(
        colors = listOf(
          secondaryColor.copy(alpha = if (isConnected || isConnecting) 0.9f else 0.35f),
          primaryColor.copy(alpha = if (isConnected || isConnecting) 0.95f else 0.35f)
        ),
        start = origin,
        end = target
      ),
      style = Stroke(
        width = if (isConnected) 2.5.dp.toPx() else 1.5.dp.toPx(),
        cap = StrokeCap.Round
      )
    )

    if (isConnected || isConnecting) {
      val t = travelProgress
      val inv = 1f - t
      val px = inv * inv * origin.x + 2f * inv * t * control.x + t * t * target.x
      val py = inv * inv * origin.y + 2f * inv * t * control.y + t * t * target.y
      drawCircle(
        color = primaryColor.copy(alpha = 0.4f),
        radius = 7.dp.toPx(),
        center = Offset(px, py)
      )
      drawCircle(
        color = pulseCoreColor,
        radius = 3.dp.toPx(),
        center = Offset(px, py)
      )
    }
  }
}
