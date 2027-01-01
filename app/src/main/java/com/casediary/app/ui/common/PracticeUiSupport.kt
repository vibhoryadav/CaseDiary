package com.casediary.app.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.casediary.app.R
import com.casediary.app.domain.model.PracticeArea
import com.casediary.app.domain.model.PracticeProfileSelection
import com.casediary.app.domain.model.PracticeSector
import com.casediary.app.ui.theme.CaseDiaryControlShape
import com.casediary.app.ui.theme.CaseDiaryMotion
import com.casediary.app.ui.theme.CaseDiarySpacing
import com.casediary.app.ui.theme.caseDiaryColors
import com.casediary.app.ui.theme.tactilePressScale

val LocalPracticeProfile = compositionLocalOf { PracticeProfileSelection() }

@Composable
fun rememberPracticeDisplayLabel(
    sector: PracticeSector?,
    area: PracticeArea?,
): String {
    return when {
        area != null -> "${stringResource(area.titleRes)} (${stringResource(area.sector.shortTitleRes)})"
        sector != null -> stringResource(sector.titleRes)
        else -> stringResource(R.string.practice_general_all_title)
    }
}

@Composable
fun PracticeAreaSelectorField(
    label: String,
    sector: PracticeSector?,
    area: PracticeArea?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
) {
    val extended = MaterialTheme.caseDiaryColors
    val interactionSource = remember { MutableInteractionSource() }
    val displayText = rememberPracticeDisplayLabel(sector = sector, area = area)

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
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics {
                    onClick(label = label, action = null)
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
                    text = displayText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticeAreaPickerDialog(
    selectedSector: PracticeSector?,
    selectedArea: PracticeArea?,
    onSelectProfile: (PracticeSector?, PracticeArea?) -> Unit,
    onDismiss: () -> Unit,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterSectorKey by rememberSaveable { mutableStateOf<String?>(null) }
    val activeFilterSector = PracticeSector.fromStorageKey(filterSectorKey)
    val queryNormalized = searchQuery.trim()
    val extended = MaterialTheme.caseDiaryColors

    val visibleSectors = if (activeFilterSector != null) {
        listOf(activeFilterSector)
    } else {
        PracticeSector.entries
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = CaseDiaryControlShape,
            border = BorderStroke(1.dp, extended.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .imePadding()
                .padding(horizontal = CaseDiarySpacing.md, vertical = CaseDiarySpacing.md)
                .dismissOnEscape(onDismiss)
                .testTag("practice_picker_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(color = extended.headerContainer) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = CaseDiarySpacing.lg,
                                    end = CaseDiarySpacing.xs,
                                    top = CaseDiarySpacing.sm,
                                    bottom = CaseDiarySpacing.sm,
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.title_choose_practice_area),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = extended.headerContent,
                                    modifier = Modifier.semantics { heading() },
                                )
                                Text(
                                    text = stringResource(R.string.subtitle_choose_practice_area),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extended.headerSubContent,
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .sizeIn(
                                        minWidth = CaseDiarySpacing.minTouchTarget,
                                        minHeight = CaseDiarySpacing.minTouchTarget,
                                    )
                                    .testTag("practice_picker_close"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.action_close),
                                    tint = extended.headerContent,
                                )
                            }
                        }
                        HorizontalDivider(thickness = 2.dp, color = extended.headerAccentRule)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = CaseDiarySpacing.lg,
                            vertical = CaseDiarySpacing.sm,
                        ),
                ) {
                    CaseDiaryTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = stringResource(R.string.label_search_practice),
                        placeholder = stringResource(R.string.placeholder_search_practice),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = extended.placeholderText,
                            )
                        },
                        fieldModifier = Modifier.testTag("practice_picker_search"),
                    )
                }

                val filteredBySector = visibleSectors.mapNotNull { sector ->
                    val sectorTitle = stringResource(sector.titleRes)
                    val matchingAreas = PracticeArea.areasForSector(sector).filter { area ->
                        val areaTitle = stringResource(area.titleRes)
                        val areaDesc = stringResource(area.descriptionRes)
                        queryNormalized.isEmpty() ||
                            areaTitle.contains(queryNormalized, ignoreCase = true) ||
                            areaDesc.contains(queryNormalized, ignoreCase = true) ||
                            sectorTitle.contains(queryNormalized, ignoreCase = true)
                    }
                    if (matchingAreas.isEmpty()) null else sector to matchingAreas
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("practice_picker_list"),
                    contentPadding = PaddingValues(
                        start = CaseDiarySpacing.lg,
                        end = CaseDiarySpacing.lg,
                        bottom = CaseDiarySpacing.xl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.sm),
                ) {
                    item(key = "sector_filter_chips") {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = CaseDiarySpacing.xs),
                            horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
                        ) {
                            CaseDiaryFilterChip(
                                label = stringResource(R.string.filter_all),
                                selected = activeFilterSector == null,
                                onClick = { filterSectorKey = null },
                            )
                            PracticeSector.entries.forEach { sector ->
                                CaseDiaryFilterChip(
                                    label = stringResource(sector.shortTitleRes),
                                    selected = activeFilterSector == sector,
                                    onClick = {
                                        filterSectorKey = if (activeFilterSector == sector) null else sector.storageKey
                                    },
                                )
                            }
                        }
                    }

                    if (queryNormalized.isEmpty() && activeFilterSector == null) {
                        item(key = "practice_all_general") {
                            PracticeOptionCard(
                                title = stringResource(R.string.practice_general_all_title),
                                description = stringResource(R.string.practice_general_all_desc),
                                selected = selectedSector == null && selectedArea == null,
                                onSelect = {
                                    onSelectProfile(null, null)
                                    onDismiss()
                                },
                                testTag = "practice_option_all",
                            )
                        }
                    }

                    filteredBySector.forEach { (sector, sectorAreas) ->
                        item(key = "sector_${sector.storageKey}") {
                            PracticeSectorHeaderRow(
                                sector = sector,
                                sectorTitleRes = sector.titleRes,
                                isSectorOnlySelected = selectedSector == sector && selectedArea == null,
                                onSelectSectorOnly = {
                                    onSelectProfile(sector, null)
                                    onDismiss()
                                },
                            )
                        }
                        items(
                            items = sectorAreas,
                            key = { it.storageKey },
                        ) { area ->
                            PracticeOptionCard(
                                title = stringResource(area.titleRes),
                                description = stringResource(area.descriptionRes),
                                selected = selectedArea == area,
                                onSelect = {
                                    onSelectProfile(area.sector, area)
                                    onDismiss()
                                },
                                testTag = "practice_option_${area.storageKey}",
                            )
                        }
                    }

                    if (queryNormalized.isNotEmpty() && filteredBySector.isEmpty()) {
                        item(key = "no_matching_practice") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = CaseDiarySpacing.xl),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.empty_search_practice),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PracticeSectorHeaderRow(
    sector: PracticeSector,
    sectorTitleRes: Int,
    isSectorOnlySelected: Boolean,
    onSelectSectorOnly: () -> Unit,
) {
    val sectorTitle = stringResource(sectorTitleRes)
    val sectorOnlyDesc = stringResource(R.string.a11y_use_sector_only, sectorTitle)
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = CaseDiarySpacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = sectorTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        CaseDiaryFilterChip(
            label = stringResource(R.string.action_use_sector_general),
            selected = isSectorOnlySelected,
            onClick = onSelectSectorOnly,
            modifier = Modifier
                .semantics { contentDescription = sectorOnlyDesc }
                .testTag("practice_sector_${sector.storageKey}"),
        )
    }
}

@Composable
private fun PracticeOptionCard(
    title: String,
    description: String,
    selected: Boolean,
    onSelect: () -> Unit,
    testTag: String,
) {
    val extended = MaterialTheme.caseDiaryColors
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        animationSpec = CaseDiaryMotion.shortTween(),
        label = "practiceOptionBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else extended.cardBorder,
        animationSpec = CaseDiaryMotion.shortTween(),
        label = "practiceOptionBorder",
    )

    Surface(
        color = bgColor,
        shape = CaseDiaryControlShape,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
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
            )
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CaseDiarySpacing.md),
            horizontalArrangement = Arrangement.spacedBy(CaseDiarySpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CaseDiarySpacing.xs),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
