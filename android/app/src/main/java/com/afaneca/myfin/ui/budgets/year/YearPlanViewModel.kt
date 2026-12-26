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
import com.afaneca.myfin.domain.usecase.SaveAnnualPlanConfigUseCase
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.EditorCategory
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.EditorError
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.Effect
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.Event
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.MainState
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.MoveDraft
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.PlanDraft
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.PlanEditor
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.RouteDraft
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.SurplusMode
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class YearPlanViewModel @Inject constructor(
    private val getAnnualPlanConfigUseCase: GetAnnualPlanConfigUseCase,
    private val saveAnnualPlanConfigUseCase: SaveAnnualPlanConfigUseCase,
    private val getCategoriesUseCase: GetCategoriesUseCase,
    private val getAnnualPlanOverviewUseCase: GetAnnualPlanOverviewUseCase,
    private val getBudgetYearSummaryUseCase: GetBudgetYearSummaryUseCase,
) : ViewModel(), YearPlanContract.ViewModel {
    private val _mainState = MutableStateFlow(MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<Effect>()
    override val effect = _effect.asSharedFlow()

    private var nextKey = 0

    override fun triggerEvent(event: Event) {
        when (event) {
            is Event.Init -> if (mainState.value.year == 0) {
                _mainState.update { it.copy(year = event.year) }
                load(openCategoryId = event.categoryId)
            }
            Event.Retry -> load()
            is Event.QueryUpdated -> updatePlan { it.copy(query = event.query) }
            is Event.CategorySelected -> updatePlan { it.select(event.categoryId) }
            Event.BackClicked -> if (mainState.value.editor?.selectedId != null) {
                updatePlan { it.copy(selectedId = null) }
            } else {
                _effect.tryEmit(Effect.Close)
            }
            is Event.CategoryAdded -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { it.copy(isInPlan = true, keepsSurplus = true) }
                    .select(event.categoryId)
            }
            is Event.CategoryRemoved -> updatePlan { it.remove(event.categoryId) }
            is Event.MarginUpdated -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { it.copy(margin = event.margin) }
            }
            is Event.MarginAdded -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { it.copy(isInPlan = true, margin = "0") }
            }
            is Event.SurplusModeSelected -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { draft ->
                    when (event.mode) {
                        SurplusMode.SPLIT -> draft.copy(
                            routes = draft.routes.ifEmpty {
                                listOf(RouteDraft(key = nextKey++, destinationId = null, percent = "50"))
                            },
                        )
                        SurplusMode.KEEP -> draft.withAccount().copy(routes = emptyList(), keepsSurplus = true)
                        SurplusMode.LEAVE -> draft.copy(routes = emptyList(), keepsSurplus = false)
                    }
                }
            }
            is Event.RestSelected -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { draft ->
                    if (event.keeps) draft.withAccount().copy(keepsSurplus = true) else draft.copy(keepsSurplus = false)
                }
            }
            is Event.RouteAdded -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { draft ->
                    val route = RouteDraft(
                        key = nextKey++,
                        destinationId = null,
                        percent = draft.restPercent.coerceAtLeast(1).toString(),
                    )
                    draft.copy(routes = draft.routes + route)
                }
            }
            is Event.RouteRemoved -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { draft ->
                    draft.copy(routes = draft.routes.filterNot { it.key == event.key })
                }
            }
            is Event.RouteDestinationUpdated -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { draft ->
                    draft.copy(
                        routes = draft.routes.map {
                            if (it.key == event.key) it.copy(destinationId = event.destinationId) else it
                        },
                    )
                }.joinPlan(event.destinationId)
            }
            is Event.RoutePercentUpdated -> updatePlan { editor ->
                editor.withDraft(event.categoryId) { draft ->
                    draft.copy(routes = draft.routes.map { if (it.key == event.key) it.copy(percent = event.percent) else it })
                }
            }
            is Event.MoveAdded -> updatePlan { editor ->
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
                joined.copy(moves = joined.moves + MoveDraft(nextKey++, move))
            }
            is Event.MoveUndone -> updatePlan { editor ->
                editor.copy(moves = editor.moves.filterNot { it.key == event.key })
            }
            Event.SaveClicked -> savePlan()
        }
    }

    private fun load(openCategoryId: Int? = null) = viewModelScope.launch {
        val year = mainState.value.year
        _mainState.update { it.copy(isLoading = true, hasLoadFailed = false) }
        val config = async { getAnnualPlanConfigUseCase(year) }
        val categories = async { getCategoriesUseCase(Unit) }
        val overview = async { getAnnualPlanOverviewUseCase(year) }
        val summary = async { getBudgetYearSummaryUseCase(year) }
        val configResult = config.await()
        val categoriesResult = categories.await()
        if (configResult !is Result.Success || categoriesResult !is Result.Success) {
            _mainState.update { it.copy(isLoading = false, hasLoadFailed = true) }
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
        // The saved accounts and the year's budgets only enrich the editor: without them it still works.
        val plan = (overview.await() as? Result.Success)?.data?.takeIf { it.isEnabled }?.plan
        val yearSummary = (summary.await() as? Result.Success)?.data
        _mainState.update {
            it.copy(
                isLoading = false,
                editor = planEditor(
                    config = configResult.data,
                    categories = editorCategories,
                    accounts = plan?.categories.orEmpty().associateBy { category -> category.id },
                    availableTotal = plan?.totalFreeNow,
                    yearBudgets = yearSummary?.categories.orEmpty()
                        .associate { category -> category.id to category.plannedYear },
                ).let { editor ->
                    // Opened from a category: start on its detail, when it can be planned.
                    if (openCategoryId != null && editor.categories.any { category -> category.id == openCategoryId }) {
                        editor.select(openCategoryId)
                    } else {
                        editor
                    }
                },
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
            moves = config.moves.map { MoveDraft(nextKey++, it) },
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
                    RouteDraft(key = nextKey++, destinationId = it.destinationCategoryId, percent = it.percent.toString())
                },
            )
        }
        return drafts
    }

    private fun updatePlan(transform: (PlanEditor) -> PlanEditor) =
        _mainState.update { state -> state.copy(editor = state.editor?.let(transform)) }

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
        val editor = mainState.value.editor ?: return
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
                    _effect.tryEmit(Effect.Close)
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
}
