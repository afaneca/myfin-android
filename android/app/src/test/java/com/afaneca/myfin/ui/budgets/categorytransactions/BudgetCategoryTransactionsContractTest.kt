package com.afaneca.myfin.ui.budgets.categorytransactions

import com.afaneca.myfin.domain.model.Transaction
import com.afaneca.myfin.domain.model.TransactionType
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class BudgetCategoryTransactionsContractTest {
    @Test
    fun searchMatchesTransactionDescriptionAndEntity() {
        val state = BudgetCategoryTransactionsContract.MainState(
            query = "market",
            transactions = listOf(
                transaction(description = "Weekly groceries"),
                transaction(description = "Restaurant", entityName = "Market Hall"),
            ),
        )

        assertEquals(listOf("Restaurant"), state.filteredTransactions.map { it.description })
    }

    @Test
    fun blankSearchReturnsAllTransactions() {
        val state = BudgetCategoryTransactionsContract.MainState(
            transactions = listOf(
                transaction(description = "First"),
                transaction(description = "Second"),
            ),
        )

        assertEquals(2, state.filteredTransactions.size)
    }

    private fun transaction(
        description: String,
        entityName: String? = null,
    ) = Transaction(
        accountFromName = null,
        accountToName = null,
        accountsAccountFromId = null,
        accountsAccountToId = null,
        amount = BigDecimal.TEN,
        categoriesCategoryId = "1",
        categoryName = "Groceries",
        dateTimestamp = 0,
        description = description,
        entityId = null,
        entityName = entityName,
        transactionId = description.hashCode(),
        type = TransactionType.EXPENSE,
        isEssential = false,
    )
}
