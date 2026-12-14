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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeOption(
    val displayName: String,
    val subtitle: String,
    val isDark: Boolean
) {
    NORMAL("Normal", "Clean studio canvas & crisp ink", false),
    DARK("Dark", "Deep obsidian carbon & emerald glow", true),
    ADVANCE("Advance", "Rich tea estate & copper editorial", false);

    companion object {
        fun fromName(name: String?): AppThemeOption {
            return when (name) {
                NORMAL.name, "ZINC_STUDIO" -> NORMAL
                DARK.name, "OBSIDIAN_CARBON" -> DARK
                ADVANCE.name, "TEA_ESTATE" -> ADVANCE
                else -> NORMAL
            }
        }
    }
}

@Immutable
data class LedgerSemanticColors(
    val due: Color,
    val dueContainer: Color,
    val settled: Color,
    val settledContainer: Color,
    val lowStock: Color,
    val accent: Color,
    val accentContainer: Color,
    val gridDot: Color
)

val LocalLedgerColors = staticCompositionLocalOf {
    LedgerSemanticColors(
        due = StudioRoseDue,
        dueContainer = StudioRoseContainer,
        settled = StudioEmerald,
        settledContainer = StudioEmeraldContainer,
        lowStock = StudioAmber,
        accent = StudioEmerald,
        accentContainer = StudioEmeraldContainer,
        gridDot = ZincInk.copy(alpha = 0.055f)
    )
}

private val NormalColorScheme = lightColorScheme(
    primary = ZincInk,
    onPrimary = ZincOnInk,
    primaryContainer = ZincSubtleSurface,
    onPrimaryContainer = ZincInk,
    secondary = StudioEmerald,
    onSecondary = Color.White,
    secondaryContainer = StudioEmeraldContainer,
    onSecondaryContainer = StudioEmerald,
    tertiary = StudioAmber,
    onTertiary = Color.White,
    background = ZincCanvas,
    onBackground = ZincInk,
    surface = ZincSurface,
    onSurface = ZincInk,
    surfaceVariant = ZincSurface,
    onSurfaceVariant = ZincMutedText,
    surfaceContainerLowest = ZincSurface,
    surfaceContainerLow = ZincSubtleSurface,
    surfaceContainer = ZincSubtleSurface,
    surfaceContainerHigh = ZincElevated,
    surfaceContainerHighest = ZincElevated,
    outline = ZincBorder,
    outlineVariant = ZincBorderSubtle,
    error = StudioRoseDue,
    onError = Color.White,
    errorContainer = StudioRoseContainer,
    onErrorContainer = StudioRoseDue
)

private val DarkColorScheme = darkColorScheme(
    primary = CarbonChalk,
    onPrimary = CarbonOnChalk,
    primaryContainer = CarbonChalkContainer,
    onPrimaryContainer = CarbonChalk,
    secondary = CarbonEmerald,
    onSecondary = CarbonOnChalk,
    secondaryContainer = CarbonEmeraldContainer,
    onSecondaryContainer = CarbonEmerald,
    tertiary = CarbonAmber,
    onTertiary = CarbonOnChalk,
    background = CarbonCanvas,
    onBackground = CarbonChalk,
    surface = CarbonSurface,
    onSurface = CarbonChalk,
    surfaceVariant = CarbonCard,
    onSurfaceVariant = CarbonMutedText,
    surfaceContainerLowest = CarbonCanvas,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = CarbonCard,
    surfaceContainerHigh = CarbonElevated,
    surfaceContainerHighest = CarbonElevated,
    outline = CarbonBorder,
    outlineVariant = CarbonBorderSubtle,
    error = CarbonRoseDue,
    onError = CarbonCanvas,
    errorContainer = CarbonRoseContainer,
    onErrorContainer = CarbonRoseDue
)

private val AdvanceColorScheme = lightColorScheme(
    primary = ForestTeaPrimary,
    onPrimary = ForestTeaOnPrimary,
    primaryContainer = ForestTeaContainer,
    onPrimaryContainer = ForestTeaOnContainer,
    secondary = CopperSecondary,
    onSecondary = CopperOnSecondary,
    secondaryContainer = CopperContainer,
    onSecondaryContainer = CopperOnContainer,
    tertiary = TeaLowStockAmber,
    onTertiary = Color.White,
    background = TeaParchmentBg,
    onBackground = TeaEspressoText,
    surface = TeaCreamSurface,
    onSurface = TeaEspressoText,
    surfaceVariant = TeaCardSurface,
    onSurfaceVariant = TeaStoneText,
    surfaceContainerLowest = TeaCardSurface,
    surfaceContainerLow = TeaCreamSurface,
    surfaceContainer = TeaCreamSurface,
    surfaceContainerHigh = TeaCardElevated,
    surfaceContainerHighest = TeaCardElevated,
    outline = TeaOutline,
    outlineVariant = TeaOutlineSubtle,
    error = TerracottaDue,
    onError = Color.White,
    errorContainer = TerracottaDueContainer,
    onErrorContainer = TerracottaDue
)

val ChaiKhataShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun ChaiKhataTheme(
    themeOption: AppThemeOption = AppThemeOption.NORMAL,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeOption) {
        AppThemeOption.NORMAL -> NormalColorScheme
        AppThemeOption.DARK -> DarkColorScheme
        AppThemeOption.ADVANCE -> AdvanceColorScheme
    }

    val semanticColors = when (themeOption) {
        AppThemeOption.NORMAL -> LedgerSemanticColors(
            due = StudioRoseDue,
            dueContainer = StudioRoseContainer,
            settled = StudioEmerald,
            settledContainer = StudioEmeraldContainer,
            lowStock = StudioAmber,
            accent = StudioEmerald,
            accentContainer = StudioEmeraldContainer,
            gridDot = ZincInk.copy(alpha = 0.055f)
        )
        AppThemeOption.DARK -> LedgerSemanticColors(
            due = CarbonRoseDue,
            dueContainer = CarbonRoseContainer,
            settled = CarbonEmerald,
            settledContainer = CarbonEmeraldContainer,
            lowStock = CarbonAmber,
            accent = CarbonEmerald,
            accentContainer = CarbonEmeraldContainer,
            gridDot = CarbonChalk.copy(alpha = 0.06f)
        )
        AppThemeOption.ADVANCE -> LedgerSemanticColors(
            due = TerracottaDue,
            dueContainer = TerracottaDueContainer,
            settled = TeaSettledGreen,
            settledContainer = TeaSettledContainer,
            lowStock = TeaLowStockAmber,
            accent = ForestTeaPrimary,
            accentContainer = ForestTeaContainer,
            gridDot = TeaEspressoText.copy(alpha = 0.05f)
        )
    }

    CompositionLocalProvider(LocalLedgerColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ChaiKhataTypography,
            shapes = ChaiKhataShapes,
            content = content
        )
    }
}

fun Modifier.studioDotGrid(dotColor: Color): Modifier = drawBehind {
    val stepPx = 22.dp.toPx()
    val radiusPx = 1.dp.toPx()
    var x = stepPx / 2f
    while (x < size.width) {
        var y = stepPx / 2f
        while (y < size.height) {
            drawCircle(
                color = dotColor,
                radius = radiusPx,
                center = Offset(x, y)
            )
            y += stepPx
        }
        x += stepPx
    }
}
