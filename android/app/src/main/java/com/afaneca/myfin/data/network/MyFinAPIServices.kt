package com.afaneca.myfin.data.network

import com.afaneca.myfin.data.model.AddTransactionStep0ResponseDto
import com.afaneca.myfin.data.model.AttemptLoginResponseDto
import com.afaneca.myfin.data.model.AutoCatResponseDto
import com.afaneca.myfin.data.model.BudgetListItemDto
import com.afaneca.myfin.data.model.BudgetDetailsDto
import com.afaneca.myfin.data.model.BudgetUpdateRequestDto
import com.afaneca.myfin.data.model.AnnualPlanConfigDto
import com.afaneca.myfin.data.model.AnnualPlanOverviewDto
import com.afaneca.myfin.data.model.AnnualPlanningRequestDto
import com.afaneca.myfin.data.model.AnnualPlanningResponseDto
import com.afaneca.myfin.data.model.BudgetStatusUpdateRequestDto
import com.afaneca.myfin.data.model.BudgetYearSummaryDto
import com.afaneca.myfin.data.model.CreateBudgetResponseDto
import com.afaneca.myfin.data.model.SaveAnnualPlanConfigRequestDto
import com.afaneca.myfin.data.model.FilteredResultsByPageDto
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
import retrofit2.http.*
import okhttp3.HttpUrl
import retrofit2.Response

/**
 * Created by me on 09/12/2020
 */
interface MyFinApiServices {

    /*region Auth*/
    @FormUrlEncoded
    @POST("auth/")
    suspend fun attemptLogin(
        @Field("username")
        username: String,
        @Field("password")
        password: String,
        @Tag baseApiUrl: HttpUrl,
    ): AttemptLoginResponseDto
    /*endregion*/

    /*region Transactions*/
    @GET("trxs/filteredByPage/{page}")
    suspend fun getTransactionsListByPage(
        @Path(value = "page", encoded = true) page: Int,
        @Query("page_size") pageSize: Int,
        @Query("query") query: String?,
        @Query("month") month: Int? = null,
        @Query("year") year: Int? = null,
    ): FilteredResultsByPageDto<TransactionDto>

    @GET("trxs/inMonthAndCategory")
    suspend fun getTransactionsForCategoryInMonth(
        @Query("month") month: Int,
        @Query("year") year: Int,
        @Query("cat_id") categoryId: Int,
        @Query("type") type: String,
    ): List<TransactionDto>

    @POST("trxs/step0")
    suspend fun addTransactionStep0(): AddTransactionStep0ResponseDto

    @FormUrlEncoded
    @POST("trxs/step1")
    suspend fun createTransaction(
        @Field("amount") amount: String,
        @Field("type") type: String,
        @Field("description") description: String?,
        @Field("entity_id") entityId: Int?,
        @Field("account_from_id") accountFromId: Int?,
        @Field("account_to_id") accountToId: Int?,
        @Field("category_id") categoryId: Int?,
        @Field("date_timestamp") dateTimestamp: Long,
        @Field("is_essential") isEssential: Boolean,
    )

    @FormUrlEncoded
    @PUT("trxs/")
    suspend fun updateTransaction(
        @Field("transaction_id") transactionId: Int,
        @Field("new_amount") amount: String,
        @Field("new_type") type: String,
        @Field("new_description") description: String?,
        @Field("new_entity_id") entityId: Int?,
        @Field("new_account_from_id") accountFromId: Int?,
        @Field("new_account_to_id") accountToId: Int?,
        @Field("new_category_id") categoryId: Int?,
        @Field("new_date_timestamp") dateTimestamp: Long,
        @Field("new_is_essential") isEssential: Boolean,
    )

    @FormUrlEncoded
    @HTTP(method = "DELETE", path = "trxs/", hasBody = true)
    suspend fun deleteTransaction(
        @Field("transaction_id") transactionId: Int,
    ): String

    @FormUrlEncoded
    @POST("trxs/auto-cat-trx")
    suspend fun autoCategorizeTransaction(
        @Field("description") description: String,
        @Field("amount") amount: String,
        @Field("account_from_id") accountFromId: Int,
        @Field("account_to_id") accountToId: Int,
    ): AutoCatResponseDto
    /*endregion*/

    /*region Accounts*/
    @GET("accounts/")
    suspend fun getAccountPage(
        @Query("page") page: Int,
        @Query("page_size") pageSize: Int,
        @Query("search") search: String?,
        @Query("types") type: String?,
        @Query("search_description") searchDescription: Boolean = true,
    ): AccountPageDto

    @FormUrlEncoded
    @POST("accounts/")
    suspend fun createAccount(
        @Field("name") name: String,
        @Field("type") type: String,
        @Field("description") description: String?,
        @Field("status") status: String,
        @Field("exclude_from_budgets") excludeFromBudgets: Boolean,
        @Field("current_balance") currentBalance: String,
        @Field("color_gradient") colorGradient: String?,
    ): String

    @FormUrlEncoded
    @PUT("accounts/")
    suspend fun updateAccount(
        @Field("account_id") accountId: Int,
        @Field("new_name") name: String,
        @Field("new_type") type: String,
        @Field("new_description") description: String?,
        @Field("new_status") status: String,
        @Field("exclude_from_budgets") excludeFromBudgets: Boolean,
        @Field("color_gradient") colorGradient: String?,
    ): String

    @FormUrlEncoded
    @HTTP(method = "DELETE", path = "accounts/", hasBody = true)
    suspend fun deleteAccount(
        @Field("account_id") accountId: Int,
    ): String
    /*endregion*/

    /*region Categories*/
    @GET("cats/")
    suspend fun getCategories(): List<CategoryDto>

    @FormUrlEncoded
    @POST("cats/")
    suspend fun createCategory(
        @Field("name") name: String,
        @Field("description") description: String?,
        @Field("color_gradient") colorGradient: String,
        @Field("icon_key") iconKey: String,
        @Field("status") status: String,
        @Field("exclude_from_budgets") excludeFromBudgets: Boolean,
    ): String

    @FormUrlEncoded
    @PUT("cats/")
    suspend fun updateCategory(
        @Field("category_id") categoryId: Int,
        @Field("new_name") name: String,
        @Field("new_description") description: String?,
        @Field("new_color_gradient") colorGradient: String,
        @Field("new_icon_key") iconKey: String,
        @Field("new_status") status: String,
        @Field("new_exclude_from_budgets") excludeFromBudgets: Boolean,
    ): String

    @FormUrlEncoded
    @HTTP(method = "DELETE", path = "cats/", hasBody = true)
    suspend fun deleteCategory(
        @Field("category_id") categoryId: Int,
    ): String
    /*endregion*/

    /*region Entities*/
    @GET("entities/")
    suspend fun getEntities(): List<EntityDto>

    @FormUrlEncoded
    @POST("entities/")
    suspend fun createEntity(
        @Field("name") name: String,
    ): String

    @FormUrlEncoded
    @PUT("entities/")
    suspend fun updateEntity(
        @Field("entity_id") entityId: Int,
        @Field("new_name") name: String,
    ): String

    @FormUrlEncoded
    @HTTP(method = "DELETE", path = "entities/", hasBody = true)
    suspend fun deleteEntity(
        @Field("entity_id") entityId: Int,
    ): String
    /*endregion*/

    /*region Goals*/
    // The whole response, so the repository can read the API version header.
    @GET("goals/")
    suspend fun getGoals(
        @Query("only_active") onlyActive: Boolean,
    ): Response<GoalsResponseDto>

    @POST("goals/")
    suspend fun createGoal(
        @Body request: GoalRequestDto,
    ): String

    @PUT("goals/{id}")
    suspend fun updateGoal(
        @Path(value = "id", encoded = true) goalId: Int,
        @Body request: GoalRequestDto,
    ): String

    @DELETE("goals/{id}")
    suspend fun deleteGoal(
        @Path(value = "id", encoded = true) goalId: Int,
    ): String
    /*endregion*/

    /*region Budgets*/
    @GET("budgets/filteredByPage/{page}")
    suspend fun getBudgetsListByPage(
        @Path(value = "page", encoded = true) page: Int,
        @Query("page_size") pageSize: Int,
        @Query("query") query: String?,
        @Query("status") status: String? = null,
    ): FilteredResultsByPageDto<BudgetListItemDto>

    @GET("budgets/{id}")
    suspend fun getBudgetDetails(
        @Path(value = "id", encoded = true) budgetId: Int,
    ): BudgetDetailsDto

    @PUT("budgets/")
    suspend fun updateBudget(
        @Body request: BudgetUpdateRequestDto,
    ): String

    /** Creates an open budget for [month]/[year]; an empty [categoryValues] (`[]`) plans nothing yet. */
    @FormUrlEncoded
    @POST("budgets/step1")
    suspend fun createBudget(
        @Field("month") month: Int,
        @Field("year") year: Int,
        @Field("cat_values_arr") categoryValues: String,
    ): CreateBudgetResponseDto

    @PUT("budgets/status")
    suspend fun updateBudgetStatus(
        @Body request: BudgetStatusUpdateRequestDto,
    ): String

    @GET("budgets/annual/{year}/summary")
    suspend fun getBudgetYearSummary(
        @Path(value = "year", encoded = true) year: Int,
    ): BudgetYearSummaryDto

    @GET("budgets/annual/{year}")
    suspend fun getAnnualPlanOverview(
        @Path(value = "year", encoded = true) year: Int,
    ): AnnualPlanOverviewDto

    @GET("budgets/annual/{year}/config")
    suspend fun getAnnualPlanConfig(
        @Path(value = "year", encoded = true) year: Int,
    ): AnnualPlanConfigDto

    @PUT("budgets/annual/{year}/config")
    suspend fun saveAnnualPlanConfig(
        @Path(value = "year", encoded = true) year: Int,
        @Body request: SaveAnnualPlanConfigRequestDto,
    ): AnnualPlanConfigDto
    /*endregion*/

    /*region Users*/
    @PUT("users/annual-planning")
    suspend fun setAnnualPlanning(
        @Body request: AnnualPlanningRequestDto,
    ): AnnualPlanningResponseDto
    /*endregion*/

    /*region Stats*/
    @GET("stats/dashboard/month-expenses-income-distribution")
    suspend fun getMonthlyExpensesIncomeDistribution(
        @Query("month") month: Int,
        @Query("year") year: Int,
    ): MonthlyExpensesIncomeDistributionDto

    @GET("stats/stats/monthly-patrimony-projections")
    suspend fun getMonthlyPatrimonyProjections(): MonthlyPatrimonyProjectionsDto

    @GET("stats/userStats")
    suspend fun getStatsCounters(): StatsCountersDto

    @GET("stats/dashboard/month-by-month")
    suspend fun getMonthByMonthStats(
        @Query("limit") limit: Int,
    ): List<MonthByMonthStatsDto>

    @GET("stats/year-by-year-income-expense-distribution")
    suspend fun getYearlyIncomeExpenseDistribution(
        @Query("year") year: Int,
    ): YearlyIncomeExpenseDistributionDto

    @GET("stats/category-expenses-evolution")
    suspend fun getCategoryExpensesEvolution(
        @Query("cat_id") categoryId: Int,
    ): List<StatsEvolutionPointDto>

    @GET("stats/category-expenses-evolution")
    suspend fun getEntityExpensesEvolution(
        @Query("ent_id") entityId: Int,
    ): List<StatsEvolutionPointDto>

    @GET("stats/category-expenses-evolution")
    suspend fun getTagExpensesEvolution(
        @Query("tag_id") tagId: Int,
    ): List<StatsEvolutionPointDto>
    /*endregion*/
}
