package com.afaneca.myfin.ui.goals.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.model.Goal
import com.afaneca.myfin.domain.model.GoalFundingInput
import com.afaneca.myfin.domain.model.GoalInput
import com.afaneca.myfin.domain.usecase.GetAccountsUseCase
import com.afaneca.myfin.domain.usecase.GetGoalsUseCase
import com.afaneca.myfin.domain.usecase.SaveGoalUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import com.afaneca.myfin.ui.goals.editor.GoalEditorContract.Effect
import com.afaneca.myfin.ui.goals.editor.GoalEditorContract.Event
import com.afaneca.myfin.ui.goals.editor.GoalEditorContract.FundingRow
import com.afaneca.myfin.ui.goals.editor.GoalEditorContract.MainState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class GoalEditorViewModel @Inject constructor(
    private val getGoalsUseCase: GetGoalsUseCase,
    private val getAccountsUseCase: GetAccountsUseCase,
    private val saveGoalUseCase: SaveGoalUseCase,
) : ViewModel(), GoalEditorContract.ViewModel {
    private val _mainState = MutableStateFlow(MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<Effect>()
    override val effect = _effect.asSharedFlow()

    override fun triggerEvent(event: Event) {
        when (event) {
            is Event.Init -> init(event.goalId)
            Event.BackClicked -> _effect.tryEmit(Effect.GoBack)
            is Event.NameUpdated -> _mainState.update { it.copy(name = event.name) }
            is Event.DescriptionUpdated -> _mainState.update { it.copy(description = event.description) }
            is Event.AmountUpdated -> _mainState.update { it.copy(amount = event.amount) }
            is Event.DueDateUpdated -> _mainState.update { it.copy(dueDate = event.dueDate) }
            is Event.PriorityUpdated -> _mainState.update {
                it.copy(priority = event.priority.filter(Char::isDigit).take(MAX_PRIORITY_DIGITS))
            }
            Event.PriorityIncreased -> _mainState.update {
                it.copy(priority = (it.priorityValue + 1).coerceAtMost(MAX_PRIORITY).toString())
            }
            Event.PriorityDecreased -> _mainState.update {
                it.copy(priority = (it.priorityValue - 1).coerceAtLeast(1).toString())
            }
            is Event.IconSelected -> _mainState.update {
                if (it.supportsAppearance) it.copy(chosenIconKey = event.iconKey) else it
            }
            is Event.ColorSelected -> _mainState.update {
                if (it.supportsAppearance) it.copy(chosenColorGradient = event.colorGradient) else it
            }
            is Event.AccountAdded -> _mainState.update { state ->
                if (state.funding.any { it.accountId == event.accountId }) state
                else state.copy(funding = state.funding + FundingRow(accountId = event.accountId))
            }
            is Event.AccountRemoved -> _mainState.update { state ->
                state.copy(funding = state.funding.filterNot { it.accountId == event.accountId })
            }
            is Event.FundingTypeUpdated -> updateRow(event.accountId) { it.copy(type = event.type) }
            is Event.FundingAmountUpdated -> updateRow(event.accountId) { it.copy(amount = event.amount) }
            Event.SaveClicked -> save()
        }
    }

    private fun init(goalId: Int?) {
        if (mainState.value.isInitialized) return
        _mainState.update { it.copy(isInitialized = true, goalId = goalId, isLoading = true) }
        viewModelScope.launch {
            val accounts = async { getAccountsUseCase(Unit) }
            val active = getGoalsUseCase(GetGoalsUseCase.Params(includeArchived = false))
            var original: Goal? = null
            var supportsAppearance = (active as? Result.Success)?.data?.supportsAppearance ?: false
            if (goalId != null && active is Result.Success) {
                original = active.data.goals.firstOrNull { it.id == goalId }
                if (original == null) {
                    // An archived goal is only in the full list.
                    val all = getGoalsUseCase(GetGoalsUseCase.Params(includeArchived = true))
                    if (all is Result.Success) {
                        original = all.data.goals.firstOrNull { it.id == goalId }
                        supportsAppearance = supportsAppearance || all.data.supportsAppearance
                    }
                }
            }
            val accountsResult = accounts.await()
            _mainState.update { state ->
                val loaded = state.copy(
                    isLoading = false,
                    activeGoals = (active as? Result.Success)?.data?.goals.orEmpty(),
                    accounts = (accountsResult as? Result.Success)?.data.orEmpty(),
                    supportsAppearance = supportsAppearance,
                )
                original?.let { loaded.withGoal(it) } ?: loaded
            }
            val couldNotLoadGoal = goalId != null && original == null
            if (active is Result.Error || accountsResult is Result.Error || couldNotLoadGoal) {
                _effect.tryEmit(Effect.ShowGenericError())
            }
            if (couldNotLoadGoal) _effect.tryEmit(Effect.GoBack)
        }
    }

    private fun updateRow(accountId: Int, transform: (FundingRow) -> FundingRow) {
        _mainState.update { state ->
            state.copy(funding = state.funding.map { if (it.accountId == accountId) transform(it) else it })
        }
    }

    private fun save() {
        val state = mainState.value
        if (state.isSaving || state.isLoading) return
        state.validationError?.let {
            _effect.tryEmit(Effect.ShowValidationError(it))
            return
        }
        _mainState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = saveGoalUseCase(SaveGoalUseCase.Params(goalId = state.goalId, goal = state.toInput()))
            _mainState.update { it.copy(isSaving = false) }
            when (result) {
                is Result.Error -> _effect.tryEmit(Effect.ShowGenericError())
                is Result.Success -> _effect.tryEmit(Effect.GoalSaved(isNew = state.goalId == null))
            }
        }
    }

    private companion object {
        const val MAX_PRIORITY_DIGITS = 6
        const val MAX_PRIORITY = 999_999
    }
}

private fun MainState.withGoal(goal: Goal) = copy(
    original = goal,
    name = goal.name,
    description = goal.description,
    amount = goal.amount.stripTrailingZeros().toPlainString(),
    dueDate = goal.dueDate,
    priority = goal.priority.toString(),
    funding = goal.fundingAccounts.map {
        FundingRow(accountId = it.accountId, type = it.type, amount = it.amount.stripTrailingZeros().toPlainString())
    },
)

/**
 * Icons and colours are sent only when the server knows them and the user picked them here,
 * so older APIs never see the fields and an untouched goal keeps its automatic colour.
 */
internal fun MainState.toInput() = GoalInput(
    name = name.trim(),
    description = description.trim(),
    priority = priorityValue,
    amount = target,
    dueDate = dueDate,
    isArchived = original?.isArchived ?: false,
    fundingAccounts = funding.map {
        GoalFundingInput(
            accountId = it.accountId,
            type = it.type,
            amount = it.amount.toBigDecimalOrNull() ?: BigDecimal.ZERO,
        )
    },
    iconKey = chosenIconKey.takeIf { supportsAppearance },
    colorGradient = chosenColorGradient.takeIf { supportsAppearance },
)
