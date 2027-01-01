package com.casediary.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
            CaseDiarySpacing.screenHorizontal,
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
        val expectedControlShape = RoundedCornerShape(6.dp)
        assertEquals(expectedControlShape, CaseDiaryControlShape)
        assertEquals(expectedControlShape, CaseDiaryShapes.small)
        assertEquals(expectedControlShape, CaseDiaryShapes.medium)
    }

    @Test
    fun motionDurationsStayShortAndResponsive() {
        assertTrue(CaseDiaryMotion.TRANSITION_DURATION_MS in 120..260)
        assertTrue(CaseDiaryMotion.EXIT_DURATION_MS in 100..CaseDiaryMotion.TRANSITION_DURATION_MS)
        assertTrue(CaseDiaryMotion.COLOR_MORPH_DURATION_MS in 150..350)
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
    fun allFourRoyalPalettesOverrideBaselinePurpleAndPassWcagContrastInLightAndDark() {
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

        AppThemePalette.entries.forEach { palette ->
            listOf(false, true).forEach { isDark ->
                val scheme = colorSchemeFor(palette, isDark)
                val extended = extendedColorsFor(palette, isDark)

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
                    assertFalse("Material baseline default color leaked in $palette dark=$isDark: $color", color in forbiddenBaselineColors)
                }

                // WCAG 1.4.3 Text Contrast (>= 4.5:1)
                assertContrast(palette, isDark, "primary/onPrimary", scheme.primary, scheme.onPrimary, 4.5)
                assertContrast(palette, isDark, "primaryContainer/onPrimaryContainer", scheme.primaryContainer, scheme.onPrimaryContainer, 4.5)
                assertContrast(palette, isDark, "secondary/onSecondary", scheme.secondary, scheme.onSecondary, 4.5)
                assertContrast(palette, isDark, "secondaryContainer/onSecondaryContainer", scheme.secondaryContainer, scheme.onSecondaryContainer, 4.5)
                assertContrast(palette, isDark, "background/onBackground", scheme.background, scheme.onBackground, 4.5)
                assertContrast(palette, isDark, "surface/onSurface", scheme.surface, scheme.onSurface, 4.5)
                assertContrast(palette, isDark, "surface/primary", scheme.surface, scheme.primary, 4.5)
                assertContrast(palette, isDark, "surface/onSurfaceVariant", scheme.surface, scheme.onSurfaceVariant, 4.5)
                assertContrast(palette, isDark, "surfaceVariant/onSurfaceVariant", scheme.surfaceVariant, scheme.onSurfaceVariant, 4.5)
                assertContrast(palette, isDark, "inverseSurface/inverseOnSurface", scheme.inverseSurface, scheme.inverseOnSurface, 4.5)
                assertContrast(palette, isDark, "error/onError", scheme.error, scheme.onError, 4.5)
                assertContrast(palette, isDark, "errorContainer/onErrorContainer", scheme.errorContainer, scheme.onErrorContainer, 4.5)

                // Header & solid button contrast
                assertContrast(palette, isDark, "headerContainer/headerContent", extended.headerContainer, extended.headerContent, 4.5)
                assertContrast(palette, isDark, "headerContainer/headerSubContent", extended.headerContainer, extended.headerSubContent, 4.5)
                assertContrast(palette, isDark, "solidButtonContainer/solidButtonContent", extended.solidButtonContainer, extended.solidButtonContent, 4.5)

                // Semantic legal status badges
                assertContrast(palette, isDark, "overdueBadge", extended.overdueContainer, extended.overdueContent, 4.5)
                assertContrast(palette, isDark, "warningBadge", extended.warningContainer, extended.warningContent, 4.5)
                assertContrast(palette, isDark, "safeBadge", extended.safeContainer, extended.safeContent, 4.5)
                assertContrast(palette, isDark, "stageBadge", extended.stageContainer, extended.stageContent, 4.5)

                // WCAG 1.4.11 Non-text Contrast (>= 3.0:1) for field borders and outlines
                assertContrast(palette, isDark, "surface/outline", scheme.surface, scheme.outline, 3.0)
                assertContrast(palette, isDark, "fieldContainer/fieldBorder", extended.fieldContainer, extended.fieldBorder, 3.0)
            }
        }
    }

    private fun assertContrast(
        palette: AppThemePalette,
        isDark: Boolean,
        pairName: String,
        first: Color,
        second: Color,
        minRatio: Double,
    ) {
        val ratio = contrastRatio(first, second)
        assertTrue(
            "Contrast failure for $palette dark=$isDark [$pairName]: ratio=${"%.2f".format(ratio)} < $minRatio",
            ratio >= minRatio,
        )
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
