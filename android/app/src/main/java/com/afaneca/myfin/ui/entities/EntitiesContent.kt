package com.afaneca.myfin.ui.entities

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.Entity
import com.afaneca.myfin.ui.common.ColorGradientIcon
import com.afaneca.myfin.ui.common.MFBottomSheet
import com.afaneca.myfin.ui.common.MFPrimaryButton
import com.afaneca.myfin.ui.common.mfOutlinedTextFieldColors
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.DEFAULT_COLOR_GRADIENT

@Composable
fun EntitiesContent(
    uiState: EntitiesContract.MainState,
    modifier: Modifier = Modifier,
    onQueryUpdated: (String) -> Unit,
    onClearQueryClicked: () -> Unit,
    onAddEntityClicked: () -> Unit,
    onEditEntityClicked: (Entity) -> Unit,
) {
    val loadingState = com.afaneca.myfin.ui.main.MainContract.LocalLoadingState.current
    val spacing = LocalSpacing.current
    val normalizedQuery = uiState.query.trim()
    val filteredEntities = uiState.entities.filter { entity ->
        normalizedQuery.isBlank() || entity.name.orEmpty().contains(normalizedQuery, ignoreCase = true)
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

            if (filteredEntities.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = spacing.medium),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.entity_no_results),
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
                    items(filteredEntities, key = { it.entityId }) { entity ->
                        EntityListItem(
                            entity = entity,
                            onClick = { onEditEntityClicked(entity) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddEntityClicked,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = spacing.medium, bottom = spacing.medium)
                .navigationBarsPadding(),
        ) {
            Icon(
                painter = painterResource(R.drawable.add_24),
                contentDescription = stringResource(R.string.entity_add),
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
private fun EntityListItem(
    entity: Entity,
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
        Row(
            modifier = Modifier.padding(spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            ColorGradientIcon(
                colorGradient = DEFAULT_COLOR_GRADIENT,
                iconRes = R.drawable.business_24,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
            )
            Text(
                text = entity.name.orEmpty(),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun EntityEditorContent(
    editor: EntitiesContract.EditorState,
    isSaving: Boolean,
    isDeleting: Boolean,
    modifier: Modifier = Modifier,
    onDismissClicked: () -> Unit,
    onNameUpdated: (String) -> Unit,
    onSaveClicked: () -> Unit,
    onRemoveClicked: () -> Unit,
) {
    val spacing = LocalSpacing.current
    val nameFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        nameFocusRequester.requestFocus()
    }

    MFBottomSheet(
        modifier = modifier,
        title = stringResource(if (editor.isEditing) R.string.entity_edit else R.string.entity_add),
        onDismissClicked = onDismissClicked,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.medium),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(nameFocusRequester),
                value = editor.name,
                onValueChange = onNameUpdated,
                label = { Text(stringResource(R.string.entity_name)) },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                colors = mfOutlinedTextFieldColors(),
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
                        text = stringResource(R.string.entity_remove_action),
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
