package com.casediary.app.ui.cases

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.casediary.app.R
import com.casediary.app.data.db.CaseDao
import com.casediary.app.domain.model.CaseTask
import com.casediary.app.domain.model.HearingRecord
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.domain.model.PracticeCatalog
import com.casediary.app.domain.model.PracticeFormTextSpec
import com.casediary.app.localization.LocaleContextHelper
import com.casediary.app.ui.common.AdaptiveActionPair
import com.casediary.app.ui.common.CaseDiaryActionChip
import com.casediary.app.ui.common.CaseDiaryFilterChip
import com.casediary.app.ui.common.CaseDiaryOutlinedButton
import com.casediary.app.ui.common.CaseDiaryPrimaryButton
import com.casediary.app.ui.common.CaseDiaryStatusBadge
import com.casediary.app.ui.common.CaseDiarySubscreenTopBar
import com.casediary.app.ui.common.CaseDiaryTextField
import com.casediary.app.ui.common.buildShareStrings
import com.casediary.app.ui.common.dismissOnEscape
import com.casediary.app.ui.common.displayDate
import com.casediary.app.ui.common.moveFocusOnTab
import com.casediary.app.ui.theme.CaseDiaryControlShape
import com.casediary.app.ui.theme.CaseDiaryMotion
import com.casediary.app.ui.theme.CaseDiarySpacing
import com.casediary.app.ui.theme.caseDiaryColors
import com.casediary.app.ui.theme.caseDiarySubtleCardBorder
import com.casediary.app.util.CaseBriefShareHelper
import com.casediary.app.util.InputLimits
import com.casediary.app.util.InputSanitizer
import com.casediary.app.util.WhatsAppHelper
import com.casediary.app.util.WhatsAppLaunchResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CaseDetailScreen(
    viewModel: CaseDetailViewModel,
    onNavigateBack: () -> Unit,
    onRecordHearingClick: (Long) -> Unit,
    onEditCaseClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    @StringRes externalFeedbackMessageRes: Int? = null,
    onExternalFeedbackShown: () -> Unit = {},
    onMessageClient: ((LegalCase) -> WhatsAppLaunchResult)? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showCloseDialog by rememberSaveable { mutableStateOf(false) }
    var showReopenDialog by rememberSaveable { mutableStateOf(false) }
    var closingNote by rememberSaveable { mutableStateOf("") }
    var missingWhatsAppDraft by rememberSaveable { mutableStateOf<String?>(null) }
    var inlineSuccessRes by rememberSaveable { mutableStateOf<Int?>(null) }
    var inlineSuccessToken by rememberSaveable { mutableIntStateOf(0) }
    val detailListState = rememberLazyListState()

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            onNavigateBack()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { messageRes ->
            if (messageRes == R.string.feedback_case_closed) {
                closingNote = ""
            }
            snackbarHostState.showSnackbar(context.getString(messageRes))
        }
    }

    LaunchedEffect(externalFeedbackMessageRes) {
        if (externalFeedbackMessageRes != null) {
            onExternalFeedbackShown()
            if (externalFeedbackMessageRes == R.string.feedback_hearing_saved) {
                inlineSuccessRes = externalFeedbackMessageRes
                inlineSuccessToken += 1
            } else {
                snackbarScope.launch {
                    snackbarHostState.showSnackbar(context.getString(externalFeedbackMessageRes))
                }
            }
        }
    }

    LaunchedEffect(inlineSuccessRes, inlineSuccessToken) {
        if (inlineSuccessRes != null) {
            detailListState.scrollToItem(0)
            delay(CaseDiaryMotion.FEEDBACK_BANNER_DURATION_MS)
            inlineSuccessRes = null
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CaseDiarySubscreenTopBar(
                title = stringResource(R.string.title_case_details),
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
                uiState.isLoading || uiState.isDeleted -> {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                uiState.caseItem == null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(CaseDiarySpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(
                                uiState.errorMessageRes ?: R.string.error_case_not_found,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (uiState.errorMessageRes != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Spacer(modifier = Modifier.height(CaseDiarySpacing.md))
                        CaseDiaryOutlinedButton(onClick = onNavigateBack) {
                            Text(text = stringResource(R.string.action_go_back))
                        }
                    }
                }

                else -> {
                    val caseItem = uiState.caseItem!!
                    val effectiveArea = caseItem.practiceArea
                    val effectiveSector = effectiveArea?.sector ?: caseItem.resolvedSector
                    val textSpec = PracticeCatalog.formTextSpecFor(
                        sector = effectiveSector,
                        area = effectiveArea,
                    )
                    val checklistTemplateTitles = PracticeCatalog.checklistTemplateResIdsFor(
                        sector = effectiveSector,
                        area = effectiveArea,
                    ).map { stringResource(it) }
                    val checklistTemplateShortName = when {
                        effectiveArea != null -> stringResource(effectiveArea.shortTitleRes)
                        effectiveSector != null -> stringResource(effectiveSector.shortTitleRes)
                        else -> stringResource(R.string.practice_general_short)
                    }
                    val practiceShareLabel = when {
                        caseItem.practiceArea != null -> stringResource(caseItem.practiceArea.titleRes)
                        caseItem.resolvedSector != null -> stringResource(caseItem.resolvedSector!!.titleRes)
                        else -> null
                    }
                    CaseDetailContent(
                        caseItem = caseItem,
                        textSpec = textSpec,
                        checklistTemplateLabel = stringResource(
                            R.string.action_apply_checklist_template,
                            checklistTemplateShortName,
                        ),
                        hearings = uiState.hearings,
                        tasks = uiState.tasks,
                        newTaskDraft = uiState.newTaskDraft,
                        listState = detailListState,
                        inlineSuccessRes = inlineSuccessRes,
                        onDismissInlineSuccess = { inlineSuccessRes = null },
                        errorMessage = uiState.errorMessageRes?.let { stringResource(it) },
                        isBusy = uiState.isBusy,
                        onDismissError = viewModel::clearError,
                        onToggleUrgent = viewModel::toggleUrgent,
                        onShareBriefClick = {
                            val locale = LocaleContextHelper.resolveDisplayLocale(
                                configuration.locales,
                            )
                            val strings = buildShareStrings(
                                context = context,
                                sector = effectiveSector,
                                area = effectiveArea,
                            )
                            val briefText = CaseBriefShareHelper.formatCaseBrief(
                                legalCase = caseItem,
                                locale = locale,
                                strings = strings,
                                practiceDisplayLabel = practiceShareLabel,
                            )
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, briefText)
                            }
                            val chooser = Intent.createChooser(
                                intent,
                                context.getString(R.string.share_chooser_case_brief),
                            ).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(chooser) }
                        },
                        onCallClientClick = {
                            val phone = caseItem.phone
                            if (!phone.isNullOrBlank()) {
                                val dialIntent = Intent(Intent.ACTION_DIAL, "tel:$phone".toUri()).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                val launched = runCatching { context.startActivity(dialIntent) }.isSuccess
                                if (!launched) {
                                    snackbarScope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.error_phone_dial_unavailable),
                                        )
                                    }
                                }
                            }
                        },
                        onCopyReferenceClick = { value, labelRes ->
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            clipboard?.setPrimaryClip(ClipData.newPlainText(caseItem.title, value))
                            snackbarScope.launch {
                                snackbarHostState.showSnackbar(context.getString(labelRes))
                            }
                        },
                        onRecordHearingClick = {
                            inlineSuccessRes = null
                            onRecordHearingClick(caseItem.id)
                        },
                        onMessageClientClick = {
                            val result = onMessageClient?.invoke(caseItem)
                                ?: WhatsAppHelper.openWhatsAppDraft(context, caseItem)
                            when (result) {
                                WhatsAppLaunchResult.Launched -> Unit
                                is WhatsAppLaunchResult.WhatsAppNotInstalled -> {
                                    missingWhatsAppDraft = result.draftMessage
                                }
                                WhatsAppLaunchResult.InvalidPhoneNumber -> {
                                    snackbarScope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.error_client_phone_invalid),
                                        )
                                    }
                                }
                            }
                        },
                        onMarkClosedClick = {
                            inlineSuccessRes = null
                            showCloseDialog = true
                        },
                        onReopenClick = { showReopenDialog = true },
                        onEditClick = {
                            inlineSuccessRes = null
                            onEditCaseClick(caseItem.id)
                        },
                        onDeleteClick = {
                            inlineSuccessRes = null
                            showDeleteDialog = true
                        },
                        onTaskDraftChange = viewModel::onTaskDraftChange,
                        onAddTask = viewModel::addTask,
                        onApplyChecklistTemplate = {
                            viewModel.applyChecklistTemplate(checklistTemplateTitles)
                        },
                        onToggleTask = viewModel::toggleTaskCompleted,
                        onDeleteTask = viewModel::deleteTask,
                    )
                }
            }
        }
    }

    if (showDeleteDialog && uiState.caseItem != null && !uiState.isDeleted) {
        val caseItem = uiState.caseItem!!
        val deleteMessage = if (caseItem.caseNumber.isNotBlank()) {
            stringResource(R.string.dialog_delete_case_message, caseItem.title, caseItem.caseNumber)
        } else {
            stringResource(R.string.dialog_delete_case_message_no_number, caseItem.title)
        }
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            modifier = Modifier.dismissOnEscape { showDeleteDialog = false },
            title = { Text(text = stringResource(R.string.dialog_delete_case_title)) },
            text = {
                Text(
                    text = deleteMessage,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteCase()
                    },
                    modifier = Modifier
                        .heightIn(min = CaseDiarySpacing.minTouchTarget)
                        .testTag("confirm_delete_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    modifier = Modifier
                        .heightIn(min = CaseDiarySpacing.minTouchTarget)
                        .testTag("cancel_delete_button"),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showCloseDialog && uiState.caseItem != null && !uiState.isDeleted) {
        val caseItem = uiState.caseItem!!
        AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            modifier = Modifier.dismissOnEscape { showCloseDialog = false },
            title = { Text(text = stringResource(R.string.dialog_close_case_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
                ) {
                    Text(
                        text = stringResource(R.string.dialog_close_case_message, caseItem.title),
                    )
                    CaseDiaryTextField(
                        value = closingNote,
                        onValueChange = {
                            closingNote = InputSanitizer.filterTypingMultiline(it, InputLimits.CLOSING_NOTE_MAX)
                        },
                        label = stringResource(R.string.field_final_note_label),
                        placeholder = stringResource(R.string.field_final_note_placeholder),
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                        fieldModifier = Modifier
                            .moveFocusOnTab()
                            .testTag("field_closing_note"),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCloseDialog = false
                        viewModel.closeCase(closingNote)
                    },
                    modifier = Modifier
                        .heightIn(min = CaseDiarySpacing.minTouchTarget)
                        .testTag("confirm_close_case_button"),
                ) {
                    Text(text = stringResource(R.string.action_close_case))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCloseDialog = false },
                    modifier = Modifier.heightIn(min = CaseDiarySpacing.minTouchTarget),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showReopenDialog && uiState.caseItem != null && !uiState.isDeleted) {
        AlertDialog(
            onDismissRequest = { showReopenDialog = false },
            modifier = Modifier.dismissOnEscape { showReopenDialog = false },
            title = { Text(text = stringResource(R.string.dialog_reopen_case_title)) },
            text = {
                Text(
                    text = stringResource(R.string.dialog_reopen_case_message),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReopenDialog = false
                        viewModel.reopenCase()
                    },
                    modifier = Modifier
                        .heightIn(min = CaseDiarySpacing.minTouchTarget)
                        .testTag("confirm_reopen_case_button"),
                ) {
                    Text(text = stringResource(R.string.action_reopen))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showReopenDialog = false },
                    modifier = Modifier.heightIn(min = CaseDiarySpacing.minTouchTarget),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (missingWhatsAppDraft != null) {
        val draft = missingWhatsAppDraft.orEmpty()
        AlertDialog(
            onDismissRequest = { missingWhatsAppDraft = null },
            modifier = Modifier.dismissOnEscape { missingWhatsAppDraft = null },
            title = { Text(text = stringResource(R.string.dialog_whatsapp_missing_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
                ) {
                    Text(
                        text = stringResource(R.string.dialog_whatsapp_missing_message),
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = CaseDiaryControlShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = draft,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(CaseDiarySpacing.md)
                                .testTag("whatsapp_missing_draft_preview"),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        clipboard?.setPrimaryClip(
                            ClipData.newPlainText(
                                context.getString(R.string.clipboard_label_draft),
                                draft,
                            ),
                        )
                        missingWhatsAppDraft = null
                        snackbarScope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.feedback_draft_copied),
                            )
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = CaseDiarySpacing.minTouchTarget)
                        .testTag("copy_whatsapp_draft_button"),
                ) {
                    Text(text = stringResource(R.string.action_copy_draft))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { missingWhatsAppDraft = null },
                    modifier = Modifier
                        .heightIn(min = CaseDiarySpacing.minTouchTarget)
                        .testTag("dismiss_whatsapp_missing_button"),
                ) {
                    Text(text = stringResource(R.string.action_close))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CaseDetailContent(
    caseItem: LegalCase,
    textSpec: PracticeFormTextSpec,
    checklistTemplateLabel: String,
    hearings: List<HearingRecord>,
    tasks: List<CaseTask>,
    newTaskDraft: String,
    listState: LazyListState,
    @StringRes inlineSuccessRes: Int?,
    onDismissInlineSuccess: () -> Unit,
    errorMessage: String?,
    isBusy: Boolean,
    onDismissError: () -> Unit,
    onToggleUrgent: () -> Unit,
    onShareBriefClick: () -> Unit,
    onCallClientClick: () -> Unit,
    onCopyReferenceClick: (String, Int) -> Unit,
    onRecordHearingClick: () -> Unit,
    onMessageClientClick: () -> Unit,
    onMarkClosedClick: () -> Unit,
    onReopenClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onTaskDraftChange: (String) -> Unit,
    onAddTask: () -> Unit,
    onApplyChecklistTemplate: () -> Unit,
    onToggleTask: (CaseTask) -> Unit,
    onDeleteTask: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = MaterialTheme.caseDiaryColors

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .testTag("case_detail_list"),
        contentPadding = PaddingValues(
            horizontal = CaseDiarySpacing.screenHorizontal,
            vertical = CaseDiarySpacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.lg),
    ) {
        item(key = "case_summary") {
            Column(modifier = Modifier.fillMaxWidth()) {
                AnimatedVisibility(
                    visible = inlineSuccessRes != null,
                    enter = fadeIn(CaseDiaryMotion.shortTween()) +
                        expandVertically(CaseDiaryMotion.shortTween()),
                    exit = fadeOut(CaseDiaryMotion.exitTween()) +
                        shrinkVertically(CaseDiaryMotion.exitTween()),
                ) {
                    val messageRes = inlineSuccessRes ?: R.string.feedback_hearing_saved
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = extended.safeContainer,
                            shape = CaseDiaryControlShape,
                            border = BorderStroke(1.dp, extended.safeBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hearing_saved_feedback"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = CaseDiarySpacing.md,
                                        end = CaseDiarySpacing.xs,
                                        top = CaseDiarySpacing.xs,
                                        bottom = CaseDiarySpacing.xs,
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = extended.safeContent,
                                    modifier = Modifier.size(CaseDiarySpacing.iconSmall),
                                )
                                Text(
                                    text = stringResource(messageRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extended.safeContent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .semantics {
                                            liveRegion = LiveRegionMode.Polite
                                        },
                                )
                                IconButton(
                                    onClick = onDismissInlineSuccess,
                                    modifier = Modifier.sizeIn(
                                        minWidth = CaseDiarySpacing.minTouchTarget,
                                        minHeight = CaseDiarySpacing.minTouchTarget,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.action_dismiss),
                                        tint = extended.safeContent,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(CaseDiarySpacing.lg))
                    }
                }

                Surface(
                    shape = CaseDiaryControlShape,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    border = caseDiarySubtleCardBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 4.dp,
                            shape = CaseDiaryControlShape,
                            ambientColor = extended.rowShadowColor,
                            spotColor = extended.rowShadowColor,
                        ),
                ) {
                    Column(
                        modifier = Modifier
                            .padding(CaseDiarySpacing.screenHorizontal)
                            .animateContentSize(CaseDiaryMotion.shortTween()),
                        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
                    ) {
                        val hasTopBadges = (caseItem.isUrgent && !caseItem.isClosed) ||
                            caseItem.stage.isNotBlank() ||
                            caseItem.practiceArea != null ||
                            caseItem.resolvedSector != null
                        if (hasTopBadges) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                            ) {
                                if (caseItem.isUrgent && !caseItem.isClosed) {
                                    CaseDiaryStatusBadge(
                                        text = stringResource(R.string.label_urgent),
                                        containerColor = extended.overdueContainer,
                                        contentColor = extended.overdueContent,
                                        borderColor = extended.overdueBorder,
                                        modifier = Modifier.testTag("detail_urgent_badge"),
                                    )
                                }
                                if (caseItem.stage.isNotBlank()) {
                                    CaseDiaryStatusBadge(
                                        text = caseItem.stage,
                                        containerColor = extended.stageContainer,
                                        contentColor = extended.stageContent,
                                        borderColor = extended.stageBorder,
                                        modifier = Modifier.testTag("detail_stage_badge"),
                                    )
                                }
                                val practiceBadgeRes = caseItem.practiceArea?.titleRes
                                    ?: caseItem.resolvedSector?.titleRes
                                if (practiceBadgeRes != null) {
                                    CaseDiaryStatusBadge(
                                        text = stringResource(practiceBadgeRes),
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        borderColor = extended.cardBorder,
                                        modifier = Modifier.testTag("detail_practice_badge"),
                                    )
                                }
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = caseItem.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (caseItem.isClosed) {
                                CaseDiaryStatusBadge(
                                    text = stringResource(R.string.status_closed),
                                    containerColor = extended.safeContainer,
                                    contentColor = extended.safeContent,
                                    borderColor = extended.safeBorder,
                                    modifier = Modifier.testTag("closed_status_badge"),
                                )
                            }
                        }

                        DetailRow(
                            label = stringResource(
                                if (caseItem.isClosed) {
                                    textSpec.detailClosedDateLabelRes
                                } else {
                                    textSpec.detailActiveDateLabelRes
                                },
                            ),
                            value = displayDate(caseItem.nextDate),
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        if (caseItem.caseNumber.isNotBlank()) {
                            DetailRow(
                                label = stringResource(textSpec.detailNumberLabelRes),
                                value = caseItem.caseNumber,
                            )
                        }
                        if (!caseItem.cnr.isNullOrBlank()) {
                            DetailRow(
                                label = stringResource(textSpec.detailRefIdLabelRes),
                                value = caseItem.cnr,
                            )
                        }
                        DetailRow(label = stringResource(textSpec.detailForumLabelRes), value = caseItem.court)
                        if (caseItem.courtRoom.isNotBlank()) {
                            DetailRow(
                                label = stringResource(textSpec.detailRoomLabelRes),
                                value = caseItem.courtRoom,
                            )
                        }
                        if (caseItem.clientName.isNotBlank()) {
                            DetailRow(
                                label = stringResource(R.string.label_client_name),
                                value = caseItem.clientName,
                            )
                        }
                        if (caseItem.opposingCounsel.isNotBlank()) {
                            DetailRow(
                                label = stringResource(textSpec.detailOpposingLabelRes),
                                value = caseItem.opposingCounsel,
                            )
                        }
                        if (!caseItem.phone.isNullOrBlank()) {
                            DetailRow(
                                label = stringResource(R.string.label_client_phone),
                                value = caseItem.phone,
                            )
                        }
                        if (caseItem.notes.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            DetailRow(label = stringResource(R.string.label_notes), value = caseItem.notes)
                        }
                    }
                }
            }
        }

        if (errorMessage != null) {
            item(key = "error_banner") {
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
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onDismissError,
                            modifier = Modifier.heightIn(min = CaseDiarySpacing.minTouchTarget),
                        ) {
                            Text(text = stringResource(R.string.action_dismiss))
                        }
                    }
                }
            }
        }

        item(key = "case_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md)) {
                if (!caseItem.isClosed) {
                    CaseDiaryPrimaryButton(
                        onClick = onRecordHearingClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("record_hearing_button"),
                    ) {
                        Text(
                            text = stringResource(textSpec.recordActionRes),
                            textAlign = TextAlign.Center,
                        )
                    }

                    CaseDiaryOutlinedButton(
                        onClick = onMessageClientClick,
                        enabled = !isBusy && !caseItem.phone.isNullOrBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("message_client_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(CaseDiarySpacing.iconSmall),
                        )
                        Spacer(modifier = Modifier.width(CaseDiarySpacing.sm))
                        Text(
                            text = stringResource(R.string.action_message_client),
                            textAlign = TextAlign.Center,
                        )
                    }

                    if (caseItem.phone.isNullOrBlank()) {
                        Text(
                            text = stringResource(R.string.hint_add_phone_for_whatsapp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("message_client_no_phone_hint"),
                        )
                    }

                    CaseDiaryOutlinedButton(
                        onClick = onMarkClosedClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mark_closed_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_mark_closed),
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    CaseDiaryOutlinedButton(
                        onClick = onReopenClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reopen_case_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_reopen_case),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                AdaptiveActionPair(
                    secondaryButton = { btnModifier ->
                        CaseDiaryOutlinedButton(
                            onClick = onEditClick,
                            enabled = !isBusy,
                            modifier = btnModifier.testTag("edit_case_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_edit),
                                textAlign = TextAlign.Center,
                            )
                        }
                    },
                    primaryButton = { btnModifier ->
                        CaseDiaryOutlinedButton(
                            onClick = onDeleteClick,
                            enabled = !isBusy,
                            isDestructive = true,
                            modifier = btnModifier.testTag("delete_case_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_delete),
                                textAlign = TextAlign.Center,
                            )
                        }
                    },
                )
            }
        }

        item(key = "history_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hearing_history_section"),
                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = stringResource(textSpec.historyHeadingRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                if (hearings.isEmpty()) {
                    Text(
                        text = stringResource(R.string.empty_hearing_history),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        itemsIndexed(
            items = hearings,
            key = { _, hearing -> hearing.id },
            contentType = { _, _ -> "hearing_history_card" },
        ) { index, hearing ->
            HearingTimelineRow(
                hearing = hearing,
                isLast = index == hearings.lastIndex,
                modifier = Modifier.animateItem(),
            )
        }

        item(key = "quick_utilities") {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
            ) {
                if (!caseItem.isClosed) {
                    CaseDiaryFilterChip(
                        label = stringResource(
                            if (caseItem.isUrgent) R.string.action_unflag_urgent else R.string.action_flag_urgent,
                        ),
                        selected = caseItem.isUrgent,
                        onClick = onToggleUrgent,
                        selectedContainerColor = extended.overdueContainer,
                        selectedContentColor = extended.overdueContent,
                        selectedBorderColor = extended.overdueBorder,
                        modifier = Modifier.testTag("toggle_urgent_button"),
                    )
                }
                CaseDiaryActionChip(
                    label = stringResource(R.string.action_share_brief),
                    onClick = onShareBriefClick,
                    modifier = Modifier.testTag("share_brief_button"),
                )
                if (!caseItem.phone.isNullOrBlank()) {
                    CaseDiaryActionChip(
                        label = stringResource(R.string.action_call_client),
                        onClick = onCallClientClick,
                        modifier = Modifier.testTag("call_client_button"),
                    )
                }
                if (!caseItem.cnr.isNullOrBlank()) {
                    CaseDiaryActionChip(
                        label = stringResource(textSpec.copyRefIdActionRes),
                        onClick = { onCopyReferenceClick(caseItem.cnr, textSpec.copiedRefIdFeedbackRes) },
                        modifier = Modifier.testTag("copy_cnr_button"),
                    )
                }
                if (caseItem.caseNumber.isNotBlank()) {
                    CaseDiaryActionChip(
                        label = stringResource(R.string.action_copy_case_no),
                        onClick = { onCopyReferenceClick(caseItem.caseNumber, R.string.feedback_case_no_copied) },
                        modifier = Modifier.testTag("copy_case_no_button"),
                    )
                }
            }
        }

        item(key = "prep_checklist_card") {
            PreparationChecklistCard(
                tasks = tasks,
                newTaskDraft = newTaskDraft,
                templateButtonLabel = checklistTemplateLabel,
                onTaskDraftChange = onTaskDraftChange,
                onAddTask = onAddTask,
                onApplyTemplate = onApplyChecklistTemplate,
                onToggleTask = onToggleTask,
                onDeleteTask = onDeleteTask,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreparationChecklistCard(
    tasks: List<CaseTask>,
    newTaskDraft: String,
    templateButtonLabel: String,
    onTaskDraftChange: (String) -> Unit,
    onAddTask: () -> Unit,
    onApplyTemplate: () -> Unit,
    onToggleTask: (CaseTask) -> Unit,
    onDeleteTask: (Long) -> Unit,
) {
    val extended = MaterialTheme.caseDiaryColors
    val completedCount = tasks.count { it.isCompleted }
    val targetProgress = if (tasks.isEmpty()) 0f else completedCount.toFloat() / tasks.size.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = CaseDiaryMotion.shortTween(),
        label = "prepChecklistProgress",
    )

    Surface(
        shape = CaseDiaryControlShape,
        color = MaterialTheme.colorScheme.surface,
        border = caseDiarySubtleCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 2.dp,
                shape = CaseDiaryControlShape,
                ambientColor = extended.rowShadowColor,
                spotColor = extended.rowShadowColor,
            )
            .testTag("prep_checklist_section"),
    ) {
        Column(
            modifier = Modifier
                .padding(CaseDiarySpacing.lg)
                .animateContentSize(CaseDiaryMotion.shortTween()),
            verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.heading_prep_checklist),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                if (tasks.isNotEmpty()) {
                    val allDone = completedCount == tasks.size
                    CaseDiaryStatusBadge(
                        text = stringResource(R.string.subtitle_prep_progress, completedCount, tasks.size),
                        containerColor = if (allDone) extended.safeContainer else extended.warningContainer,
                        contentColor = if (allDone) extended.safeContent else extended.warningContent,
                        borderColor = if (allDone) extended.safeBorder else extended.warningBorder,
                    )
                }
            }

            if (tasks.isNotEmpty()) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = if (completedCount == tasks.size) extended.safeContent else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CaseDiaryControlShape),
                )
            } else {
                Text(
                    text = stringResource(R.string.empty_prep_checklist),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            CaseDiaryActionChip(
                label = templateButtonLabel,
                onClick = onApplyTemplate,
                modifier = Modifier.testTag("apply_template_checklist_button"),
            )

            tasks.forEach { task ->
                val rowBg by animateColorAsState(
                    targetValue = if (task.isCompleted) extended.safeContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    animationSpec = CaseDiaryMotion.shortTween(),
                    label = "taskRowBg",
                )
                val toggleDesc = stringResource(
                    if (task.isCompleted) R.string.a11y_toggle_task_pending else R.string.a11y_toggle_task_done,
                    task.title,
                )
                Surface(
                    color = rowBg,
                    shape = CaseDiaryControlShape,
                    border = BorderStroke(
                        1.dp,
                        if (task.isCompleted) extended.safeBorder else extended.cardBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_item_${task.id}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = CaseDiarySpacing.minTouchTarget),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = CaseDiarySpacing.minTouchTarget)
                                .clip(CaseDiaryControlShape)
                                .toggleable(
                                    value = task.isCompleted,
                                    role = Role.Checkbox,
                                    onValueChange = { onToggleTask(task) },
                                )
                                .semantics { contentDescription = toggleDesc }
                                .padding(
                                    horizontal = CaseDiarySpacing.sm,
                                    vertical = CaseDiarySpacing.xs,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                        ) {
                            Checkbox(
                                checked = task.isCompleted,
                                onCheckedChange = null,
                            )
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (task.isCompleted) {
                                        TextDecoration.LineThrough
                                    } else {
                                        TextDecoration.None
                                    },
                                ),
                                color = if (task.isCompleted) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                        IconButton(
                            onClick = { onDeleteTask(task.id) },
                            modifier = Modifier
                                .sizeIn(
                                    minWidth = CaseDiarySpacing.minTouchTarget,
                                    minHeight = CaseDiarySpacing.minTouchTarget,
                                )
                                .testTag("delete_task_${task.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = stringResource(R.string.a11y_delete_task, task.title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
            ) {
                CaseDiaryTextField(
                    value = newTaskDraft,
                    onValueChange = onTaskDraftChange,
                    label = stringResource(R.string.field_new_task_label),
                    placeholder = stringResource(R.string.field_new_task_placeholder),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onAddTask() }),
                    fieldModifier = Modifier.testTag("field_new_task"),
                )
                CaseDiaryOutlinedButton(
                    onClick = onAddTask,
                    enabled = newTaskDraft.trim().isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_task_button"),
                ) {
                    Text(text = stringResource(R.string.action_add_task))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HearingTimelineRow(
    hearing: HearingRecord,
    isLast: Boolean,
    modifier: Modifier = Modifier,
) {
    val extended = MaterialTheme.caseDiaryColors
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val isClosedEntry = hearing.nextDate == null
    val nodeColor = if (isClosedEntry) extended.safeContent else extended.stageContent
    val summaryText = if (isClosedEntry && hearing.summary == CaseDao.DEFAULT_CLOSED_SUMMARY) {
        stringResource(R.string.default_closed_hearing_summary)
    } else {
        hearing.summary
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val spineX = 6.dp.toPx()
                val dotRadius = 5.dp.toPx()
                val dotCenterY = 24.dp.toPx()
                if (!isLast) {
                    drawLine(
                        color = outlineColor,
                        start = Offset(spineX, dotCenterY + dotRadius + 4.dp.toPx()),
                        end = Offset(spineX, size.height),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
                drawCircle(
                    color = nodeColor,
                    radius = dotRadius,
                    center = Offset(spineX, dotCenterY),
                )
            }
            .padding(start = CaseDiarySpacing.xl)
            .testTag("hearing_history_item_${hearing.id}"),
    ) {
        Surface(
            shape = CaseDiaryControlShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            border = caseDiarySubtleCardBorder(),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 2.dp,
                    shape = CaseDiaryControlShape,
                    ambientColor = extended.rowShadowColor,
                    spotColor = extended.rowShadowColor,
                ),
        ) {
            Column(
                modifier = Modifier
                    .padding(CaseDiarySpacing.lg)
                    .semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = displayDate(hearing.hearingDate),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                    ) {
                        if (hearing.stage.isNotBlank()) {
                            CaseDiaryStatusBadge(
                                text = stringResource(R.string.hearing_stage_badge, hearing.stage),
                                containerColor = extended.stageContainer,
                                contentColor = extended.stageContent,
                                borderColor = extended.stageBorder,
                            )
                        }
                        CaseDiaryStatusBadge(
                            text = hearing.nextDate?.let {
                                stringResource(R.string.hearing_next_date_prefix, displayDate(it))
                            } ?: stringResource(R.string.status_closed),
                            containerColor = if (isClosedEntry) extended.safeContainer else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isClosedEntry) extended.safeContent else MaterialTheme.colorScheme.onSurfaceVariant,
                            borderColor = if (isClosedEntry) extended.safeBorder else extended.cardBorder,
                        )
                    }
                }
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
) {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
