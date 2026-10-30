package com.afaneca.myfin.ui.transactions.add

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.AddTransactionFormData
import com.afaneca.myfin.domain.model.AutoCatSuggestion
import com.afaneca.myfin.domain.model.FilteredResultsByPage
import com.afaneca.myfin.domain.model.Transaction
import com.afaneca.myfin.domain.model.TransactionType
import com.afaneca.myfin.domain.repository.TransactionGateway
import com.afaneca.myfin.domain.usecase.AddTransactionUseCase
import com.afaneca.myfin.domain.usecase.AutoCategorizeTransactionUseCase
import com.afaneca.myfin.domain.usecase.GetAddTransactionFormDataUseCase
import com.afaneca.myfin.domain.usecase.UpdateTransactionUseCase
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class AddTransactionViewModelTest {

    @Test
    fun initialFormHasNoChanges() {
        assertFalse(createViewModel().mainState.value.hasChanges)
    }

    @Test
    fun firstUserEditMarksFormAsChanged() {
        val events = listOf(
            AddTransactionContract.Event.DescriptionUpdated("Lunch"),
            AddTransactionContract.Event.AmountUpdated(BigDecimal.TEN),
            AddTransactionContract.Event.DateUpdated(1_722_556_800),
            AddTransactionContract.Event.IsEssentialUpdated(true),
            AddTransactionContract.Event.TypeUpdated(TransactionType.INCOME),
        )

        events.forEach { event ->
            val viewModel = createViewModel()

            viewModel.triggerEvent(event)

            assertTrue("Expected $event to mark the form as changed", viewModel.mainState.value.hasChanges)
        }
    }
    private fun createViewModel() = AddTransactionViewModel(
        getFormDataUseCase = GetAddTransactionFormDataUseCase(unusedGateway),
        addTransactionUseCase = AddTransactionUseCase(unusedGateway),
        autoCatUseCase = AutoCategorizeTransactionUseCase(unusedGateway),
        updateTransactionUseCase = UpdateTransactionUseCase(unusedGateway),
    )

    private val unusedGateway = object : TransactionGateway {
        override suspend fun getTransactionsListByPage(
            page: Int,
            pageSize: Int,
            query: String?,
            month: Int?,
            year: Int?,
        ): Result<FilteredResultsByPage<Transaction>, DomainError> = error("Not used")

        override suspend fun getTransactionsForCategoryInMonth(
            month: Int,
            year: Int,
            categoryId: Int,
            type: TransactionType,
        ): Result<List<Transaction>, DomainError> = error("Not used")

        override suspend fun getAddTransactionFormData(): Result<AddTransactionFormData, DomainError> =
            error("Not used")

        override suspend fun addTransaction(
            type: TransactionType,
            amount: BigDecimal,
            description: String?,
            entityId: Int?,
            accountFromId: Int?,
            accountToId: Int?,
            categoryId: Int?,
            dateTimestamp: Long,
            isEssential: Boolean,
        ): Result<Unit, DomainError> = error("Not used")

        override suspend fun updateTransaction(
            transactionId: Int,
            type: TransactionType,
            amount: BigDecimal,
            description: String?,
            entityId: Int?,
            accountFromId: Int?,
            accountToId: Int?,
            categoryId: Int?,
            dateTimestamp: Long,
            isEssential: Boolean,
        ): Result<Unit, DomainError> = throw NotImplementedError()

        override suspend fun deleteTransaction(transactionId: Int): Result<Unit, DomainError> =
            error("Not used")

        override suspend fun autoCategorizeTransaction(
            description: String,
            amount: BigDecimal,
            accountFromId: Int,
            accountToId: Int,
        ): Result<AutoCatSuggestion, DomainError> = error("Not used")
    }
}

