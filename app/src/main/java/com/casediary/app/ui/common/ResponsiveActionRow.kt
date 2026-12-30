package com.casediary.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.casediary.app.ui.theme.CaseDiarySpacing

/**
 * Renders two actions side-by-side in standard layouts, stacking them vertically when large
 * font scales (>= 1.5x) or narrow viewports would squeeze button labels or force mid-word wraps.
 */
@Composable
fun AdaptiveActionPair(
    modifier: Modifier = Modifier,
    secondaryButton: @Composable (Modifier) -> Unit,
    primaryButton: @Composable (Modifier) -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val useStacked = fontScale >= 1.5f || maxWidth < CaseDiarySpacing.narrowViewportThreshold
        if (useStacked) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
            ) {
                secondaryButton(Modifier.fillMaxWidth())
                primaryButton(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
            ) {
                secondaryButton(Modifier.weight(1f))
                primaryButton(Modifier.weight(1f))
            }
        }
    }
}
