package com.casediary.app.ui.cases

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.casediary.app.domain.model.HearingRecord
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.util.DateFormatters
import com.casediary.app.util.InputLimits
import com.casediary.app.util.InputSanitizer
import com.casediary.app.util.WhatsAppHelper
import com.casediary.app.util.WhatsAppLaunchResult
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseDetailScreen(
    viewModel: CaseDetailViewModel,
    onNavigateBack: () -> Unit,
    onRecordHearingClick: (Long) -> Unit,
    onEditCaseClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    externalFeedbackMessage: String? = null,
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

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            onNavigateBack()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { message ->
            if (message == "Case marked closed.") {
                closingNote = ""
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(externalFeedbackMessage) {
        if (!externalFeedbackMessage.isNullOrBlank()) {
            onExternalFeedbackShown()
            snackbarScope.launch {
                snackbarHostState.showSnackbar(externalFeedbackMessage)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = "Case details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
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
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = uiState.errorMessage ?: "Case not found",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (uiState.errorMessage != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(text = "Go back")
                        }
                    }
                }

                else -> {
                    val caseItem = uiState.caseItem!!
                    CaseDetailContent(
                        caseItem = caseItem,
                        hearings = uiState.hearings,
                        errorMessage = uiState.errorMessage,
                        isBusy = uiState.isBusy,
                        onDismissError = viewModel::clearError,
                        onRecordHearingClick = { onRecordHearingClick(caseItem.id) },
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
                                            "Client phone number is missing or invalid. Update it in Edit.",
                                        )
                                    }
                                }
                            }
                        },
                        onMarkClosedClick = { showCloseDialog = true },
                        onReopenClick = { showReopenDialog = true },
                        onEditClick = { onEditCaseClick(caseItem.id) },
                        onDeleteClick = { showDeleteDialog = true },
                    )
                }
            }
        }
    }

    if (showDeleteDialog && uiState.caseItem != null && !uiState.isDeleted) {
        val caseItem = uiState.caseItem!!
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = "Delete case?") },
            text = {
                Text(
                    text = "This will permanently remove \"${caseItem.title}\" (${caseItem.caseNumber}) and its hearing history from this device.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteCase()
                    },
                    modifier = Modifier.testTag("confirm_delete_button"),
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    modifier = Modifier.testTag("cancel_delete_button"),
                ) {
                    Text(text = "Cancel")
                }
            },
        )
    }

    if (showCloseDialog && uiState.caseItem != null && !uiState.isDeleted) {
        val caseItem = uiState.caseItem!!
        AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            title = { Text(text = "Mark case as closed?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "\"${caseItem.title}\" will move to Closed while keeping its hearing history.",
                    )
                    OutlinedTextField(
                        value = closingNote,
                        onValueChange = {
                            closingNote = InputSanitizer.filterTypingMultiline(it, InputLimits.CLOSING_NOTE_MAX)
                        },
                        label = { Text(text = "Final note (optional)") },
                        placeholder = { Text(text = "e.g. Disposed / Decree passed") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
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
                    modifier = Modifier.testTag("confirm_close_case_button"),
                ) {
                    Text(text = "Close case")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCloseDialog = false }) {
                    Text(text = "Cancel")
                }
            },
        )
    }

    if (showReopenDialog && uiState.caseItem != null && !uiState.isDeleted) {
        AlertDialog(
            onDismissRequest = { showReopenDialog = false },
            title = { Text(text = "Reopen case?") },
            text = {
                Text(text = "This will move the case back to active hearings with tomorrow's date, which you can edit anytime.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReopenDialog = false
                        viewModel.reopenCase()
                    },
                    modifier = Modifier.testTag("confirm_reopen_case_button"),
                ) {
                    Text(text = "Reopen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReopenDialog = false }) {
                    Text(text = "Cancel")
                }
            },
        )
    }

    if (missingWhatsAppDraft != null) {
        val draft = missingWhatsAppDraft.orEmpty()
        AlertDialog(
            onDismissRequest = { missingWhatsAppDraft = null },
            title = { Text(text = "WhatsApp not installed") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "WhatsApp was not found on this device. You can copy the draft message and send it from another app.",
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
                                .padding(12.dp)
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
                            ClipData.newPlainText("CaseDiary draft", draft),
                        )
                        missingWhatsAppDraft = null
                        snackbarScope.launch {
                            snackbarHostState.showSnackbar("Draft copied to clipboard.")
                        }
                    },
                    modifier = Modifier.testTag("copy_whatsapp_draft_button"),
                ) {
                    Text(text = "Copy draft")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { missingWhatsAppDraft = null },
                    modifier = Modifier.testTag("dismiss_whatsapp_missing_button"),
                ) {
                    Text(text = "Close")
                }
            },
        )
    }
}

@Composable
private fun CaseDetailContent(
    caseItem: LegalCase,
    hearings: List<HearingRecord>,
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
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "case_summary") {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = caseItem.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (caseItem.isClosed) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.testTag("closed_status_badge"),
                            ) {
                                Text(
                                    text = "Closed",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    DetailRow(
                        label = if (caseItem.isClosed) "Last hearing date" else "Next hearing date",
                        value = DateFormatters.formatDisplayDate(caseItem.nextDate),
                    )
                    HorizontalDivider()
                    DetailRow(label = "Case number", value = caseItem.caseNumber)
                    if (!caseItem.cnr.isNullOrBlank()) {
                        DetailRow(label = "CNR number", value = caseItem.cnr)
                    }
                    DetailRow(label = "Court", value = caseItem.court)
                    DetailRow(label = "Client name", value = caseItem.clientName)
                    if (!caseItem.phone.isNullOrBlank()) {
                        DetailRow(label = "Client phone", value = caseItem.phone)
                    }
                    if (caseItem.notes.isNotBlank()) {
                        HorizontalDivider()
                        DetailRow(label = "Notes", value = caseItem.notes)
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
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onDismissError) {
                            Text(text = "Dismiss")
                        }
                    }
                }
            }
        }

        item(key = "case_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!caseItem.isClosed) {
                    Button(
                        onClick = onRecordHearingClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("record_hearing_button"),
                    ) {
                        Text(text = "Record hearing")
                    }

                    OutlinedButton(
                        onClick = onMessageClientClick,
                        enabled = !isBusy && !caseItem.phone.isNullOrBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("message_client_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Message client")
                    }

                    if (caseItem.phone.isNullOrBlank()) {
                        Text(
                            text = "Add a client phone number in Edit to prepare a WhatsApp draft.",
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
                            .heightIn(min = 48.dp)
                            .testTag("mark_closed_button"),
                    ) {
                        Text(text = "Mark as closed")
                    }
                } else {
                    OutlinedButton(
                        onClick = onReopenClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("reopen_case_button"),
                    ) {
                        Text(text = "Reopen case")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onEditClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("edit_case_button"),
                    ) {
                        Text(text = "Edit")
                    }

                    Button(
                        onClick = onDeleteClick,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("delete_case_button"),
                    ) {
                        Text(text = "Delete")
                    }
                }
            }
        }

        item(key = "history_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hearing_history_section"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HorizontalDivider()
                Text(
                    text = "Hearing history",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                if (hearings.isEmpty()) {
                    Text(
                        text = "No past hearings recorded yet.",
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

@Composable
private fun HearingHistoryCard(hearing: HearingRecord) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hearing_history_item_${hearing.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = DateFormatters.formatDisplayDate(hearing.hearingDate),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = hearing.nextDate?.let { "Next: ${DateFormatters.formatDisplayDate(it)}" }
                        ?: "Closed",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = hearing.summary,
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
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
