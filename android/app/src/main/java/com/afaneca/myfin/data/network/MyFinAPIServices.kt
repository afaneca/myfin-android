package com.afaneca.myfin.data.network

import com.afaneca.myfin.data.model.AddTransactionStep0ResponseDto
import com.afaneca.myfin.data.model.AttemptLoginResponseDto
import com.afaneca.myfin.data.model.AutoCatResponseDto
import com.afaneca.myfin.data.model.BudgetListItemDto
import com.afaneca.myfin.data.model.BudgetDetailsDto
import com.afaneca.myfin.data.model.BudgetUpdateRequestDto
import com.afaneca.myfin.data.model.BudgetStatusUpdateRequestDto
import com.afaneca.myfin.data.model.FilteredResultsByPageDto
import com.afaneca.myfin.data.model.TransactionDto
import com.afaneca.myfin.data.model.AccountListItemDto
import retrofit2.http.*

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
    ): AttemptLoginResponseDto
    /*endregion*/

    /*region Transactions*/
    @GET("trxs/filteredByPage/{page}")
    suspend fun getTransactionsListByPage(
        @Path(value = "page", encoded = true) page: Int,
        @Query("page_size") pageSize: Int,
        @Query("query") query: String?,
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
    suspend fun getAccounts(): List<AccountListItemDto>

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

    @PUT("budgets/status")
    suspend fun updateBudgetStatus(
        @Body request: BudgetStatusUpdateRequestDto,
    ): String
    /*endregion*/

    // STATS
    /*@GET("stats/dashboard/month-expenses-income-distribution")
    suspend fun getMonthlyExpensesIncomeDistribution(
        @Query("month") month: Int,
        @Query("year") year: Int
    ): MonthlyIncomeExpensesDistributionResponse

    // TRANSACTIONS
    @GET("trxs/filteredByPage/{page}")
    suspend fun getTransactionsListByPage(
        @Path(value = "page", encoded = true) page: Int,
        @Query("page_size") trxLimit: Int,
        @Query("query") query: String?
    ): FilteredResultsByPage<MyFinTransaction>

    @POST("trxs/step0")
    suspend fun addTransactionStep0(): AddTransactionStep0Response

    @FormUrlEncoded
    @POST("trxs/step1")
    suspend fun addTransactionStep1(
        @Field("amount") amount: String,
        @Field("type") type: Char,
        @Field("description") description: String? = null,
        @Field("entity_id") entityId: String? = null,
        @Field("account_from_id") accountFromId: String? = null,
        @Field("account_to_id") accountToId: String? = null,
        @Field("category_id") categoryId: String? = null,
        @Field("date_timestamp") dateTimestamp: Long,
        @Field("is_essential") isEssential: Boolean,
    ): Unit

    @FormUrlEncoded
    @PUT("trxs/")
    suspend fun updateTransaction(
        @Field("transaction_id") transactionId: Int,
        @Field("new_amount") amount: String,
        @Field("new_type") type: Char,
        @Field("new_description") description: String? = null,
        @Field("new_entity_id") entityId: String? = null,
        @Field("new_account_from_id") accountFromId: String? = null,
        @Field("new_account_to_id") accountToId: String? = null,
        @Field("new_category_id") categoryId: String? = null,
        @Field("new_date_timestamp") dateTimestamp: Long,
        @Field("new_is_essential") isEssential: Boolean,
    ): Unit


    @FormUrlEncoded
    @HTTP(method = "DELETE", path = "trxs/", hasBody = true)
    suspend fun deleteTransaction(
        @Field("transaction_id") transactionId: Int,
    ): Unit

    // BUDGETS
    @GET("budgets/filteredByPage/{page}")
    suspend fun getBudgetsList(
        @Path(value = "page", encoded = true) page: Int,
        @Query("page_size") trxLimit: Int,
    ): FilteredResultsByPage<MyFinBudget>

    @GET("budgets/{id}")
    suspend fun getBudgetDetails(
        @Path(value = "id", encoded = true) id: String
    ): BudgetDetailsResponse

    @FormUrlEncoded
    @PUT("budgets/{id}")
    suspend fun updateBudgetCategoryPlannedAmounts(
        @Path(value = "id", encoded = true) budgetId: String,
        @Field("category_id") catId: String,
        @Field("planned_expense") plannedExpense: String,
        @Field("planned_income") plannedIncome: String,
    ): Unit

    // ACCOUNTS
    @GET("accounts/")
    suspend fun getAccountsList(): AccountsListResponse*/
}
