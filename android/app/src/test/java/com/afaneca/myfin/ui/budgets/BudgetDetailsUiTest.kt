package com.afaneca.myfin.ui.budgets

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import com.afaneca.myfin.budgets.*
import com.afaneca.myfin.ui.budgets.categories.BudgetCategoryFilter
import com.afaneca.myfin.ui.budgets.details.BudgetDetailsContent
import com.afaneca.myfin.ui.budgets.details.BudgetDetailsContract
import com.afaneca.myfin.ui.theme.AppTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [35], qualifiers = "en-rUS")
class BudgetDetailsUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun summaryCardsOpenTheExpectedDestinations() {
        val requests = mutableListOf<Triple<Boolean, Int?, BudgetCategoryFilter>>()
        var transactionClicks = 0
        compose.setContent {
            AppTheme(dynamicColor = false) {
                BudgetDetailsContent(
                    uiState = BudgetDetailsContract.MainState(budget = budgetDetails()), currency = "EUR",
                    onDescriptionEditClicked = {}, onBudgetStatusClicked = {},
                    onViewAllCategoriesClicked = { expenses, id, filter -> requests += Triple(expenses, id, filter) },
                    onTransactionsClicked = { transactionClicks++ },
                )
            }
        }
        compose.onNodeWithText("Transactions").performScrollTo().performClick()
        compose.onNodeWithText("Over budget").performScrollTo().performClick()
        compose.onNodeWithText("Under budget").performScrollTo().performClick()
        compose.onNodeWithText("Categories", substring = false).performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(1, transactionClicks)
            assertEquals(listOf(BudgetCategoryFilter.OVER_BUDGET, BudgetCategoryFilter.UNDER_BUDGET,
                BudgetCategoryFilter.ALL), requests.map { it.third })
            assertTrue(requests.all { it.first && it.second == null })
        }
    }

    @Test fun selectedIncomeTabIsRestoredAndPreservedByFilteredNavigation() {
        val restoration = StateRestorationTester(compose)
        var selectedExpenses: Boolean? = null
        restoration.setContent {
            AppTheme(dynamicColor = false) {
                BudgetDetailsContent(
                    uiState = BudgetDetailsContract.MainState(budget = budgetDetails()), currency = "EUR",
                    onDescriptionEditClicked = {}, onBudgetStatusClicked = {},
                    onViewAllCategoriesClicked = { expenses, _, _ -> selectedExpenses = expenses },
                    onTransactionsClicked = {},
                )
            }
        }
        compose.onNode(hasText("Income") and hasClickAction()).performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Under budget").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(false, selectedExpenses) }
    }

    @Test fun statusCardShowsOnlyTheValidActionForAClosedBudgetInDarkTheme() {
        var clicked = false
        compose.setContent {
            AppTheme(darkTheme = true, dynamicColor = false) {
                BudgetDetailsContent(
                    uiState = BudgetDetailsContract.MainState(budget = budgetDetails(isOpen = false)), currency = "EUR",
                    onDescriptionEditClicked = {}, onBudgetStatusClicked = { clicked = true },
                    onViewAllCategoriesClicked = { _, _, _ -> }, onTransactionsClicked = {},
                )
            }
        }
        compose.onNodeWithText("Close budget").assertDoesNotExist()
        compose.onNodeWithText("Reopen budget").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(clicked) }
    }
    @OptIn(ExperimentalTestApi::class)
    @Test fun actionsRemainReachableWithLargeTextAcrossPhoneTabletAndLandscapeSizes() {
        val size = mutableStateOf(DpSize(360.dp, 800.dp))
        compose.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(size.value) then DeviceConfigurationOverride.FontScale(1.5f),
            ) {
                AppTheme(dynamicColor = false) {
                    BudgetDetailsContent(
                        uiState = BudgetDetailsContract.MainState(budget = budgetDetails()), currency = "EUR",
                        onDescriptionEditClicked = {}, onBudgetStatusClicked = {},
                        onViewAllCategoriesClicked = { _, _, _ -> }, onTransactionsClicked = {},
                    )
                }
            }
        }
        listOf(DpSize(360.dp, 800.dp), DpSize(840.dp, 900.dp), DpSize(840.dp, 400.dp)).forEach { dimensions ->
            compose.runOnIdle { size.value = dimensions }
            compose.onNodeWithText("Under budget").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Close budget").performScrollTo().assertIsDisplayed()
        }
    }

}
