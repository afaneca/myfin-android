package com.afaneca.myfin.ui.dashboard

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.testing.ComposeFlowTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

@OptIn(ExperimentalMaterial3Api::class)
class DashboardInsetsUiTest : ComposeFlowTest() {
    @Config(qualifiers = "en-rUS-w740dp-h360dp-land")
    @Test fun addButtonStaysClearOfTheSideInsetsInLandscape() {
        content {
            DashboardContent(
                uiState = DashboardContract.MainState(),
                contentPadding = PaddingValues(start = 24.dp, end = 48.dp),
            )
        }

        val screen = compose.onNode(isRoot()).getUnclippedBoundsInRoot()
        val button = compose.onNodeWithContentDescription("Add transaction").getUnclippedBoundsInRoot()
        assertEquals((48 + 24).toFloat(), (screen.right - button.right).value, 0.5f)
    }
}
