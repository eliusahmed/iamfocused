package com.iamfocused.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.iamfocused.app.domain.model.ThemeMode

private val ForestGreen = Color(0xFF1B5E4A)
private val SoftMint = Color(0xFF6BD4B1)
private val PaperBackground = Color(0xFFF7F8F5)
private val PaperSurface = Color(0xFFFFFFFF)
private val SoftSage = Color(0xFFE3EFEA)
private val DeepSlate = Color(0xFF15201C)

private val OledBackground = Color(0xFF0E1210)
private val OledSurface = Color(0xFF161C19)
private val OledSurfaceVariant = Color(0xFF1F2824)

private val LightColors = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = SoftSage,
    onPrimaryContainer = Color(0xFF0B3528),
    secondary = Color(0xFF3E6356),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCEAE4),
    onSecondaryContainer = Color(0xFF132E25),
    background = PaperBackground,
    onBackground = DeepSlate,
    surface = PaperSurface,
    onSurface = DeepSlate,
    surfaceVariant = Color(0xFFEBEFEA),
    onSurfaceVariant = Color(0xFF4A5752),
    outline = Color(0xFFC5CFC9)
)

private val DarkColors = darkColorScheme(
    primary = SoftMint,
    onPrimary = Color(0xFF052E21),
    primaryContainer = Color(0xFF164738),
    onPrimaryContainer = Color(0xFFC6F4E3),
    secondary = Color(0xFFA2C9BA),
    onSecondary = Color(0xFF0D2E23),
    secondaryContainer = Color(0xFF213C32),
    onSecondaryContainer = Color(0xFFD0ECE1),
    background = OledBackground,
    onBackground = Color(0xFFF2F6F4),
    surface = OledSurface,
    onSurface = Color(0xFFF2F6F4),
    surfaceVariant = OledSurfaceVariant,
    onSurfaceVariant = Color(0xFFBAC8C2),
    outline = Color(0xFF42524B)
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

val LocalIsDarkGlass = compositionLocalOf { false }

@Composable
fun FocusedTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalIsDarkGlass provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = AppTypography,
            content = content
        )
    }
}

