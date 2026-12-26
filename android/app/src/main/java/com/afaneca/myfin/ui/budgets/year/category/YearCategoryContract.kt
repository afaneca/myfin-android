package com.afaneca.myfin.ui.budgets.year.category

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.AnnualPlanDetails
import com.afaneca.myfin.domain.model.Budget
import com.afaneca.myfin.domain.model.BudgetYearSummary
import com.afaneca.myfin.domain.model.CategoryFigures
import com.afaneca.myfin.domain.model.CategoryMonth
import com.afaneca.myfin.domain.model.CategoryProgress
import com.afaneca.myfin.domain.model.Day
import com.afaneca.myfin.domain.model.categoryProgress
import com.afaneca.myfin.domain.model.weekBar
import java.math.BigDecimal
import com.afaneca.myfin.domain.model.RemainingBreakdown
import com.afaneca.myfin.domain.model.YearTime
import com.afaneca.myfin.domain.model.categoryMonths
import com.afaneca.myfin.domain.model.remainingBreakdown
import com.afaneca.myfin.domain.model.yearTime
import com.afaneca.myfin.ui.budgets.year.YearCategoryItem
import com.afaneca.myfin.ui.budgets.year.figures
import com.afaneca.myfin.ui.budgets.year.yearCategoryItem
import java.util.Calendar
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/** One category of Year to date, full screen: its figures for the year, month by month, and how they add up. */
object YearCategoryContract {
    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>

        fun triggerEvent(event: Event)
    }

    data class MainState(
        val year: Int = 0,
        val categoryId: Int = 0,
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val hasLoadFailed: Boolean = false,
        val summary: BudgetYearSummary? = null,
        val plan: AnnualPlanDetails? = null,
        val favoriteIds: Set<Int> = emptySet(),
        /** The year's budgets, to open a month; null until they load. */
        val budgets: List<Budget>? = null,
        /** The month whose budget is being created or looked up, to keep the action from running twice. */
        val busyMonth: Int? = null,
        val thisYear: Int = Calendar.getInstance().get(Calendar.YEAR),
        val thisMonth: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
        val today: Day = Day.today(),
        /** This month's spending of the category by day, for the week; null until it loads or when it fails. */
        val weekSpentByDay: Map<Int, BigDecimal>? = null,
    ) {
        val time: YearTime
            get() = yearTime(year, plan, thisYear, thisMonth)

        val item: YearCategoryItem?
            get() = summary?.let { yearCategoryItem(it, plan, categoryId, favoriteIds) }

        val figures: CategoryFigures?
            get() = item?.figures(time)

        val months: List<CategoryMonth>
            get() {
                val item = item ?: return emptyList()
                return item.plan?.categoryMonths(time) ?: item.category.categoryMonths(time)
            }

        /** How the money left until December adds up; only for a category with a yearly margin. */
        val breakdown: RemainingBreakdown?
            get() = item?.plan?.remainingBreakdown(time.currentMonth)

        /** Spent so far this week, this month and this year; null for a year to come or with nothing to show. */
        val progress: CategoryProgress?
            get() {
                val figures = figures ?: return null
                val week = weekSpentByDay?.let { byDay ->
                    figures.month?.takeIf { it.month == today.month && year == today.year && it.planned.signum() > 0 }
                        ?.let { weekBar(today, it.planned, byDay) }
                }
                return categoryProgress(figures, months, today, week)
            }

        val isPlanEnabled: Boolean get() = plan != null

        val isNotFound: Boolean get() = summary != null && item == null
    }

    sealed interface Event {
        data class Init(val year: Int, val categoryId: Int) : Event
        data object Retry : Event
        data object Refresh : Event
        data object BackClicked : Event
        data object FavoriteToggled : Event
        data object PlanClicked : Event
        /** A month's row: opens its budget, or offers to create one. */
        data class MonthClicked(val month: Int) : Event
        data class CreateBudgetConfirmed(val month: Int) : Event
    }

    sealed interface Effect {
        data object GoBack : Effect
        data class GoToBudget(val budgetId: Int) : Effect
        data class GoToYearPlan(val year: Int, val categoryId: Int?) : Effect
        /** Asks before creating an empty budget for [month]. */
        data class ConfirmCreateBudget(val year: Int, val month: Int) : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }
}
