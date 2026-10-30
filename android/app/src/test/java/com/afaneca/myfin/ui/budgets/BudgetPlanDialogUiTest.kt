package com.afaneca.myfin.ui.budgets

import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsProperties
import com.afaneca.myfin.budgets.*
import com.afaneca.myfin.ui.budgets.categories.BudgetCategoriesContract.CategoryDetailsState
import com.afaneca.myfin.ui.budgets.categories.BudgetCategoryPlannedAmountDialog
import org.junit.Assert.*
import org.junit.Test

class BudgetPlanDialogUiTest : BudgetUiTest() {
    @Test fun unchangedBlankAndInvalidInputsCannotBeSaved() {
        content {
            BudgetCategoryPlannedAmountDialog(CategoryDetailsState(budgetCategory(), true, "100"), "EUR", {}, {})
        }
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextClearance()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextInput("invalid")
        compose.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test fun zeroIsAValidChangedPlanAndSaveUsesTheEnteredAmount() {
        var saved: String? = null
        content {
            BudgetCategoryPlannedAmountDialog(CategoryDetailsState(budgetCategory(), true, "100"), "EUR", {}, { saved = it })
        }
        compose.onNode(hasSetTextAction()).performTextReplacement("0")
        compose.onNodeWithText("Save").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals("0", saved) }
    }

    @Test fun savingDisablesTheInputAndBothDialogActions() {
        content {
            BudgetCategoryPlannedAmountDialog(CategoryDetailsState(budgetCategory(), true, "150", isSaving = true),
                "EUR", {}, {})
        }
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText)).assertIsNotEnabled()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNodeWithText("Cancel").assertIsNotEnabled()
    }
}
