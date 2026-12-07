package com.afaneca.myfin.ui.budgets.year

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.AnnualPlanCategory
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanDetails
import com.afaneca.myfin.domain.model.AnnualPlanPace
import com.afaneca.myfin.domain.model.BudgetYearSummary
import com.afaneca.myfin.domain.model.YearSummaryCategory
import com.afaneca.myfin.domain.model.YearSummaryMonth
import com.afaneca.myfin.domain.model.rank
import com.afaneca.myfin.domain.model.spentRatio
import java.math.BigDecimal
import java.text.Normalizer
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object BudgetYearContract {
    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>

        fun triggerEvent(event: Event)
    }

    data class MainState(
        val year: Int = 0,
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val hasLoadFailed: Boolean = false,
        val summary: BudgetYearSummary? = null,
        /** The yearly plan; null when annual planning is off or the server doesn't support it. */
        val plan: AnnualPlanDetails? = null,
        val favoriteIds: Set<Int> = emptySet(),
        val query: String = "",
        val marginsEditor: MarginsEditor? = null,
        val routesEditor: RoutesEditor? = null,
    ) {
        val sections: YearSections
            get() = buildYearSections(summary, plan, favoriteIds, query)

        val categoryNames: Map<Int, String>
            get() = summary?.categories.orEmpty().associate { it.id to it.name } +
                plan?.categories.orEmpty().associate { it.id to it.name }
    }

    /** A category that can get a yearly margin or send leftovers. */
    data class EditorCategory(
        val id: Int,
        val name: String,
        val colorGradient: String?,
        val iconKey: String?,
    )

    enum class EditorError { INVALID, CONFLICT, GENERIC }

    data class MarginDraft(val isEnabled: Boolean, val margin: String) {
        val isValid: Boolean
            get() = !isEnabled || MONEY_PATTERN.matches(margin.trim().ifEmpty { "0" })
    }

    data class MarginsEditor(
        val config: AnnualPlanConfig,
        val categories: List<EditorCategory>,
        val drafts: Map<Int, MarginDraft>,
        val query: String = "",
        val isSaving: Boolean = false,
        val error: EditorError? = null,
    ) {
        val hasInvalidMargins: Boolean get() = drafts.values.any { !it.isValid }

        val visibleCategories: List<EditorCategory>
            get() {
                val plannedIds = config.margins.map { it.categoryId }.toSet()
                return categories
                    .filter { it.name.matchesQuery(query) }
                    .sortedWith(compareBy<EditorCategory> { it.id !in plannedIds }.thenBy { it.name.lowercase() })
            }
    }

    data class RouteDraft(val key: Int, val destinationId: Int?, val percent: String) {
        val percentValue: Int? get() = percent.trim().takeIf { PERCENT_PATTERN.matches(it) }?.toIntOrNull()
    }

    enum class RouteError { PERCENT, DESTINATION, DUPLICATE, TOTAL }

    data class RoutesEditor(
        val config: AnnualPlanConfig,
        val categories: List<EditorCategory>,
        val drafts: Map<Int, List<RouteDraft>>,
        val query: String = "",
        val isSaving: Boolean = false,
        val error: EditorError? = null,
    ) {
        val plannedIds: Set<Int> get() = config.margins.map { it.categoryId }.toSet()

        /** Categories that will receive leftovers once saved. */
        val destinationIds: Set<Int> get() = drafts.values.flatten().mapNotNull { it.destinationId }.toSet()

        /** Sources with configured routes first, then categories with a margin, then the rest. */
        val sortedCategories: List<EditorCategory>
            get() {
                val configuredSources = config.routes.map { it.sourceCategoryId }.toSet()
                val planned = plannedIds
                return categories.sortedWith(
                    compareBy<EditorCategory> {
                        when (it.id) {
                            in configuredSources -> 0
                            in planned -> 1
                            else -> 2
                        }
                    }.thenBy { it.name.lowercase() },
                )
            }

        val visibleCategories: List<EditorCategory>
            get() = sortedCategories.filter { it.name.matchesQuery(query) }

        fun totalPercent(sourceId: Int): Int = drafts[sourceId].orEmpty().sumOf { it.percent.trim().toIntOrNull() ?: 0 }

        fun errors(sourceId: Int): List<RouteError> {
            val routes = drafts[sourceId].orEmpty()
            return buildList {
                if (routes.any { (it.percentValue ?: 0) !in 1..100 }) add(RouteError.PERCENT)
                if (routes.any { it.destinationId == null }) add(RouteError.DESTINATION)
                val destinations = routes.mapNotNull { it.destinationId }
                if (destinations.toSet().size != destinations.size) add(RouteError.DUPLICATE)
                if (totalPercent(sourceId) > 100) add(RouteError.TOTAL)
            }
        }

        val hasErrors: Boolean get() = categories.any { errors(it.id).isNotEmpty() }
    }

    sealed interface Event {
        data class Init(val year: Int) : Event
        data object Refresh : Event
        data object Retry : Event
        data object PreviousYearClicked : Event
        data object NextYearClicked : Event
        data class QueryUpdated(val query: String) : Event
        data object ClearQueryClicked : Event
        data class FavoriteToggled(val categoryId: Int) : Event

        data object MarginsClicked : Event
        data class MarginsQueryUpdated(val query: String) : Event
        data class MarginToggled(val categoryId: Int, val isEnabled: Boolean) : Event
        data class MarginUpdated(val categoryId: Int, val margin: String) : Event
        data object MarginsSaveClicked : Event
        data object MarginsDismissed : Event

        data object RoutesClicked : Event
        data class RoutesQueryUpdated(val query: String) : Event
        data class RouteAdded(val sourceId: Int) : Event
        data class RouteRemoved(val sourceId: Int, val key: Int) : Event
        data class RouteDestinationUpdated(val sourceId: Int, val key: Int, val destinationId: Int) : Event
        data class RoutePercentUpdated(val sourceId: Int, val key: Int, val percent: String) : Event
        data object RoutesSaveClicked : Event
        data object RoutesDismissed : Event
    }

    sealed interface Effect {
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }

    private val MONEY_PATTERN = Regex("^\\d+(?:[.,]\\d{1,2})?$")
    private val PERCENT_PATTERN = Regex("^\\d{1,3}$")
}

/** A category row of the Year to date screen, with its yearly plan when it has a margin. */
data class YearCategoryItem(
    val category: YearSummaryCategory,
    val plan: AnnualPlanCategory?,
    val isFavorite: Boolean,
)

data class YearSections(
    val favorites: List<YearCategoryItem> = emptyList(),
    val plannedOthers: List<YearCategoryItem> = emptyList(),
    val others: List<YearCategoryItem> = emptyList(),
    /** Whether the year has any category at all, before the search filter. */
    val hasCategories: Boolean = false,
) {
    val hasMatches: Boolean get() = favorites.isNotEmpty() || plannedOthers.isNotEmpty() || others.isNotEmpty()
}

internal fun String.normalizedForSearch(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

internal fun String.matchesQuery(query: String): Boolean {
    val normalizedQuery = query.trim().normalizedForSearch()
    return normalizedQuery.isEmpty() || normalizedForSearch().contains(normalizedQuery)
}

/**
 * Splits the year's categories into favorites, other categories with a yearly margin and the rest. Categories go
 * from most over plan to least, the ones excluded from budgets last, and then the ones whose yearly pace is worst
 * come first. A category with a margin but nothing planned or spent yet still gets a row.
 */
fun buildYearSections(
    summary: BudgetYearSummary?,
    plan: AnnualPlanDetails?,
    favoriteIds: Set<Int>,
    query: String,
): YearSections {
    if (summary == null) return YearSections()
    val planById = plan?.categories.orEmpty().associateBy { it.id }
    val listedIds = summary.categories.map { it.id }.toSet()
    val planOnly = planById.values
        .filter { it.id !in listedIds }
        .map { categoryPlan ->
            YearSummaryCategory(
                id = categoryPlan.id,
                name = categoryPlan.name,
                colorGradient = categoryPlan.colorGradient,
                iconKey = categoryPlan.iconKey,
                isExcludedFromBudgets = false,
                months = categoryPlan.months.map {
                    YearSummaryMonth(
                        month = it.month,
                        hasBudget = it.hasBudget,
                        planned = if (it.hasBudget) it.planned else BigDecimal.ZERO,
                        actual = it.actual,
                    )
                },
                plannedYtd = BigDecimal.ZERO,
                actualYtd = BigDecimal.ZERO,
                unbudgetedActualYtd = BigDecimal.ZERO,
                plannedYear = BigDecimal.ZERO,
            )
        }
    val all = summary.categories + planOnly
    val visible = all
        .sortedWith(
            compareBy<YearSummaryCategory> { it.isExcludedFromBudgets }
                .thenByDescending { it.spentRatio() }
                .thenBy { it.name.lowercase() },
        )
        .filter { it.name.matchesQuery(query) }
        .sortedBy { planById[it.id]?.pace.rank() }
        .map { YearCategoryItem(category = it, plan = planById[it.id], isFavorite = it.id in favoriteIds) }
    val others = visible.filterNot { it.isFavorite }
    return YearSections(
        favorites = visible.filter { it.isFavorite },
        plannedOthers = others.filter { it.plan != null },
        others = others.filter { it.plan == null },
        hasCategories = all.isNotEmpty(),
    )
}

/** How many categories are on pace, need attention, or have no yearly margin, for the summary at the top. */
data class YearPaceCounts(val onPace: Int, val attention: Int, val withoutMargin: Int)

/** One entry of the Year to date list, in display order. Building it up front lets the screen scroll to an entry. */
sealed interface YearEntry {
    val key: String

    data class Hero(val counts: YearPaceCounts?) : YearEntry {
        override val key = "hero"
    }

    data object LoadFailed : YearEntry {
        override val key = "error"
    }

    data object NothingToDate : YearEntry {
        override val key = "nothing-to-date"
    }

    data object NoPlannedCategories : YearEntry {
        override val key = "no-planned"
    }

    data object Stats : YearEntry {
        override val key = "stats"
    }

    data object Search : YearEntry {
        override val key = "search"
    }

    data object NoData : YearEntry {
        override val key = "no-data"
    }

    data object NoMatches : YearEntry {
        override val key = "no-matches"
    }

    data object FavoritesTitle : YearEntry {
        override val key = "favorites-title"
    }

    data class Favorite(val item: YearCategoryItem) : YearEntry {
        override val key = "favorite-${item.category.id}"
    }

    data object FavoritesHint : YearEntry {
        override val key = "favorites-hint"
    }

    data class PlannedGroup(val items: List<YearCategoryItem>) : YearEntry {
        override val key = "planned"
    }

    data object LeftBudget : YearEntry {
        override val key = "left-budget"
    }

    data class OthersGroup(val items: List<YearCategoryItem>) : YearEntry {
        override val key = "others"
    }
}

fun buildYearEntries(state: BudgetYearContract.MainState): List<YearEntry> = buildList {
    val summary = state.summary
    val plan = state.plan
    val counts = plan?.let {
        val plannedIds = it.categories.map { category -> category.id }.toSet()
        YearPaceCounts(
            onPace = it.categories.count { category -> category.pace == AnnualPlanPace.GREEN },
            attention = it.categories.count { category ->
                category.pace == AnnualPlanPace.AMBER || category.pace == AnnualPlanPace.RED
            },
            withoutMargin = summary?.categories.orEmpty().count { category -> category.id !in plannedIds },
        )
    }
    add(YearEntry.Hero(counts))
    if (state.hasLoadFailed) add(YearEntry.LoadFailed)
    if (summary == null) return@buildList
    val sections = state.sections
    if (summary.lastMonthToDate == 0) add(YearEntry.NothingToDate)
    if (plan != null && plan.categories.isEmpty()) add(YearEntry.NoPlannedCategories)
    if (plan == null) add(YearEntry.Stats)
    if (sections.hasCategories) add(YearEntry.Search) else add(YearEntry.NoData)
    if (sections.hasCategories && !sections.hasMatches) add(YearEntry.NoMatches)
    if (sections.favorites.isNotEmpty()) {
        add(YearEntry.FavoritesTitle)
        sections.favorites.forEach { add(YearEntry.Favorite(it)) }
    } else if (sections.hasCategories && state.query.isBlank()) {
        add(YearEntry.FavoritesHint)
    }
    if (sections.plannedOthers.isNotEmpty()) add(YearEntry.PlannedGroup(sections.plannedOthers))
    if (plan != null && plan.leftBudgetMonths.isNotEmpty() && state.query.isBlank()) add(YearEntry.LeftBudget)
    if (sections.others.isNotEmpty()) add(YearEntry.OthersGroup(sections.others))
}
