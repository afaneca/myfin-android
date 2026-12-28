package com.afaneca.myfin.data.source

import com.afaneca.myfin.data.model.AnnualPlanConfigDto
import com.afaneca.myfin.data.model.AnnualPlanOverviewDto
import com.afaneca.myfin.data.model.AnnualPlanningResponseDto
import com.afaneca.myfin.data.model.BudgetYearSummaryDto
import com.afaneca.myfin.data.model.SaveAnnualPlanConfigRequestDto
import com.afaneca.myfin.data.model.AddTransactionStep0ResponseDto
import com.afaneca.myfin.data.model.AttemptLoginResponseDto
import com.afaneca.myfin.data.model.AutoCatResponseDto
import com.afaneca.myfin.data.model.FilteredResultsByPageDto
import com.afaneca.myfin.data.model.BudgetListItemDto
import com.afaneca.myfin.data.model.BudgetDetailsDto
import com.afaneca.myfin.data.model.TransactionDto
import com.afaneca.myfin.data.model.AccountPageDto
import com.afaneca.myfin.data.model.CategoryDto
import com.afaneca.myfin.data.model.EntityDto
import com.afaneca.myfin.data.model.GoalRequestDto
import com.afaneca.myfin.data.model.GoalsResponseDto
import com.afaneca.myfin.data.model.MonthByMonthStatsDto
import com.afaneca.myfin.data.model.MonthlyExpensesIncomeDistributionDto
import com.afaneca.myfin.data.model.MonthlyPatrimonyProjectionsDto
import com.afaneca.myfin.data.model.StatsCountersDto
import com.afaneca.myfin.data.model.StatsEvolutionPointDto
import com.afaneca.myfin.data.model.YearlyIncomeExpenseDistributionDto
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.BudgetBreakdownUpdate
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.domain.common.Result

interface NetworkDataSource {

    suspend fun attemptLogin(
        username: String,
        password: String,
        baseApiUrl: String,
    ): Result<AttemptLoginResponseDto, DomainError>

    suspend fun getTransactionsListByPage(
        page: Int,
        pageSize: Int,
        query: String? = null,
        month: Int? = null,
        year: Int? = null,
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

    suspend fun getAccountPage(
        page: Int,
        pageSize: Int,
        search: String?,
        type: String?,
    ): Result<AccountPageDto, DomainError>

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

    suspend fun getCategories(): Result<List<CategoryDto>, DomainError>

    suspend fun createCategory(
        name: String,
        description: String?,
        colorGradient: String,
        iconKey: String,
        status: String,
        excludeFromBudgets: Boolean,
    ): Result<Unit, DomainError>

    suspend fun updateCategory(
        categoryId: Int,
        name: String,
        description: String?,
        colorGradient: String,
        iconKey: String,
        status: String,
        excludeFromBudgets: Boolean,
    ): Result<Unit, DomainError>

    suspend fun deleteCategory(categoryId: Int): Result<Unit, DomainError>

    suspend fun getEntities(): Result<List<EntityDto>, DomainError>

    suspend fun createEntity(name: String): Result<Unit, DomainError>

    suspend fun updateEntity(entityId: Int, name: String): Result<Unit, DomainError>

    suspend fun deleteEntity(entityId: Int): Result<Unit, DomainError>

    /** The goals and the API version the response reported, if any. */
    suspend fun getGoals(onlyActive: Boolean): Result<Pair<GoalsResponseDto, String?>, DomainError>

    suspend fun createGoal(request: GoalRequestDto): Result<Unit, DomainError>

    suspend fun updateGoal(goalId: Int, request: GoalRequestDto): Result<Unit, DomainError>

    suspend fun deleteGoal(goalId: Int): Result<Unit, DomainError>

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
        breakdown: BudgetBreakdownUpdate? = null,
    ): Result<Unit, DomainError>

    /** Creates an empty, open budget and gives its id. */
    suspend fun createBudget(month: Int, year: Int): Result<Int, DomainError>

    suspend fun updateBudgetStatus(
        budgetId: Int,
        isOpen: Boolean,
    ): Result<Unit, DomainError>

    suspend fun getBudgetYearSummary(year: Int): Result<BudgetYearSummaryDto, DomainError>

    suspend fun getAnnualPlanOverview(year: Int): Result<AnnualPlanOverviewDto, DomainError>

    suspend fun getAnnualPlanConfig(year: Int): Result<AnnualPlanConfigDto, DomainError>

    suspend fun saveAnnualPlanConfig(
        year: Int,
        request: SaveAnnualPlanConfigRequestDto,
    ): Result<AnnualPlanConfigDto, DomainError>

    suspend fun setAnnualPlanning(enabled: Boolean): Result<AnnualPlanningResponseDto, DomainError>

    suspend fun getMonthlyExpensesIncomeDistribution(
        month: Int,
        year: Int,
    ): Result<MonthlyExpensesIncomeDistributionDto, DomainError>

    suspend fun getMonthlyPatrimonyProjections(): Result<MonthlyPatrimonyProjectionsDto, DomainError>

    suspend fun getStatsCounters(): Result<StatsCountersDto, DomainError>

    suspend fun getMonthByMonthStats(limit: Int): Result<List<MonthByMonthStatsDto>, DomainError>

    suspend fun getYearlyIncomeExpenseDistribution(
        year: Int,
    ): Result<YearlyIncomeExpenseDistributionDto, DomainError>

    suspend fun getCategoryExpensesEvolution(id: Int): Result<List<StatsEvolutionPointDto>, DomainError>

    suspend fun getEntityExpensesEvolution(id: Int): Result<List<StatsEvolutionPointDto>, DomainError>

    suspend fun getTagExpensesEvolution(id: Int): Result<List<StatsEvolutionPointDto>, DomainError>
}
