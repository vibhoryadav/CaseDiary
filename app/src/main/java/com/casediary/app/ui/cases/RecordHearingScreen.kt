package com.casediary.app.ui.cases

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.casediary.app.R
import com.casediary.app.domain.model.PracticeCatalog
import com.casediary.app.ui.common.AdaptiveActionPair
import com.casediary.app.ui.common.CaseDiaryActionChip
import com.casediary.app.ui.common.CaseDiaryDateField
import com.casediary.app.ui.common.CaseDiaryOutlinedButton
import com.casediary.app.ui.common.CaseDiaryPrimaryButton
import com.casediary.app.ui.common.CaseDiarySubscreenTopBar
import com.casediary.app.ui.common.CaseDiaryTextField
import com.casediary.app.ui.common.StageChipSelectorRow
import com.casediary.app.ui.common.dismissOnEscape
import com.casediary.app.ui.common.displayDate
import com.casediary.app.ui.common.moveFocusOnTab
import com.casediary.app.ui.theme.CaseDiaryControlShape
import com.casediary.app.ui.theme.CaseDiaryMotion
import com.casediary.app.ui.theme.CaseDiarySpacing
import com.casediary.app.ui.theme.caseDiaryColors
import com.casediary.app.ui.theme.caseDiarySubtleCardBorder
import com.casediary.app.util.DateFormatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordHearingScreen(
    viewModel: RecordHearingViewModel,
    onNavigateBack: () -> Unit,
    onHearingSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val extended = MaterialTheme.caseDiaryColors
    val effectiveArea = uiState.practiceArea
    val effectiveSector = effectiveArea?.sector ?: uiState.practiceSector
    val textSpec = PracticeCatalog.formTextSpecFor(
        sector = effectiveSector,
        area = effectiveArea,
    )
    val stageLabels = PracticeCatalog.stageResIdsFor(
        sector = effectiveSector,
        area = effectiveArea,
    ).map { stringResource(it) }
    val outcomeSnippets = PracticeCatalog.outcomeSnippetResIdsFor(
        sector = effectiveSector,
        area = effectiveArea,
    ).map { stringResource(it) }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onHearingSaved()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CaseDiarySubscreenTopBar(
                title = stringResource(textSpec.recordActionRes),
                backContentDescription = stringResource(R.string.action_back),
                onNavigateBack = onNavigateBack,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                uiState.loadErrorRes != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(CaseDiarySpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(uiState.loadErrorRes!!),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(CaseDiarySpacing.lg))
                        AdaptiveActionPair(
                            secondaryButton = { btnModifier ->
                                CaseDiaryOutlinedButton(
                                    onClick = onNavigateBack,
                                    modifier = btnModifier,
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_go_back),
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            },
                            primaryButton = { btnModifier ->
                                CaseDiaryPrimaryButton(
                                    onClick = viewModel::retryLoad,
                                    modifier = btnModifier,
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_retry),
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            },
                        )
                    }
                }

                uiState.notFound || uiState.isClosed -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(CaseDiarySpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(
                                if (uiState.isClosed) {
                                    R.string.message_closed_case_no_new_hearings
                                } else {
                                    R.string.error_case_not_found
                                },
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(CaseDiarySpacing.md))
                        CaseDiaryOutlinedButton(onClick = onNavigateBack) {
                            Text(text = stringResource(R.string.action_go_back))
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .imePadding()
                            .padding(
                                horizontal = CaseDiarySpacing.screenHorizontal,
                                vertical = CaseDiarySpacing.xl,
                            )
                            .animateContentSize(CaseDiaryMotion.shortTween()),
                        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.lg),
                    ) {
                        Surface(
                            shape = CaseDiaryControlShape,
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            border = caseDiarySubtleCardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(
                                    elevation = 3.dp,
                                    shape = CaseDiaryControlShape,
                                    ambientColor = extended.rowShadowColor,
                                    spotColor = extended.rowShadowColor,
                                ),
                        ) {
                            Column(
                                modifier = Modifier.padding(CaseDiarySpacing.lg),
                                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                            ) {
                                if (uiState.caseNumber.isNotBlank()) {
                                    Text(
                                        text = uiState.caseNumber,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Text(
                                    text = uiState.caseTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(CaseDiarySpacing.xs))
                                Text(
                                    text = stringResource(
                                        textSpec.movingDateTemplateRes,
                                        displayDate(uiState.hearingDate),
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm)) {
                            CaseDiaryTextField(
                                value = uiState.stage,
                                onValueChange = viewModel::onStageChange,
                                label = stringResource(textSpec.updatedStageLabelRes),
                                placeholder = stringResource(textSpec.stagePlaceholderRes),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next,
                                ),
                                fieldModifier = Modifier.testTag("field_hearing_stage"),
                            )
                            StageChipSelectorRow(
                                selectedStage = uiState.stage,
                                onSelectStage = viewModel::onStageChange,
                                stageLabels = stageLabels,
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs)) {
                            Text(
                                text = stringResource(R.string.label_quick_outcomes),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                            ) {
                                outcomeSnippets.forEach { snippet ->
                                    CaseDiaryActionChip(
                                        label = snippet,
                                        onClick = { viewModel.appendSummarySnippet(snippet) },
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs)) {
                            Text(
                                text = stringResource(R.string.label_quick_dates),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                            ) {
                                CaseDiaryActionChip(
                                    label = stringResource(R.string.quick_date_7d),
                                    onClick = { viewModel.quickSetNextDateDays(7) },
                                )
                                CaseDiaryActionChip(
                                    label = stringResource(R.string.quick_date_14d),
                                    onClick = { viewModel.quickSetNextDateDays(14) },
                                )
                                CaseDiaryActionChip(
                                    label = stringResource(R.string.quick_date_1m),
                                    onClick = { viewModel.quickSetNextDateMonths(1) },
                                )
                            }
                        }

                        CaseDiaryTextField(
                            value = uiState.summary,
                            onValueChange = viewModel::onSummaryChange,
                            label = stringResource(textSpec.whatHappenedLabelRes),
                            placeholder = stringResource(textSpec.whatHappenedPlaceholderRes),
                            errorText = uiState.summaryErrorRes?.let { stringResource(it) },
                            singleLine = false,
                            minLines = 3,
                            maxLines = 6,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                            ),
                            fieldModifier = Modifier
                                .moveFocusOnTab()
                                .testTag("field_hearing_summary"),
                        )

                        CaseDiaryDateField(
                            label = stringResource(textSpec.activeDateLabelRes),
                            date = uiState.nextDate,
                            accessibilityClickLabel = stringResource(R.string.a11y_choose_next_hearing_date),
                            onClick = { showDatePicker = true },
                            fieldModifier = Modifier.testTag("field_hearing_next_date"),
                        )

                        if (uiState.saveErrorRes != null) {
                            Text(
                                text = stringResource(uiState.saveErrorRes!!),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        Spacer(modifier = Modifier.height(CaseDiarySpacing.xs))

                        CaseDiaryPrimaryButton(
                            onClick = viewModel::saveHearing,
                            enabled = !uiState.isSaving && !uiState.isSaved,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_hearing_button"),
                        ) {
                            Text(text = stringResource(textSpec.saveRecordButtonRes))
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateFormatters.localDateToUtcMillis(uiState.nextDate),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            modifier = Modifier.dismissOnEscape { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            viewModel.onNextDateChange(DateFormatters.utcMillisToLocalDate(millis))
                        }
                        showDatePicker = false
                    },
                    enabled = datePickerState.selectedDateMillis != null,
                    modifier = Modifier
                        .heightIn(min = CaseDiarySpacing.minTouchTarget)
                        .testTag("hearing_date_picker_confirm"),
                ) {
                    Text(text = stringResource(R.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    modifier = Modifier.heightIn(min = CaseDiarySpacing.minTouchTarget),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                DatePicker(state = datePickerState)
            }
        }
    }
}
