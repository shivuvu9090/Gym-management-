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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class GymChiefExtendedColors(
    val background: Color,
    val heroSurface: Color,
    val card: Color,
    val cardElevated: Color,
    val bottomBar: Color,
    val sheet: Color,
    val border: Color,
    val divider: Color,
    val inputBorder: Color,
    val accent: Color,
    val onAccent: Color,
    val olivePill: Color,
    val oliveIconBg: Color,
    val oliveExampleBg: Color,
    val helpCardBg: Color,
    val helpCardBorder: Color,
    val helpCardTitle: Color,
    val helpCardBody: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val statusActive: Color,
    val statusExpiring: Color,
    val statusExpired: Color,
    val switchTrackOff: Color,
    val switchThumbOff: Color,
    val isDark: Boolean
)

val LocalGcColors = staticCompositionLocalOf {
    GymChiefExtendedColors(
        background = GcBackgroundDark,
        heroSurface = GcHeroSurfaceDark,
        card = GcCardDark,
        cardElevated = GcCardElevatedDark,
        bottomBar = GcBottomBarDark,
        sheet = GcSheetDark,
        border = GcBorderDark,
        divider = GcDividerDark,
        inputBorder = GcInputBorderDark,
        accent = GcLime,
        onAccent = GcOnLime,
        olivePill = GcOlivePill,
        oliveIconBg = GcOliveIconBg,
        oliveExampleBg = GcOliveExampleBg,
        helpCardBg = GcHelpCardBg,
        helpCardBorder = GcHelpCardBorder,
        helpCardTitle = GcHelpCardTitle,
        helpCardBody = GcHelpCardBody,
        textPrimary = GcTextPrimaryDark,
        textSecondary = GcTextSecondaryDark,
        textMuted = GcTextMutedDark,
        statusActive = GcStatusActive,
        statusExpiring = GcStatusExpiring,
        statusExpired = GcStatusExpired,
        switchTrackOff = GcSwitchTrackOffDark,
        switchThumbOff = GcSwitchThumbOffDark,
        isDark = true
    )
}

object GcTheme {
    val colors: GymChiefExtendedColors
        @Composable get() = LocalGcColors.current
}

private val GcShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun GymChiefTheme(
    themeMode: String = "dark",
    accentName: String = "Lime",
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        "light" -> false
        "system" -> isSystemInDarkTheme()
        else -> true
    }
    val accent = AccentOptions.firstOrNull { it.first.equals(accentName, ignoreCase = true) }?.second ?: GcLime
    val onAccent = if (accent.luminance() > 0.4f) Color(0xFF101207) else Color.White

    val extended = if (useDark) {
        GymChiefExtendedColors(
            background = GcBackgroundDark,
            heroSurface = GcHeroSurfaceDark,
            card = GcCardDark,
            cardElevated = GcCardElevatedDark,
            bottomBar = GcBottomBarDark,
            sheet = GcSheetDark,
            border = GcBorderDark,
            divider = GcDividerDark,
            inputBorder = GcInputBorderDark,
            accent = accent,
            onAccent = onAccent,
            olivePill = GcOlivePill,
            oliveIconBg = GcOliveIconBg,
            oliveExampleBg = GcOliveExampleBg,
            helpCardBg = GcHelpCardBg,
            helpCardBorder = GcHelpCardBorder,
            helpCardTitle = GcHelpCardTitle,
            helpCardBody = GcHelpCardBody,
            textPrimary = GcTextPrimaryDark,
            textSecondary = GcTextSecondaryDark,
            textMuted = GcTextMutedDark,
            statusActive = GcStatusActive,
            statusExpiring = GcStatusExpiring,
            statusExpired = GcStatusExpired,
            switchTrackOff = GcSwitchTrackOffDark,
            switchThumbOff = GcSwitchThumbOffDark,
            isDark = true
        )
    } else {
        GymChiefExtendedColors(
            background = GcBackgroundLight,
            heroSurface = GcHeroSurfaceLight,
            card = GcCardLight,
            cardElevated = Color(0xFFEEF1E4),
            bottomBar = Color(0xFFFFFFFF),
            sheet = Color(0xFFFFFFFF),
            border = GcBorderLight,
            divider = Color(0xFFE5E8DA),
            inputBorder = Color(0xFFBEC4AE),
            accent = if (accentName == "Lime") Color(0xFF6B8A00) else accent,
            onAccent = Color.White,
            olivePill = GcOlivePillLight,
            oliveIconBg = Color(0xFFE7EFC9),
            oliveExampleBg = Color(0xFFEEF4D8),
            helpCardBg = Color(0xFFE7F0FD),
            helpCardBorder = Color(0xFFBDD5F7),
            helpCardTitle = Color(0xFF1D5EB8),
            helpCardBody = Color(0xFF28466E),
            textPrimary = GcTextPrimaryLight,
            textSecondary = GcTextSecondaryLight,
            textMuted = Color(0xFF7B806E),
            statusActive = Color(0xFF189E54),
            statusExpiring = Color(0xFFD98200),
            statusExpired = Color(0xFFD13A37),
            switchTrackOff = Color(0xFFD5DAC8),
            switchThumbOff = Color(0xFFFFFFFF),
            isDark = false
        )
    }

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = extended.accent,
            onPrimary = extended.onAccent,
            secondary = extended.olivePill,
            onSecondary = extended.accent,
            background = extended.background,
            onBackground = extended.textPrimary,
            surface = extended.card,
            onSurface = extended.textPrimary,
            surfaceVariant = extended.cardElevated,
            onSurfaceVariant = extended.textSecondary,
            outline = extended.border,
            error = extended.statusExpired
        )
    } else {
        lightColorScheme(
            primary = extended.accent,
            onPrimary = extended.onAccent,
            secondary = extended.olivePill,
            onSecondary = extended.textPrimary,
            background = extended.background,
            onBackground = extended.textPrimary,
            surface = extended.card,
            onSurface = extended.textPrimary,
            surfaceVariant = extended.cardElevated,
            onSurfaceVariant = extended.textSecondary,
            outline = extended.border,
            error = extended.statusExpired
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDark
                isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalGcColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GymChiefTypography,
            shapes = GcShapes,
            content = content
        )
    }
}
