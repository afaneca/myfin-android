package com.afaneca.myfin.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar
import java.util.TimeZone

/**
 * Whole months from [nowMillis] to the due day, rounded up and at least 1, as the web app counts them.
 * A due day already past counts as one month.
 */
fun monthsUntil(
    dueDateSeconds: Long,
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
): Int {
    val dueMillis = dueDateSeconds * 1000
    if (dueMillis <= nowMillis) return 1
    val now = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
    val due = Calendar.getInstance(timeZone).apply { timeInMillis = dueMillis }
    val wholeMonths = (due.get(Calendar.YEAR) - now.get(Calendar.YEAR)) * 12 +
        (due.get(Calendar.MONTH) - now.get(Calendar.MONTH))
    val anchor = (now.clone() as Calendar).apply { add(Calendar.MONTH, wholeMonths) }
    val months = if (due.timeInMillis > anchor.timeInMillis) wholeMonths + 1 else wholeMonths
    return months.coerceAtLeast(1)
}

/** What has to be saved each month to reach [remaining] by the due day, in whole currency units. */
fun monthlyAmountNeeded(
    remaining: BigDecimal,
    dueDateSeconds: Long,
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
): BigDecimal? {
    if (remaining <= BigDecimal.ZERO) return null
    val months = monthsUntil(dueDateSeconds, nowMillis, timeZone)
    return remaining.divide(BigDecimal(months), 0, RoundingMode.CEILING)
}

/** Where a goal sits in the funding order of the active goals. */
data class GoalRank(
    val position: Int,
    val total: Int,
    /** The oldest other goal with the same priority, if any. */
    val tiedWith: Goal? = null,
) {
    /** On a tie the older goal goes first. A new goal is always the newest. */
    fun tiedGoalGoesFirst(goalId: Int?): Boolean {
        val tie = tiedWith ?: return false
        return goalId == null || tie.id < goalId
    }
}

/**
 * Ranks a goal with [priority] among [goals], which the API sorts by priority (higher first), then by id.
 * [goalId] is null for a goal not saved yet, which goes after the existing goals of the same priority.
 * An archived goal doesn't count towards the total.
 */
fun goalRank(goals: List<Goal>, goalId: Int?, priority: Int, isArchived: Boolean = false): GoalRank {
    val others = goals.filter { !it.isArchived && it.id != goalId }
    val earlier = others.count { other ->
        other.priority > priority ||
            (other.priority == priority && (goalId == null || other.id < goalId))
    }
    return GoalRank(
        position = earlier + 1,
        total = others.size + if (isArchived) 0 else 1,
        tiedWith = others.filter { it.priority == priority }.minByOrNull { it.id },
    )
}
