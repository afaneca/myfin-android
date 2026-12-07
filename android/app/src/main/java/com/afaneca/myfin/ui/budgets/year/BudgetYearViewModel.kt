package com.afaneca.myfin.ui.budgets.year

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.model.AnnualPlanCategory
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanMargin
import com.afaneca.myfin.domain.model.AnnualPlanMove
import com.afaneca.myfin.domain.model.AnnualPlanRoute
import com.afaneca.myfin.domain.usecase.GetAnnualPlanConfigUseCase
import com.afaneca.myfin.domain.usecase.GetAnnualPlanOverviewUseCase
import com.afaneca.myfin.domain.usecase.GetBudgetYearSummaryUseCase
import com.afaneca.myfin.domain.usecase.GetCategoriesUseCase
import com.afaneca.myfin.domain.usecase.GetFavoriteCategoriesUseCase
import com.afaneca.myfin.domain.usecase.SaveAnnualPlanConfigUseCase
import com.afaneca.myfin.domain.usecase.ToggleFavoriteCategoryUseCase
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.EditorCategory
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.EditorError
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.Event
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.MainState
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.MoveDraft
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.PlanDraft
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.PlanEditor
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.RouteDraft
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.SurplusMode
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class BudgetYearViewModel @Inject constructor(
    private val getBudgetYearSummaryUseCase: GetBudgetYearSummaryUseCase,
    private val getAnnualPlanOverviewUseCase: GetAnnualPlanOverviewUseCase,
    private val getAnnualPlanConfigUseCase: GetAnnualPlanConfigUseCase,
    private val saveAnnualPlanConfigUseCase: SaveAnnualPlanConfigUseCase,
    private val getCategoriesUseCase: GetCategoriesUseCase,
    private val getFavoriteCategoriesUseCase: GetFavoriteCategoriesUseCase,
    private val toggleFavoriteCategoryUseCase: ToggleFavoriteCategoryUseCase,
) : ViewModel(), BudgetYearContract.ViewModel {
    private val _mainState = MutableStateFlow(MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<BudgetYearContract.Effect>()
    override val effect = _effect.asSharedFlow()

    private var loadJob: Job? = null
    private var nextRouteKey = 0

    override fun triggerEvent(event: Event) {
        when (event) {
            is Event.Init -> if (mainState.value.year == 0) {
                _mainState.update { it.copy(year = event.year) }
                loadFavorites()
                load()
            }
            Event.Refresh -> load(isRefresh = true)
            Event.Retry -> load()
            Event.PreviousYearClicked -> changeYear(mainState.value.year - 1)
            Event.NextYearClicked -> changeYear(mainState.value.year + 1)
            is Event.QueryUpdated -> _mainState.update { it.copy(query = event.query) }
            Event.ClearQueryClicked -> _mainState.update { it.copy(query = "") }
            is Event.FavoriteToggled -> viewModelScope.launch {
                val favorites = toggleFavoriteCategoryUseCase(event.categoryId)
                _mainState.update { it.copy(favoriteIds = favorites) }
            }

            Event.PlanClicked -> openPlan()
            Event.PlanDismissed -> _mainState.update { it.copy(planEditor = null) }
            is Event.PlanQueryUpdated -> updatePlan { it.copy(query = event.query) }
            is Event.PlanCategorySelected -> updatePlan { it.select(event.categoryId) }
            Event.PlanBackClicked -> updatePlan { it.copy(selectedId = null) }
            is Event.PlanCategoryAdded -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { it.copy(isInPlan = true, keepsSurplus = true) }
                    .select(event.categoryId)
            }
            is Event.PlanCategoryRemoved -> updatePlan { it.remove(event.categoryId) }
            is Event.PlanMarginUpdated -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { it.copy(margin = event.margin) }
            }
            is Event.PlanMarginAdded -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { it.copy(isInPlan = true, margin = "0") }
            }
            is Event.PlanSurplusModeSelected -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { draft ->
                    when (event.mode) {
                        SurplusMode.SPLIT -> draft.copy(
                            routes = draft.routes.ifEmpty {
                                listOf(RouteDraft(key = nextRouteKey++, destinationId = null, percent = "50"))
                            },
                        )
                        SurplusMode.KEEP -> draft.withAccount().copy(routes = emptyList(), keepsSurplus = true)
                        SurplusMode.LEAVE -> draft.copy(routes = emptyList(), keepsSurplus = false)
                    }
                }
            }
            is Event.PlanRestSelected -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { draft ->
                    if (event.keeps) draft.withAccount().copy(keepsSurplus = true) else draft.copy(keepsSurplus = false)
                }
            }
            is Event.PlanRouteAdded -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { draft ->
                    val route = RouteDraft(
                        key = nextRouteKey++,
                        destinationId = null,
                        percent = draft.restPercent.coerceAtLeast(1).toString(),
                    )
                    draft.copy(routes = draft.routes + route)
                }
            }
            is Event.PlanRouteRemoved -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { draft ->
                    draft.copy(routes = draft.routes.filterNot { it.key == event.key })
                }
            }
            is Event.PlanRouteDestinationUpdated -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { draft ->
                    draft.copy(
                        routes = draft.routes.map {
                            if (it.key == event.key) it.copy(destinationId = event.destinationId) else it
                        },
                    )
                }.joinPlan(event.destinationId)
            }
            is Event.PlanRoutePercentUpdated -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { draft ->
                    draft.copy(routes = draft.routes.map { if (it.key == event.key) it.copy(percent = event.percent) else it })
                }
            }
            is Event.PlanMoveAdded -> updatePlan { editor ->
                val amount = event.amount.setScale(2, RoundingMode.HALF_UP)
                val isValid = amount.signum() > 0 && amount <= editor.available(event.categoryId) &&
                    event.destinationId != event.categoryId
                if (!isValid) return@updatePlan editor
                val move = AnnualPlanMove(
                    sourceCategoryId = event.categoryId,
                    destinationCategoryId = event.destinationId,
                    amount = amount,
                )
                val joined = event.destinationId?.let { editor.joinPlan(it) } ?: editor
                joined.copy(moves = joined.moves + MoveDraft(nextRouteKey++, move))
            }
            is Event.PlanMoveUndone -> updatePlan { editor ->
                editor.copy(moves = editor.moves.filterNot { it.key == event.key })
            }
            Event.PlanSaveClicked -> savePlan()
        }
    }

    private fun changeYear(year: Int) {
        _mainState.update { it.copy(year = year, summary = null, plan = null, hasLoadFailed = false) }
        load()
    }

    private fun loadFavorites() = viewModelScope.launch {
        val favorites = getFavoriteCategoriesUseCase()
        _mainState.update { it.copy(favoriteIds = favorites) }
    }

    private fun load(isRefresh: Boolean = false) {
        val year = mainState.value.year
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _mainState.update {
                it.copy(isLoading = !isRefresh, isRefreshing = isRefresh, hasLoadFailed = false)
            }
            val summary = async { getBudgetYearSummaryUseCase(year) }
            val overview = async { getAnnualPlanOverviewUseCase(year) }
            val summaryResult = summary.await()
            // Older servers have no yearly plan: the screen then works as a plain year summary.
            val plan = (overview.await() as? Result.Success)?.data?.takeIf { it.isEnabled }?.plan
            _mainState.update {
                when (summaryResult) {
                    is Result.Success -> it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        summary = summaryResult.data,
                        plan = plan,
                    )

                    is Result.Error -> it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        hasLoadFailed = it.summary == null,
                        plan = plan ?: it.plan,
                    )
                }
            }
            if (summaryResult is Result.Error && mainState.value.summary != null) {
                _effect.tryEmit(BudgetYearContract.Effect.ShowGenericError())
            }
        }
    }

    /*region Plan the year*/

    private fun openPlan() = viewModelScope.launch {
        val year = mainState.value.year
        _mainState.update { it.copy(isLoading = true) }
        val config = async { getAnnualPlanConfigUseCase(year) }
        val categories = async { getCategoriesUseCase(Unit) }
        val configResult = config.await()
        val categoriesResult = categories.await()
        _mainState.update { it.copy(isLoading = false) }
        if (configResult !is Result.Success || categoriesResult !is Result.Success) {
            _effect.tryEmit(BudgetYearContract.Effect.ShowGenericError())
            return@launch
        }
        val editorCategories = categoriesResult.data
            .filter { it.isActive && !it.excludeFromBudgets }
            .map {
                EditorCategory(
                    id = it.categoryId,
                    name = it.name.orEmpty(),
                    colorGradient = it.colorGradient,
                    iconKey = it.iconKey,
                )
            }
            .sortedBy { it.name.lowercase() }
        val state = mainState.value
        _mainState.update {
            it.copy(
                planEditor = planEditor(
                    config = configResult.data,
                    categories = editorCategories,
                    accounts = state.plan?.categories.orEmpty().associateBy { category -> category.id },
                    availableTotal = state.plan?.totalFreeNow,
                    yearBudgets = state.summary?.categories.orEmpty()
                        .associate { category -> category.id to category.plannedYear },
                ),
            )
        }
    }

    private fun planEditor(
        config: AnnualPlanConfig,
        categories: List<EditorCategory>,
        accounts: Map<Int, AnnualPlanCategory>,
        availableTotal: BigDecimal?,
        yearBudgets: Map<Int, BigDecimal>,
    ): PlanEditor {
        val drafts = draftsFromConfig(config)
        return PlanEditor(
            config = config,
            categories = categories,
            accounts = accounts,
            availableTotal = availableTotal,
            yearBudgets = yearBudgets,
            savedDrafts = drafts,
            savedMoveIds = config.moves.mapNotNull { it.id }.toSet(),
            drafts = drafts,
            moves = config.moves.map { MoveDraft(nextRouteKey++, it) },
        )
    }

    private fun draftsFromConfig(config: AnnualPlanConfig): Map<Int, PlanDraft> {
        val drafts = config.margins.associate {
            it.categoryId to PlanDraft(
                isInPlan = true,
                margin = it.margin.stripTrailingZeros().toPlainString(),
                keepsSurplus = it.keepsSurplus,
            )
        }.toMutableMap()
        config.routes.groupBy { it.sourceCategoryId }.forEach { (source, routes) ->
            val draft = drafts[source] ?: PlanDraft(keepsSurplus = false)
            drafts[source] = draft.copy(
                routes = routes.map {
                    RouteDraft(key = nextRouteKey++, destinationId = it.destinationCategoryId, percent = it.percent.toString())
                },
            )
        }
        return drafts
    }

    private fun updatePlan(transform: (PlanEditor) -> PlanEditor) =
        _mainState.update { state -> state.copy(planEditor = state.planEditor?.let(transform)) }

    private fun PlanEditor.withDraft(id: Int, transform: (PlanDraft) -> PlanDraft) =
        copy(drafts = drafts + (id to transform(draft(id))))

    private fun PlanEditor.select(id: Int) = copy(pinnedIds = pinnedIds + id, selectedId = id)

    /** A category that receives money needs a yearly account to hold it. */
    private fun PlanEditor.joinPlan(id: Int) =
        if (draft(id).isInPlan) this else withDraft(id) { it.withAccount().copy(keepsSurplus = true) }

    private fun PlanDraft.withAccount() = if (isInPlan) this else copy(isInPlan = true, margin = "0")

    /** Takes the category out of the plan, with the surplus sent to it and the moves it took part in. */
    private fun PlanEditor.remove(id: Int) = copy(
        drafts = drafts.mapValues { (otherId, draft) ->
            if (otherId == id) PlanDraft() else draft.copy(routes = draft.routes.filterNot { it.destinationId == id })
        },
        moves = moves.filterNot { it.involves(id) },
        pinnedIds = pinnedIds - id,
        selectedId = null,
    )

    private fun savePlan() {
        val editor = mainState.value.planEditor ?: return
        if (editor.isSaving) return
        if (editor.categoriesWithErrors > 0) {
            updatePlan { it.copy(error = EditorError.INVALID) }
            return
        }
        val eligibleIds = editor.categories.map { it.id }.toSet()
        val margins = editor.drafts
            .filter { (id, draft) -> draft.isInPlan && id in eligibleIds }
            .map { (id, draft) -> AnnualPlanMargin(id, draft.marginValue, draft.keepsSurplus) }
        val plannedIds = margins.map { it.categoryId }.toSet()
        val routes = editor.drafts
            .filterKeys { it in eligibleIds }
            .flatMap { (sourceId, draft) ->
                draft.routes
                    .filter { it.destinationId in plannedIds }
                    .map { AnnualPlanRoute(sourceId, requireNotNull(it.destinationId), requireNotNull(it.percentValue)) }
            }
        val moves = editor.moves
            .map { it.move }
            .filter { it.sourceCategoryId in plannedIds && (it.destinationCategoryId?.let { id -> id in plannedIds } ?: true) }
        viewModelScope.launch {
            updatePlan { it.copy(isSaving = true, error = null) }
            val params = SaveAnnualPlanConfigUseCase.Params(editor.config, margins, routes, moves)
            when (val result = saveAnnualPlanConfigUseCase(params)) {
                is Result.Success -> {
                    _mainState.update { it.copy(planEditor = null) }
                    load(isRefresh = true)
                }

                is Result.Error -> when (result.error) {
                    SaveAnnualPlanConfigUseCase.FeatureError.Conflict -> {
                        when (val latest = getAnnualPlanConfigUseCase(editor.config.year)) {
                            is Result.Success -> updatePlan {
                                planEditor(latest.data, it.categories, it.accounts, it.availableTotal, it.yearBudgets)
                                    .copy(error = EditorError.CONFLICT)
                            }
                            is Result.Error -> updatePlan { it.copy(isSaving = false, error = EditorError.CONFLICT) }
                        }
                    }

                    SaveAnnualPlanConfigUseCase.FeatureError.InvalidInput ->
                        updatePlan { it.copy(isSaving = false, error = EditorError.INVALID) }
                    SaveAnnualPlanConfigUseCase.FeatureError.GenericError ->
                        updatePlan { it.copy(isSaving = false, error = EditorError.GENERIC) }
                }
            }
        }
    }
    /*endregion*/
}
