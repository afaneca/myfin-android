package com.afaneca.myfin.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar
import java.util.TimeZone

/** How a category's spending compares with its plan; drives the five status colors. */
enum class SpendStatus { NONE, UNDER, ON_PLAN, OVER, WAY_OVER }

/** Spending within this share of the plan (or 1 currency unit) counts as on plan. */
private val ON_PLAN_TOLERANCE = BigDecimal("0.02")

/** Spending above this share of the plan counts as way over. */
private val WAY_OVER_RATIO = BigDecimal("1.25")

const val WAY_OVER_PERCENTAGE = 25

fun spendStatus(planned: BigDecimal, actual: BigDecimal): SpendStatus {
    if (planned.signum() <= 0 && actual.signum() <= 0) return SpendStatus.NONE
    if (planned.signum() <= 0) return SpendStatus.WAY_OVER
    val difference = actual - planned
    val tolerance = (planned * ON_PLAN_TOLERANCE).max(BigDecimal.ONE)
    if (difference.abs() <= tolerance) return SpendStatus.ON_PLAN
    if (difference.signum() < 0) return SpendStatus.UNDER
    return if (actual > planned * WAY_OVER_RATIO) SpendStatus.WAY_OVER else SpendStatus.OVER
}

/** Share of the year-to-date plan already spent; spending without a plan sorts first. */
fun YearSummaryCategory.spentRatio(): Double = when {
    plannedYtd.signum() > 0 -> actualYtd.divide(plannedYtd, 6, RoundingMode.HALF_UP).toDouble()
    actualYtd.signum() > 0 -> Double.POSITIVE_INFINITY
    else -> 0.0
}

private fun AnnualPlanMonth.isFuture(currentMonth: Int) = !isClosed && month != currentMonth

/** What is left to spend until December: the free amount plus the budgets of the months still to come. */
fun AnnualPlanCategory.remainingForYear(currentMonth: Int): BigDecimal =
    freeNow + months
        .filter { it.isFuture(currentMonth) }
        .fold(BigDecimal.ZERO) { sum, month -> sum + month.planned }

/** Months not yet closed, the current one included. */
fun AnnualPlanCategory.monthsLeft(): Int = months.count { !it.isClosed }

/** The remaining amount spread over the months left, or zero when nothing is left to spread. */
fun AnnualPlanCategory.perMonth(currentMonth: Int): BigDecimal {
    val remaining = remainingForYear(currentMonth)
    val monthsLeft = monthsLeft()
    if (monthsLeft == 0 || remaining.signum() <= 0) return BigDecimal.ZERO
    return remaining.divide(BigDecimal(monthsLeft), 2, RoundingMode.HALF_UP)
}

fun AnnualPlanCategory.plannedYear(): BigDecimal =
    months.fold(BigDecimal.ZERO) { sum, month -> sum + month.planned }

enum class AnnualAlert { EXCEEDED, NO_SLACK, FAST }

/** Whether a category already went over its year (budgets plus margin), is about to, or is spending fast. */
fun AnnualPlanCategory.annualAlert(currentMonth: Int): AnnualAlert? = when {
    spentYtd > envelope -> AnnualAlert.EXCEEDED
    remainingForYear(currentMonth).signum() < 0 || pace == AnnualPlanPace.RED -> AnnualAlert.NO_SLACK
    pace == AnnualPlanPace.AMBER -> AnnualAlert.FAST
    else -> null
}

/** Sort order used to show the categories that need attention first. */
fun AnnualPlanPace?.rank(): Int = when (this) {
    AnnualPlanPace.RED -> 0
    AnnualPlanPace.AMBER -> 1
    AnnualPlanPace.GREEN -> 2
    AnnualPlanPace.NONE -> 3
    null -> 4
}

data class LeftoverTransfer(
    val sourceCategoryId: Int,
    val destinationCategoryId: Int,
    val amount: BigDecimal,
)

/** Every transfer of leftovers between two categories, for one month or for the whole year. */
fun AnnualPlanDetails.transfers(month: Int? = null): List<LeftoverTransfer> = categories
    .flatMap { plan ->
        val items = if (month == null) {
            plan.receivedFrom
        } else {
            plan.months.firstOrNull { it.month == month }?.receivedFrom.orEmpty()
        }
        items.filter { it.amount.signum() > 0 }.map {
            LeftoverTransfer(it.categoryId, plan.id, it.amount)
        }
    }
    .sortedByDescending { it.amount }

/** Categories with a yearly margin that need attention, the most serious first. */
fun AnnualPlanDetails.watchedCategories(): List<Pair<AnnualPlanCategory, AnnualAlert>> = categories
    .mapNotNull { plan -> plan.annualAlert(currentMonth)?.let { plan to it } }
    .sortedBy { it.second.ordinal }

/** What the yearly plan says about one expense category of the monthly budget being viewed. */
data class BudgetRowAnnual(
    val year: Int,
    /** Month of the budget being viewed. */
    val month: Int,
    /** Whether that month is already closed for the yearly plan. */
    val isMonthClosed: Boolean,
    val currentMonth: Int,
    val plan: AnnualPlanCategory?,
    /** Year to date, for categories without a yearly margin. */
    val ytd: YearToDate?,
    /** Leftovers of this month sent to other categories (closed months only). */
    val sent: List<CategoryAmount>,
    /** Leftovers this month received from other categories (closed months only). */
    val received: List<CategoryAmount>,
    /** What left the budget this month (closed months, categories without a yearly margin). */
    val leftBudget: BigDecimal?,
    /** Configured share of the leftovers sent to each destination. */
    val rules: List<AnnualPlanRoute>,
) {
    data class YearToDate(val planned: BigDecimal, val actual: BigDecimal, val lastMonth: Int)

    val alert: AnnualAlert?
        get() = plan?.annualAlert(currentMonth)
}

/** Yearly plan data for each category of the monthly budget of [month]/[year], keyed by category id. */
data class BudgetAnnualRows(
    val year: Int,
    val month: Int,
    val categoryNames: Map<Int, String>,
    val rows: Map<Int, BudgetRowAnnual>,
)

private fun List<CategoryAmount>.mergeByCategory(): List<CategoryAmount> = groupBy { it.categoryId }
    .map { (id, items) -> CategoryAmount(id, items.fold(BigDecimal.ZERO) { sum, item -> sum + item.amount }) }
    .sortedByDescending { it.amount }

fun buildBudgetAnnualRows(
    year: Int,
    month: Int,
    plan: AnnualPlanDetails,
    summary: BudgetYearSummary?,
    config: AnnualPlanConfig?,
): BudgetAnnualRows {
    val isMonthClosed = month <= plan.closedMonths
    val plans = plan.categories.associateBy { it.id }
    val monthTransfers = if (isMonthClosed) plan.transfers(month) else emptyList()
    val leftMonth = plan.leftBudgetMonths.firstOrNull { it.month == month }
    val summaryById = summary?.categories.orEmpty().associateBy { it.id }
    val ids = plans.keys + summaryById.keys + config?.routes.orEmpty().map { it.sourceCategoryId }
    val rows = ids.associateWith { id ->
        val categoryPlan = plans[id]
        val ytdCategory = summaryById[id]
        BudgetRowAnnual(
            year = year,
            month = month,
            isMonthClosed = isMonthClosed,
            currentMonth = plan.currentMonth,
            plan = categoryPlan,
            ytd = if (categoryPlan == null && ytdCategory != null && summary != null) {
                BudgetRowAnnual.YearToDate(ytdCategory.plannedYtd, ytdCategory.actualYtd, summary.lastMonthToDate)
            } else {
                null
            },
            sent = monthTransfers
                .filter { it.sourceCategoryId == id }
                .map { CategoryAmount(it.destinationCategoryId, it.amount) }
                .mergeByCategory(),
            received = monthTransfers
                .filter { it.destinationCategoryId == id }
                .map { CategoryAmount(it.sourceCategoryId, it.amount) }
                .mergeByCategory(),
            leftBudget = if (categoryPlan != null) {
                null
            } else {
                leftMonth?.categories?.firstOrNull { it.categoryId == id }?.amount
            },
            rules = config?.routes.orEmpty().filter { it.sourceCategoryId == id },
        )
    }
    val names = summary?.categories.orEmpty().associate { it.id to it.name } +
        plan.categories.associate { it.id to it.name }
    return BudgetAnnualRows(year = year, month = month, categoryNames = names, rows = rows)
}

/** The income and expenses one month's budget plans. */
data class YearPlanMonth(val month: Int, val income: BigDecimal, val expenses: BigDecimal)

/**
 * Planned income and expenses added up from January to [month], and the share of the yearly margins up to then: the
 * margins are spread evenly over the year, a twelfth each month.
 */
data class YearPlanPoint(
    val month: Int,
    val income: BigDecimal,
    val expenses: BigDecimal,
    val margins: BigDecimal = BigDecimal.ZERO,
)

/**
 * The year's plan as a whole: the income the budgets plan, minus their expenses and the yearly margins,
 * since a margin is money the categories may still spend on top of their budgets. [months] has only the
 * months that have a budget, in order.
 */
data class YearPlanBalance(
    val months: List<YearPlanMonth>,
    val margins: BigDecimal,
) {
    val income: BigDecimal get() = months.fold(BigDecimal.ZERO) { sum, month -> sum + month.income }
    val expenses: BigDecimal get() = months.fold(BigDecimal.ZERO) { sum, month -> sum + month.expenses }
    val balance: BigDecimal get() = income - expenses - margins

    /** The running totals at each month with a budget, for the chart. */
    val runningTotals: List<YearPlanPoint>
        get() {
            var income = BigDecimal.ZERO
            var expenses = BigDecimal.ZERO
            return months.map {
                income += it.income
                expenses += it.expenses
                YearPlanPoint(
                    month = it.month,
                    income = income,
                    expenses = expenses,
                    margins = if (margins.signum() == 0) {
                        BigDecimal.ZERO
                    } else {
                        margins.multiply(BigDecimal(it.month)).divide(BigDecimal(12), 2, RoundingMode.HALF_UP)
                    },
                )
            }
        }

    /** The balance as a share of the planned income, or null without income. */
    val shareOfIncome: Int?
        get() = if (income.signum() > 0) {
            balance.multiply(BigDecimal(100)).divide(income, 0, RoundingMode.HALF_UP).toInt()
        } else {
            null
        }
}

/**
 * The plan of a year from its budgets, whose income and expenses are the planned ones while they are open, and the
 * yearly margins of [plan]. Null when no budget plans any income or expense.
 */
fun yearPlanBalance(budgets: List<Budget>, plan: AnnualPlanDetails?): YearPlanBalance? {
    val months = budgets
        .filter { it.month in 1..12 }
        .groupBy { it.month }
        .map { (month, monthBudgets) ->
            YearPlanMonth(
                month = month,
                income = monthBudgets.fold(BigDecimal.ZERO) { sum, budget -> sum + budget.income },
                expenses = monthBudgets.fold(BigDecimal.ZERO) { sum, budget -> sum + budget.expenses },
            )
        }
        .sortedBy { it.month }
    val margins = plan?.categories.orEmpty().fold(BigDecimal.ZERO) { sum, category -> sum + category.margin }
    val balance = YearPlanBalance(months = months, margins = margins)
    return balance.takeIf { it.income.signum() > 0 || it.expenses.signum() > 0 }
}

enum class YearActivityType { RULE, LEFT_BUDGET, MOVE }

/**
 * One line of the year's activity: surplus sent on by a rule, surplus that left the budget, or an amount moved by hand.
 * [destinationId] is null when the money left the budget, and [month] is 0 when a move has no date.
 */
data class YearActivityEntry(
    val key: String,
    val month: Int,
    val type: YearActivityType,
    val sourceId: Int,
    val destinationId: Int?,
    val amount: BigDecimal,
    /** Share of the surplus the rule sends, when the rule is known. */
    val percent: Int? = null,
    /** Seconds since the epoch, for moves. */
    val timestamp: Long? = null,
) {
    val categoryIds: List<Int> get() = listOfNotNull(sourceId, destinationId)
}

/** Month (1 to 12) of a time in seconds since the epoch. */
private fun monthOf(timestamp: Long, timeZone: TimeZone): Int =
    Calendar.getInstance(timeZone).apply { timeInMillis = timestamp * 1000 }.get(Calendar.MONTH) + 1

/**
 * The year's activity from its plan, newest month first: what each rule sent, what left the budget and what was moved
 * by hand. A move shows on both of its categories, so only its outgoing side is used.
 */
fun buildYearActivity(
    plan: AnnualPlanDetails,
    routes: List<AnnualPlanRoute> = emptyList(),
    timeZone: TimeZone = TimeZone.getDefault(),
): List<YearActivityEntry> {
    val percentOf = routes.associate { (it.sourceCategoryId to it.destinationCategoryId) to it.percent }
    val entries = mutableListOf<YearActivityEntry>()
    plan.categories.forEach { category ->
        category.months.forEach { month ->
            month.receivedFrom.filter { it.amount.signum() != 0 }.forEach { from ->
                entries += YearActivityEntry(
                    key = "rule-${month.month}-${from.categoryId}-${category.id}",
                    month = month.month,
                    type = YearActivityType.RULE,
                    sourceId = from.categoryId,
                    destinationId = category.id,
                    amount = from.amount,
                    percent = percentOf[from.categoryId to category.id],
                )
            }
        }
        category.account?.moves.orEmpty().filter { it.amount.signum() < 0 }.forEach { move ->
            entries += YearActivityEntry(
                key = "move-${move.id}",
                month = if (move.movedTimestamp > 0) monthOf(move.movedTimestamp, timeZone) else 0,
                type = YearActivityType.MOVE,
                sourceId = category.id,
                destinationId = move.categoryId,
                amount = move.amount.negate(),
                timestamp = move.movedTimestamp,
            )
        }
    }
    plan.leftBudgetMonths.forEach { month ->
        month.categories.filter { it.amount.signum() != 0 }.forEach { left ->
            entries += YearActivityEntry(
                key = "left-${month.month}-${left.categoryId}",
                month = month.month,
                type = YearActivityType.LEFT_BUDGET,
                sourceId = left.categoryId,
                destinationId = null,
                amount = left.amount,
            )
        }
    }
    return entries.sortedWith(
        compareByDescending<YearActivityEntry> { it.month }
            .thenByDescending { it.timestamp ?: 0L }
            .thenBy { it.key },
    )
}