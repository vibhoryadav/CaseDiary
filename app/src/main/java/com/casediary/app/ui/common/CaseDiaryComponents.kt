package com.casediary.app.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.casediary.app.R
import com.casediary.app.ui.theme.CaseDiaryControlShape
import com.casediary.app.ui.theme.CaseDiaryMotion
import com.casediary.app.ui.theme.CaseDiarySpacing
import com.casediary.app.ui.theme.caseDiaryColors
import com.casediary.app.ui.theme.tactilePressScale
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseDiarySubscreenTopBar(
    title: String,
    backContentDescription: String,
    onNavigateBack: () -> Unit,
) {
    val extended = MaterialTheme.caseDiaryColors
    Column(modifier = Modifier.fillMaxWidth()) {
        TopAppBar(
            title = {
                Text(
                    text = title,
                    color = extended.headerContent,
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
                        contentDescription = backContentDescription,
                        tint = extended.headerContent,
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = extended.headerContainer,
                titleContentColor = extended.headerContent,
            ),
        )
        HorizontalDivider(
            thickness = 2.dp,
            color = extended.headerAccentRule,
        )
    }
}

@Composable
fun CaseDiaryStatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    textModifier: Modifier = Modifier,
) {
    Surface(
        color = containerColor,
        shape = CaseDiaryControlShape,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            modifier = textModifier.padding(
                horizontal = CaseDiarySpacing.sm,
                vertical = CaseDiarySpacing.xs,
            ),
        )
    }
}

@Composable
fun CaseDiaryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primary,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    selectedBorderColor: Color = selectedContainerColor,
) {
    val extended = MaterialTheme.caseDiaryColors
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) selectedContainerColor else extended.fieldContainer,
        animationSpec = CaseDiaryMotion.shortTween(),
        label = "filterChipBg",
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurface,
        animationSpec = CaseDiaryMotion.shortTween(),
        label = "filterChipFg",
    )
    val strokeColor by animateColorAsState(
        targetValue = if (selected) selectedBorderColor else extended.fieldBorder,
        animationSpec = CaseDiaryMotion.shortTween(),
        label = "filterChipBorder",
    )
    val displayText = if (count != null) "$label ($count)" else label

    Surface(
        color = bgColor,
        shape = CaseDiaryControlShape,
        border = BorderStroke(1.dp, strokeColor),
        modifier = modifier
            .tactilePressScale(interactionSource, pressedScale = 0.96f)
            .heightIn(min = CaseDiarySpacing.minTouchTarget)
            .clip(CaseDiaryControlShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics {
                this.selected = selected
            },
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = CaseDiarySpacing.md,
                vertical = CaseDiarySpacing.sm,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = displayText,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor,
            )
        }
    }
}

@Composable
fun CaseDiaryActionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = MaterialTheme.caseDiaryColors
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        color = extended.fieldContainer,
        shape = CaseDiaryControlShape,
        border = BorderStroke(1.dp, extended.fieldBorder),
        modifier = modifier
            .tactilePressScale(interactionSource, pressedScale = 0.96f)
            .heightIn(min = CaseDiarySpacing.minTouchTarget)
            .clip(CaseDiaryControlShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = CaseDiarySpacing.md,
                vertical = CaseDiarySpacing.sm,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StageChipSelectorRow(
    selectedStage: String,
    onSelectStage: (String) -> Unit,
    modifier: Modifier = Modifier,
    stageLabels: List<String> = listOf(
        stringResource(R.string.stage_chip_admission),
        stringResource(R.string.stage_chip_notice),
        stringResource(R.string.stage_chip_evidence),
        stringResource(R.string.stage_chip_cross_exam),
        stringResource(R.string.stage_chip_arguments),
        stringResource(R.string.stage_chip_orders),
        stringResource(R.string.stage_chip_final),
    ),
) {
    val extended = MaterialTheme.caseDiaryColors

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
    ) {
        stageLabels.forEach { stageName ->
            val isSelected = selectedStage.equals(stageName, ignoreCase = true)
            CaseDiaryFilterChip(
                label = stageName,
                selected = isSelected,
                onClick = {
                    onSelectStage(if (isSelected) "" else stageName)
                },
                selectedContainerColor = extended.stageContainer,
                selectedContentColor = extended.stageContent,
                selectedBorderColor = extended.stageBorder,
            )
        }
    }
}

@Composable
fun CaseDiaryTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    errorText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val extended = MaterialTheme.caseDiaryColors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (errorText != null) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = extended.placeholderText,
                )
            },
            isError = errorText != null,
            supportingText = errorText?.let { msg ->
                { Text(text = msg) }
            },
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = CaseDiaryControlShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = extended.fieldContainer,
                unfocusedContainerColor = extended.fieldContainer,
                errorContainerColor = extended.fieldContainer,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = extended.fieldBorder,
                errorBorderColor = MaterialTheme.colorScheme.error,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = fieldModifier.fillMaxWidth(),
        )
    }
}

@Composable
fun CaseDiaryDateField(
    label: String,
    date: LocalDate,
    accessibilityClickLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
) {
    val extended = MaterialTheme.caseDiaryColors
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            color = extended.fieldContainer,
            shape = CaseDiaryControlShape,
            border = BorderStroke(1.dp, extended.fieldBorder),
            modifier = fieldModifier
                .fillMaxWidth()
                .tactilePressScale(interactionSource)
                .heightIn(min = CaseDiarySpacing.dateCardMinHeight)
                .clip(CaseDiaryControlShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onClick,
                )
                .semantics {
                    onClick(label = accessibilityClickLabel, action = null)
                },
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
                Text(
                    text = displayDate(date),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun CaseDiaryPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val extended = MaterialTheme.caseDiaryColors
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = CaseDiaryControlShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = extended.solidButtonContainer,
            contentColor = extended.solidButtonContent,
        ),
        contentPadding = PaddingValues(
            horizontal = CaseDiarySpacing.lg,
            vertical = CaseDiarySpacing.md,
        ),
        modifier = modifier
            .tactilePressScale(interactionSource)
            .heightIn(min = CaseDiarySpacing.minTouchTarget),
        content = content,
    )
}

@Composable
fun CaseDiaryOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isDestructive: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val extended = MaterialTheme.caseDiaryColors
    val interactionSource = remember { MutableInteractionSource() }
    val tintColor = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderColor = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        extended.fieldBorder
    }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = CaseDiaryControlShape,
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = tintColor,
        ),
        contentPadding = PaddingValues(
            horizontal = CaseDiarySpacing.lg,
            vertical = CaseDiarySpacing.md,
        ),
        modifier = modifier
            .tactilePressScale(interactionSource)
            .heightIn(min = CaseDiarySpacing.minTouchTarget),
        content = content,
    )
}
