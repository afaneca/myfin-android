package com.afaneca.myfin.ui.budgets.year

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.AnnualPlanCategory
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanMove
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/** The "Plan the year" screen: yearly margins, what happens to each month's surplus and manual balance moves. */
object YearPlanContract {
    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>

        fun triggerEvent(event: Event)
    }

    data class MainState(
        val year: Int = 0,
        val isLoading: Boolean = false,
        val hasLoadFailed: Boolean = false,
        /** The plan being edited; null until it loads. */
        val editor: PlanEditor? = null,
    )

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
        /** [categoryId], when set, opens that category's detail once the plan loads. */
        data class Init(val year: Int, val categoryId: Int? = null) : Event
        data object Retry : Event

        /** System or toolbar back: closes the open category, or leaves the screen from the list. */
        data object BackClicked : Event
        data class QueryUpdated(val query: String) : Event
        data class CategorySelected(val categoryId: Int) : Event
        data class CategoryAdded(val categoryId: Int) : Event
        data class CategoryRemoved(val categoryId: Int) : Event
        data class MarginUpdated(val categoryId: Int, val margin: String) : Event

        /** Gives a category without a yearly account a margin of 0, to edit next. */
        data class MarginAdded(val categoryId: Int) : Event
        data class SurplusModeSelected(val categoryId: Int, val mode: SurplusMode) : Event

        /** What happens to the part of the surplus that is not sent elsewhere. */
        data class RestSelected(val categoryId: Int, val keeps: Boolean) : Event
        data class RouteAdded(val categoryId: Int) : Event
        data class RouteRemoved(val categoryId: Int, val key: Int) : Event
        data class RouteDestinationUpdated(val categoryId: Int, val key: Int, val destinationId: Int) : Event
        data class RoutePercentUpdated(val categoryId: Int, val key: Int, val percent: String) : Event

        /** Moves [amount] of the category's balance to [destinationId], or out of the budget when it is null. */
        data class MoveAdded(val categoryId: Int, val destinationId: Int?, val amount: BigDecimal) : Event
        data class MoveUndone(val key: Int) : Event
        data object SaveClicked : Event
    }

    sealed interface Effect {
        data object Close : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }

    private val MONEY_PATTERN = Regex("^\\d+(?:[.,]\\d{1,2})?$")
    private val PERCENT_PATTERN = Regex("^\\d{1,3}$")

    /** An amount of zero or more with at most two decimals; empty counts as zero. */
    fun isMoneyText(text: String): Boolean = MONEY_PATTERN.matches(text.trim().ifEmpty { "0" })

    fun parseMoney(text: String): BigDecimal =
        BigDecimal(text.trim().ifEmpty { "0" }.replace(',', '.')).setScale(2, RoundingMode.HALF_UP)
}
