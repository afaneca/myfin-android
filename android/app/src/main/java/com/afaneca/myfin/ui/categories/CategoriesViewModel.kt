package com.afaneca.myfin.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.model.Category
import com.afaneca.myfin.domain.usecase.CreateCategoryUseCase
import com.afaneca.myfin.domain.usecase.DeleteCategoryUseCase
import com.afaneca.myfin.domain.usecase.GetCategoriesUseCase
import com.afaneca.myfin.domain.usecase.UpdateCategoryUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val getCategoriesUseCase: GetCategoriesUseCase,
    private val createCategoryUseCase: CreateCategoryUseCase,
    private val updateCategoryUseCase: UpdateCategoryUseCase,
    private val deleteCategoryUseCase: DeleteCategoryUseCase,
) : ViewModel(), CategoriesContract.ViewModel {
    private val _mainState = MutableStateFlow(CategoriesContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<CategoriesContract.Effect>()
    override val effect = _effect.asSharedFlow()

    override fun triggerEvent(event: CategoriesContract.Event) {
        when (event) {
            CategoriesContract.Event.Init -> init()
            CategoriesContract.Event.Refresh -> refresh()
            CategoriesContract.Event.NavigationIconClicked -> {
                _effect.tryEmit(CategoriesContract.Effect.OpenNavigationDrawer)
            }
            CategoriesContract.Event.ToolbarSettingsClicked -> {
                _effect.tryEmit(CategoriesContract.Effect.GoToSettings)
            }
            is CategoriesContract.Event.QueryUpdated -> _mainState.update { it.copy(query = event.query) }
            CategoriesContract.Event.ClearQueryClicked -> _mainState.update { it.copy(query = "") }
            CategoriesContract.Event.AddCategoryClicked -> {
                _mainState.update { it.copy(editor = CategoriesContract.EditorState()) }
            }
            is CategoriesContract.Event.EditCategoryClicked -> {
                _mainState.update { it.copy(editor = event.category.toEditorState()) }
            }
            CategoriesContract.Event.DismissEditor -> _mainState.update { it.copy(editor = null) }
            is CategoriesContract.Event.EditorNameUpdated -> updateEditor { it.copy(name = event.name) }
            is CategoriesContract.Event.EditorDescriptionUpdated -> {
                updateEditor { it.copy(description = event.description) }
            }
            is CategoriesContract.Event.EditorColorGradientUpdated -> {
                updateEditor { it.copy(colorGradient = event.colorGradient) }
            }
            is CategoriesContract.Event.EditorIconKeyUpdated -> {
                updateEditor { it.copy(iconKey = event.iconKey) }
            }
            is CategoriesContract.Event.EditorStatusUpdated -> {
                updateEditor { it.copy(status = event.status) }
            }
            is CategoriesContract.Event.EditorExcludeFromBudgetsUpdated -> {
                updateEditor { it.copy(excludeFromBudgets = event.exclude) }
            }
            CategoriesContract.Event.SaveClicked -> saveEditor()
            is CategoriesContract.Event.RemoveCategoryClicked -> {
                _mainState.update { it.copy(categoryPendingDeletion = event.category) }
            }
            CategoriesContract.Event.DismissRemoveConfirmation -> {
                _mainState.update { it.copy(categoryPendingDeletion = null) }
            }
            CategoriesContract.Event.ConfirmRemoveClicked -> removeCategory()
        }
    }

    private fun init() {
        if (mainState.value.isInitialized) return
        _mainState.update { it.copy(isInitialized = true) }
        loadCategories(showLoading = true)
    }

    private fun refresh() {
        loadCategories(showLoading = false, showRefreshIndicator = true)
    }

    private fun loadCategories(
        showLoading: Boolean,
        showRefreshIndicator: Boolean = false,
    ) = viewModelScope.launch {
        _mainState.update {
            it.copy(isLoading = showLoading, isRefreshing = showRefreshIndicator)
        }
        when (val result = getCategoriesUseCase(Unit)) {
            is Result.Error -> {
                _mainState.update { it.copy(isLoading = false, isRefreshing = false) }
                _effect.tryEmit(CategoriesContract.Effect.ShowGenericError())
            }
            is Result.Success -> {
                _mainState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        categories = result.data,
                    )
                }
            }
        }
    }

    private fun updateEditor(transform: (CategoriesContract.EditorState) -> CategoriesContract.EditorState) {
        _mainState.update { state ->
            state.editor?.let { state.copy(editor = transform(it)) } ?: state
        }
    }

    private fun saveEditor() {
        if (mainState.value.isSaving) return
        val editor = mainState.value.editor ?: return
        val name = editor.name.trim()
        if (!editor.isValid) {
            _effect.tryEmit(CategoriesContract.Effect.ShowValidationError(R.string.category_name_required))
            return
        }

        _mainState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val colorGradient = editor.colorGradient?.takeIf { it.isNotBlank() }
                ?: com.afaneca.myfin.ui.utils.DEFAULT_COLOR_GRADIENT
            val result = if (editor.isEditing) {
                updateCategoryUseCase(
                    UpdateCategoryUseCase.Params(
                        categoryId = editor.category?.categoryId ?: return@launch,
                        name = name,
                        description = editor.description.trim().ifBlank { null },
                        colorGradient = colorGradient,
                        iconKey = editor.iconKey,
                        status = editor.status,
                        excludeFromBudgets = editor.excludeFromBudgets,
                    ),
                )
            } else {
                createCategoryUseCase(
                    CreateCategoryUseCase.Params(
                        name = name,
                        description = editor.description.trim().ifBlank { null },
                        colorGradient = colorGradient,
                        iconKey = editor.iconKey,
                        status = editor.status,
                        excludeFromBudgets = editor.excludeFromBudgets,
                    ),
                )
            }

            when (result) {
                is Result.Error -> {
                    _mainState.update { it.copy(isSaving = false) }
                    _effect.tryEmit(CategoriesContract.Effect.ShowGenericError())
                }
                is Result.Success -> {
                    loadCategories(showLoading = false)
                    _mainState.update { it.copy(isSaving = false, editor = null) }
                    _effect.tryEmit(CategoriesContract.Effect.ShowCategorySaved(editor.isEditing))
                }
            }
        }
    }

    private fun removeCategory() {
        if (mainState.value.isDeleting) return
        val category = mainState.value.categoryPendingDeletion ?: return
        _mainState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            when (deleteCategoryUseCase(DeleteCategoryUseCase.Params(category.categoryId))) {
                is Result.Error -> {
                    _mainState.update { it.copy(isDeleting = false) }
                    _effect.tryEmit(CategoriesContract.Effect.ShowGenericError())
                }
                is Result.Success -> {
                    _mainState.update {
                        it.copy(
                            isDeleting = false,
                            categoryPendingDeletion = null,
                            editor = null,
                        )
                    }
                    loadCategories(showLoading = false)
                    _effect.tryEmit(CategoriesContract.Effect.ShowCategoryDeleted)
                }
            }
        }
    }
}

private fun Category.toEditorState() = CategoriesContract.EditorState(
    category = this,
    name = name.orEmpty(),
    description = description.orEmpty(),
    colorGradient = colorGradient ?: com.afaneca.myfin.ui.utils.DEFAULT_COLOR_GRADIENT,
    iconKey = iconKey ?: "category",
    status = status ?: if (isActive) {
        CategoriesContract.ACTIVE_STATUS
    } else {
        CategoriesContract.INACTIVE_STATUS
    },
    excludeFromBudgets = excludeFromBudgets,
)
