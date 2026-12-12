package com.afaneca.myfin.ui.budgets

import android.view.View
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.afaneca.myfin.budgets.BudgetUiTest
import com.afaneca.myfin.budgets.budgetDetails
import com.afaneca.myfin.ui.budgets.details.BudgetDetailsContent
import com.afaneca.myfin.ui.budgets.details.BudgetDetailsContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@Config(qualifiers = "pt-rPT-w360dp-h740dp-mdpi")
class BudgetDetailsLayoutUiTest : BudgetUiTest() {
    private lateinit var view: View

    private fun show() = content {
        view = LocalView.current
        BudgetDetailsContent(
            uiState = BudgetDetailsContract.MainState(budget = budgetDetails()),
            currency = "USD",
            onDescriptionEditClicked = {},
            onBudgetStatusClicked = {},
            onViewAllCategoriesClicked = { _, _, _ -> },
            onTransactionsClicked = {},
        )
    }

    @Test fun theStatusButtonScrollsClearOfTheNavigationBar() {
        show()
        compose.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 48))
                .build()
            ViewCompat.dispatchApplyWindowInsets(view.rootView, insets)
        }
        compose.onNode(hasScrollAction()).performTouchInput { repeat(5) { swipeUp() } }

        val screen = compose.onNode(isRoot()).getUnclippedBoundsInRoot()
        val button = compose.onNodeWithText("Fechar orçamento").getUnclippedBoundsInRoot()
        assertTrue("$button", button.bottom <= screen.bottom - 48.dp)
    }

    @Test fun portugueseTextFitsOnANarrowScreen() = assertTextFits()

    @Test fun portugueseTextFitsWithALargeFont() {
        RuntimeEnvironment.setFontScale(1.3f)
        assertTextFits()
    }

    private fun assertTextFits() {
        show()
        val expenses = compose.onAllNodesWithText("Despesas").onLast().getUnclippedBoundsInRoot()
        val income = compose.onAllNodesWithText("Receitas").onLast().getUnclippedBoundsInRoot()
        assertEquals(expenses.bottom - expenses.top, income.bottom - income.top)

        val message = compose.onNodeWithText("Este orçamento está aberto.").getUnclippedBoundsInRoot()
        val button = compose.onNodeWithText("Fechar orçamento").getUnclippedBoundsInRoot()
        assertTrue(button.top >= message.bottom)
    }
}
