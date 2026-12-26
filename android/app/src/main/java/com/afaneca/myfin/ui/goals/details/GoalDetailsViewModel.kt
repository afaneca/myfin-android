package com.afaneca.myfin.ui.goals.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.Goal
import com.afaneca.myfin.domain.model.toInput
import com.afaneca.myfin.domain.usecase.DeleteGoalUseCase
import com.afaneca.myfin.domain.usecase.GetAccountsUseCase
import com.afaneca.myfin.domain.usecase.GetGoalsUseCase
import com.afaneca.myfin.domain.usecase.SaveGoalUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class GoalDetailsViewModel @Inject constructor(
    private val getGoalsUseCase: GetGoalsUseCase,
    private val getAccountsUseCase: GetAccountsUseCase,
    private val saveGoalUseCase: SaveGoalUseCase,
    private val deleteGoalUseCase: DeleteGoalUseCase,
) : ViewModel(), GoalDetailsContract.ViewModel {
    private val _mainState = MutableStateFlow(GoalDetailsContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<GoalDetailsContract.Effect>()
    override val effect = _effect.asSharedFlow()

    private var loadJob: Job? = null

    override fun triggerEvent(event: GoalDetailsContract.Event) {
        when (event) {
            is GoalDetailsContract.Event.Init -> {
                if (mainState.value.goalId == event.goalId) return
                _mainState.update { it.copy(goalId = event.goalId) }
                load(showLoading = true)
            }
            GoalDetailsContract.Event.Resumed -> {
                if (mainState.value.goalId != null) load(showLoading = false)
            }
            GoalDetailsContract.Event.BackClicked -> _effect.tryEmit(GoalDetailsContract.Effect.GoBack)
            GoalDetailsContract.Event.EditClicked -> {
                mainState.value.goalId?.let { _effect.tryEmit(GoalDetailsContract.Effect.GoToEdit(it)) }
            }
            GoalDetailsContract.Event.ArchiveToggled -> toggleArchive()
            GoalDetailsContract.Event.DeleteClicked -> {
                if (mainState.value.goal != null) _mainState.update { it.copy(isDeleteConfirmationOpen = true) }
            }
            GoalDetailsContract.Event.DismissDeleteConfirmation -> {
                _mainState.update { it.copy(isDeleteConfirmationOpen = false) }
            }
            GoalDetailsContract.Event.ConfirmDeleteClicked -> delete()
        }
    }

    /**
     * Active goals are loaded first, so the figures match the list. An archived goal is only in the full list,
     * where archived goals take part in the funding too.
     */
    private fun load(showLoading: Boolean) {
        val goalId = mainState.value.goalId ?: return
        if (loadJob?.isActive == true) return
        _mainState.update { it.copy(isLoading = showLoading) }
        loadJob = viewModelScope.launch {
            val accounts = async { getAccountsUseCase(Unit) }
            var result = findGoal(goalId, includeArchived = false)
            if (result is Result.Success && result.data == null) {
                result = findGoal(goalId, includeArchived = true)
            }
            val accountsResult = accounts.await()
            _mainState.update { state ->
                state.copy(
                    isLoading = false,
                    goal = (result as? Result.Success)?.data ?: state.goal,
                    accounts = (accountsResult as? Result.Success)?.data?.associateBy { it.id } ?: state.accounts,
                )
            }
            when {
                result is Result.Error -> _effect.tryEmit(GoalDetailsContract.Effect.ShowGenericError())
                // Deleted somewhere else.
                (result as Result.Success).data == null -> {
                    _effect.tryEmit(GoalDetailsContract.Effect.ShowGenericError())
                    _effect.tryEmit(GoalDetailsContract.Effect.GoBack)
                }
            }
        }
    }

    private suspend fun findGoal(goalId: Int, includeArchived: Boolean): Result<Goal?, DomainError> =
        when (val result = getGoalsUseCase(GetGoalsUseCase.Params(includeArchived))) {
            is Result.Error -> result
            is Result.Success -> Result.Success(result.data.goals.firstOrNull { it.id == goalId })
        }

    private fun toggleArchive() {
        val state = mainState.value
        val goal = state.goal ?: return
        if (state.isMutating) return
        val isArchived = !goal.isArchived
        _mainState.update { it.copy(isMutating = true) }
        viewModelScope.launch {
            // No icon or colour in the request, so the saved ones stay.
            val result = saveGoalUseCase(SaveGoalUseCase.Params(goal.id, goal.toInput(isArchived = isArchived)))
            _mainState.update { it.copy(isMutating = false) }
            when (result) {
                is Result.Error -> _effect.tryEmit(GoalDetailsContract.Effect.ShowGenericError())
                is Result.Success -> {
                    _mainState.update { it.copy(goal = goal.copy(isArchived = isArchived)) }
                    _effect.tryEmit(GoalDetailsContract.Effect.ShowArchiveChanged(isArchived))
                    load(showLoading = false)
                }
            }
        }
    }

    private fun delete() {
        val state = mainState.value
        val goal = state.goal ?: return
        if (state.isMutating) return
        _mainState.update { it.copy(isMutating = true) }
        viewModelScope.launch {
            when (deleteGoalUseCase(DeleteGoalUseCase.Params(goal.id))) {
                is Result.Error -> {
                    _mainState.update { it.copy(isMutating = false) }
                    _effect.tryEmit(GoalDetailsContract.Effect.ShowGenericError())
                }
                is Result.Success -> {
                    _mainState.update { it.copy(isMutating = false, isDeleteConfirmationOpen = false) }
                    _effect.tryEmit(GoalDetailsContract.Effect.GoalDeleted)
                }
            }
        }
    }
}
