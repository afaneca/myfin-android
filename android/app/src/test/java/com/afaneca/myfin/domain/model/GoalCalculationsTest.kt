package com.afaneca.myfin.domain.model

import com.afaneca.myfin.testing.goal
import java.math.BigDecimal
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoalCalculationsTest {
    private val zone = TimeZone.getTimeZone("Europe/Lisbon")

    private fun millis(year: Int, month: Int, day: Int) = Calendar.getInstance(zone).apply {
        clear()
        set(year, month - 1, day)
    }.timeInMillis

    @Test fun monthsAreRoundedUpLikeTheWebApp() {
        val now = millis(2026, 12, 25)
        assertEquals(7, monthsUntil(millis(2027, 7, 1) / 1000, now, zone))
        assertEquals(7, monthsUntil(millis(2027, 7, 25) / 1000, now, zone))
        assertEquals(8, monthsUntil(millis(2027, 7, 26) / 1000, now, zone))
    }

    @Test fun aDueDateSoonOrPastCountsAsOneMonth() {
        val now = millis(2026, 12, 25)
        assertEquals(1, monthsUntil(millis(2026, 12, 31) / 1000, now, zone))
        assertEquals(1, monthsUntil(millis(2026, 1, 1) / 1000, now, zone))
    }

    @Test fun monthlyAmountIsTheRemainderOverTheMonthsRoundedUpToAWholeUnit() {
        val now = millis(2026, 12, 25)
        // 2 350 left over 7 months is 335.71 a month.
        assertEquals(
            BigDecimal("336"),
            monthlyAmountNeeded(BigDecimal("2350"), millis(2027, 7, 1) / 1000, now, zone),
        )
        assertNull(monthlyAmountNeeded(BigDecimal.ZERO, millis(2027, 7, 1) / 1000, now, zone))
    }

    @Test fun aGoalIsPastDueFromItsDueDateOn() {
        val due = 1_800_000_000L
        assertEquals(false, isPastDue(due, nowMillis = due * 1000 - 1))
        assertEquals(true, isPastDue(due, nowMillis = due * 1000))
        assertEquals(true, isPastDue(due, nowMillis = due * 1000 + 86_400_000))
    }

    @Test fun theNextMilestoneIsTheFirstOneNotReached() {
        val target = BigDecimal("1000")
        assertEquals(25, nextMilestone(BigDecimal.ZERO, target))
        assertEquals(50, nextMilestone(BigDecimal("480"), target))
        assertEquals(75, nextMilestone(BigDecimal("500"), target))
        assertEquals(100, nextMilestone(BigDecimal("999.99"), target))
        assertNull(nextMilestone(BigDecimal("1000"), target))
        assertNull(nextMilestone(BigDecimal("1200"), target))
    }

    @Test fun amountToGoIsRoundedUpToAWholeUnit() {
        val target = BigDecimal("1000")
        assertEquals(BigDecimal("20"), amountToMilestone(BigDecimal("480"), target, 50))
        assertEquals(BigDecimal("21"), amountToMilestone(BigDecimal("479.50"), target, 50))
        assertEquals(BigDecimal("1"), amountToMilestone(BigDecimal("999.99"), target, 100))
        assertEquals(BigDecimal("0"), amountToMilestone(BigDecimal("1200"), target, 100))
    }

    @Test fun progressFractionIsExactAndClamped() {
        assertEquals(0.48f, progressFraction(BigDecimal("480"), BigDecimal("1000")), 0.0001f)
        assertEquals(1f, progressFraction(BigDecimal("1500"), BigDecimal("1000")), 0f)
        assertEquals(0f, progressFraction(BigDecimal("10"), BigDecimal.ZERO), 0f)
    }

    @Test fun rankFollowsPriorityThenAge() {
        val goals = listOf(goal(1, priority = 100), goal(2, priority = 50), goal(3, priority = 10))
        val rank = goalRank(goals, goalId = 3, priority = 60)
        assertEquals(2, rank.position)
        assertEquals(3, rank.total)
    }

    @Test fun aNewGoalGoesAfterOlderGoalsWithTheSamePriority() {
        val goals = listOf(goal(1, name = "Holiday", priority = 50), goal(2, priority = 10))
        val rank = goalRank(goals, goalId = null, priority = 50)
        assertEquals(2, rank.position)
        assertEquals(3, rank.total)
    }

    @Test fun anOlderGoalGoesBeforeANewerOneWithTheSamePriority() {
        val goals = listOf(goal(1, priority = 50), goal(5, name = "Newer", priority = 50))
        assertEquals(1, goalRank(goals, goalId = 1, priority = 50).position)
        assertEquals(2, goalRank(goals, goalId = 5, priority = 50).position)
    }

    @Test fun archivedGoalsDoNotCount() {
        val goals = listOf(goal(1, priority = 100, isArchived = true), goal(2, priority = 10))
        assertEquals(GoalRank(position = 1, total = 2), goalRank(goals, goalId = null, priority = 20))
        assertEquals(1, goalRank(goals, goalId = 1, priority = 100, isArchived = true).total)
    }

    @Test fun progressIsRoundedDownSoOnlyAFundedGoalShowsAHundred() {
        assertEquals(99, progressPercent(BigDecimal("999.99"), BigDecimal("1000")))
        assertEquals(100, progressPercent(BigDecimal("1200"), BigDecimal("1000")))
        assertEquals(0, progressPercent(BigDecimal("10"), BigDecimal.ZERO))
    }

    @Test fun defaultsFollowTheApiRuleForGoalsWithoutIconOrColour() {
        val old = goal(id = 9, iconKey = null, colorGradient = null)
        assertEquals("goal", old.displayIconKey)
        assertEquals("teal-color", old.displayColorGradient)
    }
}
