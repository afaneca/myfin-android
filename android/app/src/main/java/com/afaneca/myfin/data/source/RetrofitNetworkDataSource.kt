package com.afaneca.myfin.data.source

import com.afaneca.myfin.data.model.AnnualPlanConfigDto
import com.afaneca.myfin.data.model.AnnualPlanOverviewDto
import com.afaneca.myfin.data.model.AnnualPlanningRequestDto
import com.afaneca.myfin.data.model.AnnualPlanningResponseDto
import com.afaneca.myfin.data.model.BudgetYearSummaryDto
import com.afaneca.myfin.data.model.SaveAnnualPlanConfigRequestDto
import com.afaneca.myfin.data.model.AddTransactionStep0ResponseDto
import com.afaneca.myfin.data.model.AttemptLoginResponseDto
import com.afaneca.myfin.data.model.AutoCatResponseDto
import com.afaneca.myfin.data.network.MyFinApiServices
import com.afaneca.myfin.data.common.safeApiCall
import com.afaneca.myfin.data.model.FilteredResultsByPageDto
import com.afaneca.myfin.data.model.TransactionDto
import com.afaneca.myfin.data.common.API_VERSION_HEADER
import com.afaneca.myfin.data.model.GoalRequestDto
import com.afaneca.myfin.data.model.GoalsResponseDto
import com.afaneca.myfin.data.model.BudgetListItemDto
import com.afaneca.myfin.data.model.BudgetDetailsDto
import com.afaneca.myfin.data.model.BudgetUpdateRequestDto
import com.afaneca.myfin.data.model.BudgetStatusUpdateRequestDto
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.BudgetBreakdownUpdate
import com.afaneca.myfin.domain.model.BudgetItem
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.common.map
import okhttp3.HttpUrl.Companion.toHttpUrl
import javax.inject.Inject
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException

/**
 * The concrete implementation of the [NetworkDataSource] that uses Retrofit to make network calls.
 */
class RetrofitNetworkDataSource @Inject constructor(
    private val apiServices: MyFinApiServices,
    private val transientDataSource: TransientDataSource,
) : NetworkDataSource {

    override suspend fun attemptLogin(
        username: String,
        password: String,
        baseApiUrl: String,
    ): Result<AttemptLoginResponseDto, DomainError> {
        return safeApiCall(transientDataSource, invalidateSessionOnUnauthorized = false) {
            apiServices.attemptLogin(username, password, baseApiUrl.toHttpUrl())
        }
    }

    override suspend fun getTransactionsListByPage(
        page: Int,
        pageSize: Int,
        query: String?,
        month: Int?,
        year: Int?,
    ): Result<FilteredResultsByPageDto<TransactionDto>, DomainError> {
        return safeApiCall(transientDataSource) {
            apiServices.getTransactionsListByPage(page, pageSize, query, month, year)
        }
    }

    override suspend fun getTransactionsForCategoryInMonth(
        month: Int,
        year: Int,
        categoryId: Int,
        type: String,
    ): Result<List<TransactionDto>, DomainError> {
        return safeApiCall(transientDataSource) {
            apiServices.getTransactionsForCategoryInMonth(
                month = month,
                year = year,
                categoryId = categoryId,
                type = type,
            )
        }
    }

    override suspend fun addTransactionStep0(): Result<AddTransactionStep0ResponseDto, DomainError> {
        return safeApiCall(transientDataSource) {
            apiServices.addTransactionStep0()
        }
    }

    override suspend fun createTransaction(
        amount: String,
        type: String,
        description: String?,
        entityId: Int?,
        accountFromId: Int?,
        accountToId: Int?,
        categoryId: Int?,
        dateTimestamp: Long,
        isEssential: Boolean,
    ): Result<Unit, DomainError> {
        return safeApiCall(transientDataSource) {
            apiServices.createTransaction(
                amount = amount,
                type = type,
                description = description,
                entityId = entityId,
                accountFromId = accountFromId,
                accountToId = accountToId,
                categoryId = categoryId,
                dateTimestamp = dateTimestamp,
                isEssential = isEssential,
            )
        }
    }

    override suspend fun updateTransaction(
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
    ): Result<Unit, DomainError> {
        return safeApiCall(transientDataSource) {
            apiServices.updateTransaction(
                transactionId = transactionId,
                amount = amount,
                type = type,
                description = description,
                entityId = entityId,
                accountFromId = accountFromId,
                accountToId = accountToId,
                categoryId = categoryId,
                dateTimestamp = dateTimestamp,
                isEssential = isEssential,
            )
        }
    }

    override suspend fun deleteTransaction(transactionId: Int): Result<Unit, DomainError> {
        return safeApiCall(transientDataSource) {
            apiServices.deleteTransaction(transactionId)
        }.map { Unit }
    }

    override suspend fun autoCategorizeTransaction(
        description: String,
        amount: String,
        accountFromId: Int,
        accountToId: Int,
    ): Result<AutoCatResponseDto, DomainError> {
        return safeApiCall(transientDataSource) {
            apiServices.autoCategorizeTransaction(
                description = description,
                amount = amount,
                accountFromId = accountFromId,
                accountToId = accountToId,
            )
        }
    }

    override suspend fun getAccountPage(page: Int, pageSize: Int, search: String?, type: String?) =
        safeApiCall(transientDataSource) {
            apiServices.getAccountPage(page, pageSize, search, type)
        }

    override suspend fun createAccount(
        name: String,
        type: String,
        description: String?,
        status: String,
        excludeFromBudgets: Boolean,
        currentBalance: String,
        colorGradient: String?,
    ): Result<Unit, DomainError> {
        return safeApiCall(transientDataSource) {
            apiServices.createAccount(
                name = name,
                type = type,
                description = description,
                status = status,
                excludeFromBudgets = excludeFromBudgets,
                currentBalance = currentBalance,
                colorGradient = colorGradient,
            )
        }.map { Unit }
    }

    override suspend fun updateAccount(
        accountId: Int,
        name: String,
        type: String,
        description: String?,
        status: String,
        excludeFromBudgets: Boolean,
        colorGradient: String?,
    ): Result<Unit, DomainError> {
        return safeApiCall(transientDataSource) {
            apiServices.updateAccount(
                accountId = accountId,
                name = name,
                type = type,
                description = description,
                status = status,
                excludeFromBudgets = excludeFromBudgets,
                colorGradient = colorGradient,
            )
        }.map { Unit }
    }

    override suspend fun deleteAccount(accountId: Int): Result<Unit, DomainError> {
        return safeApiCall(transientDataSource) {
            apiServices.deleteAccount(accountId)
        }.map { Unit }
    }

    override suspend fun getCategories() = safeApiCall(transientDataSource) {
        apiServices.getCategories()
    }

    override suspend fun createCategory(
        name: String,
        description: String?,
        colorGradient: String,
        iconKey: String,
        status: String,
        excludeFromBudgets: Boolean,
    ): Result<Unit, DomainError> = safeApiCall(transientDataSource) {
        apiServices.createCategory(
            name = name,
            description = description,
            colorGradient = colorGradient,
            iconKey = iconKey,
            status = status,
            excludeFromBudgets = excludeFromBudgets,
        )
    }.map { Unit }

    override suspend fun updateCategory(
        categoryId: Int,
        name: String,
        description: String?,
        colorGradient: String,
        iconKey: String,
        status: String,
        excludeFromBudgets: Boolean,
    ): Result<Unit, DomainError> = safeApiCall(transientDataSource) {
        apiServices.updateCategory(
            categoryId = categoryId,
            name = name,
            description = description,
            colorGradient = colorGradient,
            iconKey = iconKey,
            status = status,
            excludeFromBudgets = excludeFromBudgets,
        )
    }.map { Unit }

    override suspend fun deleteCategory(categoryId: Int): Result<Unit, DomainError> =
        safeApiCall(transientDataSource) {
            apiServices.deleteCategory(categoryId)
        }.map { Unit }

    override suspend fun getEntities() = safeApiCall(transientDataSource) {
        apiServices.getEntities()
    }

    override suspend fun createEntity(name: String): Result<Unit, DomainError> =
        safeApiCall(transientDataSource) {
            apiServices.createEntity(name)
        }.map { Unit }

    override suspend fun updateEntity(entityId: Int, name: String): Result<Unit, DomainError> =
        safeApiCall(transientDataSource) {
            apiServices.updateEntity(entityId, name)
        }.map { Unit }

    override suspend fun deleteEntity(entityId: Int): Result<Unit, DomainError> =
        safeApiCall(transientDataSource) {
            apiServices.deleteEntity(entityId)
        }.map { Unit }

    override suspend fun getGoals(onlyActive: Boolean): Result<Pair<GoalsResponseDto, String?>, DomainError> =
        safeApiCall(transientDataSource) {
            val response = apiServices.getGoals(onlyActive)
            val body = response.body()
            if (!response.isSuccessful || body == null) throw HttpException(response)
            body to response.headers()[API_VERSION_HEADER]
        }

    override suspend fun createGoal(request: GoalRequestDto): Result<Unit, DomainError> =
        safeApiCall(transientDataSource) {
            apiServices.createGoal(request)
        }.map { Unit }

    override suspend fun updateGoal(goalId: Int, request: GoalRequestDto): Result<Unit, DomainError> =
        safeApiCall(transientDataSource) {
            apiServices.updateGoal(goalId, request)
        }.map { Unit }

    override suspend fun deleteGoal(goalId: Int): Result<Unit, DomainError> =
        safeApiCall(transientDataSource) {
            apiServices.deleteGoal(goalId)
        }.map { Unit }

    override suspend fun getBudgetsListByPage(
        page: Int,
        pageSize: Int,
        query: String?,
        status: String?,
    ): Result<FilteredResultsByPageDto<BudgetListItemDto>, DomainError> {
        return safeApiCall(transientDataSource) {
            apiServices.getBudgetsListByPage(
                page = page,
                pageSize = pageSize,
                query = query,
                status = status,
            )
        }
    }
    override suspend fun getBudgetDetails(
        budgetId: Int,
    ): Result<BudgetDetailsDto, DomainError> {
        return safeApiCall(transientDataSource) {
            apiServices.getBudgetDetails(budgetId)
        }
    }

    override suspend fun updateBudget(
        budgetId: Int,
        budget: com.afaneca.myfin.domain.model.BudgetDetails,
        observations: String,
        breakdown: BudgetBreakdownUpdate?,
    ): Result<Unit, DomainError> {
        val categoryValues = JSONArray().apply {
            budget.categories.forEach { category ->
                val values = JSONObject()
                    .put("category_id", category.id)
                    .put("planned_value_debit", category.plannedExpenses.toPlainString())
                    .put("planned_value_credit", category.plannedIncome.toPlainString())
                // Leaving the items out keeps the ones on the server.
                if (breakdown?.categoryId == category.id) {
                    values.put(
                        if (breakdown.isExpenses) "expense_items" else "income_items",
                        breakdown.items.toJson(),
                    )
                }
                put(values)
            }
        }.toString()

        val result = safeApiCall(transientDataSource) {
            apiServices.updateBudget(
                BudgetUpdateRequestDto(
                    budgetId = budgetId,
                    month = budget.month,
                    year = budget.year,
                    observations = observations,
                    categoryValues = categoryValues,
                ),
            )
        }
        if (result is Result.Error && result.exception.isBreakdownConflict()) {
            return Result.Error(DomainError.Conflict, result.exception)
        }
        return result.map { Unit }
    }

    private fun List<BudgetItem>.toJson() = JSONArray().also { array ->
        forEachIndexed { index, item ->
            array.put(
                JSONObject()
                    .put("label", item.label)
                    .put("amount", item.amount.toPlainString())
                    .put("sort_order", index),
            )
        }
    }

    private fun Throwable?.isBreakdownConflict(): Boolean = this is HttpException && code() == 400 &&
        runCatching { response()?.errorBody()?.string() }.getOrNull()
            ?.contains(BREAKDOWN_CONFLICT_CODE) == true

    override suspend fun createBudget(month: Int, year: Int): Result<Int, DomainError> =
        safeApiCall(transientDataSource) {
            apiServices.createBudget(month = month, year = year, categoryValues = "[]")
        }.map { it.budgetId }

    override suspend fun updateBudgetStatus(
        budgetId: Int,
        isOpen: Boolean,
    ): Result<Unit, DomainError> {
        return safeApiCall(transientDataSource) {
            apiServices.updateBudgetStatus(
                BudgetStatusUpdateRequestDto(
                    budgetId = budgetId,
                    isOpen = isOpen,
                ),
            )
        }.map { Unit }
    }

    override suspend fun getBudgetYearSummary(year: Int) = safeApiCall(transientDataSource) {
        apiServices.getBudgetYearSummary(year)
    }

    override suspend fun getAnnualPlanOverview(year: Int) = safeApiCall(transientDataSource) {
        apiServices.getAnnualPlanOverview(year)
    }

    override suspend fun getAnnualPlanConfig(year: Int) = safeApiCall(transientDataSource) {
        apiServices.getAnnualPlanConfig(year)
    }

    override suspend fun saveAnnualPlanConfig(
        year: Int,
        request: SaveAnnualPlanConfigRequestDto,
    ) = safeApiCall(transientDataSource) {
        apiServices.saveAnnualPlanConfig(year, request)
    }

    override suspend fun setAnnualPlanning(enabled: Boolean) = safeApiCall(transientDataSource) {
        apiServices.setAnnualPlanning(AnnualPlanningRequestDto(enabled))
    }

    override suspend fun getMonthlyExpensesIncomeDistribution(
        month: Int,
        year: Int,
    ) = safeApiCall(transientDataSource) {
        apiServices.getMonthlyExpensesIncomeDistribution(month, year)
    }

    override suspend fun getMonthlyPatrimonyProjections() = safeApiCall(transientDataSource) {
        apiServices.getMonthlyPatrimonyProjections()
    }

    override suspend fun getStatsCounters() = safeApiCall(transientDataSource) {
        apiServices.getStatsCounters()
    }

    override suspend fun getMonthByMonthStats(limit: Int) = safeApiCall(transientDataSource) {
        apiServices.getMonthByMonthStats(limit)
    }

    override suspend fun getYearlyIncomeExpenseDistribution(year: Int) =
        safeApiCall(transientDataSource) {
            apiServices.getYearlyIncomeExpenseDistribution(year)
        }

    override suspend fun getCategoryExpensesEvolution(id: Int) = safeApiCall(transientDataSource) {
        apiServices.getCategoryExpensesEvolution(id)
    }

    override suspend fun getEntityExpensesEvolution(id: Int) = safeApiCall(transientDataSource) {
        apiServices.getEntityExpensesEvolution(id)
    }

    override suspend fun getTagExpensesEvolution(id: Int) = safeApiCall(transientDataSource) {
        apiServices.getTagExpensesEvolution(id)
    }

    private companion object {
        const val BREAKDOWN_CONFLICT_CODE = "BUDGET_BREAKDOWN_CONFLICT"
    }
}
