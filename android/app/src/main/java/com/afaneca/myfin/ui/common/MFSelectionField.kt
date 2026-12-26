package com.afaneca.myfin.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.theme.LocalSpacing

@Composable
fun <T> MFSelectionField(
    label: String,
    placeholder: String = label,
    items: List<T>,
    selectedItems: List<T>,
    itemLabel: (T) -> String,
    onSelectionChange: (List<T>) -> Unit,
    modifier: Modifier = Modifier,
    multiSelect: Boolean = false,
    enabled: Boolean = items.isNotEmpty(),
    @DrawableRes leadingIconRes: Int? = null,
    shape: Shape = MaterialTheme.shapes.large,
    showBorder: Boolean = true,
    itemLeadingContent: (@Composable (T) -> Unit)? = null,
) {
    var isSheetVisible by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val selectedValue = selectedItems.joinToString { itemLabel(it) }

    Surface(
        onClick = {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            isSheetVisible = true
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp),
        enabled = enabled,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (showBorder) {
            androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        } else {
            null
        },
        contentColor = if (enabled) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (itemLeadingContent != null && selectedItems.isNotEmpty()) {
                itemLeadingContent(selectedItems.first())
            } else {
                leadingIconRes?.let { iconRes ->
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                val supportingColor = if (enabled) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    LocalContentColor.current
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = supportingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = selectedValue.ifBlank { placeholder },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (selectedValue.isBlank()) supportingColor else LocalContentColor.current,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                painter = painterResource(R.drawable.expand_more_24),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (isSheetVisible) {
        MFSelectionBottomSheet(
            title = label,
            items = items,
            selectedItems = selectedItems,
            itemLabel = itemLabel,
            itemLeadingContent = itemLeadingContent,
            multiSelect = multiSelect,
            onSelectionChange = onSelectionChange,
            onDismissRequest = { isSheetVisible = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> MFSelectionBottomSheet(
    title: String,
    items: List<T>,
    selectedItems: List<T>,
    itemLabel: (T) -> String,
    onSelectionChange: (List<T>) -> Unit,
    onDismissRequest: () -> Unit,
    multiSelect: Boolean = false,
    itemLeadingContent: (@Composable (T) -> Unit)? = null,
    itemSupportingContent: (@Composable (T) -> Unit)? = null,
) {
    val spacing = LocalSpacing.current
    var query by rememberSaveable { mutableStateOf("") }
    var draftSelection by remember { mutableStateOf(selectedItems) }
    val filteredItems = remember(query, items) {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isBlank()) {
            items
        } else {
            items.filter { itemLabel(it).contains(normalizedQuery, ignoreCase = true) }
        }
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(selectedItems) {
        draftSelection = selectedItems
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = { WindowInsets.safeDrawing.union(WindowInsets.ime) },
    ) {
        MFBottomSheet(
            title = title,
            onDismissClicked = onDismissRequest,
            trailingContent = {
                if (multiSelect) {
                    Text(
                        text = draftSelection.size.toString() + "/" + items.size,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            modifier = Modifier.fillMaxHeight(0.86f),
        ) {

            Spacer(modifier = Modifier.height(spacing.medium))

            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.medium),
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.search)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.search_24),
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                painter = painterResource(R.drawable.close_24),
                                modifier = Modifier.size(12.dp),
                                contentDescription = null,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                colors = mfOutlinedTextFieldColors(),
            )

            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.selection_no_results),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = spacing.medium),
                    contentPadding = PaddingValues(vertical = spacing.medium),
                    verticalArrangement = Arrangement.spacedBy(spacing.small),
                ) {
                    items(filteredItems) { item ->
                        val isSelected = draftSelection.contains(item)
                        val leadingContent: (@Composable () -> Unit)? =
                            itemLeadingContent?.let { content -> { content(item) } }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.large)
                                .clickable {
                                    if (multiSelect) {
                                        draftSelection = if (isSelected) {
                                            draftSelection.filterNot { it == item }
                                        } else {
                                            draftSelection + item
                                        }
                                    } else {
                                        onSelectionChange(listOf(item))
                                        onDismissRequest()
                                    }
                                },
                            shape = MaterialTheme.shapes.large,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                        ) {
                            ListItem(
                                leadingContent = leadingContent,
                                headlineContent = {
                                    Text(
                                        text = itemLabel(item),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                supportingContent = itemSupportingContent?.let { content -> { content(item) } },
                                trailingContent = {
                                    if (multiSelect) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = null,
                                        )
                                    } else {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = null,
                                        )
                                    }
                                },
                                colors = ListItemDefaults.colors(
                                    containerColor = Color.Transparent,
                                ),
                            )
                        }
                    }
                }
            }

            if (multiSelect) {
                MFPrimaryButton(
                    text = stringResource(R.string.done),
                    modifier = Modifier
                        .padding(horizontal = spacing.medium)
                        .navigationBarsPadding(),
                    onClick = {
                        onSelectionChange(draftSelection)
                        onDismissRequest()
                    },
                )
                Spacer(modifier = Modifier.height(spacing.medium))
            }
        }
    }
}
