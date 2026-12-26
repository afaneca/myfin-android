package com.afaneca.myfin.ui.goals.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.GetAccountsUseCase
import com.afaneca.myfin.domain.usecase.GetGoalsUseCase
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
class GoalsViewModel @Inject constructor(
    private val getGoalsUseCase: GetGoalsUseCase,
    private val getAccountsUseCase: GetAccountsUseCase,
) : ViewModel(), GoalsContract.ViewModel {
    private val _mainState = MutableStateFlow(GoalsContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<GoalsContract.Effect>()
    override val effect = _effect.asSharedFlow()

    private var loadJob: Job? = null

    override fun triggerEvent(event: GoalsContract.Event) {
        when (event) {
            GoalsContract.Event.Init -> init()
            GoalsContract.Event.Resumed -> {
                if (mainState.value.isInitialized) load(showLoading = false)
            }
            GoalsContract.Event.Refresh -> load(showLoading = false, showRefreshIndicator = true)
            GoalsContract.Event.NavigationIconClicked -> {
                _effect.tryEmit(GoalsContract.Effect.OpenNavigationDrawer)
            }
            GoalsContract.Event.SearchClicked -> _mainState.update {
                it.copy(isSearchOpen = !it.isSearchOpen, query = if (it.isSearchOpen) "" else it.query)
            }
            is GoalsContract.Event.QueryUpdated -> _mainState.update { it.copy(query = event.query) }
            GoalsContract.Event.ClearQueryClicked -> _mainState.update { it.copy(query = "") }
            GoalsContract.Event.ShowArchivedToggled -> {
                _mainState.update { it.copy(showArchived = !it.showArchived) }
                load(showLoading = true, force = true)
            }
            is GoalsContract.Event.GoalClicked -> {
                _effect.tryEmit(GoalsContract.Effect.GoToGoal(event.goal.id))
            }
            GoalsContract.Event.AddGoalClicked -> _effect.tryEmit(GoalsContract.Effect.GoToNewGoal)
        }
    }

    private fun init() {
        if (mainState.value.isInitialized) return
        _mainState.update { it.copy(isInitialized = true) }
        load(showLoading = true)
    }

    /**
     * Archived goals are loaded only when shown: the API funds every goal it returns,
     * so leaving them out keeps the active goals' figures right.
     */
    private fun load(showLoading: Boolean, showRefreshIndicator: Boolean = false, force: Boolean = false) {
        if (loadJob?.isActive == true) {
            if (!force) return
            loadJob?.cancel()
        }
        val includeArchived = mainState.value.showArchived
        _mainState.update { it.copy(isLoading = showLoading, isRefreshing = showRefreshIndicator) }
        loadJob = viewModelScope.launch {
            val accounts = async { getAccountsUseCase(Unit) }
            val goals = getGoalsUseCase(GetGoalsUseCase.Params(includeArchived = includeArchived))
            val accountsResult = accounts.await()
            _mainState.update { state ->
                state.copy(
                    isLoading = false,
                    isRefreshing = false,
                    overview = (goals as? Result.Success)?.data ?: state.overview,
                    accounts = (accountsResult as? Result.Success)?.data?.associateBy { it.id } ?: state.accounts,
                )
            }
            if (goals is Result.Error) _effect.tryEmit(GoalsContract.Effect.ShowGenericError())
        }
    }
}
