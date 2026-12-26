package com.afaneca.myfin.ui.goals.details

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MilestoneTrackTest {
    // A 400 wide track puts the points at 100, 200, 300 and 400; each point is 28 wide with a gap of 4 before it.
    private val width = 400f
    private val radius = 14f
    private val gap = 4f

    private fun fill(progress: Float) = milestoneFillPosition(progress, width, radius, gap)

    @Test
    fun anEmptyGoalHasNoFill() {
        assertEquals(0f, fill(0f), 0.001f)
    }

    @Test
    fun theFirstStretchRunsFromTheStartToJustBeforeTheFirstPoint() {
        assertEquals(41f, fill(0.125f), 0.001f) // half of 0..82
        assertTrue(fill(0.2499f) < 100f - radius)
    }

    @Test
    fun almostReachingAMilestoneStopsBeforeItsPoint() {
        val at48 = fill(0.48f)
        assertTrue("48% ends at $at48, before the 50% point", at48 <= 200f - radius - gap)
        assertTrue(at48 > 100f + radius)
    }

    @Test
    fun aStretchBetweenTwoPointsStartsAtThePreviousPointsEdge() {
        assertEquals(114f, fill(0.25f), 0.001f)
        assertEquals(148f, fill(0.375f), 0.001f) // half of 114..182
        assertEquals(214f, fill(0.5f), 0.001f)
    }

    @Test
    fun theFillGrowsWithProgress() {
        val positions = (0..100).map { fill(it / 100f) }
        assertEquals(positions, positions.sorted())
    }

    @Test
    fun aFundedGoalFillsTheWholeTrack() {
        assertEquals(width, fill(1f), 0.001f)
    }
}
