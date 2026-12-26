package com.afaneca.myfin.ui.budgets.year

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.AnnualPlanCategory
import com.afaneca.myfin.domain.model.AnnualPlanDetails
import com.afaneca.myfin.domain.model.AnnualPlanRoute
import com.afaneca.myfin.domain.model.BudgetYearSummary
import com.afaneca.myfin.domain.model.CategoryFigures
import com.afaneca.myfin.domain.model.YearActivityEntry
import com.afaneca.myfin.domain.model.YearActivityType
import com.afaneca.myfin.domain.model.YearOverview
import com.afaneca.myfin.domain.model.YearPhase
import com.afaneca.myfin.domain.model.YearSummaryCategory
import com.afaneca.myfin.domain.model.YearSummaryMonth
import com.afaneca.myfin.domain.model.YearTime
import com.afaneca.myfin.domain.model.buildYearActivity
import com.afaneca.myfin.domain.model.figures
import com.afaneca.myfin.domain.model.rank
import com.afaneca.myfin.domain.model.spentRatio
import com.afaneca.myfin.domain.model.yearOverview
import com.afaneca.myfin.domain.model.yearTime
import java.math.BigDecimal
import java.text.Normalizer
import java.util.Calendar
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
        /** The plan's surplus rules, for the notes under each category and the activity log; empty until loaded. */
        val routes: List<AnnualPlanRoute> = emptyList(),
        val activity: ActivityState = ActivityState(),
        /** While January's budget is being created, to keep the action from running twice. */
        val isCreatingBudget: Boolean = false,
        val thisYear: Int = Calendar.getInstance().get(Calendar.YEAR),
        val thisMonth: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    ) {
        val time: YearTime
            get() = yearTime(year, plan, thisYear, thisMonth)

        /** Everything the plan did this year, newest first. */
        val yearActivity: List<YearActivityEntry>
            get() = plan?.let { buildYearActivity(it, routes) }.orEmpty()

        val filteredActivity: List<YearActivityEntry>
            get() = yearActivity.filter { entry ->
                (activity.type == null || entry.type == activity.type) &&
                    (activity.categoryId == null || activity.categoryId in entry.categoryIds) &&
                    (activity.month == null || entry.month == activity.month)
            }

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
        data class CategoryClicked(val categoryId: Int) : Event
        data object PlanClicked : Event
        data object ActivityToggled : Event
        data class ActivityTypeSelected(val type: YearActivityType?) : Event
        data class ActivityCategorySelected(val categoryId: Int?) : Event
        data class ActivityMonthSelected(val month: Int?) : Event
        data class ActivityPageChanged(val page: Int) : Event
        /** For a year without budgets: asks before creating January's. */
        data object CreateBudgetClicked : Event
        data object CreateBudgetConfirmed : Event
    }

    sealed interface Effect {
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
        data class GoToYearPlan(val year: Int) : Effect
        data class GoToCategory(val year: Int, val categoryId: Int) : Effect
        data class GoToBudget(val budgetId: Int) : Effect
        /** Asks before creating an empty budget for January of [year]. */
        data class ConfirmCreateBudget(val year: Int) : Effect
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
    val all = yearCategories(summary, plan)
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

/** The year's categories: the summary's, plus those with a yearly margin but nothing planned or spent yet. */
fun yearCategories(summary: BudgetYearSummary, plan: AnnualPlanDetails?): List<YearSummaryCategory> {
    val listedIds = summary.categories.map { it.id }.toSet()
    val planOnly = plan?.categories.orEmpty()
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
    return summary.categories + planOnly
}

/** One category of the year, with its plan when it has a yearly margin; null when the year doesn't have it. */
fun yearCategoryItem(
    summary: BudgetYearSummary,
    plan: AnnualPlanDetails?,
    categoryId: Int,
    favoriteIds: Set<Int>,
): YearCategoryItem? = yearCategories(summary, plan).firstOrNull { it.id == categoryId }?.let { category ->
    YearCategoryItem(
        category = category,
        plan = plan?.categories?.firstOrNull { it.id == categoryId },
        isFavorite = categoryId in favoriteIds,
    )
}

/** The figures a category shows for the year: from its yearly plan when it has a margin. */
fun YearCategoryItem.figures(time: YearTime): CategoryFigures = plan?.figures(time) ?: category.figures(time)

/** One entry of the Year to date list, in display order. */
sealed interface YearEntry {
    val key: String

    /**
     * [overview] is null until the year loads. [hasNoBudgets] is a year still to come or running without any budget:
     * the server estimates its months from the last budget, so the top offers to create one instead of showing totals.
     */
    data class Hero(val overview: YearOverview?, val hasMargins: Boolean, val hasNoBudgets: Boolean = false) : YearEntry {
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

    /** Favorites go two to a row; [items] holds one or two. */
    data class FavoriteRow(val items: List<YearCategoryItem>) : YearEntry {
        override val key = "favorites-" + items.joinToString("-") { it.category.id.toString() }
    }

    data object FavoritesHint : YearEntry {
        override val key = "favorites-hint"
    }

    data class PlannedGroup(val items: List<YearCategoryItem>) : YearEntry {
        override val key = "planned"
    }

    data class OthersGroup(val items: List<YearCategoryItem>) : YearEntry {
        override val key = "others"
    }

    data object Activity : YearEntry {
        override val key = "activity"
    }
}

fun buildYearEntries(state: BudgetYearContract.MainState, favoritesPerRow: Int = 2): List<YearEntry> = buildList {
    val summary = state.summary
    val plan = state.plan
    val hasMargins = plan != null && plan.categories.isNotEmpty()
    val overview = when {
        hasMargins -> yearOverview(plan, state.time)
        summary != null -> yearOverview(summary)
        else -> null
    }
    val hasNoBudgets = summary != null && summary.budgetMonths.isEmpty() && state.time.phase != YearPhase.ENDED
    add(YearEntry.Hero(overview, hasMargins, hasNoBudgets))
    if (state.hasLoadFailed) add(YearEntry.LoadFailed)
    if (summary == null) return@buildList
    val sections = state.sections
    if (summary.lastMonthToDate == 0 && !hasMargins && !hasNoBudgets) add(YearEntry.NothingToDate)
    if (plan != null && plan.categories.isEmpty()) add(YearEntry.NoPlannedCategories)
    if (sections.hasCategories) add(YearEntry.Search) else add(YearEntry.NoData)
    if (sections.hasCategories && !sections.hasMatches) add(YearEntry.NoMatches)
    if (sections.favorites.isNotEmpty()) {
        add(YearEntry.FavoritesTitle)
        sections.favorites.chunked(favoritesPerRow.coerceAtLeast(1)).forEach { add(YearEntry.FavoriteRow(it)) }
    } else if (sections.hasCategories && state.query.isBlank()) {
        add(YearEntry.FavoritesHint)
    }
    if (sections.plannedOthers.isNotEmpty()) add(YearEntry.PlannedGroup(sections.plannedOthers))
    if (sections.others.isNotEmpty()) add(YearEntry.OthersGroup(sections.others))
    if (plan != null && state.query.isBlank()) add(YearEntry.Activity)
}
