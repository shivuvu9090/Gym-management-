package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val GymProLightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = OnTealDark,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealBright,
    secondary = CyanSecondary,
    onSecondary = OnTealDark,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanSecondary,
    tertiary = StatusSuccess,
    onTertiary = OnTealDark,
    tertiaryContainer = StatusSuccessContainer,
    onTertiaryContainer = StatusSuccess,
    background = CharcoalBase,
    onBackground = TextPrimary,
    surface = CharcoalSurface,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FBFF),
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = CharcoalElevated,
    surfaceContainerHighest = CharcoalBorder,
    outline = CharcoalBorder,
    outlineVariant = CharcoalDivider,
    error = StatusError,
    onError = Color(0xFFFFFFFF),
    errorContainer = StatusErrorContainer,
    onErrorContainer = StatusError
)

private val GymShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun GymProTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = true
                    isAppearanceLightNavigationBars = true
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = GymProLightColorScheme,
        typography = GymTypography,
        shapes = GymShapes,
        content = content
    )
}
