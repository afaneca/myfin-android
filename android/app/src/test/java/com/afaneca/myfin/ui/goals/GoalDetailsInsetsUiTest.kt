package com.afaneca.myfin.ui.goals

import android.view.View
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.afaneca.myfin.testing.ComposeFlowTest
import com.afaneca.myfin.testing.goal
import com.afaneca.myfin.ui.goals.details.GoalDetailsContent
import com.afaneca.myfin.ui.goals.details.GoalDetailsContract
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

class GoalDetailsInsetsUiTest : ComposeFlowTest() {
    @Config(qualifiers = "en-rUS-w740dp-h360dp-land-mdpi")
    @Test fun headerAndContentStayClearOfTheCutoutAndSideNavigationBarInLandscape() {
        lateinit var view: View
        content {
            view = LocalView.current
            GoalDetailsContent(
                uiState = GoalDetailsContract.MainState(goalId = 1, goal = goal(1)),
                currency = "EUR",
                onBackClicked = {},
                onEditClicked = {},
                onArchiveToggled = {},
                onDeleteClicked = {},
            )
        }
        val back = startGap(bounds("Go back"))
        val edit = endGap(bounds("Edit"))
        val paidFrom = startGap(compose.onNodeWithText("Paid from").getUnclippedBoundsInRoot())

        compose.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(32, 0, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 48, 0))
                .build()
            ViewCompat.dispatchApplyWindowInsets(view.rootView, insets)
        }

        assertEquals(back + 32f, startGap(bounds("Go back")), 0.5f)
        assertEquals(edit + 48f, endGap(bounds("Edit")), 0.5f)
        assertEquals(paidFrom + 32f, startGap(compose.onNodeWithText("Paid from").getUnclippedBoundsInRoot()), 0.5f)
    }

    private fun bounds(description: String) = compose.onNodeWithContentDescription(description).getUnclippedBoundsInRoot()

    private fun startGap(bounds: DpRect) = (bounds.left - compose.onNode(isRoot()).getUnclippedBoundsInRoot().left).value

    private fun endGap(bounds: DpRect) = (compose.onNode(isRoot()).getUnclippedBoundsInRoot().right - bounds.right).value
}
