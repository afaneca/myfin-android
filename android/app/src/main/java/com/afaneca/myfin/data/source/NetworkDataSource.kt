package com.afaneca.myfin.data.source

import com.afaneca.myfin.data.model.AddTransactionStep0ResponseDto
import com.afaneca.myfin.data.model.AttemptLoginResponseDto
import com.afaneca.myfin.data.model.AutoCatResponseDto
import com.afaneca.myfin.data.model.FilteredResultsByPageDto
import com.afaneca.myfin.data.model.BudgetListItemDto
import com.afaneca.myfin.data.model.BudgetDetailsDto
import com.afaneca.myfin.data.model.TransactionDto
import com.afaneca.myfin.data.model.AccountListItemDto
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.domain.common.Result

interface NetworkDataSource {

    suspend fun attemptLogin(
        username: String,
        password: String,
    ): Result<AttemptLoginResponseDto, DomainError>

    suspend fun getTransactionsListByPage(
        page: Int,
        pageSize: Int,
        query: String? = null,
    ): Result<FilteredResultsByPageDto<TransactionDto>, DomainError>

    suspend fun getTransactionsForCategoryInMonth(
        month: Int,
        year: Int,
        categoryId: Int,
        type: String,
    ): Result<List<TransactionDto>, DomainError>

    suspend fun addTransactionStep0(): Result<AddTransactionStep0ResponseDto, DomainError>

    suspend fun createTransaction(
        amount: String,
        type: String,
        description: String?,
        entityId: Int?,
        accountFromId: Int?,
        accountToId: Int?,
        categoryId: Int?,
        dateTimestamp: Long,
        isEssential: Boolean,
    ): Result<Unit, DomainError>

    suspend fun updateTransaction(
        transactionId: Int,
        amount: String,
        type: String,
        description: String?,
        entityId: Int?,
        accountFromId: Int?,
        accountToId: Int?,
        categoryId: Int?,
        dateTimestamp: Long,
        isEssential: Boolean,
    ): Result<Unit, DomainError>

    suspend fun deleteTransaction(transactionId: Int): Result<Unit, DomainError>

    suspend fun autoCategorizeTransaction(
        description: String,
        amount: String,
        accountFromId: Int,
        accountToId: Int,
    ): Result<AutoCatResponseDto, DomainError>

    suspend fun getAccounts(): Result<List<AccountListItemDto>, DomainError>

    suspend fun createAccount(
        name: String,
        type: String,
        description: String?,
        status: String,
        excludeFromBudgets: Boolean,
        currentBalance: String,
        colorGradient: String?,
    ): Result<Unit, DomainError>

    suspend fun updateAccount(
        accountId: Int,
        name: String,
        type: String,
        description: String?,
        status: String,
        excludeFromBudgets: Boolean,
        colorGradient: String?,
    ): Result<Unit, DomainError>

    suspend fun deleteAccount(accountId: Int): Result<Unit, DomainError>

    suspend fun getBudgetsListByPage(
        page: Int,
        pageSize: Int,
        query: String? = null,
        status: String? = null,
    ): Result<FilteredResultsByPageDto<BudgetListItemDto>, DomainError>

    suspend fun getBudgetDetails(
        budgetId: Int,
    ): Result<BudgetDetailsDto, DomainError>

    suspend fun updateBudget(
        budgetId: Int,
        budget: BudgetDetails,
        observations: String,
    ): Result<Unit, DomainError>

    suspend fun updateBudgetStatus(
        budgetId: Int,
        isOpen: Boolean,
    ): Result<Unit, DomainError>
}
