package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class LanePalette(
  val accent: Color,
  val wash: Color,
  val onAccent: Color = Color.White,
)

@Immutable
data class MultiCalcExtendedColors(
  val isDark: Boolean,
  val canvas: Color,
  val surfaceElevated: Color,
  val keyDigit: Color,
  val keyUtility: Color,
  val keyOperator: Color,
  val ink: Color,
  val inkMuted: Color,
  val inkSubtle: Color,
  val divider: Color,
  val equalsFill: Color,
  val equalsSoft: Color,
  val laneA: LanePalette,
  val laneB: LanePalette,
  val laneC: LanePalette,
  val laneD: LanePalette,
) {
  fun laneFor(index: Int): LanePalette =
    when (index % 4) {
      0 -> laneA
      1 -> laneB
      2 -> laneC
      else -> laneD
    }
}

private val LightExtendedColors =
  MultiCalcExtendedColors(
    isDark = false,
    canvas = LightCanvas,
    surfaceElevated = LightSurfaceElevated,
    keyDigit = LightKeyDigit,
    keyUtility = LightKeyUtility,
    keyOperator = LightKeyOperator,
    ink = LightInk,
    inkMuted = LightInkMuted,
    inkSubtle = LightInkSubtle,
    divider = LightDivider,
    equalsFill = SignalVermilion,
    equalsSoft = SignalVermilionSoft,
    laneA = LanePalette(accent = LaneATeal, wash = LaneATealWash, onAccent = Color.White),
    laneB = LanePalette(accent = LaneBCobalt, wash = LaneBCobaltWash, onAccent = Color.White),
    laneC = LanePalette(accent = LaneCAmber, wash = LaneCAmberWash, onAccent = Color.White),
    laneD = LanePalette(accent = LaneDRose, wash = LaneDRoseWash, onAccent = Color.White),
  )

private val DarkExtendedColors =
  MultiCalcExtendedColors(
    isDark = true,
    canvas = DarkCanvas,
    surfaceElevated = DarkSurfaceElevated,
    keyDigit = DarkKeyDigit,
    keyUtility = DarkKeyUtility,
    keyOperator = DarkKeyOperator,
    ink = DarkInk,
    inkMuted = DarkInkMuted,
    inkSubtle = DarkInkSubtle,
    divider = DarkDivider,
    equalsFill = SignalVermilionDark,
    equalsSoft = SignalVermilionSoftDark,
    laneA = LanePalette(accent = LaneATealDark, wash = LaneATealWashDark, onAccent = DarkCanvas),
    laneB = LanePalette(accent = LaneBCobaltDark, wash = LaneBCobaltWashDark, onAccent = DarkCanvas),
    laneC = LanePalette(accent = LaneCAmberDark, wash = LaneCAmberWashDark, onAccent = DarkCanvas),
    laneD = LanePalette(accent = LaneDRoseDark, wash = LaneDRoseWashDark, onAccent = DarkCanvas),
  )

val LocalMultiCalcColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme =
  lightColorScheme(
    primary = SignalVermilion,
    onPrimary = Color.White,
    primaryContainer = SignalVermilionSoft,
    onPrimaryContainer = LightInk,
    secondary = LaneATeal,
    onSecondary = Color.White,
    secondaryContainer = LaneATealWash,
    onSecondaryContainer = LightInk,
    tertiary = LaneBCobalt,
    onTertiary = Color.White,
    tertiaryContainer = LaneBCobaltWash,
    onTertiaryContainer = LightInk,
    background = LightCanvas,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightKeyUtility,
    onSurfaceVariant = LightInkMuted,
    outline = LightDivider,
    outlineVariant = LightDivider,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = SignalVermilionDark,
    onPrimary = Color.White,
    primaryContainer = SignalVermilionSoftDark,
    onPrimaryContainer = DarkInk,
    secondary = LaneATealDark,
    onSecondary = DarkCanvas,
    secondaryContainer = LaneATealWashDark,
    onSecondaryContainer = DarkInk,
    tertiary = LaneBCobaltDark,
    onTertiary = DarkCanvas,
    tertiaryContainer = LaneBCobaltWashDark,
    onTertiaryContainer = DarkInk,
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkKeyUtility,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkDivider,
    outlineVariant = DarkDivider,
  )

private val AppShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun MultiCalcTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).apply {
          isAppearanceLightStatusBars = !darkTheme
          isAppearanceLightNavigationBars = !darkTheme
        }
      }
    }
  }

  CompositionLocalProvider(LocalMultiCalcColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = AppShapes,
      content = content,
    )
  }
}

object MultiCalcTheme {
  val colors: MultiCalcExtendedColors
    @Composable get() = LocalMultiCalcColors.current
}
