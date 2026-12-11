package com.afaneca.myfin.ui.flows

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.budgets.budgetTransaction
import com.afaneca.myfin.domain.model.BalanceDigest
import com.afaneca.myfin.domain.model.MonthBudgetSummary
import com.afaneca.myfin.testing.ComposeFlowTest
import com.afaneca.myfin.ui.dashboard.DashboardContent
import com.afaneca.myfin.ui.dashboard.DashboardContract
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalMaterial3Api::class)
class DashboardNavigationUiTest : ComposeFlowTest() {
    private val clicks = mutableListOf<String>()

    @Test fun cardsAndActionsInvokeTheirOwnDestinations() {
        dashboard(planned = "500")

        listOf("December budget", "Net worth", "View all").forEach { label ->
            compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(label, ignoreCase = true))
            compose.onNode(hasText(label, ignoreCase = true) and hasClickAction()).performClick()
        }
        compose.onNodeWithContentDescription("Add transaction")
            .assertTouchHeightIsEqualTo(56.dp)
            .performClick()

        compose.runOnIdle {
            assertEquals(listOf("budget", "accounts", "transactions", "add"), clicks)
        }
    }

    @Test fun monthWithoutABudgetLinksToTheBudgetsList() {
        dashboard(planned = "0")

        compose.onNodeWithText("Go to budgets").performClick()
        compose.runOnIdle { assertEquals(listOf("budgets"), clicks) }
    }

    @Test fun netWorthCardIncludesTheBalanceBreakdown() {
        dashboard(planned = "500")

        listOf("€18,540.50", "Op. funds", "€8,420.50", "Investing", "€12,300.00", "Debt", "- €2,180.00")
            .forEach { compose.onNodeWithText(it, useUnmergedTree = true).assertIsDisplayed() }
    }

    private fun dashboard(planned: String) = content {
        DashboardContent(
            uiState = DashboardContract.MainState(
                balanceDigest = BalanceDigest(
                    netWorth = "18540.5".toBigDecimal(),
                    operatingFunds = "8420.5".toBigDecimal(),
                    investing = "12300".toBigDecimal(),
                    debt = "-2180".toBigDecimal(),
                ),
                accountCount = 5,
                recentTransactions = listOf(budgetTransaction()),
                monthBudget = MonthBudgetSummary(
                    month = 12, year = 2026, daysLeft = 20,
                    planned = planned.toBigDecimal(), spent = "200".toBigDecimal(),
                ),
            ),
            onAddTransactionClicked = { clicks += "add" },
            onTransactionsClicked = { clicks += "transactions" },
            onAccountsClicked = { clicks += "accounts" },
            onBudgetsClicked = { clicks += "budgets" },
            onMonthBudgetClicked = { clicks += "budget" },
        )
    }
}
