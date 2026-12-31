package com.casediary.app.ui.cases

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.casediary.app.R
import com.casediary.app.ui.common.AdaptiveActionPair
import com.casediary.app.ui.common.dismissOnEscape
import com.casediary.app.ui.common.displayDate
import com.casediary.app.ui.common.moveFocusOnTab
import com.casediary.app.ui.theme.CaseDiaryMotion
import com.casediary.app.ui.theme.CaseDiarySpacing
import com.casediary.app.ui.theme.caseDiaryInteractiveCardBorder
import com.casediary.app.util.DateFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordHearingScreen(
    viewModel: RecordHearingViewModel,
    onNavigateBack: () -> Unit,
    onHearingSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onHearingSaved()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.title_record_hearing),
                        modifier = Modifier.semantics { heading() },
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.sizeIn(
                            minWidth = CaseDiarySpacing.minTouchTarget,
                            minHeight = CaseDiarySpacing.minTouchTarget,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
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
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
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
                                OutlinedButton(
                                    onClick = onNavigateBack,
                                    modifier = btnModifier.heightIn(min = CaseDiarySpacing.minTouchTarget),
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_go_back),
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            },
                            primaryButton = { btnModifier ->
                                Button(
                                    onClick = viewModel::retryLoad,
                                    modifier = btnModifier.heightIn(min = CaseDiarySpacing.minTouchTarget),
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
                        OutlinedButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.heightIn(min = CaseDiarySpacing.minTouchTarget),
                        ) {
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
                            .padding(CaseDiarySpacing.lg)
                            .animateContentSize(CaseDiaryMotion.shortTween()),
                        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.lg),
                    ) {
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(CaseDiarySpacing.lg),
                                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                            ) {
                                Text(
                                    text = uiState.caseNumber,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = uiState.caseTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(CaseDiarySpacing.xs))
                                Text(
                                    text = stringResource(
                                        R.string.hearing_moving_to_history,
                                        displayDate(uiState.hearingDate),
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = uiState.summary,
                            onValueChange = viewModel::onSummaryChange,
                            label = { Text(text = stringResource(R.string.field_what_happened_label)) },
                            placeholder = { Text(text = stringResource(R.string.field_what_happened_placeholder)) },
                            isError = uiState.summaryErrorRes != null,
                            supportingText = uiState.summaryErrorRes?.let { errorRes ->
                                { Text(text = stringResource(errorRes)) }
                            },
                            minLines = 3,
                            maxLines = 6,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .moveFocusOnTab()
                                .testTag("field_hearing_summary"),

                        )

                        val chooseDateLabel = stringResource(R.string.a11y_choose_next_hearing_date)
                        OutlinedCard(
                            onClick = { showDatePicker = true },
                            border = caseDiaryInteractiveCardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics {
                                    onClick(label = chooseDateLabel, action = null)
                                }
                                .testTag("field_hearing_next_date"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = CaseDiarySpacing.dateCardMinHeight)
                                    .padding(
                                        horizontal = CaseDiarySpacing.lg,
                                        vertical = CaseDiarySpacing.md,
                                    ),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.field_next_hearing_date_required),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(CaseDiarySpacing.xs))
                                    Text(
                                        text = displayDate(uiState.nextDate),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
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

                        Spacer(modifier = Modifier.height(CaseDiarySpacing.xs))

                        Button(
                            onClick = viewModel::saveHearing,
                            enabled = !uiState.isSaving && !uiState.isSaved,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = CaseDiarySpacing.minTouchTarget)
                                .testTag("save_hearing_button"),
                        ) {
                            Text(text = stringResource(R.string.action_save_hearing))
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
