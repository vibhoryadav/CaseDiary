package com.casediary.app.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.casediary.app.R
import com.casediary.app.domain.model.CaseScheduleGroup
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.ui.common.displayDate
import com.casediary.app.ui.theme.CaseDiarySpacing
import com.casediary.app.ui.theme.caseDiaryInteractiveCardBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddCaseClick: () -> Unit,
    onCaseClick: (Long) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, context, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshCurrentDate()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val dateActions = setOf(
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_TICK,
        )
        val filter = IntentFilter().apply {
            dateActions.forEach { addAction(it) }
        }
        val dateReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action in dateActions) {
                    viewModel.refreshCurrentDate()
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            dateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { context.unregisterReceiver(dateReceiver) }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        modifier = Modifier.semantics { heading() },
                    )
                },
                actions = {
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier
                            .sizeIn(
                                minWidth = CaseDiarySpacing.minTouchTarget,
                                minHeight = CaseDiarySpacing.minTouchTarget,
                            )
                            .testTag("settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.action_settings),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        floatingActionButton = {
            if (!uiState.isLoading && uiState.errorMessageRes == null) {
                FloatingActionButton(
                    onClick = onAddCaseClick,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_case_fab"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = CaseDiarySpacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(CaseDiarySpacing.sm))
                        Text(text = stringResource(R.string.action_add_case))
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
        ) {
            if (!uiState.isLoading && uiState.errorMessageRes == null && uiState.totalCaseCount > 0) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = viewModel::onSearchQueryChange,
                    label = { Text(text = stringResource(R.string.search_cases_label)) },
                    placeholder = { Text(text = stringResource(R.string.search_cases_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = viewModel::clearSearchQuery,
                                modifier = Modifier
                                    .sizeIn(
                                        minWidth = CaseDiarySpacing.minTouchTarget,
                                        minHeight = CaseDiarySpacing.minTouchTarget,
                                    )
                                    .testTag("clear_search_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = stringResource(R.string.action_clear_search),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { focusManager.clearFocus() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = CaseDiarySpacing.lg,
                            vertical = CaseDiarySpacing.sm,
                        )
                        .testTag("search_field"),
                )
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    uiState.isLoading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    uiState.errorMessageRes != null -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(CaseDiarySpacing.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(uiState.errorMessageRes!!),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(CaseDiarySpacing.md))
                            Button(
                                onClick = viewModel::retry,
                                modifier = Modifier
                                    .heightIn(min = CaseDiarySpacing.minTouchTarget)
                                    .testTag("home_retry_button"),
                            ) {
                                Text(text = stringResource(R.string.action_retry))
                            }
                        }
                    }

                    uiState.totalCaseCount == 0 -> {
                        EmptyHomeState(
                            title = stringResource(R.string.empty_home_title),
                            subtitle = stringResource(R.string.empty_home_subtitle),
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    uiState.groupedCases.isEmpty -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(CaseDiarySpacing.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            EmptyHomeState(
                                title = stringResource(R.string.empty_search_title),
                                subtitle = stringResource(R.string.empty_search_subtitle),
                            )
                            if (searchQuery.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(CaseDiarySpacing.md))
                                OutlinedButton(
                                    onClick = viewModel::clearSearchQuery,
                                    modifier = Modifier.heightIn(min = CaseDiarySpacing.minTouchTarget),
                                ) {
                                    Text(text = stringResource(R.string.action_clear_search))
                                }
                            }
                        }
                    }

                    else -> {
                        val groups = uiState.groupedCases
                        val colors = MaterialTheme.colorScheme
                        val overdueTitle = stringResource(R.string.section_overdue)
                        val todayTitle = stringResource(R.string.section_today)
                        val tomorrowTitle = stringResource(R.string.section_tomorrow)
                        val upcomingTitle = stringResource(R.string.section_upcoming)
                        val closedTitle = stringResource(R.string.section_closed)
                        val overdueCountDesc = if (groups.overdue.isNotEmpty()) {
                            pluralStringResource(R.plurals.case_count, groups.overdue.size, groups.overdue.size)
                        } else ""
                        val todayCountDesc = if (groups.today.isNotEmpty()) {
                            pluralStringResource(R.plurals.case_count, groups.today.size, groups.today.size)
                        } else ""
                        val tomorrowCountDesc = if (groups.tomorrow.isNotEmpty()) {
                            pluralStringResource(R.plurals.case_count, groups.tomorrow.size, groups.tomorrow.size)
                        } else ""
                        val upcomingCountDesc = if (groups.upcoming.isNotEmpty()) {
                            pluralStringResource(R.plurals.case_count, groups.upcoming.size, groups.upcoming.size)
                        } else ""
                        val closedCountDesc = if (groups.closed.isNotEmpty()) {
                            pluralStringResource(R.plurals.case_count, groups.closed.size, groups.closed.size)
                        } else ""

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("home_case_list"),
                            contentPadding = PaddingValues(
                                start = CaseDiarySpacing.lg,
                                end = CaseDiarySpacing.lg,
                                top = CaseDiarySpacing.sm,
                                bottom = CaseDiarySpacing.listBottomPadding,
                            ),
                            verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
                        ) {
                            caseSection(
                                title = overdueTitle,
                                countDescription = overdueCountDesc,
                                group = CaseScheduleGroup.OVERDUE,
                                cases = groups.overdue,
                                headerTag = "section_overdue",
                                titleColor = colors.error,
                                badgeContainerColor = colors.errorContainer,
                                badgeContentColor = colors.onErrorContainer,
                                onCaseClick = onCaseClick,
                            )
                            caseSection(
                                title = todayTitle,
                                countDescription = todayCountDesc,
                                group = CaseScheduleGroup.TODAY,
                                cases = groups.today,
                                headerTag = "section_today",
                                titleColor = colors.primary,
                                badgeContainerColor = colors.primaryContainer,
                                badgeContentColor = colors.onPrimaryContainer,
                                onCaseClick = onCaseClick,
                            )
                            caseSection(
                                title = tomorrowTitle,
                                countDescription = tomorrowCountDesc,
                                group = CaseScheduleGroup.TOMORROW,
                                cases = groups.tomorrow,
                                headerTag = "section_tomorrow",
                                titleColor = colors.onSurface,
                                badgeContainerColor = colors.surfaceVariant,
                                badgeContentColor = colors.onSurfaceVariant,
                                onCaseClick = onCaseClick,
                            )
                            caseSection(
                                title = upcomingTitle,
                                countDescription = upcomingCountDesc,
                                group = CaseScheduleGroup.UPCOMING,
                                cases = groups.upcoming,
                                headerTag = "section_upcoming",
                                titleColor = colors.onSurfaceVariant,
                                badgeContainerColor = colors.surfaceVariant,
                                badgeContentColor = colors.onSurfaceVariant,
                                onCaseClick = onCaseClick,
                            )
                            caseSection(
                                title = closedTitle,
                                countDescription = closedCountDesc,
                                group = CaseScheduleGroup.CLOSED,
                                cases = groups.closed,
                                headerTag = "section_closed",
                                titleColor = colors.onSurfaceVariant,
                                badgeContainerColor = colors.surfaceVariant,
                                badgeContentColor = colors.onSurfaceVariant,
                                onCaseClick = onCaseClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.caseSection(
    title: String,
    countDescription: String,
    group: CaseScheduleGroup,
    cases: List<LegalCase>,
    headerTag: String,
    titleColor: Color,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    onCaseClick: (Long) -> Unit,
) {
    if (cases.isEmpty()) return

    item(
        key = "header_${group.name}",
        contentType = "section_header",
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = CaseDiarySpacing.xs)
                .semantics(mergeDescendants = true) {
                    heading()
                }
                .testTag(headerTag),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = cases.size.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = titleColor,
                modifier = Modifier.semantics {
                    contentDescription = countDescription
                },
            )
        }
    }

    items(
        items = cases,
        key = { it.id },
        contentType = { "case_card" },
    ) { legalCase ->
        HomeCaseCard(
            legalCase = legalCase,
            badgeContainerColor = badgeContainerColor,
            badgeContentColor = badgeContentColor,
            onClick = { onCaseClick(legalCase.id) },
        )
    }
}

@Composable
private fun EmptyHomeState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(CaseDiarySpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(CaseDiarySpacing.sm))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeCaseCard(
    legalCase: LegalCase,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formattedDate = displayDate(legalCase.nextDate)
    val courtClientDesc = stringResource(
        R.string.a11y_court_and_client,
        legalCase.court,
        legalCase.clientName,
    )

    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CaseDiarySpacing.caseCardMinHeight)
            .clip(CardDefaults.outlinedShape)
            .clickable(
                onClickLabel = stringResource(R.string.a11y_open_case_details),
                onClick = onClick,
            )
            .testTag("case_card_${legalCase.id}"),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = caseDiaryInteractiveCardBorder(),
    ) {
        Column(
            modifier = Modifier.padding(CaseDiarySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = legalCase.caseNumber,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Surface(
                    color = badgeContainerColor,
                    shape = MaterialTheme.shapes.small,
                ) {
                    val dateContentDesc = if (legalCase.isClosed) {
                        stringResource(R.string.a11y_last_hearing_date, formattedDate)
                    } else {
                        stringResource(R.string.a11y_next_hearing_date, formattedDate)
                    }
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeContentColor,
                        modifier = Modifier
                            .padding(
                                horizontal = CaseDiarySpacing.sm,
                                vertical = CaseDiarySpacing.xs,
                            )
                            .semantics {
                                contentDescription = dateContentDesc
                            },
                    )
                }
            }

            Text(
                text = legalCase.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = "${legalCase.court} • ${legalCase.clientName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics {
                    contentDescription = courtClientDesc
                },
            )

            if (!legalCase.cnr.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.cnr_label_value, legalCase.cnr),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
