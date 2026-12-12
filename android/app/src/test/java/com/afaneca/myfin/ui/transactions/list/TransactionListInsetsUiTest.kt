package com.afaneca.myfin.ui.transactions.list

import android.view.View
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.afaneca.myfin.testing.ComposeFlowTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

class TransactionListInsetsUiTest : ComposeFlowTest() {
    @Config(qualifiers = "en-rUS-w740dp-h360dp-land-mdpi")
    @Test fun addButtonStaysClearOfTheSideNavigationBarInLandscape() {
        lateinit var view: View
        content {
            view = LocalView.current
            TransactionListContent(
                uiState = TransactionListContract.MainState(),
                onQueryUpdated = {},
                onEndOfListReached = {},
                onClearQueryClicked = {},
                onTransactionClicked = {},
                onAddTransactionClicked = {},
                onRefresh = {},
            )
        }
        val before = gapToTheEnd()

        compose.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 48, 0))
                .build()
            ViewCompat.dispatchApplyWindowInsets(view.rootView, insets)
        }

        assertEquals(before + 48f, gapToTheEnd(), 0.5f)
    }

    private fun gapToTheEnd(): Float {
        val screen = compose.onNode(isRoot()).getUnclippedBoundsInRoot()
        val button = compose.onNodeWithContentDescription("Add transaction").getUnclippedBoundsInRoot()
        return (screen.right - button.right).value
    }
}
