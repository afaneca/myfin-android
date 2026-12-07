package com.afaneca.myfin.ui.budgets.year

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.AnnualPlanCategory
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanDetails
import com.afaneca.myfin.domain.model.AnnualPlanMove
import com.afaneca.myfin.domain.model.AnnualPlanPace
import com.afaneca.myfin.domain.model.BudgetYearSummary
import com.afaneca.myfin.domain.model.YearSummaryCategory
import com.afaneca.myfin.domain.model.YearSummaryMonth
import com.afaneca.myfin.domain.model.rank
import com.afaneca.myfin.domain.model.spentRatio
import java.math.BigDecimal
import java.math.RoundingMode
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
        /** The "Plan the year" editor while it is open. */
        val planEditor: PlanEditor? = null,
    ) {
        val sections: YearSections
            get() = buildYearSections(summary, plan, favoriteIds, query)

        val categoryNames: Map<Int, String>
            get() = summary?.categories.orEmpty().associate { it.id to it.name } +
                plan?.categories.orEmpty().associate { it.id to it.name }
    }

    /** A category that can join the yearly plan. */
    data class EditorCategory(
        val id: Int,
        val name: String,
        val colorGradient: String?,
        val iconKey: String?,
    )

    enum class EditorError { INVALID, CONFLICT, GENERIC }

    /** What happens to a closed month's surplus. */
    enum class SurplusMode { KEEP, LEAVE, SPLIT }

    enum class PlanError { PERCENT, DESTINATION, DUPLICATE, TOTAL, MARGIN }

    data class RouteDraft(val key: Int, val destinationId: Int?, val percent: String) {
        val percentValue: Int? get() = percent.trim().takeIf { PERCENT_PATTERN.matches(it) }?.toIntOrNull()
        val isPercentValid: Boolean get() = (percentValue ?: 0) in 1..100
    }

    /**
     * The plan of one category. [isInPlan] means it has a yearly account (a margin, maybe 0); without one, the part of
     * the surplus that is not sent leaves the budget.
     */
    data class PlanDraft(
        val isInPlan: Boolean = false,
        val margin: String = "0",
        val keepsSurplus: Boolean = true,
        val routes: List<RouteDraft> = emptyList(),
    ) {
        val isMarginValid: Boolean get() = isMoneyText(margin)
        val marginValue: BigDecimal get() = if (isMarginValid) parseMoney(margin) else BigDecimal.ZERO
        val totalPercent: Int get() = routes.sumOf { it.percent.trim().toIntOrNull() ?: 0 }
        val restPercent: Int get() = (100 - totalPercent).coerceAtLeast(0)
        val keepsRest: Boolean get() = isInPlan && keepsSurplus
        val surplusMode: SurplusMode
            get() = when {
                routes.isNotEmpty() -> SurplusMode.SPLIT
                keepsRest -> SurplusMode.KEEP
                else -> SurplusMode.LEAVE
            }

        /** The draft as it would be saved, to tell what changed. */
        internal val savedForm: String
            get() = if (!isInPlan && routes.isEmpty()) {
                ""
            } else {
                val margin = if (isInPlan) marginValue.stripTrailingZeros().toPlainString() else "0"
                "$isInPlan|$margin|$keepsRest|" + routes.joinToString(",") { "${it.destinationId}:${it.percentValue}" }
            }
    }

    /** A manual move; [AnnualPlanMove.id] is null until it is saved. */
    data class MoveDraft(val key: Int, val move: AnnualPlanMove) {
        /** Negative when the money left [categoryId], positive when it arrived, zero when it is not involved. */
        fun amountFor(categoryId: Int): BigDecimal = when (categoryId) {
            move.sourceCategoryId -> move.amount.negate()
            move.destinationCategoryId -> move.amount
            else -> BigDecimal.ZERO
        }

        fun involves(categoryId: Int): Boolean =
            move.sourceCategoryId == categoryId || move.destinationCategoryId == categoryId
    }

    data class PlanEditor(
        val config: AnnualPlanConfig,
        /** Active categories that count for budgets, by name. */
        val categories: List<EditorCategory>,
        /** The saved account of each planned category, from the overview. */
        val accounts: Map<Int, AnnualPlanCategory> = emptyMap(),
        /** Available money of all planned categories, as saved. */
        val availableTotal: BigDecimal? = null,
        /** What the monthly budgets plan for the whole year, per category. */
        val yearBudgets: Map<Int, BigDecimal> = emptyMap(),
        val savedDrafts: Map<Int, PlanDraft> = emptyMap(),
        val savedMoveIds: Set<Long> = emptySet(),
        val drafts: Map<Int, PlanDraft> = emptyMap(),
        val moves: List<MoveDraft> = emptyList(),
        /** Categories kept in the list while they are being edited, even if they stop qualifying. */
        val pinnedIds: Set<Int> = emptySet(),
        /** The category whose detail is open, or null for the list. */
        val selectedId: Int? = null,
        val query: String = "",
        val isSaving: Boolean = false,
        val error: EditorError? = null,
    ) {
        fun draft(id: Int): PlanDraft = drafts[id] ?: PlanDraft()

        fun isListed(id: Int): Boolean = id in pinnedIds || draft(id).let { it.isInPlan || it.routes.isNotEmpty() }

        val listed: List<EditorCategory> get() = categories.filter { isListed(it.id) }

        val outOfPlan: List<EditorCategory>
            get() = categories.filter { !isListed(it.id) && it.name.matchesQuery(query) }

        val outOfPlanCount: Int get() = categories.count { !isListed(it.id) }

        val selected: EditorCategory? get() = selectedId?.let { id -> categories.firstOrNull { it.id == id } }

        fun category(id: Int?): EditorCategory? = id?.let { categories.firstOrNull { category -> category.id == it } }

        fun movesOf(id: Int): List<MoveDraft> = moves.filter { it.involves(id) }

        /** What the category can still spend this year, with the edits not saved yet. */
        fun available(id: Int): BigDecimal {
            val margin = draft(id).marginValue
            val movesNow = moves.fold(BigDecimal.ZERO) { sum, move -> sum + move.amountFor(id) }
            val account = accounts[id]?.account ?: return margin + movesNow
            val savedMoves = account.moves.fold(BigDecimal.ZERO) { sum, move -> sum + move.amount }
            return account.freeNow - account.margin + margin - savedMoves + movesNow
        }

        /** Categories that send part of their surplus to [id]. */
        fun incomingSources(id: Int): List<Int> =
            drafts.filterValues { draft -> draft.routes.any { it.destinationId == id } }.keys.toList()

        fun errors(id: Int): List<PlanError> {
            val draft = draft(id)
            val routes = draft.routes
            return buildList {
                if (routes.any { !it.isPercentValid }) add(PlanError.PERCENT)
                if (routes.any { it.destinationId == null }) add(PlanError.DESTINATION)
                val destinations = routes.mapNotNull { it.destinationId }
                if (destinations.toSet().size != destinations.size) add(PlanError.DUPLICATE)
                if (draft.totalPercent > 100) add(PlanError.TOTAL)
                if (draft.isInPlan && !draft.isMarginValid) add(PlanError.MARGIN)
            }
        }

        val categoriesWithErrors: Int get() = listed.count { errors(it.id).isNotEmpty() }

        val pendingChanges: Int
            get() {
                val changedPlans = (savedDrafts.keys + drafts.keys).count {
                    savedDrafts[it]?.savedForm.orEmpty() != drafts[it]?.savedForm.orEmpty()
                }
                val currentIds = moves.mapNotNull { it.move.id }.toSet()
                return changedPlans + moves.count { it.move.id == null } + savedMoveIds.count { it !in currentIds }
            }

        val planned: List<EditorCategory> get() = listed.filter { draft(it.id).isInPlan }

        /** Margin of each planned category above zero, for the distribution bar. */
        val marginShares: List<Pair<EditorCategory, BigDecimal>>
            get() = planned.map { it to draft(it.id).marginValue }.filter { it.second.signum() > 0 }

        val totalMargin: BigDecimal get() = marginShares.fold(BigDecimal.ZERO) { sum, item -> sum + item.second }

        val sendingCount: Int get() = listed.count { draft(it.id).routes.isNotEmpty() }

        val leavingCount: Int get() = listed.count { draft(it.id).surplusMode == SurplusMode.LEAVE }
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
        data object PlanDismissed : Event
        data class PlanQueryUpdated(val query: String) : Event
        data class PlanCategorySelected(val categoryId: Int) : Event
        data object PlanBackClicked : Event
        data class PlanCategoryAdded(val categoryId: Int) : Event
        data class PlanCategoryRemoved(val categoryId: Int) : Event
        data class PlanMarginUpdated(val categoryId: Int, val margin: String) : Event

        /** Gives a category without a yearly account a margin of 0, to edit next. */
        data class PlanMarginAdded(val categoryId: Int) : Event
        data class PlanSurplusModeSelected(val categoryId: Int, val mode: SurplusMode) : Event

        /** What happens to the part of the surplus that is not sent elsewhere. */
        data class PlanRestSelected(val categoryId: Int, val keeps: Boolean) : Event
        data class PlanRouteAdded(val categoryId: Int) : Event
        data class PlanRouteRemoved(val categoryId: Int, val key: Int) : Event
        data class PlanRouteDestinationUpdated(val categoryId: Int, val key: Int, val destinationId: Int) : Event
        data class PlanRoutePercentUpdated(val categoryId: Int, val key: Int, val percent: String) : Event

        /** Moves [amount] of the category's balance to [destinationId], or out of the budget when it is null. */
        data class PlanMoveAdded(val categoryId: Int, val destinationId: Int?, val amount: BigDecimal) : Event
        data class PlanMoveUndone(val key: Int) : Event
        data object PlanSaveClicked : Event
    }

    sealed interface Effect {
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }

    private val MONEY_PATTERN = Regex("^\\d+(?:[.,]\\d{1,2})?$")
    private val PERCENT_PATTERN = Regex("^\\d{1,3}$")

    /** An amount of zero or more with at most two decimals; empty counts as zero. */
    fun isMoneyText(text: String): Boolean = MONEY_PATTERN.matches(text.trim().ifEmpty { "0" })

    fun parseMoney(text: String): BigDecimal =
        BigDecimal(text.trim().ifEmpty { "0" }.replace(',', '.')).setScale(2, RoundingMode.HALF_UP)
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
