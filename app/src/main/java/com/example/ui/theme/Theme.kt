package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.EnglishEmpireStrings
import com.example.ui.LocalEmpireStrings
import com.example.ui.PersianEmpireStrings

@Immutable
data class EmpireExtendedColors(
    val gold: Color,
    val silver: Color,
    val navy: Color,
    val profit: Color,
    val loss: Color,
    val warning: Color,
    val isDark: Boolean
)

val LocalEmpireColors = staticCompositionLocalOf {
    EmpireExtendedColors(
        gold = SovereignGold,
        silver = BrushedSilver,
        navy = MidnightNavy,
        profit = ProfitEmerald,
        loss = LossCrimson,
        warning = WarningAmber,
        isDark = true
    )
}

private val EmpireDarkColorScheme = darkColorScheme(
    primary = SovereignGold,
    onPrimary = ObsidianBlack,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = BrightGold,
    secondary = BrushedSilver,
    onSecondary = ObsidianBlack,
    secondaryContainer = MaritimeNavy,
    onSecondaryContainer = CrispWhite,
    tertiary = TreasuryBlue,
    onTertiary = PureWhite,
    tertiaryContainer = DeepSlateNavy,
    onTertiaryContainer = CrispWhite,
    background = ObsidianBlack,
    onBackground = CrispWhite,
    surface = MidnightNavy,
    onSurface = CrispWhite,
    surfaceVariant = MaritimeNavy,
    onSurfaceVariant = MutedSilver,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = SoftNavySurface,
    surfaceContainer = MidnightNavy,
    surfaceContainerHigh = MaritimeNavy,
    surfaceContainerHighest = DeepSlateNavy,
    outline = DeepSlateNavy,
    outlineVariant = Color(0xFF222730),
    error = LossCrimson,
    onError = PureWhite
)

private val EmpireLightColorScheme = lightColorScheme(
    primary = BurnishedGold,
    onPrimary = RichBlackInk,
    primaryContainer = GoldWashLight,
    onPrimaryContainer = Color(0xFF2A1F04),
    secondary = SlateInk,
    onSecondary = PureWhite,
    secondaryContainer = PlatinumSilver,
    onSecondaryContainer = RichBlackInk,
    tertiary = RoyalBlue,
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFDBEAFE),
    onTertiaryContainer = Color(0xFF1E3A8A),
    background = AlabasterBg,
    onBackground = RichBlackInk,
    surface = PureWhite,
    onSurface = RichBlackInk,
    surfaceVariant = PlatinumSilver,
    onSurfaceVariant = SlateInk,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFF9FAFC),
    surfaceContainer = Color(0xFFF0F3F7),
    surfaceContainerHigh = PlatinumSilver,
    surfaceContainerHighest = Color(0xFFDDE3EC),
    outline = Color(0xFFDFE4EC),
    outlineVariant = Color(0xFFEBEEF3),
    error = LossCrimsonLight,
    onError = PureWhite
)

val GlobalEmpireShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun GlobalEmpireTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isPersian: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EmpireDarkColorScheme else EmpireLightColorScheme
    val extendedColors = if (darkTheme) {
        EmpireExtendedColors(
            gold = SovereignGold,
            silver = BrushedSilver,
            navy = MidnightNavy,
            profit = ProfitEmerald,
            loss = LossCrimson,
            warning = WarningAmber,
            isDark = true
        )
    } else {
        EmpireExtendedColors(
            gold = BurnishedGold,
            silver = SlateInk,
            navy = MidnightNavy,
            profit = ProfitEmeraldLight,
            loss = LossCrimsonLight,
            warning = WarningAmber,
            isDark = false
        )
    }

    val typography = if (isPersian) PersianEmpireTypography else GlobalEmpireTypography
    val strings = if (isPersian) PersianEmpireStrings else EnglishEmpireStrings
    val layoutDir = if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalEmpireColors provides extendedColors,
        LocalEmpireStrings provides strings,
        LocalLayoutDirection provides layoutDir
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = GlobalEmpireShapes,
            content = content
        )
    }
}
