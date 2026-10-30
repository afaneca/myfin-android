package com.afaneca.myfin.ui.entities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.model.Entity
import com.afaneca.myfin.domain.usecase.CreateEntityUseCase
import com.afaneca.myfin.domain.usecase.DeleteEntityUseCase
import com.afaneca.myfin.domain.usecase.GetEntitiesUseCase
import com.afaneca.myfin.domain.usecase.UpdateEntityUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class EntitiesViewModel @Inject constructor(
    private val getEntitiesUseCase: GetEntitiesUseCase,
    private val createEntityUseCase: CreateEntityUseCase,
    private val updateEntityUseCase: UpdateEntityUseCase,
    private val deleteEntityUseCase: DeleteEntityUseCase,
) : ViewModel(), EntitiesContract.ViewModel {
    private val _mainState = MutableStateFlow(EntitiesContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<EntitiesContract.Effect>()
    override val effect = _effect.asSharedFlow()

    override fun triggerEvent(event: EntitiesContract.Event) {
        when (event) {
            EntitiesContract.Event.Init -> init()
            EntitiesContract.Event.Refresh -> refresh()
            EntitiesContract.Event.NavigationIconClicked -> {
                _effect.tryEmit(EntitiesContract.Effect.OpenNavigationDrawer)
            }
            EntitiesContract.Event.ToolbarSettingsClicked -> {
                _effect.tryEmit(EntitiesContract.Effect.GoToSettings)
            }
            is EntitiesContract.Event.QueryUpdated -> _mainState.update { it.copy(query = event.query) }
            EntitiesContract.Event.ClearQueryClicked -> _mainState.update { it.copy(query = "") }
            EntitiesContract.Event.AddEntityClicked -> {
                _mainState.update { it.copy(editor = EntitiesContract.EditorState()) }
            }
            is EntitiesContract.Event.EditEntityClicked -> {
                _mainState.update { it.copy(editor = event.entity.toEditorState()) }
            }
            EntitiesContract.Event.DismissEditor -> _mainState.update { it.copy(editor = null) }
            is EntitiesContract.Event.EditorNameUpdated -> {
                updateEditor { it.copy(name = event.name) }
            }
            EntitiesContract.Event.SaveClicked -> saveEditor()
            is EntitiesContract.Event.RemoveEntityClicked -> {
                _mainState.update { it.copy(entityPendingDeletion = event.entity) }
            }
            EntitiesContract.Event.DismissRemoveConfirmation -> {
                _mainState.update { it.copy(entityPendingDeletion = null) }
            }
            EntitiesContract.Event.ConfirmRemoveClicked -> removeEntity()
        }
    }

    private fun init() {
        if (mainState.value.isInitialized) return
        _mainState.update { it.copy(isInitialized = true) }
        loadEntities(showLoading = true)
    }

    private fun refresh() {
        loadEntities(showLoading = false, showRefreshIndicator = true)
    }

    private fun loadEntities(
        showLoading: Boolean,
        showRefreshIndicator: Boolean = false,
    ) = viewModelScope.launch {
        _mainState.update {
            it.copy(isLoading = showLoading, isRefreshing = showRefreshIndicator)
        }
        when (val result = getEntitiesUseCase(Unit)) {
            is Result.Error -> {
                _mainState.update { it.copy(isLoading = false, isRefreshing = false) }
                _effect.tryEmit(EntitiesContract.Effect.ShowGenericError())
            }
            is Result.Success -> {
                _mainState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        entities = result.data,
                    )
                }
            }
        }
    }

    private fun updateEditor(transform: (EntitiesContract.EditorState) -> EntitiesContract.EditorState) {
        _mainState.update { state ->
            state.editor?.let { state.copy(editor = transform(it)) } ?: state
        }
    }

    private fun saveEditor() {
        if (mainState.value.isSaving) return
        val editor = mainState.value.editor ?: return
        val name = editor.name.trim()
        if (!editor.isValid) {
            _effect.tryEmit(EntitiesContract.Effect.ShowValidationError(R.string.entity_name_required))
            return
        }

        _mainState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = if (editor.isEditing) {
                updateEntityUseCase(
                    UpdateEntityUseCase.Params(
                        entityId = editor.entity?.entityId ?: return@launch,
                        name = name,
                    ),
                )
            } else {
                createEntityUseCase(CreateEntityUseCase.Params(name))
            }

            when (result) {
                is Result.Error -> {
                    _mainState.update { it.copy(isSaving = false) }
                    _effect.tryEmit(EntitiesContract.Effect.ShowGenericError())
                }
                is Result.Success -> {
                    loadEntities(showLoading = false)
                    _mainState.update { it.copy(isSaving = false, editor = null) }
                    _effect.tryEmit(EntitiesContract.Effect.ShowEntitySaved(editor.isEditing))
                }
            }
        }
    }

    private fun removeEntity() {
        if (mainState.value.isDeleting) return
        val entity = mainState.value.entityPendingDeletion ?: return
        _mainState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            when (deleteEntityUseCase(DeleteEntityUseCase.Params(entity.entityId))) {
                is Result.Error -> {
                    _mainState.update { it.copy(isDeleting = false) }
                    _effect.tryEmit(EntitiesContract.Effect.ShowGenericError())
                }
                is Result.Success -> {
                    _mainState.update {
                        it.copy(
                            isDeleting = false,
                            entityPendingDeletion = null,
                            editor = null,
                        )
                    }
                    loadEntities(showLoading = false)
                    _effect.tryEmit(EntitiesContract.Effect.ShowEntityDeleted)
                }
            }
        }
    }
}

private fun Entity.toEditorState() = EntitiesContract.EditorState(
    entity = this,
    name = name.orEmpty(),
)
