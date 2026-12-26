package com.afaneca.myfin.budgets

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.*
import com.afaneca.myfin.domain.repository.BudgetGateway
import com.afaneca.myfin.domain.repository.TransactionGateway
import com.afaneca.myfin.domain.usecase.*
import com.afaneca.myfin.testing.FakeAnnualPlanGateway
import com.afaneca.myfin.ui.budgets.BudgetsViewModel
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownViewModel
import com.afaneca.myfin.ui.budgets.categories.BudgetCategoriesViewModel
import com.afaneca.myfin.ui.budgets.categorytransactions.BudgetCategoryTransactionsViewModel
import com.afaneca.myfin.ui.budgets.details.BudgetDetailsViewModel
import java.math.BigDecimal

fun budgetCategory(
    id: Int = 1,
    name: String = "Groceries",
    plannedExpenses: String = "100",
    currentExpenses: String = "120",
    plannedIncome: String = "200",
    currentIncome: String = "50",
    excluded: Boolean = false,
    expenseItems: List<BudgetItem> = emptyList(),
    incomeItems: List<BudgetItem> = emptyList(),
    supportsItems: Boolean = true,
) = BudgetCategory(
    id = id, name = name, description = "Description for $name", colorGradient = null,
    isExcludedFromBudgets = excluded, plannedExpenses = plannedExpenses.toBigDecimal(),
    currentExpenses = currentExpenses.toBigDecimal(), plannedIncome = plannedIncome.toBigDecimal(),
    currentIncome = currentIncome.toBigDecimal(), expenseItems = expenseItems, incomeItems = incomeItems,
    supportsItems = supportsItems,
)

fun budgetItem(label: String, amount: String) = BudgetItem(label, amount.toBigDecimal())

fun budgetDetails(
    isOpen: Boolean = true,
    categories: List<BudgetCategory> = listOf(
        budgetCategory(),
        budgetCategory(id = 2, name = "Transport", plannedExpenses = "80", currentExpenses = "20",
            plannedIncome = "100", currentIncome = "150"),
        budgetCategory(id = 3, name = "Excluded", excluded = true),
    ),
) = BudgetDetails(
    month = 10, year = 2026, observations = "Monthly plan", isOpen = isOpen,
    initialBalance = BigDecimal.ZERO, essentialExpenses = BigDecimal.ZERO,
    transactionCount = 2, categories = categories,
)

fun budget(id: Int = 42, month: Int = 10) = Budget(
    id = id, month = month, year = 2026, observations = "Monthly plan $id", isOpen = true,
    balance = BigDecimal.TEN, income = "300".toBigDecimal(), expenses = "290".toBigDecimal(),
    savingsRatePercentage = BigDecimal.TEN,
)

fun budgetTransaction(id: Int = 1, description: String = "Weekly shopping") = Transaction(
    accountFromName = "Current account", accountToName = null,
    accountsAccountFromId = "1", accountsAccountToId = null, amount = "12.50".toBigDecimal(),
    categoriesCategoryId = "1", categoryName = "Groceries", dateTimestamp = 1791028800,
    description = description, entityId = "1", entityName = "Market",
    transactionId = id, type = TransactionType.EXPENSE, isEssential = false, currency = "EUR",
)

class FakeBudgetGateway : BudgetGateway {
    data class PageRequest(val page: Int, val pageSize: Int, val query: String?, val status: String?)
    data class Update(val id: Int, val budget: BudgetDetails, val observations: String,
        val breakdown: BudgetBreakdownUpdate? = null)
    var storedBudget = budgetDetails()
    val pageRequests = mutableListOf<PageRequest>()
    val detailRequests = mutableListOf<Int>()
    val updates = mutableListOf<Update>()
    val statusUpdates = mutableListOf<Pair<Int, Boolean>>()
    var pageResponse: suspend (PageRequest) -> Result<FilteredResultsByPage<Budget>, DomainError> = {
        Result.Success(FilteredResultsByPage(listOf(budget()), 1, 1))
    }
    var detailsResponse: suspend () -> Result<BudgetDetails, DomainError> = { Result.Success(storedBudget) }
    var updateResult: Result<Unit, DomainError> = Result.Success(Unit)
    var statusResult: Result<Unit, DomainError> = Result.Success(Unit)
    var beforeUpdate: suspend () -> Unit = {}
    val createdBudgets = mutableListOf<Pair<Int, Int>>()
    var createResult: Result<Int, DomainError> = Result.Success(99)

    override suspend fun getBudgetsListByPage(page: Int, pageSize: Int, query: String?, status: String?)
        : Result<FilteredResultsByPage<Budget>, DomainError> {
        val request = PageRequest(page, pageSize, query, status)
        pageRequests += request
        return pageResponse(request)
    }
    override suspend fun getBudgetDetails(budgetId: Int): Result<BudgetDetails, DomainError> {
        detailRequests += budgetId
        return detailsResponse()
    }
    override suspend fun updateBudget(budgetId: Int, budget: BudgetDetails, observations: String,
        breakdown: BudgetBreakdownUpdate?)
        : Result<Unit, DomainError> {
        updates += Update(budgetId, budget, observations, breakdown)
        beforeUpdate()
        if (updateResult is Result.Success) storedBudget = budget.copy(observations = observations)
        return updateResult
    }
    override suspend fun createBudget(month: Int, year: Int): Result<Int, DomainError> {
        createdBudgets += month to year
        return createResult
    }
    override suspend fun updateBudgetStatus(budgetId: Int, isOpen: Boolean): Result<Unit, DomainError> {
        statusUpdates += budgetId to isOpen
        if (statusResult is Result.Success) storedBudget = storedBudget.copy(isOpen = isOpen)
        return statusResult
    }
}

class FakeBudgetTransactionGateway : TransactionGateway {
    data class Request(val month: Int, val year: Int, val categoryId: Int, val type: TransactionType)
    val requests = mutableListOf<Request>()
    val deletions = mutableListOf<Int>()
    var transactions = listOf(budgetTransaction(), budgetTransaction(2, "Bus ticket"))
    var response: suspend () -> Result<List<Transaction>, DomainError> = { Result.Success(transactions) }
    var deleteResult: Result<Unit, DomainError> = Result.Success(Unit)
    var beforeDelete: suspend () -> Unit = {}

    override suspend fun getTransactionsForCategoryInMonth(month: Int, year: Int, categoryId: Int,
        type: TransactionType): Result<List<Transaction>, DomainError> {
        requests += Request(month, year, categoryId, type)
        return response()
    }
    override suspend fun deleteTransaction(transactionId: Int): Result<Unit, DomainError> {
        deletions += transactionId
        beforeDelete()
        return deleteResult
    }
    override suspend fun getTransactionsListByPage(page: Int, pageSize: Int, query: String?, month: Int?, year: Int?)
        : Result<FilteredResultsByPage<Transaction>, DomainError> = error("Not used")
    override suspend fun getAddTransactionFormData(): Result<AddTransactionFormData, DomainError> = error("Not used")
    override suspend fun addTransaction(type: TransactionType, amount: BigDecimal, description: String?,
        entityId: Int?, accountFromId: Int?, accountToId: Int?, categoryId: Int?, dateTimestamp: Long,
        isEssential: Boolean): Result<Unit, DomainError> = error("Not used")
    override suspend fun updateTransaction(transactionId: Int, type: TransactionType, amount: BigDecimal,
        description: String?, entityId: Int?, accountFromId: Int?, accountToId: Int?, categoryId: Int?,
        dateTimestamp: Long, isEssential: Boolean): Result<Unit, DomainError> = error("Not used")
    override suspend fun autoCategorizeTransaction(description: String, amount: BigDecimal,
        accountFromId: Int, accountToId: Int): Result<AutoCatSuggestion, DomainError> = error("Not used")
}

fun FakeBudgetGateway.listViewModel(annual: FakeAnnualPlanGateway = FakeAnnualPlanGateway()) = BudgetsViewModel(
    GetBudgetListByPageUseCase(this), GetAnnualPlanningEnabledUseCase(annual),
    GetAnnualPlanOverviewUseCase(annual), GetBudgetYearSummaryUseCase(annual),
)
fun FakeBudgetGateway.detailsViewModel(annual: FakeAnnualPlanGateway = FakeAnnualPlanGateway()) = BudgetDetailsViewModel(
    GetBudgetDetailsUseCase(this), UpdateBudgetDescriptionUseCase(this), UpdateBudgetStatusUseCase(this),
    GetBudgetAnnualRowsUseCase(annual),
)
fun FakeBudgetGateway.categoriesViewModel(annual: FakeAnnualPlanGateway = FakeAnnualPlanGateway()) =
    BudgetCategoriesViewModel(
        GetBudgetDetailsUseCase(this), UpdateBudgetCategoryAmountUseCase(this), GetBudgetAnnualRowsUseCase(annual),
    )
fun FakeBudgetGateway.breakdownViewModel() = BudgetBreakdownViewModel(
    GetBudgetDetailsUseCase(this), SaveBudgetBreakdownUseCase(this),
)
fun FakeBudgetTransactionGateway.transactionsViewModel() = BudgetCategoryTransactionsViewModel(
    GetCategoryTransactionsUseCase(this), DeleteTransactionUseCase(this),
)
