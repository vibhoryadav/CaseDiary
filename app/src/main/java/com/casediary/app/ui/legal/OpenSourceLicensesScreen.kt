package com.casediary.app.ui.legal

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.casediary.app.R
import com.casediary.app.ui.theme.CaseDiaryControlShape
import com.casediary.app.ui.theme.CaseDiarySpacing

internal data class LicensedLibrary(
    val id: String,
    @StringRes val nameRes: Int,
    @StringRes val coordinatesAndCopyrightRes: Int,
    @StringRes val licenseNameRes: Int,
)

internal val bundledLibraries = listOf(
    LicensedLibrary(
        id = "hind_font",
        nameRes = R.string.library_hind_name,
        coordinatesAndCopyrightRes = R.string.library_hind_meta,
        licenseNameRes = R.string.license_sil_ofl_1_1,
    ),
    LicensedLibrary(
        id = "kotlin_std_coroutines",
        nameRes = R.string.library_kotlin_name,
        coordinatesAndCopyrightRes = R.string.library_kotlin_meta,
        licenseNameRes = R.string.license_apache_2_0,
    ),
    LicensedLibrary(
        id = "jetpack_compose",
        nameRes = R.string.library_compose_name,
        coordinatesAndCopyrightRes = R.string.library_compose_meta,
        licenseNameRes = R.string.license_apache_2_0,
    ),
    LicensedLibrary(
        id = "navigation_compose",
        nameRes = R.string.library_navigation_name,
        coordinatesAndCopyrightRes = R.string.library_navigation_meta,
        licenseNameRes = R.string.license_apache_2_0,
    ),
    LicensedLibrary(
        id = "room_sqlite",
        nameRes = R.string.library_room_name,
        coordinatesAndCopyrightRes = R.string.library_room_meta,
        licenseNameRes = R.string.license_apache_2_0,
    ),
    LicensedLibrary(
        id = "workmanager",
        nameRes = R.string.library_work_name,
        coordinatesAndCopyrightRes = R.string.library_work_meta,
        licenseNameRes = R.string.license_apache_2_0,
    ),
    LicensedLibrary(
        id = "androidx_core",
        nameRes = R.string.library_androidx_core_name,
        coordinatesAndCopyrightRes = R.string.library_androidx_core_meta,
        licenseNameRes = R.string.license_apache_2_0,
    ),
    LicensedLibrary(
        id = "annotations_guava",
        nameRes = R.string.library_annotations_guava_name,
        coordinatesAndCopyrightRes = R.string.library_annotations_guava_meta,
        licenseNameRes = R.string.license_apache_2_0,
    ),
)

@Composable
fun OpenSourceLicensesScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val hindOflText = remember(context) {
        loadBundledAssetText(context, "licenses/Hind-OFL.txt")
    }

    OfflineInfoScaffold(
        titleRes = R.string.title_open_source_licenses,
        listTag = "licenses_list",
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    ) {
        item(key = "licenses_intro") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = CaseDiaryControlShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(CaseDiarySpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.licenses_intro_heading),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.licenses_intro_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        items(
            items = bundledLibraries,
            key = { it.id },
        ) { library ->
            LegalSectionCard(
                title = stringResource(library.nameRes),
                subtitle = stringResource(library.licenseNameRes),
                body = stringResource(library.coordinatesAndCopyrightRes),
            )
        }

        item(key = "apache_2_0_notice") {
            LegalSectionCard(
                title = stringResource(R.string.license_apache_2_0_heading),
                body = stringResource(R.string.license_apache_2_0_notice_body),
            )
        }

        item(key = "hind_ofl_full_text") {
            LegalSectionCard(
                title = stringResource(R.string.license_hind_ofl_heading),
                body = hindOflText,
            )
        }
    }
}

internal fun loadBundledAssetText(context: Context, assetPath: String): String {
    return runCatching {
        context.assets.open(assetPath).bufferedReader().use { it.readText().trim() }
    }.getOrElse {
        "SIL Open Font License, Version 1.1 — see assets/$assetPath"
    }
}
