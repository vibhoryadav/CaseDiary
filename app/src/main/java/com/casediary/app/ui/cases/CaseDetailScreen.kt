package com.casediary.app.ui.cases

import android.content.ClipData
import android.content.ClipboardManager
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.casediary.app.R
import com.casediary.app.data.db.CaseDao
import com.casediary.app.domain.model.HearingRecord
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.ui.common.AdaptiveActionPair
import com.casediary.app.ui.common.dismissOnEscape
import com.casediary.app.ui.common.displayDate
import com.casediary.app.ui.common.moveFocusOnTab
import com.casediary.app.ui.theme.CaseDiaryMotion
import com.casediary.app.ui.theme.CaseDiarySpacing
import com.casediary.app.util.InputLimits
import com.casediary.app.util.InputSanitizer
import com.casediary.app.util.WhatsAppHelper
import com.casediary.app.util.WhatsAppLaunchResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.title_case_details),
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
                uiState.isLoading || uiState.isDeleted -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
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
                        OutlinedButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.heightIn(min = CaseDiarySpacing.minTouchTarget),
                        ) {
                            Text(text = stringResource(R.string.action_go_back))
                        }
                    }
                }

                else -> {
                    val caseItem = uiState.caseItem!!
                    CaseDetailContent(
                        caseItem = caseItem,
                        hearings = uiState.hearings,
                        listState = detailListState,
                        inlineSuccessRes = inlineSuccessRes,
                        onDismissInlineSuccess = { inlineSuccessRes = null },
                        errorMessage = uiState.errorMessageRes?.let { stringResource(it) },
                        isBusy = uiState.isBusy,
                        onDismissError = viewModel::clearError,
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
                    )
                }
            }
        }
    }

    if (showDeleteDialog && uiState.caseItem != null && !uiState.isDeleted) {
        val caseItem = uiState.caseItem!!
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            modifier = Modifier.dismissOnEscape { showDeleteDialog = false },
            title = { Text(text = stringResource(R.string.dialog_delete_case_title)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.dialog_delete_case_message,
                        caseItem.title,
                        caseItem.caseNumber,
                    ),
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
                    OutlinedTextField(
                        value = closingNote,
                        onValueChange = {
                            closingNote = InputSanitizer.filterTypingMultiline(it, InputLimits.CLOSING_NOTE_MAX)
                        },
                        label = { Text(text = stringResource(R.string.field_final_note_label)) },
                        placeholder = { Text(text = stringResource(R.string.field_final_note_placeholder)) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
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
                        shape = MaterialTheme.shapes.small,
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
    hearings: List<HearingRecord>,
    listState: LazyListState,
    @StringRes inlineSuccessRes: Int?,
    onDismissInlineSuccess: () -> Unit,
    errorMessage: String?,
    isBusy: Boolean,
    onDismissError: () -> Unit,
    onRecordHearingClick: () -> Unit,
    onMessageClientClick: () -> Unit,
    onMarkClosedClick: () -> Unit,
    onReopenClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .testTag("case_detail_list"),
        contentPadding = PaddingValues(CaseDiarySpacing.lg),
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
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small,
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
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(CaseDiarySpacing.iconSmall),
                                )
                                Text(
                                    text = stringResource(messageRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(CaseDiarySpacing.lg))
                    }
                }

                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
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
                            text = caseItem.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (caseItem.isClosed) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.testTag("closed_status_badge"),
                            ) {
                                Text(
                                    text = stringResource(R.string.status_closed),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        horizontal = CaseDiarySpacing.sm,
                                        vertical = CaseDiarySpacing.xs,
                                    ),
                                )
                            }
                        }
                    }
                    DetailRow(
                        label = stringResource(
                            if (caseItem.isClosed) {
                                R.string.label_last_hearing_date
                            } else {
                                R.string.label_next_hearing_date
                            },
                        ),
                        value = displayDate(caseItem.nextDate),
                    )
                    HorizontalDivider()
                    DetailRow(label = stringResource(R.string.label_case_number), value = caseItem.caseNumber)
                    if (!caseItem.cnr.isNullOrBlank()) {
                        DetailRow(label = stringResource(R.string.label_cnr_number), value = caseItem.cnr)
                    }
                    DetailRow(label = stringResource(R.string.label_court), value = caseItem.court)
                    DetailRow(label = stringResource(R.string.label_client_name), value = caseItem.clientName)
                    if (!caseItem.phone.isNullOrBlank()) {
                        DetailRow(label = stringResource(R.string.label_client_phone), value = caseItem.phone)
                    }
                    if (caseItem.notes.isNotBlank()) {
                        HorizontalDivider()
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
                    shape = MaterialTheme.shapes.small,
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
                    Button(
                        onClick = onRecordHearingClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = CaseDiarySpacing.minTouchTarget)
                            .testTag("record_hearing_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_record_hearing),
                            textAlign = TextAlign.Center,
                        )
                    }

                    OutlinedButton(
                        onClick = onMessageClientClick,
                        enabled = !isBusy && !caseItem.phone.isNullOrBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = CaseDiarySpacing.minTouchTarget)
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

                    OutlinedButton(
                        onClick = onMarkClosedClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = CaseDiarySpacing.minTouchTarget)
                            .testTag("mark_closed_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_mark_closed),
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onReopenClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = CaseDiarySpacing.minTouchTarget)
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
                        OutlinedButton(
                            onClick = onEditClick,
                            enabled = !isBusy,
                            modifier = btnModifier
                                .heightIn(min = CaseDiarySpacing.minTouchTarget)
                                .testTag("edit_case_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_edit),
                                textAlign = TextAlign.Center,
                            )
                        }
                    },
                    primaryButton = { btnModifier ->
                        Button(
                            onClick = onDeleteClick,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                            modifier = btnModifier
                                .heightIn(min = CaseDiarySpacing.minTouchTarget)
                                .testTag("delete_case_button"),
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
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.heading_hearing_history),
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

        items(
            items = hearings,
            key = { it.id },
            contentType = { "hearing_history_card" },
        ) { hearing ->
            HearingHistoryCard(hearing = hearing)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HearingHistoryCard(hearing: HearingRecord) {
    val summaryText = if (hearing.nextDate == null && hearing.summary == CaseDao.DEFAULT_CLOSED_SUMMARY) {
        stringResource(R.string.default_closed_hearing_summary)
    } else {
        hearing.summary
    }
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hearing_history_item_${hearing.id}"),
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
                Text(
                    text = hearing.nextDate?.let {
                        stringResource(R.string.hearing_next_date_prefix, displayDate(it))
                    } ?: stringResource(R.string.status_closed),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = summaryText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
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
