package com.afaneca.myfin.ui.budgets

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.*
import com.afaneca.myfin.budgets.*
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.ui.budgets.details.BudgetDetailsScreen
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.*
import org.junit.Test

class BudgetDetailsScreenUiTest : BudgetUiTest() {
    private fun show(gateway: FakeBudgetGateway, transactions: () -> Unit = {}) {
        val vm = own(gateway.detailsViewModel())
        content { BudgetDetailsScreen(42, "EUR", {}, { _, _, _ -> }, transactions, vm) }
    }

    @Test fun descriptionEditorSavesTheDraftAndRefreshesTheVisibleDescription() {
        val gateway = FakeBudgetGateway()
        show(gateway)
        compose.onNodeWithText("Monthly plan").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("Updated monthly notes")
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Updated monthly notes").assertIsDisplayed()
        compose.runOnIdle { assertEquals("Updated monthly notes", gateway.updates.single().observations) }
    }

    @Test fun statusActionClosesAndReopensTheBudget() {
        val gateway = FakeBudgetGateway()
        show(gateway)
        compose.onNodeWithText("Close budget").performScrollTo().performClick()
        compose.onNodeWithText("Close budget").assertDoesNotExist()
        // The shared button ignores a second tap within half a second.
        Thread.sleep(600)
        compose.onNodeWithText("Reopen budget").performScrollTo().performClick()
        compose.onNodeWithText("Close budget").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(42 to false, 42 to true), gateway.statusUpdates) }
    }

    @Test fun transactionCardRunsTheScreenNavigationEffect() {
        var navigated = false
        show(FakeBudgetGateway()) { navigated = true }
        compose.onNodeWithText("Transactions").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(navigated) }
    }

    @Test fun loadingOverlayDisappearsAndARequestFailureShowsAnError() {
        val pending = CompletableDeferred<Result<BudgetDetails, DomainError>>()
        val gateway = FakeBudgetGateway().apply { detailsResponse = { pending.await() } }
        show(gateway)
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
        compose.runOnIdle { pending.complete(Result.Error(DomainError.Network)) }
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
        compose.onNodeWithText("Something went wrong. Please try again.").assertIsDisplayed()
    }
}
