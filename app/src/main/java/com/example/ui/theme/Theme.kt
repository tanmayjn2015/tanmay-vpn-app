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
  val protectedGreen: Color = NeonLime,
  val protectedGreenContainer: Color = NeonLimeDark,
  val telemetryCyan: Color = NeonCyan,
  val telemetryCyanContainer: Color = NeonCyanDark,
  val accentMagenta: Color = NeonMagenta,
  val accentMagentaContainer: Color = NeonMagentaDark,
  val electricBlue: Color = NeonBlue,
  val warningAmber: Color = CyberAmber,
  val warningAmberContainer: Color = CyberAmberDark,
  val dangerCrimson: Color = CyberCrimson,
  val dangerCrimsonContainer: Color = CyberCrimsonDark,
  val cardBorder: Color = NeonOutline,
  val textMuted: Color = TextMuted
)

val LocalVpnColors = staticCompositionLocalOf { VpnSemanticColors() }

private fun buildColorScheme(
  primary: Color,
  primaryContainer: Color,
  secondary: Color,
  secondaryContainer: Color,
  tertiary: Color,
  tertiaryContainer: Color,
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
  tertiary = tertiary,
  onTertiary = background,
  tertiaryContainer = tertiaryContainer,
  onTertiaryContainer = tertiary,
  error = CyberCrimson,
  onError = NeonWhite,
  errorContainer = CyberCrimsonDark,
  onErrorContainer = CyberCrimson,
  background = background,
  onBackground = NeonWhite,
  surface = surface,
  onSurface = NeonWhite,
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
    AppDesignTheme.PREMIUM_NEON -> {
      val scheme = buildColorScheme(
        primary = NeonCyan,
        primaryContainer = NeonCyanDark,
        secondary = NeonLime,
        secondaryContainer = NeonLimeDark,
        tertiary = NeonMagenta,
        tertiaryContainer = NeonMagentaDark,
        background = NeonBackground,
        surface = NeonSurface,
        surfaceElevated = NeonSurfaceElevated,
        surfaceHighest = NeonSurfaceHighest,
        outline = NeonOutline
      )
      val semantic = VpnSemanticColors(
        protectedGreen = NeonLime,
        protectedGreenContainer = NeonLimeDark,
        telemetryCyan = NeonCyan,
        telemetryCyanContainer = NeonCyanDark,
        accentMagenta = NeonMagenta,
        accentMagentaContainer = NeonMagentaDark,
        electricBlue = NeonBlue,
        cardBorder = NeonOutline
      )
      scheme to semantic
    }
    AppDesignTheme.OBSIDIAN_EMERALD -> {
      val scheme = buildColorScheme(
        primary = CyberEmerald,
        primaryContainer = CyberEmeraldDark,
        secondary = CyberCyan,
        secondaryContainer = CyberCyanDark,
        tertiary = CyberAmber,
        tertiaryContainer = CyberAmberDark,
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
        telemetryCyanContainer = CyberCyanDark,
        accentMagenta = NeonMagenta,
        accentMagentaContainer = NeonMagentaDark,
        electricBlue = NeonBlue,
        cardBorder = ObsidianOutline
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
      val scheme = buildColorScheme(
        primary, primaryDark, secondary, secondaryDark,
        NeonCyan, NeonCyanDark, bg, surf, elev, high, out
      )
      val semantic = VpnSemanticColors(
        protectedGreen = primary,
        protectedGreenContainer = primaryDark,
        telemetryCyan = secondary,
        telemetryCyanContainer = secondaryDark,
        accentMagenta = NeonMagenta,
        accentMagentaContainer = NeonMagentaDark,
        electricBlue = NeonBlue,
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
      val scheme = buildColorScheme(
        primary, primaryDark, secondary, secondaryDark,
        CyberAmber, CyberAmberDark, bg, surf, elev, high, out
      )
      val semantic = VpnSemanticColors(
        protectedGreen = primary,
        protectedGreenContainer = primaryDark,
        telemetryCyan = secondary,
        telemetryCyanContainer = secondaryDark,
        accentMagenta = CyberAmber,
        accentMagentaContainer = CyberAmberDark,
        electricBlue = NeonBlue,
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
      val scheme = buildColorScheme(
        primary, primaryDark, secondary, secondaryDark,
        NeonMagenta, NeonMagentaDark, bg, surf, elev, high, out
      )
      val semantic = VpnSemanticColors(
        protectedGreen = primary,
        protectedGreenContainer = primaryDark,
        telemetryCyan = secondary,
        telemetryCyanContainer = secondaryDark,
        accentMagenta = NeonMagenta,
        accentMagentaContainer = NeonMagentaDark,
        electricBlue = NeonBlue,
        cardBorder = out
      )
      scheme to semantic
    }
  }
}

private val TanmayShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(30.dp)
)

fun themeAccentPreviewColor(theme: AppDesignTheme): Color = when (theme) {
  AppDesignTheme.PREMIUM_NEON -> NeonCyan
  AppDesignTheme.OBSIDIAN_EMERALD -> CyberEmerald
  AppDesignTheme.CYBER_COBALT -> Color(0xFF38BDF8)
  AppDesignTheme.TACTICAL_AMBER -> Color(0xFFFBBF24)
  AppDesignTheme.CRIMSON_STEALTH -> Color(0xFFFB7185)
}

@Composable
fun TanmayVpnTheme(
  designTheme: AppDesignTheme = AppDesignTheme.PREMIUM_NEON,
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
