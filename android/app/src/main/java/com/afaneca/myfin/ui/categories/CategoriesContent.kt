package com.afaneca.myfin.ui.categories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.Category
import com.afaneca.myfin.ui.common.ColorGradientIcon
import com.afaneca.myfin.ui.common.MFBottomSheet
import com.afaneca.myfin.ui.common.MFColorGradientPicker
import com.afaneca.myfin.ui.common.MFPrimaryButton
import com.afaneca.myfin.ui.common.MFSelectionField
import com.afaneca.myfin.ui.common.MFSwitchCard
import com.afaneca.myfin.ui.common.categoryIconForKey
import com.afaneca.myfin.ui.common.mfOutlinedTextFieldColors
import com.afaneca.myfin.ui.common.supportedCategoryIconKeys
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.colorGradientOptions

private data class CategoryIconOption(val key: String, val label: String)

private val categoryIconOptions = supportedCategoryIconKeys.map { key ->
    CategoryIconOption(
        key = key,
        label = key.replace('_', ' ').replaceFirstChar { it.uppercase() },
    )
}
private val categoryColorGradientOptions = colorGradientOptions.filter { it.isNotBlank() }

@Composable
fun CategoriesContent(
    uiState: CategoriesContract.MainState,
    modifier: Modifier = Modifier,
    onQueryUpdated: (String) -> Unit,
    onClearQueryClicked: () -> Unit,
    onAddCategoryClicked: () -> Unit,
    onEditCategoryClicked: (Category) -> Unit,
) {
    val loadingState = com.afaneca.myfin.ui.main.MainContract.LocalLoadingState.current
    val spacing = LocalSpacing.current
    val normalizedQuery = uiState.query.trim()
    val filteredCategories = uiState.categories.filter { category ->
        normalizedQuery.isBlank() || category.name.orEmpty().contains(normalizedQuery, ignoreCase = true) ||
            category.description.orEmpty().contains(normalizedQuery, ignoreCase = true)
    }

    LaunchedEffect(uiState.isLoading) {
        loadingState.setLoading(uiState.isLoading)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.medium),
                value = uiState.query,
                onValueChange = onQueryUpdated,
                placeholder = { Text(stringResource(R.string.search)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.search_24),
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    if (uiState.query.isNotBlank()) {
                        IconButton(onClick = onClearQueryClicked) {
                            Icon(
                                painter = painterResource(R.drawable.close_24),
                                contentDescription = stringResource(R.string.cancel),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                colors = mfOutlinedTextFieldColors(),
            )

            Spacer(modifier = Modifier.height(spacing.small))

            if (filteredCategories.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = spacing.medium),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.category_no_results),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = spacing.medium),
                    contentPadding = PaddingValues(bottom = spacing.larger3),
                    verticalArrangement = Arrangement.spacedBy(spacing.small),
                ) {
                    items(filteredCategories, key = { it.categoryId }) { category ->
                        CategoryListItem(
                            category = category,
                            onClick = { onEditCategoryClicked(category) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddCategoryClicked,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = spacing.medium, bottom = spacing.medium)
                .navigationBarsPadding(),
        ) {
            Icon(
                painter = painterResource(R.drawable.add_24),
                contentDescription = stringResource(R.string.category_add),
            )
        }

        if (uiState.isRefreshing) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun CategoryListItem(
    category: Category,
    onClick: () -> Unit,
) {
    val spacing = LocalSpacing.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onClick,
    ) {
        Column(modifier = Modifier.padding(spacing.medium)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.small),
            ) {
                ColorGradientIcon(
                    colorGradient = category.colorGradient,
                    icon = categoryIconForKey(category.iconKey),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.name.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            if (category.isActive) R.string.account_status_active
                            else R.string.account_status_inactive,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            category.description?.takeIf { it.isNotBlank() }?.let { description ->
                Spacer(modifier = Modifier.height(spacing.small))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun CategoryEditorContent(
    editor: CategoriesContract.EditorState,
    isSaving: Boolean,
    isDeleting: Boolean,
    modifier: Modifier = Modifier,
    onDismissClicked: () -> Unit,
    onNameUpdated: (String) -> Unit,
    onDescriptionUpdated: (String) -> Unit,
    onColorGradientUpdated: (String?) -> Unit,
    onIconKeyUpdated: (String) -> Unit,
    onStatusUpdated: (String) -> Unit,
    onExcludeFromBudgetsUpdated: (Boolean) -> Unit,
    onSaveClicked: () -> Unit,
    onRemoveClicked: () -> Unit,
) {
    val spacing = LocalSpacing.current
    val statusOptions = listOf(
        CategoriesContract.ACTIVE_STATUS to R.string.account_status_active,
        CategoriesContract.INACTIVE_STATUS to R.string.account_status_inactive,
    )
    val selectedIcon = categoryIconOptions.firstOrNull { it.key == editor.iconKey }
        ?: categoryIconOptions.first()

    MFBottomSheet(
        modifier = modifier.fillMaxSize(),
        title = stringResource(if (editor.isEditing) R.string.category_edit else R.string.category_add),
        onDismissClicked = onDismissClicked,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.medium),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    statusOptions.forEach { (value, labelRes) ->
                        val selected = value == editor.status
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            onClick = { onStatusUpdated(value) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.medium),
                value = editor.name,
                onValueChange = onNameUpdated,
                label = { Text(stringResource(R.string.category_name)) },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                colors = mfOutlinedTextFieldColors(),
            )

            MFSelectionField(
                label = stringResource(R.string.category_icon),
                modifier = Modifier.padding(horizontal = spacing.medium),
                items = categoryIconOptions,
                selectedItems = listOf(selectedIcon),
                itemLabel = { it.label },
                onSelectionChange = { selected ->
                    selected.firstOrNull()?.let { onIconKeyUpdated(it.key) }
                },
                itemLeadingContent = { option ->
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Icon(
                            imageVector = categoryIconForKey(option.key),
                            contentDescription = null,
                            modifier = Modifier.padding(9.dp),
                        )
                    }
                },
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.extraSmall),
            ) {
                MFColorGradientPicker(
                    title = stringResource(R.string.account_color),
                    selectedColorGradient = editor.colorGradient,
                    onColorGradientSelected = onColorGradientUpdated,
                    options = categoryColorGradientOptions,
                )

                OutlinedTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.medium),
                    value = editor.description,
                    onValueChange = onDescriptionUpdated,
                    label = { Text(stringResource(R.string.description)) },
                    minLines = 2,
                    maxLines = 4,
                    shape = MaterialTheme.shapes.large,
                    colors = mfOutlinedTextFieldColors(),
                )
            }

            MFSwitchCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.medium),
                iconRes = R.drawable.sell_24,
                title = stringResource(R.string.category_exclude_from_budgets),
                description = stringResource(R.string.category_exclude_from_budgets_description),
                checked = editor.excludeFromBudgets,
                onCheckedChange = onExcludeFromBudgetsUpdated,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.medium, vertical = spacing.small)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            if (isSaving) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            if (editor.isEditing) {
                TextButton(
                    enabled = !isSaving && !isDeleting,
                    onClick = onRemoveClicked,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = stringResource(R.string.category_remove_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            MFPrimaryButton(
                text = stringResource(R.string.save),
                isEnabled = editor.isValid && !isSaving && !isDeleting,
                onClick = onSaveClicked,
            )
        }
    }
}
