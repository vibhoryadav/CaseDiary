package com.casediary.app.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.casediary.app.BuildConfig
import com.casediary.app.R
import com.casediary.app.domain.model.PracticeSector
import com.casediary.app.localization.AppLanguage
import com.casediary.app.ui.common.CaseDiaryFilterChip
import com.casediary.app.ui.common.CaseDiaryOutlinedButton
import com.casediary.app.ui.common.CaseDiarySubscreenTopBar
import com.casediary.app.ui.common.PracticeAreaPickerDialog
import com.casediary.app.ui.common.PracticeAreaSelectorField
import com.casediary.app.ui.common.dismissOnEscape
import com.casediary.app.ui.theme.AppDarkModePreference
import com.casediary.app.ui.theme.AppThemePalette
import com.casediary.app.ui.theme.CaseDiaryControlShape
import com.casediary.app.ui.theme.CaseDiaryMotion
import com.casediary.app.ui.theme.CaseDiarySpacing
import com.casediary.app.ui.theme.caseDiaryColors
import com.casediary.app.ui.theme.caseDiarySubtleCardBorder
import com.casediary.app.ui.theme.paletteSpecFor
import com.casediary.app.ui.theme.tactilePressScale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onRequestPermissionOverride: (((Boolean) -> Unit) -> Unit)? = null,
    onPrivacyPolicyClick: () -> Unit = {},
    onTermsOfUseClick: () -> Unit = {},
    onLicensesClick: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteAllDialog by rememberSaveable { mutableStateOf(false) }
    var showPracticePicker by rememberSaveable { mutableStateOf(false) }
    var cachedErrorRes by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(uiState.errorMessageRes) {
        if (uiState.errorMessageRes != null) {
            cachedErrorRes = uiState.errorMessageRes!!
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshReminderState()
    }

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { messageRes ->
            snackbarHostState.showSnackbar(context.getString(messageRes))
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CaseDiarySubscreenTopBar(
                title = stringResource(R.string.title_settings),
                backContentDescription = stringResource(R.string.action_back),
                onNavigateBack = onNavigateBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = CaseDiarySpacing.screenHorizontal,
                    vertical = CaseDiarySpacing.xl,
                ),
            verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.lg),
        ) {
            SettingsCard {
                Column(
                    modifier = Modifier
                        .padding(CaseDiarySpacing.lg)
                        .selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.heading_language),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.subtitle_choose_language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LanguageOptionRow(
                        label = stringResource(R.string.language_english),
                        selected = uiState.currentLanguage == AppLanguage.ENGLISH,
                        onSelect = { viewModel.onLanguageSelected(AppLanguage.ENGLISH) },
                        testTag = "language_option_english",
                    )
                    LanguageOptionRow(
                        label = stringResource(R.string.language_hindi),
                        selected = uiState.currentLanguage == AppLanguage.HINDI,
                        onSelect = { viewModel.onLanguageSelected(AppLanguage.HINDI) },
                        testTag = "language_option_hindi",
                    )
                }
            }

            SettingsCard {
                Column(
                    modifier = Modifier
                        .padding(CaseDiarySpacing.lg)
                        .animateContentSize(CaseDiaryMotion.shortTween()),
                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
                ) {
                    Text(
                        text = stringResource(R.string.heading_reminders),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    val switchLabel = stringResource(R.string.reminder_daily_title)
                    val toggleReminder: (Boolean) -> Unit = { checked ->
                        viewModel.onReminderToggleChanged(
                            checked = checked,
                            onNeedRuntimePermission = {
                                if (onRequestPermissionOverride != null) {
                                    onRequestPermissionOverride { granted ->
                                        viewModel.onNotificationPermissionResult(granted)
                                    }
                                } else {
                                    val shouldRequestRuntime =
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS,
                                            ) != PackageManager.PERMISSION_GRANTED
                                    if (shouldRequestRuntime) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.onNotificationsBlockedInSystemSettings()
                                    }
                                }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = CaseDiarySpacing.minTouchTarget)
                            .clip(CaseDiaryControlShape)
                            .toggleable(
                                value = uiState.isDailyReminderEnabled,
                                role = Role.Switch,
                                onValueChange = toggleReminder,
                            )
                            .padding(vertical = CaseDiarySpacing.xs)
                            .testTag("daily_reminder_switch"),
                        horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                        ) {
                            Text(
                                text = switchLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(
                                    when {
                                        uiState.isDailyReminderEnabled && uiState.notificationsBlockedInSystemSettings -> {
                                            R.string.reminder_subtitle_paused
                                        }
                                        uiState.isDailyReminderEnabled -> {
                                            R.string.reminder_subtitle_on
                                        }
                                        else -> {
                                            R.string.reminder_subtitle_off
                                        }
                                    },
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = uiState.isDailyReminderEnabled,
                            onCheckedChange = null,
                        )
                    }

                    if (uiState.permissionDeniedFeedback || uiState.notificationsBlockedInSystemSettings) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = CaseDiaryControlShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notification_permission_notice"),
                        ) {
                            Column(
                                modifier = Modifier.padding(CaseDiarySpacing.md),
                                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                            ) {
                                Text(
                                    text = stringResource(
                                        if (uiState.permissionDeniedFeedback) {
                                            R.string.notice_permission_refused
                                        } else {
                                            R.string.notice_notifications_blocked
                                        },
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                CaseDiaryOutlinedButton(
                                    onClick = { openAppNotificationSettings(context) },
                                    modifier = Modifier.testTag("open_notification_settings_button"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_open_notification_settings),
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SettingsCard {
                Column(
                    modifier = Modifier.padding(CaseDiarySpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
                ) {
                    Text(
                        text = stringResource(R.string.heading_appearance),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.subtitle_appearance),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Text(
                        text = stringResource(R.string.label_reading_mode),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                    ) {
                        CaseDiaryFilterChip(
                            label = stringResource(R.string.mode_system),
                            selected = uiState.darkModePreference == AppDarkModePreference.SYSTEM,
                            onClick = { viewModel.onDarkModeSelected(AppDarkModePreference.SYSTEM) },
                            modifier = Modifier.testTag("mode_option_system"),
                        )
                        CaseDiaryFilterChip(
                            label = stringResource(R.string.mode_light),
                            selected = uiState.darkModePreference == AppDarkModePreference.LIGHT,
                            onClick = { viewModel.onDarkModeSelected(AppDarkModePreference.LIGHT) },
                            modifier = Modifier.testTag("mode_option_light"),
                        )
                        CaseDiaryFilterChip(
                            label = stringResource(R.string.mode_dark),
                            selected = uiState.darkModePreference == AppDarkModePreference.DARK,
                            onClick = { viewModel.onDarkModeSelected(AppDarkModePreference.DARK) },
                            modifier = Modifier.testTag("mode_option_dark"),
                        )
                    }

                    Text(
                        text = stringResource(R.string.label_color_palette),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                    ) {
                        val isDarkUi = MaterialTheme.caseDiaryColors.isDark
                        AppThemePalette.entries.forEach { palette ->
                            val (titleRes, subtitleRes) = when (palette) {
                                AppThemePalette.HERITAGE_CHAMBERS ->
                                    R.string.palette_heritage_title to R.string.palette_heritage_subtitle
                                AppThemePalette.MODERN_CORPORATE ->
                                    R.string.palette_corporate_title to R.string.palette_corporate_subtitle
                                AppThemePalette.CLEAN_LEGAL_TECH ->
                                    R.string.palette_legaltech_title to R.string.palette_legaltech_subtitle
                                AppThemePalette.BRUTALIST_MONOCHROME ->
                                    R.string.palette_monochrome_title to R.string.palette_monochrome_subtitle
                            }
                            PaletteSwatchOptionCard(
                                palette = palette,
                                isDarkPreview = isDarkUi,
                                title = stringResource(titleRes),
                                subtitle = stringResource(subtitleRes),
                                selected = uiState.selectedPalette == palette,
                                onSelect = { viewModel.onThemePaletteSelected(palette) },
                                modifier = Modifier.testTag("palette_option_${palette.storageKey}"),
                            )
                        }
                    }
                }
            }

            SettingsCard {
                Column(
                    modifier = Modifier.padding(CaseDiarySpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
                ) {
                    Text(
                        text = stringResource(R.string.heading_practice_profile),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.subtitle_practice_profile),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                    ) {
                        CaseDiaryFilterChip(
                            label = stringResource(R.string.practice_general_short),
                            selected = uiState.practiceProfile.resolvedSector == null &&
                                uiState.practiceProfile.area == null,
                            onClick = { viewModel.onPracticeProfileSelected(null, null) },
                            modifier = Modifier.testTag("settings_sector_all"),
                        )
                        PracticeSector.entries.forEach { sector ->
                            CaseDiaryFilterChip(
                                label = stringResource(sector.shortTitleRes),
                                selected = uiState.practiceProfile.resolvedSector == sector &&
                                    uiState.practiceProfile.area == null,
                                onClick = { viewModel.onPracticeProfileSelected(sector, null) },
                                modifier = Modifier.testTag("settings_sector_${sector.storageKey}"),
                            )
                        }
                    }

                    PracticeAreaSelectorField(
                        label = stringResource(R.string.label_selected_practice_area),
                        sector = uiState.practiceProfile.resolvedSector,
                        area = uiState.practiceProfile.area,
                        onClick = { showPracticePicker = true },
                        fieldModifier = Modifier.testTag("settings_practice_picker_button"),
                    )
                }
            }

            SettingsCard {
                Column(
                    modifier = Modifier.padding(CaseDiarySpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.heading_data_privacy),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.privacy_offline_summary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(CaseDiarySpacing.xs))
                    CaseDiaryOutlinedButton(
                        onClick = { showDeleteAllDialog = true },
                        enabled = !uiState.isDeletingAll,
                        isDestructive = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_all_data_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_delete_all_data),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            SettingsCard {
                Column(
                    modifier = Modifier.padding(CaseDiarySpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                ) {
                    Text(
                        text = stringResource(R.string.heading_legal_and_about),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.settings_version_summary, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(CaseDiarySpacing.xs))
                    SettingsNavigationRow(
                        label = stringResource(R.string.title_privacy_policy),
                        subtitle = stringResource(R.string.subtitle_privacy_policy),
                        onClick = onPrivacyPolicyClick,
                        testTag = "privacy_policy_link",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavigationRow(
                        label = stringResource(R.string.title_terms_of_use),
                        subtitle = stringResource(R.string.subtitle_terms_of_use),
                        onClick = onTermsOfUseClick,
                        testTag = "terms_of_use_link",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavigationRow(
                        label = stringResource(R.string.row_open_source_licenses),
                        subtitle = stringResource(R.string.subtitle_open_source_licenses),
                        onClick = onLicensesClick,
                        testTag = "licenses_link",
                    )
                }
            }

            AnimatedVisibility(
                visible = uiState.errorMessageRes != null,
                enter = fadeIn(CaseDiaryMotion.shortTween()) +
                    expandVertically(CaseDiaryMotion.shortTween()),
                exit = fadeOut(CaseDiaryMotion.exitTween()) +
                    shrinkVertically(CaseDiaryMotion.exitTween()),
            ) {
                val activeErrorRes = uiState.errorMessageRes ?: cachedErrorRes
                if (activeErrorRes != 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = CaseDiaryControlShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = CaseDiarySpacing.md,
                                    vertical = CaseDiarySpacing.sm,
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(activeErrorRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = viewModel::clearError,
                                modifier = Modifier.heightIn(min = CaseDiarySpacing.minTouchTarget),
                            ) {
                                Text(text = stringResource(R.string.action_dismiss))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            modifier = Modifier.dismissOnEscape { showDeleteAllDialog = false },
            title = { Text(text = stringResource(R.string.dialog_delete_all_title)) },
            text = {
                Text(
                    text = stringResource(R.string.dialog_delete_all_message),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAllDialog = false
                        viewModel.deleteAllData()
                    },
                    modifier = Modifier
                        .heightIn(min = CaseDiarySpacing.minTouchTarget)
                        .testTag("confirm_delete_all_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_delete_all_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAllDialog = false },
                    modifier = Modifier
                        .heightIn(min = CaseDiarySpacing.minTouchTarget)
                        .testTag("cancel_delete_all_button"),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showPracticePicker) {
        PracticeAreaPickerDialog(
            selectedSector = uiState.practiceProfile.resolvedSector,
            selectedArea = uiState.practiceProfile.area,
            onSelectProfile = viewModel::onPracticeProfileSelected,
            onDismiss = { showPracticePicker = false },
        )
    }
}

@Composable
private fun PaletteSwatchOptionCard(
    palette: AppThemePalette,
    isDarkPreview: Boolean,
    title: String,
    subtitle: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = MaterialTheme.caseDiaryColors
    val spec = remember(palette, isDarkPreview) { paletteSpecFor(palette, isDarkPreview) }
    val interactionSource = remember { MutableInteractionSource() }
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else extended.fieldContainer,
        animationSpec = CaseDiaryMotion.shortTween(),
        label = "paletteOptionBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else extended.fieldBorder,
        animationSpec = CaseDiaryMotion.shortTween(),
        label = "paletteOptionBorder",
    )
    Surface(
        color = containerColor,
        shape = CaseDiaryControlShape,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .tactilePressScale(interactionSource)
            .heightIn(min = CaseDiarySpacing.minTouchTarget)
            .clip(CaseDiaryControlShape)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.RadioButton,
                onClick = onSelect,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = CaseDiarySpacing.md,
                    vertical = CaseDiarySpacing.md,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy((-6).dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(spec.swatchBackground)
                        .border(1.dp, extended.fieldBorder, CircleShape),
                )
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(spec.swatchPrimary)
                        .border(1.dp, extended.fieldContainer, CircleShape),
                )
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(spec.swatchAccent)
                        .border(1.dp, extended.fieldContainer, CircleShape),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    content: @Composable () -> Unit,
) {
    Surface(
        shape = CaseDiaryControlShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        border = caseDiarySubtleCardBorder(),
        modifier = Modifier.fillMaxWidth(),
        content = content,
    )
}

@Composable
private fun LanguageOptionRow(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = CaseDiarySpacing.minTouchTarget)
            .clip(CaseDiaryControlShape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onSelect,
            )
            .padding(
                horizontal = CaseDiarySpacing.xs,
                vertical = CaseDiarySpacing.xs,
            )
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SettingsNavigationRow(
    label: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = CaseDiarySpacing.minTouchTarget)
            .clip(CaseDiaryControlShape)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .padding(
                horizontal = CaseDiarySpacing.xs,
                vertical = CaseDiarySpacing.sm,
            )
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

private fun openAppNotificationSettings(context: Context) {
    val notificationIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val started = runCatching { context.startActivity(notificationIntent) }.isSuccess
    if (!started) {
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}
