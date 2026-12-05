package com.afaneca.myfin.ui.transactions.add

import com.afaneca.myfin.budgets.budgetTransaction
import com.afaneca.myfin.domain.model.TransactionType
import com.afaneca.myfin.domain.usecase.AddTransactionUseCase
import com.afaneca.myfin.domain.usecase.AutoCategorizeTransactionUseCase
import com.afaneca.myfin.domain.usecase.GetAddTransactionFormDataUseCase
import com.afaneca.myfin.domain.usecase.UpdateTransactionUseCase
import com.afaneca.myfin.testing.FakeTransactions
import com.afaneca.myfin.testing.MainDispatcherRule
import com.afaneca.myfin.ui.transactions.add.AddTransactionContract.Event
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class AddTransactionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun initialFormHasNoChanges() {
        assertFalse(createViewModel().mainState.value.hasChanges)
    }

    @Test
    fun firstUserEditMarksFormAsChanged() {
        val events = listOf(
            Event.DescriptionUpdated("Lunch"),
            Event.AmountUpdated(BigDecimal.TEN),
            Event.DateUpdated(1_722_556_800),
            Event.IsEssentialUpdated(true),
            Event.TypeUpdated(TransactionType.INCOME),
        )

        events.forEach { event ->
            val viewModel = createViewModel()

            viewModel.triggerEvent(event)

            assertTrue("Expected $event to mark the form as changed", viewModel.mainState.value.hasChanges)
        }
    }

    @Test
    fun descriptionOnlyEditKeepsArchivedCategory() = runTest {
        val gateway = FakeTransactions()
        val archivedCategory = gateway.form.categories.single { !it.isActive }
        val transaction = budgetTransaction().copy(
            categoriesCategoryId = archivedCategory.categoryId.toString(),
            categoryName = archivedCategory.name,
        )
        val viewModel = createViewModel(gateway)

        viewModel.triggerEvent(Event.Init(transaction))
        runCurrent()

        assertEquals(archivedCategory, viewModel.mainState.value.category)
        assertFalse(archivedCategory in viewModel.mainState.value.availableCategories)
        viewModel.triggerEvent(Event.DescriptionUpdated("Updated description"))
        viewModel.triggerEvent(Event.SaveClicked)
        runCurrent()

        val write = gateway.writes.single()
        assertEquals(transaction.transactionId, write.id)
        assertEquals("Updated description", write.description)
        assertEquals(archivedCategory.categoryId, write.categoryId)
    }

    @Test
    fun explicitCategoryClearDoesNotRestoreArchivedCategory() = runTest {
        val gateway = FakeTransactions()
        val archivedCategory = gateway.form.categories.single { !it.isActive }
        val transaction = budgetTransaction().copy(
            categoriesCategoryId = archivedCategory.categoryId.toString(),
            categoryName = archivedCategory.name,
        )
        val viewModel = createViewModel(gateway)

        viewModel.triggerEvent(Event.Init(transaction))
        runCurrent()

        assertEquals(archivedCategory, viewModel.mainState.value.category)
        viewModel.triggerEvent(Event.CategoryUpdated(null))
        viewModel.triggerEvent(Event.SaveClicked)
        runCurrent()

        assertNull(gateway.writes.single().categoryId)
    }

    private fun createViewModel(gateway: FakeTransactions = FakeTransactions()) = AddTransactionViewModel(
        getFormDataUseCase = GetAddTransactionFormDataUseCase(gateway),
        addTransactionUseCase = AddTransactionUseCase(gateway),
        autoCatUseCase = AutoCategorizeTransactionUseCase(gateway),
        updateTransactionUseCase = UpdateTransactionUseCase(gateway),
    )
}
