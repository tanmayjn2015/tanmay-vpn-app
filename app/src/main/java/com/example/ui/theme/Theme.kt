package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AppDesignTheme

@Immutable
data class VpnSemanticColors(
  val protectedGreen: Color = CyberEmerald,
  val protectedGreenContainer: Color = CyberEmeraldDark,
  val telemetryCyan: Color = CyberCyan,
  val telemetryCyanContainer: Color = CyberCyanDark,
  val warningAmber: Color = CyberAmber,
  val warningAmberContainer: Color = CyberAmberDark,
  val dangerCrimson: Color = CyberCrimson,
  val dangerCrimsonContainer: Color = CyberCrimsonDark,
  val cardBorder: Color = ObsidianOutline,
  val textMuted: Color = TextMuted
)

val LocalVpnColors = staticCompositionLocalOf { VpnSemanticColors() }

private fun buildColorScheme(
  primary: Color,
  primaryContainer: Color,
  secondary: Color,
  secondaryContainer: Color,
  background: Color,
  surface: Color,
  surfaceElevated: Color,
  surfaceHighest: Color,
  outline: Color
): ColorScheme = darkColorScheme(
  primary = primary,
  onPrimary = background,
  primaryContainer = primaryContainer,
  onPrimaryContainer = primary,
  secondary = secondary,
  onSecondary = background,
  secondaryContainer = secondaryContainer,
  onSecondaryContainer = secondary,
  tertiary = CyberAmber,
  onTertiary = background,
  tertiaryContainer = CyberAmberDark,
  onTertiaryContainer = CyberAmber,
  error = CyberCrimson,
  onError = TextPrimary,
  errorContainer = CyberCrimsonDark,
  onErrorContainer = CyberCrimson,
  background = background,
  onBackground = TextPrimary,
  surface = surface,
  onSurface = TextPrimary,
  surfaceVariant = surfaceElevated,
  onSurfaceVariant = TextSecondary,
  surfaceContainerLowest = background,
  surfaceContainerLow = surface,
  surfaceContainer = surfaceElevated,
  surfaceContainerHigh = surfaceHighest,
  outline = outline,
  outlineVariant = outline
)

private fun semanticColorsFor(theme: AppDesignTheme): Pair<ColorScheme, VpnSemanticColors> {
  return when (theme) {
    AppDesignTheme.OBSIDIAN_EMERALD -> {
      val scheme = buildColorScheme(
        primary = CyberEmerald,
        primaryContainer = CyberEmeraldDark,
        secondary = CyberCyan,
        secondaryContainer = CyberCyanDark,
        background = ObsidianNight,
        surface = ObsidianSurface,
        surfaceElevated = ObsidianSurfaceElevated,
        surfaceHighest = ObsidianSurfaceHighest,
        outline = ObsidianOutline
      )
      val semantic = VpnSemanticColors(
        protectedGreen = CyberEmerald,
        protectedGreenContainer = CyberEmeraldDark,
        telemetryCyan = CyberCyan,
        telemetryCyanContainer = CyberCyanDark
      )
      scheme to semantic
    }
    AppDesignTheme.CYBER_COBALT -> {
      val primary = Color(0xFF38BDF8)
      val primaryDark = Color(0xFF0C3554)
      val secondary = Color(0xFF818CF8)
      val secondaryDark = Color(0xFF212456)
      val bg = Color(0xFF070B14)
      val surf = Color(0xFF0F172A)
      val elev = Color(0xFF16213A)
      val high = Color(0xFF1E2B4B)
      val out = Color(0xFF283A5E)
      val scheme = buildColorScheme(primary, primaryDark, secondary, secondaryDark, bg, surf, elev, high, out)
      val semantic = VpnSemanticColors(
        protectedGreen = primary,
        protectedGreenContainer = primaryDark,
        telemetryCyan = secondary,
        telemetryCyanContainer = secondaryDark,
        cardBorder = out
      )
      scheme to semantic
    }
    AppDesignTheme.TACTICAL_AMBER -> {
      val primary = Color(0xFFFBBF24)
      val primaryDark = Color(0xFF422E05)
      val secondary = Color(0xFF34D399)
      val secondaryDark = Color(0xFF063D2B)
      val bg = Color(0xFF0C0A09)
      val surf = Color(0xFF161311)
      val elev = Color(0xFF211C19)
      val high = Color(0xFF2B2420)
      val out = Color(0xFF3D332C)
      val scheme = buildColorScheme(primary, primaryDark, secondary, secondaryDark, bg, surf, elev, high, out)
      val semantic = VpnSemanticColors(
        protectedGreen = primary,
        protectedGreenContainer = primaryDark,
        telemetryCyan = secondary,
        telemetryCyanContainer = secondaryDark,
        cardBorder = out
      )
      scheme to semantic
    }
    AppDesignTheme.CRIMSON_STEALTH -> {
      val primary = Color(0xFFFB7185)
      val primaryDark = Color(0xFF4C0D1B)
      val secondary = Color(0xFF22D3EE)
      val secondaryDark = Color(0xFF083944)
      val bg = Color(0xFF0D070A)
      val surf = Color(0xFF171015)
      val elev = Color(0xFF231720)
      val high = Color(0xFF2E1E29)
      val out = Color(0xFF422A3A)
      val scheme = buildColorScheme(primary, primaryDark, secondary, secondaryDark, bg, surf, elev, high, out)
      val semantic = VpnSemanticColors(
        protectedGreen = primary,
        protectedGreenContainer = primaryDark,
        telemetryCyan = secondary,
        telemetryCyanContainer = secondaryDark,
        cardBorder = out
      )
      scheme to semantic
    }
  }
}

private val TanmayShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp)
)

fun themeAccentPreviewColor(theme: AppDesignTheme): Color = when (theme) {
  AppDesignTheme.OBSIDIAN_EMERALD -> CyberEmerald
  AppDesignTheme.CYBER_COBALT -> Color(0xFF38BDF8)
  AppDesignTheme.TACTICAL_AMBER -> Color(0xFFFBBF24)
  AppDesignTheme.CRIMSON_STEALTH -> Color(0xFFFB7185)
}

@Composable
fun TanmayVpnTheme(
  designTheme: AppDesignTheme = AppDesignTheme.OBSIDIAN_EMERALD,
  content: @Composable () -> Unit
) {
  val (colorScheme, semanticColors) = semanticColorsFor(designTheme)
  CompositionLocalProvider(LocalVpnColors provides semanticColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = TanmayVpnTypography,
      shapes = TanmayShapes,
      content = content
    )
  }
}
