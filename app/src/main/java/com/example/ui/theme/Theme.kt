package com.example.ui.theme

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
import androidx.compose.ui.unit.dp

@Immutable
data class MakafatExtendedColors(
    val vaultStart: Color,
    val vaultEnd: Color,
    val goldAccent: Color,
    val goldOnVault: Color,
    val success: Color,
    val warning: Color,
    val info: Color,
    val heroText: Color,
    val heroSubtext: Color,
    val glassStroke: Color
)

private val LightExtendedColors = MakafatExtendedColors(
    vaultStart = EmeraldObsidian,
    vaultEnd = EmeraldDeep,
    goldAccent = GoldBurnished,
    goldOnVault = GoldLuminous,
    success = SemanticSuccessLight,
    warning = SemanticWarningLight,
    info = SemanticInfoLight,
    heroText = Color(0xFFF8FBF9),
    heroSubtext = Color(0xFFCDE5DC),
    glassStroke = Color(0x40F0C451)
)

private val DarkExtendedColors = MakafatExtendedColors(
    vaultStart = Color(0xFF031F17),
    vaultEnd = Color(0xFF0A4735),
    goldAccent = GoldLuminous,
    goldOnVault = GoldLuminous,
    success = SemanticSuccessDark,
    warning = SemanticWarningDark,
    info = SemanticInfoDark,
    heroText = Color(0xFFF3FAF7),
    heroSubtext = Color(0xFFB5D6CA),
    glassStroke = Color(0x4DF0C451)
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColors = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = EmeraldMintContainer,
    onPrimaryContainer = EmeraldObsidian,
    secondary = GoldBurnished,
    onSecondary = Color.White,
    secondaryContainer = GoldChampagneContainer,
    onSecondaryContainer = GoldDarkContainer,
    tertiary = EmeraldVibrant,
    onTertiary = Color.White,
    background = NeutralAlabaster,
    onBackground = NeutralInkDark,
    surface = NeutralCardLight,
    onSurface = NeutralInkDark,
    surfaceVariant = NeutralTonalLight,
    onSurfaceVariant = NeutralInkMuted,
    outline = NeutralOutlineLight,
    outlineVariant = Color(0xFFE3E0D6),
    error = SemanticDangerLight,
    onError = Color.White,
    errorContainer = SemanticDangerContainerLight,
    onErrorContainer = Color(0xFF410E0B)
)

private val DarkColors = darkColorScheme(
    primary = EmeraldGlow,
    onPrimary = EmeraldObsidian,
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = EmeraldMintContainer,
    secondary = GoldLuminous,
    onSecondary = GoldDarkContainer,
    secondaryContainer = GoldDarkContainer,
    onSecondaryContainer = GoldChampagneContainer,
    tertiary = GoldSoft,
    onTertiary = GoldDarkContainer,
    background = NeutralObsidian,
    onBackground = NeutralInkLight,
    surface = NeutralCardDark,
    onSurface = NeutralInkLight,
    surfaceVariant = NeutralTonalDark,
    onSurfaceVariant = NeutralInkLightMuted,
    outline = NeutralOutlineDark,
    outlineVariant = Color(0xFF1F332C),
    error = SemanticDangerDark,
    onError = Color(0xFF601410),
    errorContainer = SemanticDangerContainerDark,
    onErrorContainer = Color(0xFFFFDAD6)
)

val MakafatShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MakafatTheme(
    darkTheme: Boolean = false,
    isArabic: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val typography = buildAppTypography(isArabic = isArabic)

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = MakafatShapes,
            content = content
        )
    }
}
