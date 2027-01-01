package com.casediary.app.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.casediary.app.R
import com.casediary.app.domain.model.CaseGrouping
import com.casediary.app.domain.model.CaseScheduleGroup
import com.casediary.app.domain.model.HomeDiarySummary
import com.casediary.app.domain.model.HomeFilterMode
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.domain.model.PracticeCatalog
import com.casediary.app.domain.model.PracticeProfileSelection
import com.casediary.app.domain.model.PracticeSector
import com.casediary.app.domain.model.TaskProgress
import com.casediary.app.localization.LocaleContextHelper
import com.casediary.app.ui.common.CaseDiaryFilterChip
import com.casediary.app.ui.common.CaseDiaryOutlinedButton
import com.casediary.app.ui.common.CaseDiaryPrimaryButton
import com.casediary.app.ui.common.CaseDiaryStatusBadge
import com.casediary.app.ui.common.CaseDiaryTextField
import com.casediary.app.ui.common.LocalPracticeProfile
import com.casediary.app.ui.common.buildShareStrings
import com.casediary.app.ui.common.displayDate
import com.casediary.app.ui.theme.CaseDiaryControlShape
import com.casediary.app.ui.theme.CaseDiaryMotion
import com.casediary.app.ui.theme.CaseDiarySpacing
import com.casediary.app.ui.theme.caseDiaryColors
import com.casediary.app.ui.theme.caseDiarySubtleCardBorder
import com.casediary.app.ui.theme.tactilePressScale
import com.casediary.app.util.CaseBriefShareHelper
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle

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
    val configuration = LocalConfiguration.current
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val extended = MaterialTheme.caseDiaryColors
    val practiceProfile = LocalPracticeProfile.current
    val formSpec = PracticeCatalog.formTextSpecFor(
        sector = practiceProfile.resolvedSector,
        area = practiceProfile.area,
    )
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showCalendarStrip by rememberSaveable { mutableStateOf(false) }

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

    val canShareCauseList = !uiState.isLoading &&
        uiState.errorMessageRes == null &&
        uiState.totalCaseCount > 0

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            HomeChambersHeader(
                currentDate = uiState.currentDate,
                practiceProfile = practiceProfile,
                hasCases = canShareCauseList,
                calendarExpanded = showCalendarStrip,
                onToggleCalendar = { showCalendarStrip = !showCalendarStrip },
                onShareCauseList = {
                    val fullGroups = uiState.unfilteredGroupedCases
                    if (fullGroups.overdue.isEmpty() && fullGroups.today.isEmpty()) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.feedback_no_hearings_to_share),
                            )
                        }
                    } else {
                        val locale = LocaleContextHelper.resolveDisplayLocale(
                            configuration.locales,
                        )
                        val strings = buildShareStrings(
                            context = context,
                            sector = practiceProfile.resolvedSector,
                            area = practiceProfile.area,
                        )
                        val formatted = CaseBriefShareHelper.formatDailyCauseList(
                            today = uiState.currentDate,
                            overdueCases = fullGroups.overdue,
                            todayCases = fullGroups.today,
                            locale = locale,
                            strings = strings,
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, formatted)
                        }
                        val chooser = Intent.createChooser(
                            shareIntent,
                            context.getString(R.string.share_chooser_cause_list),
                        ).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(chooser) }
                    }
                },
                onSettingsClick = onSettingsClick,
            )
        },
        floatingActionButton = {
            if (!uiState.isLoading && uiState.errorMessageRes == null) {
                val fabInteraction = remember { MutableInteractionSource() }
                FloatingActionButton(
                    onClick = onAddCaseClick,
                    interactionSource = fabInteraction,
                    shape = CaseDiaryControlShape,
                    containerColor = extended.solidButtonContainer,
                    contentColor = extended.solidButtonContent,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 3.dp,
                        pressedElevation = 6.dp,
                    ),
                    modifier = Modifier
                        .tactilePressScale(fabInteraction)
                        .testTag("add_case_fab"),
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
                        Text(
                            text = stringResource(formSpec.fabActionRes),
                            style = MaterialTheme.typography.labelLarge,
                        )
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
                CaseDiaryTextField(
                    value = searchQuery,
                    onValueChange = viewModel::onSearchQueryChange,
                    label = stringResource(R.string.search_cases_label),
                    placeholder = stringResource(R.string.search_cases_placeholder),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = extended.placeholderText,
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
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
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { focusManager.clearFocus() },
                    ),
                    modifier = Modifier.padding(
                        start = CaseDiarySpacing.screenHorizontal,
                        end = CaseDiarySpacing.screenHorizontal,
                        top = CaseDiarySpacing.md,
                        bottom = CaseDiarySpacing.sm,
                    ),
                    fieldModifier = Modifier.testTag("search_field"),
                )

                AnimatedVisibility(
                    visible = showCalendarStrip,
                    enter = fadeIn(CaseDiaryMotion.shortTween()) +
                        expandVertically(CaseDiaryMotion.shortTween()),
                    exit = fadeOut(CaseDiaryMotion.exitTween()) +
                        shrinkVertically(CaseDiaryMotion.exitTween()),
                ) {
                    CauseListCalendarStrip(
                        today = uiState.currentDate,
                        selectedDate = uiState.selectedDate,
                        activeCountByDate = uiState.diarySummary.activeCountByDate,
                        onSelectDate = viewModel::onDateFilterSelected,
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    uiState.isLoading -> {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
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
                            CaseDiaryPrimaryButton(
                                onClick = viewModel::retry,
                                modifier = Modifier.testTag("home_retry_button"),
                            ) {
                                Text(text = stringResource(R.string.action_retry))
                            }
                        }
                    }

                    uiState.totalCaseCount == 0 -> {
                        val emptySubtitleRes = if (formSpec.fabActionRes == R.string.action_add_matter) {
                            R.string.empty_home_subtitle_matter
                        } else {
                            R.string.empty_home_subtitle
                        }
                        EmptyHomeState(
                            title = stringResource(R.string.empty_home_title),
                            subtitle = stringResource(emptySubtitleRes),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    uiState.groupedCases.isEmpty -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            HomeFilterChipsRow(
                                summary = uiState.diarySummary,
                                activeMode = uiState.filterMode,
                                selectedCourt = uiState.selectedCourt,
                                selectedSector = uiState.selectedSector,
                                selectedDate = uiState.selectedDate,
                                onSelectMode = viewModel::onFilterModeSelected,
                                onSelectCourt = viewModel::onCourtFilterSelected,
                                onSelectSector = viewModel::onSectorFilterSelected,
                                onClearDateFilter = { viewModel.onDateFilterSelected(null) },
                            )
                            EmptyHomeState(
                                title = stringResource(R.string.empty_search_title),
                                subtitle = stringResource(R.string.empty_search_subtitle),
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                action = {
                                    CaseDiaryOutlinedButton(
                                        onClick = {
                                            if (uiState.hasActiveFilter) {
                                                viewModel.clearAllFilters()
                                            } else {
                                                viewModel.clearSearchQuery()
                                            }
                                        },
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (uiState.hasActiveFilter) {
                                                    R.string.action_clear_filters
                                                } else {
                                                    R.string.action_clear_search
                                                },
                                            ),
                                        )
                                    }
                                },
                            )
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
                                start = CaseDiarySpacing.screenHorizontal,
                                end = CaseDiarySpacing.screenHorizontal,
                                top = CaseDiarySpacing.sm,
                                bottom = CaseDiarySpacing.listBottomPadding,
                            ),
                            verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
                        ) {
                            item(
                                key = "briefing_and_filters",
                                contentType = "briefing_strip",
                            ) {
                                HomeFilterChipsRow(
                                    summary = uiState.diarySummary,
                                    activeMode = uiState.filterMode,
                                    selectedCourt = uiState.selectedCourt,
                                    selectedSector = uiState.selectedSector,
                                    selectedDate = uiState.selectedDate,
                                    onSelectMode = viewModel::onFilterModeSelected,
                                    onSelectCourt = viewModel::onCourtFilterSelected,
                                    onSelectSector = viewModel::onSectorFilterSelected,
                                    onClearDateFilter = { viewModel.onDateFilterSelected(null) },
                                    horizontalPadding = 0.dp,
                                )
                            }

                            caseSection(
                                title = overdueTitle,
                                countDescription = overdueCountDesc,
                                group = CaseScheduleGroup.OVERDUE,
                                cases = groups.overdue,
                                taskProgressByCase = uiState.taskProgressByCase,
                                headerTag = "section_overdue",
                                titleColor = extended.overdueContent,
                                badgeContainerColor = extended.overdueContainer,
                                badgeContentColor = extended.overdueContent,
                                badgeBorderColor = extended.overdueBorder,
                                onCaseClick = onCaseClick,
                            )
                            caseSection(
                                title = todayTitle,
                                countDescription = todayCountDesc,
                                group = CaseScheduleGroup.TODAY,
                                cases = groups.today,
                                taskProgressByCase = uiState.taskProgressByCase,
                                headerTag = "section_today",
                                titleColor = colors.onSurface,
                                badgeContainerColor = extended.warningContainer,
                                badgeContentColor = extended.warningContent,
                                badgeBorderColor = extended.warningBorder,
                                onCaseClick = onCaseClick,
                            )
                            caseSection(
                                title = tomorrowTitle,
                                countDescription = tomorrowCountDesc,
                                group = CaseScheduleGroup.TOMORROW,
                                cases = groups.tomorrow,
                                taskProgressByCase = uiState.taskProgressByCase,
                                headerTag = "section_tomorrow",
                                titleColor = colors.onSurface,
                                badgeContainerColor = extended.stageContainer,
                                badgeContentColor = extended.stageContent,
                                badgeBorderColor = extended.stageBorder,
                                onCaseClick = onCaseClick,
                            )
                            caseSection(
                                title = upcomingTitle,
                                countDescription = upcomingCountDesc,
                                group = CaseScheduleGroup.UPCOMING,
                                cases = groups.upcoming,
                                taskProgressByCase = uiState.taskProgressByCase,
                                headerTag = "section_upcoming",
                                titleColor = colors.onSurfaceVariant,
                                badgeContainerColor = colors.surfaceVariant,
                                badgeContentColor = colors.onSurfaceVariant,
                                badgeBorderColor = extended.cardBorder,
                                onCaseClick = onCaseClick,
                            )
                            caseSection(
                                title = closedTitle,
                                countDescription = closedCountDesc,
                                group = CaseScheduleGroup.CLOSED,
                                cases = groups.closed,
                                taskProgressByCase = uiState.taskProgressByCase,
                                headerTag = "section_closed",
                                titleColor = colors.onSurfaceVariant,
                                badgeContainerColor = extended.safeContainer,
                                badgeContentColor = extended.safeContent,
                                badgeBorderColor = extended.safeBorder,
                                onCaseClick = onCaseClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeChambersHeader(
    currentDate: LocalDate,
    practiceProfile: PracticeProfileSelection,
    hasCases: Boolean,
    calendarExpanded: Boolean,
    onToggleCalendar: () -> Unit,
    onShareCauseList: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val extended = MaterialTheme.caseDiaryColors
    val profileLabel = when {
        practiceProfile.area != null -> stringResource(practiceProfile.area.shortTitleRes)
        practiceProfile.sector != null -> stringResource(practiceProfile.sector.shortTitleRes)
        else -> null
    }
    Surface(
        color = extended.headerContainer,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(
                        start = CaseDiarySpacing.screenHorizontal,
                        end = CaseDiarySpacing.xs,
                        top = CaseDiarySpacing.md,
                        bottom = CaseDiarySpacing.md,
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = extended.headerContent,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (currentDate.toEpochDay() > 0L) {
                        val dateText = displayDate(currentDate)
                        val spokenHeaderSub = if (profileLabel != null) "$dateText, $profileLabel" else dateText
                        Text(
                            text = if (profileLabel != null) "$dateText • $profileLabel" else dateText,
                            style = MaterialTheme.typography.labelMedium,
                            color = extended.headerSubContent,
                            modifier = Modifier.semantics {
                                contentDescription = spokenHeaderSub
                            },
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasCases) {
                        IconButton(
                            onClick = onToggleCalendar,
                            modifier = Modifier
                                .sizeIn(
                                    minWidth = CaseDiarySpacing.minTouchTarget,
                                    minHeight = CaseDiarySpacing.minTouchTarget,
                                )
                                .testTag("calendar_toggle_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = stringResource(R.string.action_calendar_toggle),
                                tint = if (calendarExpanded) extended.headerSubContent else extended.headerContent,
                            )
                        }
                        IconButton(
                            onClick = onShareCauseList,
                            modifier = Modifier
                                .sizeIn(
                                    minWidth = CaseDiarySpacing.minTouchTarget,
                                    minHeight = CaseDiarySpacing.minTouchTarget,
                                )
                                .testTag("share_cause_list_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(R.string.action_share_cause_list),
                                tint = extended.headerContent,
                            )
                        }
                    }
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
                            tint = extended.headerContent,
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 2.dp,
                color = extended.headerAccentRule,
            )
        }
    }
}

@Composable
private fun CauseListCalendarStrip(
    today: LocalDate,
    selectedDate: LocalDate?,
    activeCountByDate: Map<LocalDate, Int>,
    onSelectDate: (LocalDate) -> Unit,
) {
    val extended = MaterialTheme.caseDiaryColors
    val configuration = LocalConfiguration.current
    val locale = remember(configuration.locales) {
        LocaleContextHelper.resolveDisplayLocale(configuration.locales)
    }
    val days = remember(today) { (-2L..11L).map { offset -> today.plusDays(offset) } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = CaseDiarySpacing.xs)
            .testTag("cause_list_calendar_strip"),
    ) {
        Text(
            text = stringResource(R.string.calendar_strip_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                horizontal = CaseDiarySpacing.screenHorizontal,
                vertical = CaseDiarySpacing.xs,
            ),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = CaseDiarySpacing.screenHorizontal),
            horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
        ) {
            items(days, key = { it.toEpochDay() }) { date ->
                val count = activeCountByDate[date] ?: 0
                val isSelected = selectedDate?.isEqual(date) == true
                val isToday = date.isEqual(today)
                val bgColor by animateColorAsState(
                    targetValue = when {
                        isSelected -> extended.solidButtonContainer
                        isToday -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surface
                    },
                    animationSpec = CaseDiaryMotion.shortTween(),
                    label = "calDayBg",
                )
                val fgColor by animateColorAsState(
                    targetValue = when {
                        isSelected -> extended.solidButtonContent
                        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    animationSpec = CaseDiaryMotion.shortTween(),
                    label = "calDayFg",
                )
                val borderColor = if (isSelected) extended.solidButtonContainer else extended.fieldBorder
                val dateFormatted = displayDate(date)
                val dayDesc = if (count > 0) {
                    pluralStringResource(R.plurals.a11y_select_date_with_count, count, dateFormatted, count)
                } else {
                    stringResource(R.string.a11y_select_date_empty, dateFormatted)
                }
                val dayShort = date.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, locale)

                Surface(
                    color = bgColor,
                    shape = CaseDiaryControlShape,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .sizeIn(minWidth = 52.dp, minHeight = CaseDiarySpacing.minTouchTarget)
                        .clip(CaseDiaryControlShape)
                        .clickable(role = Role.Tab) { onSelectDate(date) }
                        .semantics {
                            contentDescription = dayDesc
                            selected = isSelected
                        },
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = CaseDiarySpacing.sm,
                            vertical = CaseDiarySpacing.xs,
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = dayShort,
                            style = MaterialTheme.typography.labelSmall,
                            color = fgColor,
                        )
                        Text(
                            text = date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            color = fgColor,
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        count == 0 -> Color.Transparent
                                        isSelected -> extended.solidButtonContent
                                        date.isBefore(today) -> extended.overdueContent
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeFilterChipsRow(
    summary: HomeDiarySummary,
    activeMode: HomeFilterMode,
    selectedCourt: String?,
    selectedSector: PracticeSector?,
    selectedDate: LocalDate?,
    onSelectMode: (HomeFilterMode) -> Unit,
    onSelectCourt: (String?) -> Unit,
    onSelectSector: (PracticeSector?) -> Unit,
    onClearDateFilter: () -> Unit,
    horizontalPadding: androidx.compose.ui.unit.Dp = CaseDiarySpacing.screenHorizontal,
) {
    val extended = MaterialTheme.caseDiaryColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
    ) {
        CaseDiaryFilterChip(
            label = stringResource(R.string.filter_all),
            selected = activeMode == HomeFilterMode.ALL &&
                selectedCourt == null &&
                selectedSector == null &&
                selectedDate == null,
            onClick = {
                onSelectMode(HomeFilterMode.ALL)
                onSelectCourt(null)
                onSelectSector(null)
                onClearDateFilter()
            },
            modifier = Modifier.testTag("filter_chip_all"),
        )
        if (summary.overdueCount > 0 || activeMode == HomeFilterMode.OVERDUE) {
            CaseDiaryFilterChip(
                label = stringResource(R.string.briefing_overdue),
                count = summary.overdueCount,
                selected = activeMode == HomeFilterMode.OVERDUE,
                onClick = { onSelectMode(HomeFilterMode.OVERDUE) },
                selectedContainerColor = extended.overdueContainer,
                selectedContentColor = extended.overdueContent,
                selectedBorderColor = extended.overdueBorder,
                modifier = Modifier.testTag("metric_overdue"),
            )
        }
        if (summary.urgentCount > 0 || activeMode == HomeFilterMode.URGENT) {
            CaseDiaryFilterChip(
                label = stringResource(R.string.filter_urgent),
                count = summary.urgentCount,
                selected = activeMode == HomeFilterMode.URGENT,
                onClick = { onSelectMode(HomeFilterMode.URGENT) },
                selectedContainerColor = extended.overdueContainer,
                selectedContentColor = extended.overdueContent,
                selectedBorderColor = extended.overdueBorder,
                modifier = Modifier.testTag("filter_chip_urgent"),
            )
        }
        CaseDiaryFilterChip(
            label = stringResource(R.string.filter_due_today),
            count = summary.todayCount,
            selected = activeMode == HomeFilterMode.TODAY,
            onClick = { onSelectMode(HomeFilterMode.TODAY) },
            selectedContainerColor = extended.warningContainer,
            selectedContentColor = extended.warningContent,
            selectedBorderColor = extended.warningBorder,
            modifier = Modifier.testTag("filter_chip_today"),
        )
        if (summary.tomorrowCount > 0 || activeMode == HomeFilterMode.TOMORROW) {
            CaseDiaryFilterChip(
                label = stringResource(R.string.briefing_next_day),
                count = summary.tomorrowCount,
                selected = activeMode == HomeFilterMode.TOMORROW,
                onClick = { onSelectMode(HomeFilterMode.TOMORROW) },
                selectedContainerColor = extended.stageContainer,
                selectedContentColor = extended.stageContent,
                selectedBorderColor = extended.stageBorder,
                modifier = Modifier.testTag("metric_tomorrow"),
            )
        }
        CaseDiaryFilterChip(
            label = stringResource(R.string.filter_disposed),
            selected = activeMode == HomeFilterMode.CLOSED,
            onClick = { onSelectMode(HomeFilterMode.CLOSED) },
            selectedContainerColor = extended.safeContainer,
            selectedContentColor = extended.safeContent,
            selectedBorderColor = extended.safeBorder,
            modifier = Modifier.testTag("filter_chip_closed"),
        )
        summary.activeSectors.forEach { sector ->
            CaseDiaryFilterChip(
                label = stringResource(sector.shortTitleRes),
                selected = selectedSector == sector,
                onClick = { onSelectSector(sector) },
                modifier = Modifier.testTag("filter_chip_sector_${sector.storageKey}"),
            )
        }
        summary.courts.forEach { court ->
            CaseDiaryFilterChip(
                label = court,
                selected = selectedCourt?.equals(court, ignoreCase = true) == true,
                onClick = { onSelectCourt(court) },
            )
        }
    }
}

private fun LazyListScope.caseSection(
    title: String,
    countDescription: String,
    group: CaseScheduleGroup,
    cases: List<LegalCase>,
    taskProgressByCase: Map<Long, TaskProgress>,
    headerTag: String,
    titleColor: Color,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    badgeBorderColor: Color,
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
                .padding(top = CaseDiarySpacing.sm)
                .animateItem()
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
            isOverdue = group == CaseScheduleGroup.OVERDUE,
            taskProgress = taskProgressByCase[legalCase.id],
            badgeContainerColor = badgeContainerColor,
            badgeContentColor = badgeContentColor,
            badgeBorderColor = badgeBorderColor,
            onClick = { onCaseClick(legalCase.id) },
            modifier = Modifier.animateItem(),
        )
    }
}

@Composable
private fun EmptyHomeState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier = modifier.padding(CaseDiarySpacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = CaseDiaryControlShape,
            border = caseDiarySubtleCardBorder(),
            shadowElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = CaseDiarySpacing.xl,
                    vertical = CaseDiarySpacing.xl,
                ),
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
                if (action != null) {
                    Spacer(modifier = Modifier.height(CaseDiarySpacing.lg))
                    action()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeCaseCard(
    legalCase: LegalCase,
    isOverdue: Boolean,
    taskProgress: TaskProgress?,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    badgeBorderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = MaterialTheme.caseDiaryColors
    val interactionSource = remember { MutableInteractionSource() }
    val formattedDate = displayDate(legalCase.nextDate)
    val hasClient = legalCase.clientName.isNotBlank()
    val hasCaseNumber = legalCase.caseNumber.isNotBlank()
    val courtDisplay = if (legalCase.courtRoom.isNotBlank()) {
        "${legalCase.court} (${legalCase.courtRoom})"
    } else {
        legalCase.court
    }
    val courtClientLine = if (hasClient) {
        "$courtDisplay • ${legalCase.clientName}"
    } else {
        courtDisplay
    }
    val courtClientDesc = if (hasClient) {
        stringResource(R.string.a11y_court_and_client, courtDisplay, legalCase.clientName)
    } else {
        stringResource(R.string.a11y_court_only, courtDisplay)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .tactilePressScale(interactionSource)
            .shadow(
                elevation = 3.dp,
                shape = CaseDiaryControlShape,
                ambientColor = extended.rowShadowColor,
                spotColor = extended.rowShadowColor,
            )
            .heightIn(min = CaseDiarySpacing.caseCardMinHeight)
            .clip(CaseDiaryControlShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClickLabel = stringResource(R.string.a11y_open_case_details),
                onClick = onClick,
            )
            .testTag("case_card_${legalCase.id}"),
        shape = CaseDiaryControlShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        border = caseDiarySubtleCardBorder(),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = CaseDiarySpacing.screenHorizontal,
                vertical = CaseDiarySpacing.lg,
            ),
            verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isOverdue) {
                        CaseDiaryStatusBadge(
                            text = stringResource(R.string.label_overdue),
                            containerColor = extended.overdueContainer,
                            contentColor = extended.overdueContent,
                            borderColor = extended.overdueBorder,
                            modifier = Modifier.testTag("overdue_badge_${legalCase.id}"),
                        )
                    }
                    if (legalCase.isUrgent && !legalCase.isClosed) {
                        CaseDiaryStatusBadge(
                            text = stringResource(R.string.label_urgent),
                            containerColor = extended.overdueContainer,
                            contentColor = extended.overdueContent,
                            borderColor = extended.overdueBorder,
                            modifier = Modifier.testTag("urgent_badge_${legalCase.id}"),
                        )
                    }
                    if (legalCase.stage.isNotBlank()) {
                        val stageDesc = stringResource(R.string.a11y_card_stage, legalCase.stage)
                        CaseDiaryStatusBadge(
                            text = legalCase.stage,
                            containerColor = extended.stageContainer,
                            contentColor = extended.stageContent,
                            borderColor = extended.stageBorder,
                            textModifier = Modifier.semantics { contentDescription = stageDesc },
                        )
                    }
                    val practiceTagLabel = when {
                        legalCase.practiceArea != null -> stringResource(legalCase.practiceArea.shortTitleRes)
                        legalCase.resolvedSector != null -> stringResource(legalCase.resolvedSector!!.shortTitleRes)
                        else -> null
                    }
                    if (practiceTagLabel != null) {
                        CaseDiaryStatusBadge(
                            text = practiceTagLabel,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            borderColor = extended.cardBorder,
                            modifier = Modifier.testTag("practice_badge_${legalCase.id}"),
                        )
                    }
                    if (hasCaseNumber) {
                        Text(
                            text = legalCase.caseNumber,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = CaseDiarySpacing.xs),
                        )
                    }
                }

                val dateContentDesc = if (legalCase.isClosed) {
                    stringResource(R.string.a11y_last_hearing_date, formattedDate)
                } else {
                    stringResource(R.string.a11y_next_hearing_date, formattedDate)
                }
                CaseDiaryStatusBadge(
                    text = formattedDate,
                    containerColor = badgeContainerColor,
                    contentColor = badgeContentColor,
                    borderColor = badgeBorderColor,
                    textModifier = Modifier.semantics {
                        contentDescription = dateContentDesc
                    },
                )
            }

            Text(
                text = legalCase.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = courtClientLine,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics {
                    contentDescription = courtClientDesc
                },
            )

            val hasCnr = !legalCase.cnr.isNullOrBlank()
            val hasTasks = taskProgress != null && taskProgress.totalCount > 0
            if (hasCnr || hasTasks) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (hasCnr) {
                        Text(
                            text = stringResource(R.string.cnr_label_value, legalCase.cnr!!),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (hasTasks) {
                        val badgeLabel = if (taskProgress!!.allDone) {
                            stringResource(R.string.task_progress_ready)
                        } else {
                            stringResource(
                                R.string.task_progress_pill,
                                taskProgress.completedCount,
                                taskProgress.totalCount,
                            )
                        }
                        CaseDiaryStatusBadge(
                            text = badgeLabel,
                            containerColor = if (taskProgress.allDone) extended.safeContainer else extended.warningContainer,
                            contentColor = if (taskProgress.allDone) extended.safeContent else extended.warningContent,
                            borderColor = if (taskProgress.allDone) extended.safeBorder else extended.warningBorder,
                        )
                    }
                }
            }
        }
    }
}
