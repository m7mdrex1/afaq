package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private fun darkScheme() =
  darkColorScheme(
    primary = SakeenBlue,
    onPrimary = Color.White,
    primaryContainer = SakeenBlueContainer,
    onPrimaryContainer = SakeenBlueLight,
    secondary = SakeenGold,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF2C2416),
    onSecondaryContainer = SakeenAmber,
    tertiary = SakeenEmerald,
    onTertiary = Color.White,
    background = SakeenNavyDark,
    onBackground = TextWhite,
    surface = SakeenCardBg,
    onSurface = TextWhite,
    surfaceVariant = SakeenCardHover,
    onSurfaceVariant = TextMuted,
    outline = SakeenCardBorder,
  )

private fun lightScheme() =
  lightColorScheme(
    primary = SakeenBlue,
    onPrimary = Color.White,
    primaryContainer = SakeenBlueContainer,
    onPrimaryContainer = SakeenBlueLight,
    secondary = SakeenGold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFDF6E2),
    onSecondaryContainer = SakeenAmber,
    tertiary = SakeenEmerald,
    onTertiary = Color.White,
    background = SakeenNavyDark,
    onBackground = TextWhite,
    surface = SakeenCardBg,
    onSurface = TextWhite,
    surfaceVariant = SakeenCardHover,
    onSurfaceVariant = TextMuted,
    outline = SakeenCardBorder,
    surfaceContainerHigh = SakeenCardBg,
    surfaceContainerLow = SakeenCardBg,
    surfaceContainer = SakeenCardBg,
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // For prayer app, deep dark & emerald theme is the signature aesthetic
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      // App theme setting (dark = default, the signature look); light is optional.
      AfaqPalette.light -> lightScheme()
      else -> darkScheme()
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
