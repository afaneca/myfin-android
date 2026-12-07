package com.afaneca.myfin.ui.budgets.year

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.EditorCategory
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.EditorError
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.Event
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.MarginsEditor
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.RouteError
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.RoutesEditor
import com.afaneca.myfin.ui.common.ColorGradientIcon
import com.afaneca.myfin.ui.common.MFBottomSheet
import com.afaneca.myfin.ui.common.MFPrimaryButton
import com.afaneca.myfin.ui.common.categoryIconForKey
import com.afaneca.myfin.ui.common.mfOutlinedTextFieldColors
import com.afaneca.myfin.ui.theme.LocalSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorSheet(
    title: String,
    onDismiss: () -> Unit,
    isSaving: Boolean,
    onSave: () -> Unit,
    content: @Composable () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = { WindowInsets.safeDrawing.union(WindowInsets.ime) },
    ) {
        MFBottomSheet(title = title, onDismissClicked = onDismiss) {
            Box(modifier = Modifier.weight(1f, fill = false)) { content() }
            Column(
                modifier = Modifier
                    .padding(horizontal = LocalSpacing.current.medium, vertical = LocalSpacing.current.small)
                    .navigationBarsPadding(),
            ) {
                MFPrimaryButton(text = stringResource(R.string.save), isEnabled = !isSaving, onClick = onSave)
            }
        }
    }
}

@Composable
private fun EditorMessage(text: String, isError: Boolean = false) {
    val color = if (isError) AnnualColors.error else AnnualColors.info
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f)),
    ) {
        Text(text = text, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun editorErrorText(error: EditorError?, invalidText: String): String? = when (error) {
    null -> null
    EditorError.INVALID -> invalidText
    EditorError.CONFLICT -> stringResource(R.string.budget_year_margins_conflict)
    EditorError.GENERIC -> stringResource(R.string.error_generic)
}

@Composable
private fun EditorCategoryIcon(category: EditorCategory) {
    ColorGradientIcon(
        colorGradient = category.colorGradient,
        icon = categoryIconForKey(category.iconKey),
        contentDescription = null,
        modifier = Modifier.size(28.dp),
    )
}

/** Picks the categories followed over the year and the margin of each. Monthly budgets don't change. */
@Composable
fun AnnualMarginsSheet(year: Int, editor: MarginsEditor, onEvent: (Event) -> Unit) {
    val spacing = LocalSpacing.current
    EditorSheet(
        title = stringResource(R.string.budget_year_margins_title, year),
        onDismiss = { onEvent(Event.MarginsDismissed) },
        isSaving = editor.isSaving,
        onSave = { onEvent(Event.MarginsSaveClicked) },
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = spacing.medium, vertical = spacing.small),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            item(key = "intro") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                    Text(
                        text = stringResource(R.string.budget_year_margins_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val inheritedFrom = editor.config.inheritedFromYear
                    if (editor.config.isInherited && inheritedFrom != null) {
                        EditorMessage(stringResource(R.string.budget_year_margins_inherited, inheritedFrom, year))
                    }
                    editorErrorText(editor.error, stringResource(R.string.budget_year_margins_invalid))?.let {
                        EditorMessage(it, isError = true)
                    }
                    YearSearchField(
                        query = editor.query,
                        onQueryChanged = { onEvent(Event.MarginsQueryUpdated(it)) },
                        onClear = { onEvent(Event.MarginsQueryUpdated("")) },
                    )
                }
            }
            items(editor.visibleCategories, key = { it.id }) { category ->
                val draft = editor.drafts[category.id]
                val isEnabled = draft?.isEnabled == true
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = isEnabled,
                            onCheckedChange = { onEvent(Event.MarginToggled(category.id, it)) },
                        )
                        EditorCategoryIcon(category)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = category.name,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isEnabled) {
                            OutlinedTextField(
                                value = draft?.margin.orEmpty(),
                                onValueChange = { onEvent(Event.MarginUpdated(category.id, it)) },
                                modifier = Modifier.width(120.dp),
                                singleLine = true,
                                isError = draft?.isValid == false,
                                label = { Text(stringResource(R.string.budget_year_margins_margin_label)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = MaterialTheme.shapes.medium,
                                colors = mfOutlinedTextFieldColors(),
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

/** Where each category's leftovers go when a month closes, and what share. */
@Composable
fun LeftoverRoutesSheet(year: Int, editor: RoutesEditor, onEvent: (Event) -> Unit) {
    val spacing = LocalSpacing.current
    val plannedIds = editor.plannedIds
    val destinationIds = editor.destinationIds
    val sorted = editor.sortedCategories
    EditorSheet(
        title = stringResource(R.string.budget_year_routes_title, year),
        onDismiss = { onEvent(Event.RoutesDismissed) },
        isSaving = editor.isSaving,
        onSave = { onEvent(Event.RoutesSaveClicked) },
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = spacing.medium, vertical = spacing.small),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            item(key = "intro") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                    Text(
                        text = stringResource(R.string.budget_year_routes_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.budget_year_routes_rules),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val inheritedFrom = editor.config.inheritedFromYear
                    if (editor.config.isInherited && inheritedFrom != null) {
                        EditorMessage(stringResource(R.string.budget_year_routes_inherited, inheritedFrom, year))
                    }
                    if (editor.error != null && editor.error != EditorError.INVALID) {
                        editorErrorText(editor.error, "")?.let { EditorMessage(it, isError = true) }
                    }
                    YearSearchField(
                        query = editor.query,
                        onQueryChanged = { onEvent(Event.RoutesQueryUpdated(it)) },
                        onClear = { onEvent(Event.RoutesQueryUpdated("")) },
                    )
                }
            }
            items(editor.visibleCategories, key = { it.id }) { category ->
                RouteSource(
                    category = category,
                    editor = editor,
                    isPlanned = category.id in plannedIds,
                    joinsWithZeroMargin = category.id in destinationIds && category.id !in plannedIds,
                    destinations = sorted.filter { it.id != category.id },
                    onEvent = onEvent,
                )
            }
        }
    }
}

@Composable
private fun RouteSource(
    category: EditorCategory,
    editor: RoutesEditor,
    isPlanned: Boolean,
    joinsWithZeroMargin: Boolean,
    destinations: List<EditorCategory>,
    onEvent: (Event) -> Unit,
) {
    val routes = editor.drafts[category.id].orEmpty()
    val total = editor.totalPercent(category.id)
    val keeps = (100 - total).coerceAtLeast(0)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EditorCategoryIcon(category)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = category.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                if (joinsWithZeroMargin) {
                    Text(
                        text = stringResource(R.string.budget_year_routes_joins_with_zero_margin),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (routes.isNotEmpty()) {
                Text(
                    text = stringResource(
                        if (isPlanned || joinsWithZeroMargin) R.string.budget_year_routes_keeps
                        else R.string.budget_year_routes_leaves,
                        keeps,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        routes.forEach { route ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DestinationPicker(
                    selected = destinations.firstOrNull { it.id == route.destinationId },
                    destinations = destinations,
                    onSelected = { onEvent(Event.RouteDestinationUpdated(category.id, route.key, it.id)) },
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = route.percent,
                    onValueChange = { onEvent(Event.RoutePercentUpdated(category.id, route.key, it)) },
                    modifier = Modifier.width(96.dp),
                    singleLine = true,
                    isError = (route.percentValue ?: 0) !in 1..100,
                    label = { Text(stringResource(R.string.budget_year_routes_percent)) },
                    suffix = { Text("%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = MaterialTheme.shapes.medium,
                    colors = mfOutlinedTextFieldColors(),
                )
                IconButton(onClick = { onEvent(Event.RouteRemoved(category.id, route.key)) }) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.budget_year_routes_remove))
                }
            }
        }
        TextButton(
            onClick = { onEvent(Event.RouteAdded(category.id)) },
            enabled = total < 100,
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.budget_year_routes_add))
        }
        editor.errors(category.id).forEach { error ->
            Text(
                text = stringResource(
                    when (error) {
                        RouteError.PERCENT -> R.string.budget_year_routes_error_percent
                        RouteError.DESTINATION -> R.string.budget_year_routes_error_destination
                        RouteError.DUPLICATE -> R.string.budget_year_routes_error_duplicate
                        RouteError.TOTAL -> R.string.budget_year_routes_error_total
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = AnnualColors.error,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun DestinationPicker(
    selected: EditorCategory?,
    destinations: List<EditorCategory>,
    onSelected: (EditorCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { isExpanded = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(
                1.dp,
                if (selected == null) AnnualColors.error.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
            ),
            contentPadding = PaddingValues(horizontal = 12.dp),
        ) {
            Text(
                text = selected?.name ?: stringResource(R.string.budget_year_routes_destination),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (selected == null) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            destinations.forEach { destination ->
                DropdownMenuItem(
                    text = { Text(destination.name) },
                    leadingIcon = { EditorCategoryIcon(destination) },
                    onClick = {
                        isExpanded = false
                        onSelected(destination)
                    },
                )
            }
        }
    }
}
