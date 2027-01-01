package com.casediary.app.ui.legal

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.casediary.app.BuildConfig
import com.casediary.app.R
import com.casediary.app.ui.common.CaseDiarySubscreenTopBar
import com.casediary.app.ui.theme.CaseDiaryControlShape
import com.casediary.app.ui.theme.CaseDiarySpacing
import com.casediary.app.ui.theme.caseDiarySubtleCardBorder

enum class LegalDocumentType {
    PRIVACY_POLICY,
    TERMS_OF_USE,
}

private data class LegalSection(
    @StringRes val headingRes: Int,
    @StringRes val bodyRes: Int,
)

private val privacySections = listOf(
    LegalSection(
        headingRes = R.string.privacy_section_scope_title,
        bodyRes = R.string.privacy_section_scope_body,
    ),
    LegalSection(
        headingRes = R.string.privacy_section_data_title,
        bodyRes = R.string.privacy_section_data_body,
    ),
    LegalSection(
        headingRes = R.string.privacy_section_offline_title,
        bodyRes = R.string.privacy_section_offline_body,
    ),
    LegalSection(
        headingRes = R.string.privacy_section_permissions_title,
        bodyRes = R.string.privacy_section_permissions_body,
    ),
    LegalSection(
        headingRes = R.string.privacy_section_control_title,
        bodyRes = R.string.privacy_section_control_body,
    ),
)

private val termsSections = listOf(
    LegalSection(
        headingRes = R.string.terms_section_eligibility_title,
        bodyRes = R.string.terms_section_eligibility_body,
    ),
    LegalSection(
        headingRes = R.string.terms_section_accuracy_title,
        bodyRes = R.string.terms_section_accuracy_body,
    ),
    LegalSection(
        headingRes = R.string.terms_section_disclaimer_title,
        bodyRes = R.string.terms_section_disclaimer_body,
    ),
    LegalSection(
        headingRes = R.string.terms_section_thirdparty_title,
        bodyRes = R.string.terms_section_thirdparty_body,
    ),
    LegalSection(
        headingRes = R.string.terms_section_liability_title,
        bodyRes = R.string.terms_section_liability_body,
    ),
)

@Composable
fun LegalDocumentScreen(
    documentType: LegalDocumentType,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPrivacy = documentType == LegalDocumentType.PRIVACY_POLICY
    val titleRes = if (isPrivacy) R.string.title_privacy_policy else R.string.title_terms_of_use
    val draftNoticeRes = if (isPrivacy) R.string.privacy_draft_notice else R.string.terms_draft_notice
    val sections = if (isPrivacy) privacySections else termsSections
    val listTag = if (isPrivacy) "privacy_policy_list" else "terms_of_use_list"

    OfflineInfoScaffold(
        titleRes = titleRes,
        listTag = listTag,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    ) {
        item(key = "draft_notice") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = CaseDiaryControlShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("legal_draft_notice"),
            ) {
                Column(
                    modifier = Modifier.padding(CaseDiarySpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.legal_draft_notice_heading),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(draftNoticeRes, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        items(
            items = sections,
            key = { it.headingRes },
        ) { section ->
            LegalSectionCard(
                title = stringResource(section.headingRes),
                body = stringResource(section.bodyRes),
            )
        }
    }
}

@Composable
internal fun OfflineInfoScaffold(
    @StringRes titleRes: Int,
    listTag: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CaseDiarySubscreenTopBar(
                title = stringResource(titleRes),
                backContentDescription = stringResource(R.string.action_back),
                onNavigateBack = onNavigateBack,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag(listTag),
            contentPadding = PaddingValues(
                horizontal = CaseDiarySpacing.screenHorizontal,
                vertical = CaseDiarySpacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
            content = content,
        )
    }
}

@Composable
internal fun LegalSectionCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Surface(
        shape = CaseDiaryControlShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        border = caseDiarySubtleCardBorder(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(CaseDiarySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
