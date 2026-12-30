package com.casediary.app.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class DesignTokensTest {

    @Test
    fun allSpacingTokensLieOn4dpGridAndMeetTouchTargetFloor() {
        val tokens = listOf(
            CaseDiarySpacing.xs,
            CaseDiarySpacing.sm,
            CaseDiarySpacing.md,
            CaseDiarySpacing.lg,
            CaseDiarySpacing.xl,
            CaseDiarySpacing.xxl,
            CaseDiarySpacing.listBottomPadding,
            CaseDiarySpacing.minTouchTarget,
            CaseDiarySpacing.dateCardMinHeight,
            CaseDiarySpacing.caseCardMinHeight,
            CaseDiarySpacing.iconSmall,
            CaseDiarySpacing.narrowViewportThreshold,
        )
        tokens.forEach { dp ->
            assertEquals("Expected 4dp grid multiple for $dp", 0f, dp.value % 4f, 0.001f)
        }
        assertTrue(CaseDiarySpacing.minTouchTarget.value >= 48f)
    }

    @Test
    fun motionDurationsStayShortAndResponsive() {
        assertTrue(CaseDiaryMotion.TRANSITION_DURATION_MS in 120..250)
        assertTrue(CaseDiaryMotion.EXIT_DURATION_MS in 100..CaseDiaryMotion.TRANSITION_DURATION_MS)
        assertTrue(CaseDiaryMotion.FEEDBACK_BANNER_DURATION_MS in 1_500L..4_000L)
    }

    @Test
    fun allFifteenTypographySlotsUseSingleFontAndDevanagariSafeLineHeights() {
        val styles = listOf(
            "displayLarge" to CaseDiaryTypography.displayLarge,
            "displayMedium" to CaseDiaryTypography.displayMedium,
            "displaySmall" to CaseDiaryTypography.displaySmall,
            "headlineLarge" to CaseDiaryTypography.headlineLarge,
            "headlineMedium" to CaseDiaryTypography.headlineMedium,
            "headlineSmall" to CaseDiaryTypography.headlineSmall,
            "titleLarge" to CaseDiaryTypography.titleLarge,
            "titleMedium" to CaseDiaryTypography.titleMedium,
            "titleSmall" to CaseDiaryTypography.titleSmall,
            "bodyLarge" to CaseDiaryTypography.bodyLarge,
            "bodyMedium" to CaseDiaryTypography.bodyMedium,
            "bodySmall" to CaseDiaryTypography.bodySmall,
            "labelLarge" to CaseDiaryTypography.labelLarge,
            "labelMedium" to CaseDiaryTypography.labelMedium,
            "labelSmall" to CaseDiaryTypography.labelSmall,
        )
        styles.forEach { (name, style) ->
            assertEquals("Missing CaseDiaryFontFamily on $name", CaseDiaryFontFamily, style.fontFamily)
            val ratio = style.lineHeight.value / style.fontSize.value
            assertTrue("Expected Devanagari-safe lineHeight ratio >= 1.45 on $name, was $ratio", ratio >= 1.45f)
        }
    }

    @Test
    fun lightAndDarkColorSchemesOverrideBaselinePurpleAndPassWcagContrast() {
        val schemes = listOf(CaseDiaryLightColorScheme, CaseDiaryDarkColorScheme)
        val forbiddenBaselineColors = setOf(
            Color(0xFF6750A4),
            Color(0xFFD0BCFF),
            Color(0xFF7D5260),
            Color(0xFFEFB8C8),
            Color(0xFFCAC4D0),
            Color(0xFF49454F),
            Color(0xFFE6E0E9),
            Color(0xFFECE6F0),
            Color(0xFF2B2930),
            Color(0xFF36343B),
        )
        schemes.forEach { scheme ->
            listOf(
                scheme.surfaceContainerLowest,
                scheme.surfaceContainerLow,
                scheme.surfaceContainer,
                scheme.surfaceContainerHigh,
                scheme.surfaceContainerHighest,
                scheme.outlineVariant,
                scheme.tertiary,
                scheme.tertiaryContainer,
                scheme.inversePrimary,
            ).forEach { color ->
                assertFalse("Material baseline default color leaked: $color", color in forbiddenBaselineColors)
            }
        }

        // Light scheme pairs
        assertTrue(contrastRatio(CaseDiaryLightColorScheme.primary, CaseDiaryLightColorScheme.onPrimary) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryLightColorScheme.primaryContainer, CaseDiaryLightColorScheme.onPrimaryContainer) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryLightColorScheme.secondary, CaseDiaryLightColorScheme.onSecondary) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryLightColorScheme.secondaryContainer, CaseDiaryLightColorScheme.onSecondaryContainer) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryLightColorScheme.background, CaseDiaryLightColorScheme.onBackground) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryLightColorScheme.surface, CaseDiaryLightColorScheme.onSurface) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryLightColorScheme.surfaceContainerHigh, CaseDiaryLightColorScheme.onSurfaceVariant) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryLightColorScheme.surfaceVariant, CaseDiaryLightColorScheme.onSurfaceVariant) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryLightColorScheme.inverseSurface, CaseDiaryLightColorScheme.inverseOnSurface) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryLightColorScheme.error, CaseDiaryLightColorScheme.onError) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryLightColorScheme.errorContainer, CaseDiaryLightColorScheme.onErrorContainer) >= 4.5)
        // WCAG 1.4.11 Non-text Contrast (>= 3.0:1) for input outlines and control borders
        assertTrue(contrastRatio(CaseDiaryLightColorScheme.surface, CaseDiaryLightColorScheme.outline) >= 3.0)

        // Dark scheme pairs
        assertTrue(contrastRatio(CaseDiaryDarkColorScheme.primary, CaseDiaryDarkColorScheme.onPrimary) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryDarkColorScheme.primaryContainer, CaseDiaryDarkColorScheme.onPrimaryContainer) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryDarkColorScheme.secondary, CaseDiaryDarkColorScheme.onSecondary) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryDarkColorScheme.secondaryContainer, CaseDiaryDarkColorScheme.onSecondaryContainer) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryDarkColorScheme.background, CaseDiaryDarkColorScheme.onBackground) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryDarkColorScheme.surface, CaseDiaryDarkColorScheme.onSurface) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryDarkColorScheme.surfaceContainerHigh, CaseDiaryDarkColorScheme.onSurfaceVariant) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryDarkColorScheme.surfaceVariant, CaseDiaryDarkColorScheme.onSurfaceVariant) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryDarkColorScheme.inverseSurface, CaseDiaryDarkColorScheme.inverseOnSurface) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryDarkColorScheme.error, CaseDiaryDarkColorScheme.onError) >= 4.5)
        assertTrue(contrastRatio(CaseDiaryDarkColorScheme.errorContainer, CaseDiaryDarkColorScheme.onErrorContainer) >= 4.5)
        // WCAG 1.4.11 Non-text Contrast (>= 3.0:1) for input outlines and control borders
        assertTrue(contrastRatio(CaseDiaryDarkColorScheme.surface, CaseDiaryDarkColorScheme.outline) >= 3.0)
    }

    private fun contrastRatio(first: Color, second: Color): Double {
        val l1 = relativeLuminance(first)
        val l2 = relativeLuminance(second)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(c: Float): Double {
            val d = c.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) +
            0.7152 * channel(color.green) +
            0.0722 * channel(color.blue)
    }
}
