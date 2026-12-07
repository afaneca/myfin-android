package com.afaneca.myfin.ui.budgets.year

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanMargin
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
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.MarginDraft
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.MarginsEditor
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.RouteDraft
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.RoutesEditor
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

            Event.MarginsClicked -> openEditor(isMargins = true)
            is Event.MarginsQueryUpdated -> updateMargins { it.copy(query = event.query) }
            is Event.MarginToggled -> updateMargins { editor ->
                val current = editor.drafts[event.categoryId] ?: MarginDraft(isEnabled = false, margin = "0")
                editor.copy(drafts = editor.drafts + (event.categoryId to current.copy(isEnabled = event.isEnabled)))
            }
            is Event.MarginUpdated -> updateMargins { editor ->
                val current = editor.drafts[event.categoryId] ?: MarginDraft(isEnabled = true, margin = "0")
                editor.copy(drafts = editor.drafts + (event.categoryId to current.copy(margin = event.margin)))
            }
            Event.MarginsSaveClicked -> saveMargins()
            Event.MarginsDismissed -> _mainState.update { it.copy(marginsEditor = null) }

            Event.RoutesClicked -> openEditor(isMargins = false)
            is Event.RoutesQueryUpdated -> updateRoutes { it.copy(query = event.query) }
            is Event.RouteAdded -> updateRoutes { editor ->
                val keeps = (100 - editor.totalPercent(event.sourceId)).coerceAtLeast(1)
                val route = RouteDraft(key = nextRouteKey++, destinationId = null, percent = keeps.toString())
                editor.withRoutes(event.sourceId) { it + route }
            }
            is Event.RouteRemoved -> updateRoutes { editor ->
                editor.withRoutes(event.sourceId) { routes -> routes.filterNot { it.key == event.key } }
            }
            is Event.RouteDestinationUpdated -> updateRoutes { editor ->
                editor.withRoutes(event.sourceId) { routes ->
                    routes.map { if (it.key == event.key) it.copy(destinationId = event.destinationId) else it }
                }
            }
            is Event.RoutePercentUpdated -> updateRoutes { editor ->
                editor.withRoutes(event.sourceId) { routes ->
                    routes.map { if (it.key == event.key) it.copy(percent = event.percent) else it }
                }
            }
            Event.RoutesSaveClicked -> saveRoutes()
            Event.RoutesDismissed -> _mainState.update { it.copy(routesEditor = null) }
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

    /*region Editors*/

    private fun openEditor(isMargins: Boolean) = viewModelScope.launch {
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
        _mainState.update {
            if (isMargins) {
                it.copy(marginsEditor = marginsEditor(configResult.data, editorCategories))
            } else {
                it.copy(routesEditor = routesEditor(configResult.data, editorCategories))
            }
        }
    }

    private fun marginsEditor(config: AnnualPlanConfig, categories: List<EditorCategory>) = MarginsEditor(
        config = config,
        categories = categories,
        drafts = config.margins.associate {
            it.categoryId to MarginDraft(isEnabled = true, margin = it.margin.toPlainString())
        },
    )

    private fun routesEditor(config: AnnualPlanConfig, categories: List<EditorCategory>) = RoutesEditor(
        config = config,
        categories = categories,
        drafts = config.routes.groupBy { it.sourceCategoryId }.mapValues { (_, routes) ->
            routes.map { RouteDraft(key = nextRouteKey++, destinationId = it.destinationCategoryId, percent = it.percent.toString()) }
        },
    )

    private fun updateMargins(transform: (MarginsEditor) -> MarginsEditor) =
        _mainState.update { state -> state.copy(marginsEditor = state.marginsEditor?.let(transform)) }

    private fun updateRoutes(transform: (RoutesEditor) -> RoutesEditor) =
        _mainState.update { state -> state.copy(routesEditor = state.routesEditor?.let(transform)) }

    private fun RoutesEditor.withRoutes(sourceId: Int, transform: (List<RouteDraft>) -> List<RouteDraft>) =
        copy(drafts = drafts + (sourceId to transform(drafts[sourceId].orEmpty())))

    private fun saveMargins() {
        val editor = mainState.value.marginsEditor ?: return
        if (editor.isSaving) return
        if (editor.hasInvalidMargins) {
            updateMargins { it.copy(error = EditorError.INVALID) }
            return
        }
        val margins = editor.drafts
            .filterValues { it.isEnabled }
            .map { (categoryId, draft) ->
                AnnualPlanMargin(
                    categoryId = categoryId,
                    margin = BigDecimal(draft.margin.trim().ifEmpty { "0" }.replace(',', '.'))
                        .setScale(2, RoundingMode.HALF_UP),
                )
            }
        save(
            params = SaveAnnualPlanConfigUseCase.Params.Margins(editor.config, margins),
            setSaving = { isSaving, error -> updateMargins { it.copy(isSaving = isSaving, error = error) } },
            onConflict = { config -> updateMargins { marginsEditor(config, it.categories).copy(error = EditorError.CONFLICT, query = it.query) } },
            onSaved = { _mainState.update { it.copy(marginsEditor = null) } },
        )
    }

    private fun saveRoutes() {
        val editor = mainState.value.routesEditor ?: return
        if (editor.isSaving) return
        if (editor.hasErrors) {
            updateRoutes { it.copy(error = EditorError.INVALID) }
            return
        }
        val eligibleIds = editor.categories.map { it.id }.toSet()
        val routes = editor.drafts
            .filterKeys { it in eligibleIds }
            .flatMap { (sourceId, drafts) ->
                drafts.map {
                    AnnualPlanRoute(
                        sourceCategoryId = sourceId,
                        destinationCategoryId = requireNotNull(it.destinationId),
                        percent = requireNotNull(it.percentValue),
                    )
                }
            }
        save(
            params = SaveAnnualPlanConfigUseCase.Params.Routes(editor.config, routes),
            setSaving = { isSaving, error -> updateRoutes { it.copy(isSaving = isSaving, error = error) } },
            onConflict = { config -> updateRoutes { routesEditor(config, it.categories).copy(error = EditorError.CONFLICT, query = it.query) } },
            onSaved = { _mainState.update { it.copy(routesEditor = null) } },
        )
    }

    private fun save(
        params: SaveAnnualPlanConfigUseCase.Params,
        setSaving: (Boolean, EditorError?) -> Unit,
        onConflict: (AnnualPlanConfig) -> Unit,
        onSaved: () -> Unit,
    ) = viewModelScope.launch {
        setSaving(true, null)
        when (val result = saveAnnualPlanConfigUseCase(params)) {
            is Result.Success -> {
                onSaved()
                load(isRefresh = true)
            }

            is Result.Error -> when (result.error) {
                SaveAnnualPlanConfigUseCase.FeatureError.Conflict -> {
                    when (val latest = getAnnualPlanConfigUseCase(params.config.year)) {
                        is Result.Success -> onConflict(latest.data)
                        is Result.Error -> setSaving(false, EditorError.CONFLICT)
                    }
                }

                SaveAnnualPlanConfigUseCase.FeatureError.InvalidInput -> setSaving(false, EditorError.INVALID)
                SaveAnnualPlanConfigUseCase.FeatureError.GenericError -> setSaving(false, EditorError.GENERIC)
            }
        }
    }
    /*endregion*/
}
