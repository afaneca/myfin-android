package com.afaneca.myfin.ui.flows

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.testing.ComposeFlowTest
import com.afaneca.myfin.ui.dashboard.DashboardContent
import com.afaneca.myfin.ui.dashboard.DashboardContract
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalMaterial3Api::class)
class DashboardShortcutsUiTest : ComposeFlowTest() {
    @Test fun shortcutsKeep48DpTouchTargetsAndTheirDestinations() {
        val clicks = mutableListOf<String>()
        content {
            DashboardContent(DashboardContract.MainState(),
                onAddTransactionShortcutClicked = { clicks += "Add transaction" },
                onBudgetsShortcutClicked = { clicks += "Track my budgets" },
                onTransactionsShortcutClicked = { clicks += "Transactions" },
                onAccountsShortcutClicked = { clicks += "Accounts" })
        }
        val labels = listOf("Add transaction", "Track my budgets", "Transactions", "Accounts")
        labels.forEach { label ->
            compose.onAllNodes(hasText(label) and hasClickAction() and hasAnyAncestor(SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange))).onFirst()
                .performScrollTo().assertHeightIsAtLeast(44.dp).assertTouchHeightIsEqualTo(48.dp).performClick()
        }
        compose.runOnIdle { assertEquals(labels, clicks) }
    }
}
