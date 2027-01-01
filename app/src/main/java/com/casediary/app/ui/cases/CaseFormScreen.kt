package com.casediary.app.ui.cases

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.casediary.app.R
import com.casediary.app.domain.model.PracticeCatalog
import com.casediary.app.ui.common.AdaptiveActionPair
import com.casediary.app.ui.common.CaseDiaryDateField
import com.casediary.app.ui.common.CaseDiaryOutlinedButton
import com.casediary.app.ui.common.CaseDiaryPrimaryButton
import com.casediary.app.ui.common.CaseDiarySubscreenTopBar
import com.casediary.app.ui.common.CaseDiaryTextField
import com.casediary.app.ui.common.PracticeAreaPickerDialog
import com.casediary.app.ui.common.PracticeAreaSelectorField
import com.casediary.app.ui.common.StageChipSelectorRow
import com.casediary.app.ui.common.dismissOnEscape
import com.casediary.app.ui.common.moveFocusOnTab
import com.casediary.app.ui.theme.CaseDiaryControlShape
import com.casediary.app.ui.theme.CaseDiaryMotion
import com.casediary.app.ui.theme.CaseDiarySpacing
import com.casediary.app.ui.theme.caseDiaryColors
import com.casediary.app.util.DateFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseFormScreen(
    viewModel: CaseFormViewModel,
    onNavigateBack: () -> Unit,
    onCaseSaved: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showMoreDetails by rememberSaveable { mutableStateOf(false) }
    var showPracticePicker by rememberSaveable { mutableStateOf(false) }
    var initializedEditExpansion by rememberSaveable { mutableStateOf(false) }

    val textSpec = PracticeCatalog.formTextSpecFor(
        sector = uiState.practiceSector,
        area = uiState.practiceArea,
    )
    val stageLabels = PracticeCatalog.stageResIdsFor(
        sector = uiState.practiceSector,
        area = uiState.practiceArea,
    ).map { stringResource(it) }

    LaunchedEffect(uiState.savedCaseId) {
        val savedId = uiState.savedCaseId
        if (savedId != null) {
            onCaseSaved(savedId)
        }
    }

    LaunchedEffect(uiState.isLoading, uiState.isEditMode) {
        if (!initializedEditExpansion && !uiState.isLoading && uiState.isEditMode) {
            initializedEditExpansion = true
            if (uiState.hasOptionalDetails) {
                showMoreDetails = true
            }
        }
    }

    LaunchedEffect(uiState.phoneErrorRes) {
        if (uiState.phoneErrorRes != null) {
            showMoreDetails = true
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CaseDiarySubscreenTopBar(
                title = stringResource(
                    if (uiState.isEditMode) textSpec.editHeaderRes else textSpec.addHeaderRes,
                ),
                backContentDescription = stringResource(R.string.action_back),
                onNavigateBack = onNavigateBack,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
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
                                    modifier = btnModifier.testTag("retry_load_button"),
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

                uiState.notFound -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(CaseDiarySpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.error_case_not_found),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(CaseDiarySpacing.md))
                        CaseDiaryOutlinedButton(onClick = onNavigateBack) {
                            Text(text = stringResource(R.string.action_go_back))
                        }
                    }
                }

                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    horizontal = CaseDiarySpacing.screenHorizontal,
                                    vertical = CaseDiarySpacing.xl,
                                )
                                .animateContentSize(CaseDiaryMotion.shortTween()),
                            verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.lg),
                        ) {
                            CaseDiaryTextField(
                                value = uiState.title,
                                onValueChange = viewModel::onTitleChange,
                                label = stringResource(textSpec.titleLabelRes),
                                placeholder = stringResource(textSpec.titlePlaceholderRes),
                                errorText = uiState.titleErrorRes?.let { stringResource(it) },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next,
                                ),
                                fieldModifier = Modifier.testTag("field_title"),
                            )

                            CaseDiaryTextField(
                                value = uiState.court,
                                onValueChange = viewModel::onCourtChange,
                                label = stringResource(textSpec.forumLabelRes),
                                placeholder = stringResource(textSpec.forumPlaceholderRes),
                                errorText = uiState.courtErrorRes?.let { stringResource(it) },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = if (showMoreDetails) ImeAction.Next else ImeAction.Done,
                                ),
                                fieldModifier = Modifier.testTag("field_court"),
                            )

                            val chooseDateLabel = stringResource(
                                if (uiState.isClosed) {
                                    R.string.a11y_choose_last_hearing_date
                                } else {
                                    R.string.a11y_choose_next_hearing_date
                                },
                            )
                            CaseDiaryDateField(
                                label = stringResource(
                                    if (uiState.isClosed) {
                                        textSpec.closedDateLabelRes
                                    } else {
                                        textSpec.activeDateLabelRes
                                    },
                                ),
                                date = uiState.nextDate,
                                accessibilityClickLabel = chooseDateLabel,
                                onClick = { showDatePicker = true },
                                fieldModifier = Modifier.testTag("field_next_date"),
                            )

                            val extended = MaterialTheme.caseDiaryColors
                            val toggleClickLabel = stringResource(
                                if (showMoreDetails) {
                                    R.string.a11y_collapse_more_details
                                } else {
                                    R.string.a11y_expand_more_details
                                },
                            )
                            val chevronRotation by animateFloatAsState(
                                targetValue = if (showMoreDetails) 180f else 0f,
                                animationSpec = CaseDiaryMotion.tactileSpring(),
                                label = "moreDetailsChevronRotation",
                            )

                            Surface(
                                color = extended.fieldContainer,
                                shape = CaseDiaryControlShape,
                                border = BorderStroke(1.dp, extended.fieldBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = CaseDiarySpacing.minTouchTarget)
                                    .clip(CaseDiaryControlShape)
                                    .clickable(
                                        role = Role.Button,
                                        onClick = { showMoreDetails = !showMoreDetails },
                                    )
                                    .semantics {
                                        onClick(label = toggleClickLabel, action = null)
                                    }
                                    .testTag("more_details_toggle"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = CaseDiarySpacing.lg,
                                            vertical = CaseDiarySpacing.md,
                                        ),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.section_more_details),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = stringResource(R.string.subtitle_more_details),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.graphicsLayer {
                                            rotationZ = chevronRotation
                                        },
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = showMoreDetails,
                                enter = fadeIn(CaseDiaryMotion.shortTween()) +
                                    expandVertically(CaseDiaryMotion.shortTween()),
                                exit = fadeOut(CaseDiaryMotion.exitTween()) +
                                    shrinkVertically(CaseDiaryMotion.exitTween()),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.lg),
                                ) {
                                    CaseDiaryTextField(
                                        value = uiState.caseNumber,
                                        onValueChange = viewModel::onCaseNumberChange,
                                        label = stringResource(textSpec.numberLabelRes),
                                        placeholder = stringResource(textSpec.numberPlaceholderRes),
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Characters,
                                            imeAction = ImeAction.Next,
                                        ),
                                        fieldModifier = Modifier.testTag("field_case_number"),
                                    )

                                    CaseDiaryTextField(
                                        value = uiState.cnr,
                                        onValueChange = viewModel::onCnrChange,
                                        label = stringResource(textSpec.refIdLabelRes),
                                        placeholder = stringResource(textSpec.refIdPlaceholderRes),
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Characters,
                                            imeAction = ImeAction.Next,
                                        ),
                                        fieldModifier = Modifier.testTag("field_cnr"),
                                    )

                                    CaseDiaryTextField(
                                        value = uiState.courtRoom,
                                        onValueChange = viewModel::onCourtRoomChange,
                                        label = stringResource(textSpec.roomLabelRes),
                                        placeholder = stringResource(textSpec.roomPlaceholderRes),
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Next,
                                        ),
                                        fieldModifier = Modifier.testTag("field_court_room"),
                                    )

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                                    ) {
                                        CaseDiaryTextField(
                                            value = uiState.stage,
                                            onValueChange = viewModel::onStageChange,
                                            label = stringResource(textSpec.stageLabelRes),
                                            placeholder = stringResource(textSpec.stagePlaceholderRes),
                                            keyboardOptions = KeyboardOptions(
                                                capitalization = KeyboardCapitalization.Words,
                                                imeAction = ImeAction.Next,
                                            ),
                                            fieldModifier = Modifier.testTag("field_stage"),
                                        )
                                        StageChipSelectorRow(
                                            selectedStage = uiState.stage,
                                            onSelectStage = viewModel::onStageChange,
                                            stageLabels = stageLabels,
                                        )
                                    }

                                    CaseDiaryTextField(
                                        value = uiState.clientName,
                                        onValueChange = viewModel::onClientNameChange,
                                        label = stringResource(textSpec.clientLabelRes),
                                        placeholder = stringResource(textSpec.clientPlaceholderRes),
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Next,
                                        ),
                                        fieldModifier = Modifier.testTag("field_client_name"),
                                    )

                                    CaseDiaryTextField(
                                        value = uiState.opposingCounsel,
                                        onValueChange = viewModel::onOpposingCounselChange,
                                        label = stringResource(textSpec.opposingLabelRes),
                                        placeholder = stringResource(textSpec.opposingPlaceholderRes),
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Next,
                                        ),
                                        fieldModifier = Modifier.testTag("field_opposing_counsel"),
                                    )

                                    PracticeAreaSelectorField(
                                        label = stringResource(R.string.field_practice_area_label),
                                        sector = uiState.practiceSector,
                                        area = uiState.practiceArea,
                                        onClick = { showPracticePicker = true },
                                        fieldModifier = Modifier.testTag("field_practice_area"),
                                    )

                                    CaseDiaryTextField(
                                        value = uiState.phone,
                                        onValueChange = viewModel::onPhoneChange,
                                        label = stringResource(R.string.field_phone_label),
                                        placeholder = stringResource(R.string.field_phone_placeholder),
                                        errorText = uiState.phoneErrorRes?.let { stringResource(it) },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Phone,
                                            imeAction = ImeAction.Next,
                                        ),
                                        fieldModifier = Modifier.testTag("field_phone"),
                                    )

                                    val urgentContainer by animateColorAsState(
                                        targetValue = if (uiState.isUrgent) extended.overdueContainer else extended.fieldContainer,
                                        animationSpec = CaseDiaryMotion.shortTween(),
                                        label = "urgentRowContainer",
                                    )
                                    val urgentBorder by animateColorAsState(
                                        targetValue = if (uiState.isUrgent) extended.overdueBorder else extended.fieldBorder,
                                        animationSpec = CaseDiaryMotion.shortTween(),
                                        label = "urgentRowBorder",
                                    )
                                    Surface(
                                        color = urgentContainer,
                                        shape = CaseDiaryControlShape,
                                        border = BorderStroke(1.dp, urgentBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = CaseDiarySpacing.minTouchTarget)
                                            .clip(CaseDiaryControlShape)
                                            .toggleable(
                                                value = uiState.isUrgent,
                                                role = Role.Switch,
                                                onValueChange = viewModel::onUrgentChanged,
                                            )
                                            .testTag("field_urgent_toggle"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    horizontal = CaseDiarySpacing.lg,
                                                    vertical = CaseDiarySpacing.md,
                                                ),
                                            horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.field_mark_urgent_label),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (uiState.isUrgent) extended.overdueContent else MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = stringResource(R.string.field_mark_urgent_subtitle),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Switch(
                                                checked = uiState.isUrgent,
                                                onCheckedChange = null,
                                            )
                                        }
                                    }

                                    CaseDiaryTextField(
                                        value = uiState.notes,
                                        onValueChange = viewModel::onNotesChange,
                                        label = stringResource(R.string.field_notes_label),
                                        placeholder = stringResource(R.string.field_notes_placeholder),
                                        singleLine = false,
                                        minLines = 3,
                                        maxLines = 6,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences,
                                        ),
                                        fieldModifier = Modifier
                                            .moveFocusOnTab()
                                            .testTag("field_notes"),
                                    )
                                }
                            }

                            if (uiState.saveErrorRes != null) {
                                Text(
                                    text = stringResource(uiState.saveErrorRes!!),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            shadowElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = CaseDiarySpacing.screenHorizontal,
                                            vertical = CaseDiarySpacing.lg,
                                        ),
                                ) {
                                    CaseDiaryPrimaryButton(
                                        onClick = viewModel::saveCase,
                                        enabled = !uiState.isSaving && uiState.savedCaseId == null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("save_case_button"),
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (uiState.isEditMode) {
                                                    textSpec.updateButtonRes
                                                } else {
                                                    textSpec.saveButtonRes
                                                },
                                            ),
                                        )
                                    }
                                }
                            }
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
                        .testTag("date_picker_confirm"),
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

    if (showPracticePicker) {
        PracticeAreaPickerDialog(
            selectedSector = uiState.practiceSector,
            selectedArea = uiState.practiceArea,
            onSelectProfile = viewModel::onPracticeSelected,
            onDismiss = { showPracticePicker = false },
        )
    }
}
