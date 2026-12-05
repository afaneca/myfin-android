package com.afaneca.myfin.ui.budgets

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetsContractTest {

    @Test
    fun initialStateDoesNotShowEmptyState() {
        assertFalse(BudgetsContract.MainState().shouldShowEmptyState)
    }

    @Test
    fun completedEmptyResultShowsEmptyState() {
        val state = BudgetsContract.MainState(items = emptyList())

        assertTrue(state.shouldShowEmptyState)
    }

    @Test
    fun emptyResultDoesNotShowWhileRefreshing() {
        val state = BudgetsContract.MainState(
            isRefreshing = true,
            items = emptyList(),
        )

        assertFalse(state.shouldShowEmptyState)
    }
}
