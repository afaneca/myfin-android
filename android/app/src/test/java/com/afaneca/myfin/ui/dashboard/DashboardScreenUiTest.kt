package com.afaneca.myfin.ui.dashboard

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import com.afaneca.myfin.budgets.FakeBudgetGateway
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.GetAccountsUseCase
import com.afaneca.myfin.domain.usecase.GetMonthBudgetSummaryUseCase
import com.afaneca.myfin.domain.usecase.GetTransactionListByPageUseCase
import com.afaneca.myfin.domain.usecase.ObserveBalanceDigestUseCase
import com.afaneca.myfin.testing.ComposeFlowTest
import com.afaneca.myfin.testing.FakeAccounts
import com.afaneca.myfin.testing.FakeStats
import com.afaneca.myfin.testing.FakeTransactions
import com.afaneca.myfin.testing.monthlyCategory
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Test

@OptIn(ExperimentalMaterial3Api::class)
class DashboardScreenUiTest : ComposeFlowTest() {
    @Test fun savedTransactionUpdatesTheBudgetAndConfirmsIt() {
        val accounts = FakeAccounts()
        val stats = FakeStats()
        val saved = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
        val viewModel = own(
            DashboardViewModel(
                GetAccountsUseCase(accounts),
                GetTransactionListByPageUseCase(FakeTransactions()),
                GetMonthBudgetSummaryUseCase(stats, FakeBudgetGateway()),
                com.afaneca.myfin.domain.usecase.GetFavoriteCategoriesUseCase(com.afaneca.myfin.testing.FakeAnnualPlanGateway()),
                com.afaneca.myfin.domain.usecase.GetAnnualPlanningEnabledUseCase(com.afaneca.myfin.testing.FakeAnnualPlanGateway()),
                ObserveBalanceDigestUseCase(accounts),
            ),
        )
        content {
            DashboardScreen(
                viewModel = viewModel,
                openNavigationDrawer = {},
                goToSettings = {},
                goToAddTransaction = {},
                goToTransactions = {},
                goToAccounts = {},
                goToBudgets = {},
                goToBudgetDetails = {},
                goToBudgetYear = {},
                goToYearCategory = { _, _ -> },
                transactionAddedEvents = saved,
            )
        }
        compose.onNodeWithText("€300.00", useUnmergedTree = true).assertIsDisplayed()

        stats.monthResponse = {
            Result.Success(listOf(monthlyCategory(planned = "500", spent = "260")))
        }
        compose.runOnIdle { saved.tryEmit(false) }

        compose.onNodeWithText("€240.00", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Transaction added").assertIsDisplayed()
    }
}
