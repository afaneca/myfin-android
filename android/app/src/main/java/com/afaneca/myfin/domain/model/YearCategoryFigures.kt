package com.afaneca.myfin.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

enum class YearPhase { NOT_STARTED, RUNNING, ENDED }

/** Where a year stands. [currentMonth] is the month in progress, or 0 when the year is not running. */
data class YearTime(val phase: YearPhase, val currentMonth: Int)

/**
 * Where [year] stands on [thisYear]/[thisMonth]. While the year runs, the plan's month in progress wins over the
 * phone's, so the screen agrees with the server around the turn of a month.
 */
fun yearTime(year: Int, plan: AnnualPlanDetails?, thisYear: Int, thisMonth: Int): YearTime = when {
    year < thisYear -> YearTime(YearPhase.ENDED, 0)
    year > thisYear -> YearTime(YearPhase.NOT_STARTED, 0)
    else -> YearTime(YearPhase.RUNNING, plan?.currentMonth?.takeIf { it in 1..12 } ?: thisMonth)
}

/** How spending compares with what the plan expected by now. */
enum class PlanGap { BELOW, ON_PLAN, ABOVE }

/** Differences smaller than one currency unit count as on plan. */
fun planGap(belowPlan: BigDecimal): PlanGap = when {
    belowPlan >= BigDecimal.ONE -> PlanGap.BELOW
    belowPlan <= BigDecimal.ONE.negate() -> PlanGap.ABOVE
    else -> PlanGap.ON_PLAN
}

enum class MonthStage { PAST, CURRENT, FUTURE }

/** One month of a category: its budget, if it has one, and what was spent. */
data class CategoryMonth(
    val month: Int,
    val stage: MonthStage,
    val hasBudget: Boolean,
    val planned: BigDecimal,
    val spent: BigDecimal,
) {
    /** What is left of the month's budget; negative when it was overspent. */
    val left: BigDecimal get() = planned - spent

    /** Share of the month's budget already spent, from 0 to 1. */
    val spentShare: Float get() = share(spent, planned)
}

internal fun share(part: BigDecimal, whole: BigDecimal): Float = when {
    whole.signum() > 0 -> part.divide(whole, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    part.signum() > 0 -> 1f
    else -> 0f
}

private fun stageOf(month: Int, time: YearTime): MonthStage = when (time.phase) {
    YearPhase.ENDED -> MonthStage.PAST
    YearPhase.NOT_STARTED -> MonthStage.FUTURE
    YearPhase.RUNNING -> when {
        month < time.currentMonth -> MonthStage.PAST
        month == time.currentMonth -> MonthStage.CURRENT
        else -> MonthStage.FUTURE
    }
}

/** The month in progress, when its budget plans or spent something for the category: an empty line is no budget. */
internal fun List<CategoryMonth>.currentWithBudget(): CategoryMonth? = firstOrNull {
    it.stage == MonthStage.CURRENT && it.hasBudget && (it.planned.signum() > 0 || it.spent.signum() > 0)
}

/** The twelve months of a category with a yearly margin. A month without a budget plans nothing. */
fun AnnualPlanCategory.categoryMonths(time: YearTime): List<CategoryMonth> = (1..12).map { month ->
    val data = months.firstOrNull { it.month == month }
    val hasBudget = data?.hasBudget == true
    CategoryMonth(
        month = month,
        stage = stageOf(month, time),
        hasBudget = hasBudget,
        planned = if (hasBudget) data.planned else BigDecimal.ZERO,
        spent = data?.actual ?: BigDecimal.ZERO,
    )
}

/**
 * Without a yearly margin: how far the year's spending is below its budgets so far (negative when above), or null
 * when nothing was budgeted or spent. With a margin the pace says it instead, so this is null.
 */
val CategoryFigures.budgetGap: BigDecimal?
    get() = when {
        hasMargin -> null
        plannedYear.signum() == 0 && spentYear.signum() == 0 -> null
        else -> plannedYear - spentYear
    }

/** Without yearly margins: how far the year's spending is below its budgets so far; negative when above. */
val YearSummaryTotals.budgetGap: BigDecimal
    get() = plannedYtd - actualYtd

/**
 * What is left of the year: until December with a margin, the budgets so far less what was spent without one;
 * negative when over, null when nothing was budgeted or spent. Out of [CategoryFigures.plannedYear].
 */
val CategoryFigures.yearRemaining: BigDecimal?
    get() = when {
        plannedYear.signum() == 0 && spentYear.signum() == 0 -> null
        else -> untilDecember ?: (plannedYear - spentYear)
    }

enum class MonthPace { ON_TRACK, FAST }

/** How much leeway, in share of the month, spending may run ahead of the days gone before it counts as fast. */
private const val MONTH_PACE_SLACK = 0.05

/** The first days of a month say too little about its pace. */
private const val MONTH_PACE_FIRST_DAY = 8

/** Once nearly all of the month's budget is spent, the pace adds nothing to what is left. */
private const val MONTH_PACE_MAX_SPENT = 0.95

/**
 * This month's pace: on track while the share of the budget spent stays within five points of the share of the
 * month gone, fast beyond. None without a budget this month, in its first seven days, once 95% of it is spent,
 * or outside it.
 */
fun CategoryMonth?.pace(dayOfMonth: Int, daysInMonth: Int): MonthPace? {
    val month = this ?: return null
    if (month.stage != MonthStage.CURRENT || month.planned.signum() <= 0 || month.left.signum() < 0) return null
    val spentShare = month.spent.toDouble() / month.planned.toDouble()
    if (dayOfMonth < MONTH_PACE_FIRST_DAY || spentShare >= MONTH_PACE_MAX_SPENT - 1e-9) return null
    val monthGone = dayOfMonth.toDouble() / daysInMonth
    return if (spentShare <= monthGone + MONTH_PACE_SLACK + 1e-9) MonthPace.ON_TRACK else MonthPace.FAST
}

/** Whether the server estimated some of the year's budgets from the last one, for months without a budget yet. */
val AnnualPlanCategory.hasEstimatedMonths: Boolean
    get() = months.any { it.isEstimate }

/** The twelve months of a category without a yearly margin. */
fun YearSummaryCategory.categoryMonths(time: YearTime): List<CategoryMonth> = (1..12).map { month ->
    val data = months.firstOrNull { it.month == month }
    val hasBudget = data?.hasBudget == true
    CategoryMonth(
        month = month,
        stage = stageOf(month, time),
        hasBudget = hasBudget,
        planned = if (hasBudget) data.planned else BigDecimal.ZERO,
        spent = data?.actual ?: BigDecimal.ZERO,
    )
}

/**
 * The figures a category shows on the Year to date screen and in its details.
 * For a category with a yearly margin, [untilDecember], [perMonth] and [belowPlan] are set; without one they are null
 * and [status] compares the year's spending with its budgets so far.
 */
data class CategoryFigures(
    val time: YearTime,
    /** The month in progress, when the year runs and that month has a budget. */
    val month: CategoryMonth?,
    val spentYear: BigDecimal,
    /** Budgets plus margin, moves and what was received for a category with a margin; the budgets so far otherwise. */
    val plannedYear: BigDecimal,
    val untilDecember: BigDecimal?,
    /** Months not yet closed, the current one included. */
    val monthsLeft: Int,
    val perMonth: BigDecimal?,
    /** What the plan expected to be spent by now minus what was spent: positive when spending is below plan. */
    val belowPlan: BigDecimal?,
    val status: SpendStatus,
    /** Without a yearly margin: the budgets of the whole year, or null when the year has none. */
    val fullYearBudget: BigDecimal? = null,
) {
    val hasMargin: Boolean get() = untilDecember != null

    /**
     * What is left of the year: until December with the margin for a category that has one. Without one, of the
     * budgets so far while the year runs, and of the year's budgets before and after it.
     */
    val yearLeft: BigDecimal?
        get() = untilDecember ?: when {
            time.phase != YearPhase.RUNNING -> fullYearBudget?.let { it - spentYear }
            plannedYear.signum() == 0 && spentYear.signum() == 0 -> null
            else -> plannedYear - spentYear
        }

    /** Without a margin, before December the year can only be measured against its budgets so far. */
    val isSoFar: Boolean get() = !hasMargin && time.phase == YearPhase.RUNNING && time.currentMonth in 1..11

    /** What the year's figure is measured against: budgets plus margin and moves, or the year's budgets. */
    val yearBudget: BigDecimal get() = fullYearBudget ?: plannedYear

    /** Share of the year already spent, from 0 to 1. */
    val yearSpentShare: Float get() = share(spentYear, plannedYear)
}

fun AnnualPlanCategory.figures(time: YearTime): CategoryFigures {
    val currentMonth = time.currentMonth
    val remaining = remainingForYear(currentMonth)
    val monthsLeft = if (time.phase == YearPhase.ENDED) 0 else months.count { !it.isClosed }
    return CategoryFigures(
        time = time,
        month = categoryMonths(time).currentWithBudget(),
        spentYear = spentYtd,
        plannedYear = envelope,
        untilDecember = remaining,
        monthsLeft = monthsLeft,
        // With one month left a monthly pace would only repeat what is left until December.
        perMonth = if (monthsLeft > 1 && remaining.signum() > 0) {
            remaining.divide(BigDecimal(monthsLeft), 2, RoundingMode.HALF_UP)
        } else {
            null
        },
        // The server gives no pace when no months are left to pace (December, or outside the year).
        belowPlan = if (time.phase == YearPhase.NOT_STARTED || pace == AnnualPlanPace.NONE) null else expectedToDate - spentYtd,
        status = spendStatus(expectedToDate, spentYtd),
    )
}

fun YearSummaryCategory.figures(time: YearTime): CategoryFigures = CategoryFigures(
    time = time,
    month = categoryMonths(time).currentWithBudget(),
    spentYear = actualYtd,
    plannedYear = plannedYtd,
    untilDecember = null,
    monthsLeft = 0,
    perMonth = null,
    belowPlan = null,
    status = if (isExcludedFromBudgets) SpendStatus.NONE else spendStatus(plannedYtd, actualYtd),
    fullYearBudget = months.filter { it.hasBudget }.fold(BigDecimal.ZERO) { sum, month -> sum + month.planned }
        .takeIf { it.signum() > 0 },
)

/** Percentage spent above the plan, for categories over it; null when nothing was planned. */
fun overPlanPercent(planned: BigDecimal, spent: BigDecimal): Int? =
    if (planned.signum() > 0 && spent > planned) {
        (spent - planned).multiply(BigDecimal(100)).divide(planned, 0, RoundingMode.HALF_UP).toInt()
    } else {
        null
    }

/**
 * How a category's money left until December adds up. [other] holds what the plan's own rules changed that the other
 * lines don't show, so the lines always add up to [total].
 */
data class RemainingBreakdown(
    val budgets: BigDecimal,
    val margin: BigDecimal,
    val spent: BigDecimal,
    val received: BigDecimal,
    val sent: BigDecimal,
    val leftBudget: BigDecimal,
    val moved: BigDecimal,
    val other: BigDecimal,
    val total: BigDecimal,
)

fun AnnualPlanCategory.remainingBreakdown(currentMonth: Int): RemainingBreakdown {
    val budgets = plannedYear()
    val received = account?.received ?: received
    val sent = account?.routedOut ?: routedOut
    val leftBudget = account?.leftBudget ?: BigDecimal.ZERO
    val moved = account?.moves.orEmpty().fold(BigDecimal.ZERO) { sum, move -> sum + move.amount }
    val total = remainingForYear(currentMonth)
    val known = budgets + margin - spentYtd + received - sent - leftBudget + moved
    return RemainingBreakdown(
        budgets = budgets,
        margin = margin,
        spent = spentYtd,
        received = received,
        sent = sent,
        leftBudget = leftBudget,
        moved = moved,
        other = total - known,
        total = total,
    )
}

/** The top of the Year to date screen: money left until December over the categories with a margin, and how many of them are below or above plan. */
data class YearOverview(
    val total: BigDecimal,
    val categories: Int,
    val below: Int,
    val above: Int,
)

fun yearOverview(plan: AnnualPlanDetails, time: YearTime): YearOverview {
    val figures = plan.categories.map { it.figures(time) }
    val gaps = figures.mapNotNull { it.belowPlan?.let(::planGap) }
    return YearOverview(
        total = figures.fold(BigDecimal.ZERO) { sum, item -> sum + (item.untilDecember ?: BigDecimal.ZERO) },
        categories = figures.size,
        below = gaps.count { it == PlanGap.BELOW },
        above = gaps.count { it == PlanGap.ABOVE },
    )
}

/** Without yearly margins: spending against the budgets so far, and how many categories are below or above them. */
fun yearOverview(summary: BudgetYearSummary): YearOverview {
    val statuses = summary.categories
        .filterNot { it.isExcludedFromBudgets }
        .map { spendStatus(it.plannedYtd, it.actualYtd) }
    return YearOverview(
        total = summary.totals.actualYtd,
        categories = statuses.size,
        below = statuses.count { it == SpendStatus.UNDER },
        above = statuses.count { it == SpendStatus.OVER || it == SpendStatus.WAY_OVER },
    )
}

/** The short note under a category with a yearly margin in the list. */
sealed interface MarginNote {
    /** The surplus goes to [destinationIds]; [percent] is set when there is a single destination. */
    data class Sends(val percent: Int?, val destinationIds: List<Int>) : MarginNote
    data class Receives(val sourceIds: List<Int>) : MarginNote
    data object SurplusLeaves : MarginNote
    data class PerMonth(val amount: BigDecimal) : MarginNote
}

fun AnnualPlanCategory.marginNote(routes: List<AnnualPlanRoute>, figures: CategoryFigures): MarginNote? {
    val outgoing = routes.filter { it.sourceCategoryId == id }
    if (outgoing.isNotEmpty()) {
        return MarginNote.Sends(
            percent = outgoing.singleOrNull()?.percent,
            destinationIds = outgoing.map { it.destinationCategoryId },
        )
    }
    val sources = (routes.filter { it.destinationCategoryId == id }.map { it.sourceCategoryId } +
        receivedFrom.map { it.categoryId }).distinct()
    if (sources.isNotEmpty()) return MarginNote.Receives(sources)
    if (!keepsSurplus) return MarginNote.SurplusLeaves
    return figures.perMonth?.let { MarginNote.PerMonth(it) }
}

/** The id of the budget of [month]/[year], if there is one. */
fun List<Budget>.budgetIdFor(year: Int, month: Int): Int? = firstOrNull { it.year == year && it.month == month }?.id
