package com.afaneca.myfin.ui.budgets.year

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.AnnualPlanCategory
import com.afaneca.myfin.domain.model.AnnualPlanDetails
import com.afaneca.myfin.domain.model.AnnualPlanPace
import com.afaneca.myfin.domain.model.AnnualPlanRoute
import com.afaneca.myfin.domain.model.Budget
import com.afaneca.myfin.domain.model.BudgetYearSummary
import com.afaneca.myfin.domain.model.YearSummaryCategory
import com.afaneca.myfin.domain.model.YearActivityEntry
import com.afaneca.myfin.domain.model.YearActivityType
import com.afaneca.myfin.domain.model.YearPlanBalance
import com.afaneca.myfin.domain.model.YearSummaryMonth
import com.afaneca.myfin.domain.model.buildYearActivity
import com.afaneca.myfin.domain.model.rank
import com.afaneca.myfin.domain.model.spentRatio
import com.afaneca.myfin.domain.model.yearPlanBalance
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
        /** The year's budgets, loaded only while the year has not started. */
        val yearBudgets: List<Budget> = emptyList(),
        /** The plan's surplus rules, for the percentages in the activity log; empty until loaded. */
        val routes: List<AnnualPlanRoute> = emptyList(),
        val activity: ActivityState = ActivityState(),
    ) {
        /** Everything the plan did this year, newest first. */
        val yearActivity: List<YearActivityEntry>
            get() = plan?.let { buildYearActivity(it, routes) }.orEmpty()

        val filteredActivity: List<YearActivityEntry>
            get() = yearActivity.filter { entry ->
                (activity.type == null || entry.type == activity.type) &&
                    (activity.categoryId == null || activity.categoryId in entry.categoryIds) &&
                    (activity.month == null || entry.month == activity.month)
            }

        /** What the year's budgets and yearly margins add up to, shown only before the year starts. */
        val yearPlan: YearPlanBalance?
            get() = if (summary?.lastMonthToDate == 0) yearPlanBalance(yearBudgets, plan) else null

        val sections: YearSections
            get() = buildYearSections(summary, plan, favoriteIds, query)

        val categoryNames: Map<Int, String>
            get() = summary?.categories.orEmpty().associate { it.id to it.name } +
                plan?.categories.orEmpty().associate { it.id to it.name }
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
        data object PlanClicked : Event
        data object ActivityToggled : Event
        data class ActivityTypeSelected(val type: YearActivityType?) : Event
        data class ActivityCategorySelected(val categoryId: Int?) : Event
        data class ActivityMonthSelected(val month: Int?) : Event
        data class ActivityPageChanged(val page: Int) : Event
    }

    sealed interface Effect {
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
        data class GoToYearPlan(val year: Int) : Effect
    }
}

/** The activity log at the bottom of Year to date: collapsed by default, with its filters and page. */
data class ActivityState(
    val isOpen: Boolean = false,
    val type: YearActivityType? = null,
    val categoryId: Int? = null,
    val month: Int? = null,
    val page: Int = 0,
) {
    companion object {
        const val PAGE_SIZE = 10
    }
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

    data class PlanBalance(val balance: YearPlanBalance) : YearEntry {
        override val key = "plan-balance"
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

    data object Activity : YearEntry {
        override val key = "activity"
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
    state.yearPlan?.let { add(YearEntry.PlanBalance(it)) }
    // With a plan card the note moves into its info icon.
    if (summary.lastMonthToDate == 0 && state.yearPlan == null) add(YearEntry.NothingToDate)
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
    if (plan != null && state.query.isBlank()) add(YearEntry.Activity)
}
