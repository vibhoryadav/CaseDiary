package com.casediary.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val CaseDiaryControlShape = RoundedCornerShape(6.dp)
val CaseDiaryPillShape = RoundedCornerShape(6.dp)

val CaseDiaryShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(12.dp),
)

@Immutable
data class CaseDiaryExtendedColors(
    val isDark: Boolean,
    val palette: AppThemePalette,
    val headerContainer: Color,
    val headerContent: Color,
    val headerSubContent: Color,
    val headerAccentRule: Color,
    val solidButtonContainer: Color,
    val solidButtonContent: Color,
    val fieldBorder: Color,
    val fieldContainer: Color,
    val placeholderText: Color,
    val cardBorder: Color,
    val accentHighlight: Color,
    val rowShadowColor: Color,
    val overdueContainer: Color,
    val overdueContent: Color,
    val overdueBorder: Color,
    val warningContainer: Color,
    val warningContent: Color,
    val warningBorder: Color,
    val safeContainer: Color,
    val safeContent: Color,
    val safeBorder: Color,
    val stageContainer: Color,
    val stageContent: Color,
    val stageBorder: Color,
)

fun extendedColorsFor(
    palette: AppThemePalette,
    darkTheme: Boolean,
): CaseDiaryExtendedColors {
    val spec = paletteSpecFor(palette, darkTheme)
    val fieldContainer = if (!darkTheme && palette == AppThemePalette.BRUTALIST_MONOCHROME) {
        Color(0xFFFFFFFF)
    } else {
        spec.surface
    }
    return CaseDiaryExtendedColors(
        isDark = darkTheme,
        palette = palette,
        headerContainer = spec.headerContainer,
        headerContent = spec.headerContent,
        headerSubContent = spec.headerSubContent,
        headerAccentRule = spec.headerAccentRule,
        solidButtonContainer = spec.solidButtonContainer,
        solidButtonContent = spec.solidButtonContent,
        fieldBorder = spec.fieldBorder,
        fieldContainer = fieldContainer,
        placeholderText = spec.placeholderText,
        cardBorder = spec.cardBorder,
        accentHighlight = spec.accentHighlight,
        rowShadowColor = spec.rowShadowColor,
        overdueContainer = if (darkTheme) StatusUrgentDarkContainer else StatusUrgentLightContainer,
        overdueContent = if (darkTheme) StatusUrgentDarkContent else StatusUrgentLightContent,
        overdueBorder = if (darkTheme) StatusUrgentDarkBorder else StatusUrgentLightBorder,
        warningContainer = if (darkTheme) StatusWarningDarkContainer else StatusWarningLightContainer,
        warningContent = if (darkTheme) StatusWarningDarkContent else StatusWarningLightContent,
        warningBorder = if (darkTheme) StatusWarningDarkBorder else StatusWarningLightBorder,
        safeContainer = if (darkTheme) StatusSafeDarkContainer else StatusSafeLightContainer,
        safeContent = if (darkTheme) StatusSafeDarkContent else StatusSafeLightContent,
        safeBorder = if (darkTheme) StatusSafeDarkBorder else StatusSafeLightBorder,
        stageContainer = if (darkTheme) StatusStageDarkContainer else StatusStageLightContainer,
        stageContent = if (darkTheme) StatusStageDarkContent else StatusStageLightContent,
        stageBorder = if (darkTheme) StatusStageDarkBorder else StatusStageLightBorder,
    )
}

fun colorSchemeFor(
    palette: AppThemePalette,
    darkTheme: Boolean,
): ColorScheme {
    val spec = paletteSpecFor(palette, darkTheme)
    return if (darkTheme) {
        darkColorScheme(
            primary = spec.primary,
            onPrimary = spec.onPrimary,
            primaryContainer = spec.primaryContainer,
            onPrimaryContainer = spec.onPrimaryContainer,
            secondary = spec.secondary,
            onSecondary = spec.onSecondary,
            secondaryContainer = spec.secondaryContainer,
            onSecondaryContainer = spec.onSecondaryContainer,
            tertiary = spec.secondary,
            onTertiary = spec.onSecondary,
            tertiaryContainer = spec.secondaryContainer,
            onTertiaryContainer = spec.onSecondaryContainer,
            background = spec.background,
            onBackground = spec.onSurface,
            surface = spec.surface,
            onSurface = spec.onSurface,
            surfaceVariant = spec.surfaceVariant,
            onSurfaceVariant = spec.onSurfaceVariant,
            surfaceTint = spec.primary,
            surfaceContainerLowest = spec.surfaceContainerLowest,
            surfaceContainerLow = spec.surfaceContainerLow,
            surfaceContainer = spec.surfaceContainer,
            surfaceContainerHigh = spec.surfaceContainerHigh,
            surfaceContainerHighest = spec.surfaceContainerHighest,
            outline = spec.outline,
            outlineVariant = spec.outlineVariant,
            inverseSurface = spec.inverseSurface,
            inverseOnSurface = spec.inverseOnSurface,
            inversePrimary = spec.inversePrimary,
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark,
        )
    } else {
        lightColorScheme(
            primary = spec.primary,
            onPrimary = spec.onPrimary,
            primaryContainer = spec.primaryContainer,
            onPrimaryContainer = spec.onPrimaryContainer,
            secondary = spec.secondary,
            onSecondary = spec.onSecondary,
            secondaryContainer = spec.secondaryContainer,
            onSecondaryContainer = spec.onSecondaryContainer,
            tertiary = spec.secondary,
            onTertiary = spec.onSecondary,
            tertiaryContainer = spec.secondaryContainer,
            onTertiaryContainer = spec.onSecondaryContainer,
            background = spec.background,
            onBackground = spec.onSurface,
            surface = spec.surface,
            onSurface = spec.onSurface,
            surfaceVariant = spec.surfaceVariant,
            onSurfaceVariant = spec.onSurfaceVariant,
            surfaceTint = spec.primary,
            surfaceContainerLowest = spec.surfaceContainerLowest,
            surfaceContainerLow = spec.surfaceContainerLow,
            surfaceContainer = spec.surfaceContainer,
            surfaceContainerHigh = spec.surfaceContainerHigh,
            surfaceContainerHighest = spec.surfaceContainerHighest,
            outline = spec.outline,
            outlineVariant = spec.outlineVariant,
            inverseSurface = spec.inverseSurface,
            inverseOnSurface = spec.inverseOnSurface,
            inversePrimary = spec.inversePrimary,
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight,
        )
    }
}

val LocalCaseDiaryExtendedColors = staticCompositionLocalOf {
    extendedColorsFor(AppThemePalette.DEFAULT, darkTheme = false)
}

val MaterialTheme.caseDiaryColors: CaseDiaryExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalCaseDiaryExtendedColors.current

@Composable
private fun animateColor(target: Color, label: String): Color {
    val value by animateColorAsState(
        targetValue = target,
        animationSpec = CaseDiaryMotion.colorMorphTween(),
        label = label,
    )
    return value
}

@Composable
fun CaseDiaryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: AppThemePalette = AppThemePalette.DEFAULT,
    animateThemeTransitions: Boolean = true,
    content: @Composable () -> Unit,
) {
    val targetScheme = colorSchemeFor(palette, darkTheme)
    val targetExtended = extendedColorsFor(palette, darkTheme)

    val resolvedScheme = if (animateThemeTransitions) {
        targetScheme.copy(
            primary = animateColor(targetScheme.primary, "primary"),
            onPrimary = animateColor(targetScheme.onPrimary, "onPrimary"),
            primaryContainer = animateColor(targetScheme.primaryContainer, "primaryContainer"),
            onPrimaryContainer = animateColor(targetScheme.onPrimaryContainer, "onPrimaryContainer"),
            secondary = animateColor(targetScheme.secondary, "secondary"),
            onSecondary = animateColor(targetScheme.onSecondary, "onSecondary"),
            secondaryContainer = animateColor(targetScheme.secondaryContainer, "secondaryContainer"),
            onSecondaryContainer = animateColor(targetScheme.onSecondaryContainer, "onSecondaryContainer"),
            tertiary = animateColor(targetScheme.tertiary, "tertiary"),
            onTertiary = animateColor(targetScheme.onTertiary, "onTertiary"),
            tertiaryContainer = animateColor(targetScheme.tertiaryContainer, "tertiaryContainer"),
            onTertiaryContainer = animateColor(targetScheme.onTertiaryContainer, "onTertiaryContainer"),
            background = animateColor(targetScheme.background, "background"),
            onBackground = animateColor(targetScheme.onBackground, "onBackground"),
            surface = animateColor(targetScheme.surface, "surface"),
            onSurface = animateColor(targetScheme.onSurface, "onSurface"),
            surfaceVariant = animateColor(targetScheme.surfaceVariant, "surfaceVariant"),
            onSurfaceVariant = animateColor(targetScheme.onSurfaceVariant, "onSurfaceVariant"),
            surfaceTint = animateColor(targetScheme.surfaceTint, "surfaceTint"),
            surfaceContainerLowest = animateColor(targetScheme.surfaceContainerLowest, "surfaceContainerLowest"),
            surfaceContainerLow = animateColor(targetScheme.surfaceContainerLow, "surfaceContainerLow"),
            surfaceContainer = animateColor(targetScheme.surfaceContainer, "surfaceContainer"),
            surfaceContainerHigh = animateColor(targetScheme.surfaceContainerHigh, "surfaceContainerHigh"),
            surfaceContainerHighest = animateColor(targetScheme.surfaceContainerHighest, "surfaceContainerHighest"),
            outline = animateColor(targetScheme.outline, "outline"),
            outlineVariant = animateColor(targetScheme.outlineVariant, "outlineVariant"),
            inverseSurface = animateColor(targetScheme.inverseSurface, "inverseSurface"),
            inverseOnSurface = animateColor(targetScheme.inverseOnSurface, "inverseOnSurface"),
            inversePrimary = animateColor(targetScheme.inversePrimary, "inversePrimary"),
            error = animateColor(targetScheme.error, "error"),
            onError = animateColor(targetScheme.onError, "onError"),
            errorContainer = animateColor(targetScheme.errorContainer, "errorContainer"),
            onErrorContainer = animateColor(targetScheme.onErrorContainer, "onErrorContainer"),
        )
    } else {
        targetScheme
    }

    val resolvedExtended = if (animateThemeTransitions) {
        targetExtended.copy(
            headerContainer = animateColor(targetExtended.headerContainer, "headerContainer"),
            headerContent = animateColor(targetExtended.headerContent, "headerContent"),
            headerSubContent = animateColor(targetExtended.headerSubContent, "headerSubContent"),
            headerAccentRule = animateColor(targetExtended.headerAccentRule, "headerAccentRule"),
            solidButtonContainer = animateColor(targetExtended.solidButtonContainer, "solidButtonContainer"),
            solidButtonContent = animateColor(targetExtended.solidButtonContent, "solidButtonContent"),
            fieldBorder = animateColor(targetExtended.fieldBorder, "fieldBorder"),
            fieldContainer = animateColor(targetExtended.fieldContainer, "fieldContainer"),
            placeholderText = animateColor(targetExtended.placeholderText, "placeholderText"),
            cardBorder = animateColor(targetExtended.cardBorder, "cardBorder"),
            accentHighlight = animateColor(targetExtended.accentHighlight, "accentHighlight"),
            rowShadowColor = animateColor(targetExtended.rowShadowColor, "rowShadowColor"),
            overdueContainer = animateColor(targetExtended.overdueContainer, "overdueContainer"),
            overdueContent = animateColor(targetExtended.overdueContent, "overdueContent"),
            overdueBorder = animateColor(targetExtended.overdueBorder, "overdueBorder"),
            warningContainer = animateColor(targetExtended.warningContainer, "warningContainer"),
            warningContent = animateColor(targetExtended.warningContent, "warningContent"),
            warningBorder = animateColor(targetExtended.warningBorder, "warningBorder"),
            safeContainer = animateColor(targetExtended.safeContainer, "safeContainer"),
            safeContent = animateColor(targetExtended.safeContent, "safeContent"),
            safeBorder = animateColor(targetExtended.safeBorder, "safeBorder"),
            stageContainer = animateColor(targetExtended.stageContainer, "stageContainer"),
            stageContent = animateColor(targetExtended.stageContent, "stageContent"),
            stageBorder = animateColor(targetExtended.stageBorder, "stageBorder"),
        )
    } else {
        targetExtended
    }

    CompositionLocalProvider(LocalCaseDiaryExtendedColors provides resolvedExtended) {
        MaterialTheme(
            colorScheme = resolvedScheme,
            typography = CaseDiaryTypography,
            shapes = CaseDiaryShapes,
            content = content,
        )
    }
}

@Composable
fun caseDiaryInteractiveCardBorder(): BorderStroke =
    BorderStroke(width = 1.dp, color = MaterialTheme.caseDiaryColors.fieldBorder)

@Composable
fun caseDiarySubtleCardBorder(): BorderStroke =
    BorderStroke(width = 1.dp, color = MaterialTheme.caseDiaryColors.cardBorder)
