package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color

private val DarkColorScheme =
  darkColorScheme(
    primary = CosmicCyan,
    secondary = CosmicOrange,
    tertiary = CosmicPurple,
    background = CosmicBackground,
    surface = CosmicSurface,
    onPrimary = Color(0xFF07080F),
    onSecondary = Color(0xFF07080F),
    onTertiary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White,
    surfaceVariant = CosmicSurfaceVariant,
    onSurfaceVariant = Color(0xFFC4C5D6),
    error = CosmicMagenta,
    onError = Color.White
  )

private val LightColorScheme = DarkColorScheme // Default both to our awesome cosmic theme to match the image!

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force true to match the dark mockup UI by default
  dynamicColor: Boolean = false, // Disable dynamic colors to keep our exact custom branding
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
