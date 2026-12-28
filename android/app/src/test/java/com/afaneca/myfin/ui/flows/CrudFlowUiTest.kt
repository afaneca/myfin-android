package com.afaneca.myfin.ui.flows

import android.os.Looper
import androidx.compose.ui.test.*
import java.time.Duration
import org.robolectric.Shadows.shadowOf
import com.afaneca.myfin.testing.*
import com.afaneca.myfin.ui.accounts.AccountsScreen
import com.afaneca.myfin.ui.categories.CategoriesScreen
import com.afaneca.myfin.ui.entities.EntitiesScreen
import org.junit.Assert.*
import org.junit.Test

/** The same user contracts must hold for each independently implemented CRUD screen. */
abstract class CrudFlowUiTest : ComposeFlowTest() {
    abstract val kind: String
    private val accounts = FakeAccounts()
    private val categories = FakeCategories()
    private val entities = FakeEntities()
    private val original get() = when (kind) { "account" -> "Everyday account"; "category" -> "Food"; else -> "Local shop" }
    private val other get() = when (kind) { "account" -> "Savings account"; "category" -> "Travel"; else -> "Online shop" }
    private val field get() = kind.replaceFirstChar(Char::uppercase) + " name"
    private val remove get() = if (kind == "account") "Remove" else "Remove $kind"
    private val writes get() = when (kind) { "account" -> accounts.writes.size; "category" -> categories.writes.size; else -> entities.writes.size }
    private val deletions get() = when (kind) { "account" -> accounts.deletions; "category" -> categories.deletions; else -> entities.deletions }
    private fun launch() {
        when (kind) {
            "account" -> { val vm = own(accounts.viewModel()); content { AccountsScreen("EUR", {}, {}, viewModel = vm) } }
            "category" -> { val vm = own(categories.viewModel()); content { CategoriesScreen({}, {}, viewModel = vm) } }
            else -> { val vm = own(entities.viewModel()); content { EntitiesScreen({}, {}, viewModel = vm) } }
        }
        compose.onNode(hasText(original) and !hasSetTextAction()).assertIsDisplayed()
    }
    private fun name() = compose.onNode(hasText(field) and hasSetTextAction())
    private fun search() = compose.onNode(hasSetTextAction())

    @Test fun searchFiltersAndClearRestoresRows() {
        launch()
        search().performTextInput(original)
        if (kind == "account") compose.runOnIdle { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(350)) }
        compose.onNode(hasText(original) and !hasSetTextAction()).assertIsDisplayed()
        compose.onNodeWithText(other).assertDoesNotExist()
        search().performTextReplacement("no matching fixture")
        if (kind == "account") compose.runOnIdle { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(350)) }
        compose.onNode(hasText(original) and !hasSetTextAction()).assertDoesNotExist()
        search().performTextClearance()
        compose.onNodeWithText(other).assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, writes) }
    }

    @Test fun createValidatesNameAndShowsSavedRow() {
        launch()
        compose.onNodeWithContentDescription("Add $kind").performClick()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        name().performTextInput("New fixture")
        compose.onNodeWithText("Save").assertIsEnabled().performClick()
        compose.onNodeWithText("New fixture").assertIsDisplayed()
        compose.runOnIdle { assertEquals(1, writes) }
    }

    @Test fun editPrefillsAndSavesTheSelectedRow() {
        launch()
        compose.onNode(hasText(original) and !hasSetTextAction()).performClick()
        name().assertTextContains(original).performTextReplacement("Renamed fixture")
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Renamed fixture").assertIsDisplayed()
        compose.onNodeWithText(other).assertIsDisplayed()
        compose.runOnIdle { assertEquals(1, writes) }
    }

    @Test fun dismissEditorDiscardsUnsavedChanges() {
        launch()
        compose.onNode(hasText(original) and !hasSetTextAction()).performClick()
        name().performTextReplacement("Unsaved fixture")
        compose.onNodeWithContentDescription("Cancel").performClick()
        compose.onNode(hasText(original) and !hasSetTextAction()).assertIsDisplayed()
        compose.onNodeWithText("Unsaved fixture").assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, writes) }
    }

    @Test fun confirmDeleteRemovesOnlyTheSelectedRow() {
        launch()
        compose.onNode(hasText(original) and !hasSetTextAction()).performClick()
        compose.onNodeWithText(remove).performClick()
        compose.onNode(hasText(remove) and hasAnyAncestor(isDialog() and hasAnyDescendant(hasText(if (kind == "account") "Remove account?" else "Delete $kind?")))).performClick()
        compose.onNode(hasText(original) and !hasSetTextAction()).assertDoesNotExist()
        compose.onNodeWithText(other).assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(1), deletions) }
    }

    @Test fun cancelDeleteKeepsTheEditorAndDoesNotWrite() {
        launch()
        compose.onNode(hasText(original) and !hasSetTextAction()).performClick()
        compose.onNodeWithText(remove).performClick()
        compose.onNodeWithText("Cancel").performClick()
        name().assertTextContains(original)
        compose.runOnIdle { assertTrue(deletions.isEmpty()) }
    }
    @Test fun failedSaveKeepsTheDraftAndReenablesSave() {
        val failure = com.afaneca.myfin.domain.common.Result.Error(com.afaneca.myfin.domain.error.DomainError.Network)
        accounts.writeResult = failure; categories.writeResult = failure; entities.writeResult = failure
        launch()
        compose.onNodeWithContentDescription("Add $kind").performClick()
        name().performTextInput("Retry fixture")
        compose.onNodeWithText("Save").assertIsEnabled().performClick()
        name().assertTextContains("Retry fixture")
        compose.onNodeWithText("Save").assertIsEnabled()
        compose.runOnIdle { assertEquals(1, writes) }
    }
}

class AccountsFlowUiTest : CrudFlowUiTest() {
    override val kind = "account"
    @Test fun scrollingLoadsEachPageAndStopsAtTheLastAccount() {
        val gateway = FakeAccounts().apply { items = (1..43).map { account(it, "Account $it") } }
        val vm = own(gateway.viewModel())
        content { AccountsScreen("EUR", {}, {}, viewModel = vm) }
        val list = compose.onNode(hasScrollToIndexAction())
        list.performScrollToIndex(19)
        compose.waitForIdle()
        list.performScrollToIndex(39)
        compose.waitForIdle()
        list.performScrollToIndex(42)
        compose.onNodeWithText("Account 43").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(0, 1, 2), gateway.requestedPages) }
    }

    @Test fun accountTypeFilterCombinesWithSearch() {
        val gateway = FakeAccounts()
        val vm = own(gateway.viewModel())
        content { AccountsScreen("EUR", {}, {}, viewModel = vm) }
        compose.onNode(hasText("Savings") and isSelectable()).performScrollTo().performClick()
        compose.onNodeWithText("Savings account").assertIsDisplayed()
        compose.onNodeWithText("Everyday account").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performTextInput("Everyday")
        compose.runOnIdle { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(350)) }
        compose.onNodeWithText("No accounts match your filters").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextClearance()
        compose.onNode(hasText("All types") and isSelectable()).performScrollTo().performClick()
        compose.onNodeWithText("Everyday account").assertIsDisplayed()
    }
}
class CategoriesFlowUiTest : CrudFlowUiTest() { override val kind = "category" }
class EntitiesFlowUiTest : CrudFlowUiTest() { override val kind = "entity" }
