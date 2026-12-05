package com.afaneca.myfin.ui.categories

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.Category
import com.afaneca.myfin.ui.common.MFScaffoldWithNavDrawer
import kotlinx.coroutines.flow.collect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    openNavigationDrawer: () -> Unit,
    goToSettings: () -> Unit,
    viewModel: CategoriesViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val editorSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    suspend fun showSnackbar(@StringRes message: Int) {
        snackbarHostState.showSnackbar(
            message = context.getString(message),
            duration = SnackbarDuration.Short,
        )
    }

    LaunchedEffect(Unit) {
        viewModel.triggerEvent(CategoriesContract.Event.Init)
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    CategoriesContract.Effect.OpenNavigationDrawer -> openNavigationDrawer()
                    CategoriesContract.Effect.GoToSettings -> goToSettings()
                    is CategoriesContract.Effect.ShowGenericError -> {
                        showSnackbar(effect.errorMessage ?: R.string.error_generic)
                    }
                    is CategoriesContract.Effect.ShowValidationError -> showSnackbar(effect.errorMessage)
                    is CategoriesContract.Effect.ShowCategorySaved -> {
                        showSnackbar(
                            if (effect.isEditing) R.string.category_saved_updated
                            else R.string.category_saved_added,
                        )
                    }
                    CategoriesContract.Effect.ShowCategoryDeleted -> showSnackbar(R.string.category_deleted)
                }
            }
    }

    MFScaffoldWithNavDrawer(
        title = stringResource(R.string.categories_toolbar_title),
        onNavigationIconClicked = {
            viewModel.triggerEvent(CategoriesContract.Event.NavigationIconClicked)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        actions = {
            IconButton(
                onClick = { viewModel.triggerEvent(CategoriesContract.Event.ToolbarSettingsClicked) },
            ) {
                Icon(
                    painter = painterResource(R.drawable.settings_24),
                    contentDescription = stringResource(R.string.settings),
                )
            }
        },
    ) { padding ->
        CategoriesContent(
            uiState = uiState,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            onQueryUpdated = { viewModel.triggerEvent(CategoriesContract.Event.QueryUpdated(it)) },
            onClearQueryClicked = { viewModel.triggerEvent(CategoriesContract.Event.ClearQueryClicked) },
            onAddCategoryClicked = { viewModel.triggerEvent(CategoriesContract.Event.AddCategoryClicked) },
            onEditCategoryClicked = { viewModel.triggerEvent(CategoriesContract.Event.EditCategoryClicked(it)) },
        )

        uiState.editor?.let { editor ->
            ModalBottomSheet(
                onDismissRequest = { viewModel.triggerEvent(CategoriesContract.Event.DismissEditor) },
                sheetState = editorSheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                contentWindowInsets = { WindowInsets.safeDrawing.union(WindowInsets.ime) },
            ) {
                CategoryEditorContent(
                    editor = editor,
                    isSaving = uiState.isSaving,
                    isDeleting = uiState.isDeleting,
                    onDismissClicked = { viewModel.triggerEvent(CategoriesContract.Event.DismissEditor) },
                    onNameUpdated = { viewModel.triggerEvent(CategoriesContract.Event.EditorNameUpdated(it)) },
                    onDescriptionUpdated = {
                        viewModel.triggerEvent(CategoriesContract.Event.EditorDescriptionUpdated(it))
                    },
                    onColorGradientUpdated = {
                        viewModel.triggerEvent(CategoriesContract.Event.EditorColorGradientUpdated(it))
                    },
                    onIconKeyUpdated = {
                        viewModel.triggerEvent(CategoriesContract.Event.EditorIconKeyUpdated(it))
                    },
                    onStatusUpdated = {
                        viewModel.triggerEvent(CategoriesContract.Event.EditorStatusUpdated(it))
                    },
                    onExcludeFromBudgetsUpdated = {
                        viewModel.triggerEvent(CategoriesContract.Event.EditorExcludeFromBudgetsUpdated(it))
                    },
                    onRemoveClicked = {
                        editor.category?.let {
                            viewModel.triggerEvent(CategoriesContract.Event.RemoveCategoryClicked(it))
                        }
                    },
                    onSaveClicked = { viewModel.triggerEvent(CategoriesContract.Event.SaveClicked) },
                )
            }
        }

        uiState.categoryPendingDeletion?.let { category ->
            CategoryDeleteDialog(
                category = category,
                isDeleting = uiState.isDeleting,
                onDismiss = { viewModel.triggerEvent(CategoriesContract.Event.DismissRemoveConfirmation) },
                onConfirm = { viewModel.triggerEvent(CategoriesContract.Event.ConfirmRemoveClicked) },
            )
        }
    }
}

@Composable
private fun CategoryDeleteDialog(
    category: Category,
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.category_delete_title)) },
        text = { Text(stringResource(R.string.category_delete_message, category.name.orEmpty())) },
        confirmButton = {
            TextButton(enabled = !isDeleting, onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.category_remove_action),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(enabled = !isDeleting, onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
