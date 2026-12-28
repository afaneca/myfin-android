package com.afaneca.myfin.testing

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.SavedStateHandle
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.*
import com.afaneca.myfin.domain.repository.*
import com.afaneca.myfin.domain.usecase.*
import com.afaneca.myfin.ui.accounts.AccountsViewModel
import com.afaneca.myfin.ui.categories.CategoriesViewModel
import com.afaneca.myfin.ui.entities.EntitiesViewModel
import com.afaneca.myfin.ui.login.LoginViewModel
import com.afaneca.myfin.ui.main.MainViewModel
import com.afaneca.myfin.ui.transactions.add.AddTransactionViewModel
import com.afaneca.myfin.ui.transactions.list.TransactionListViewModel
import com.afaneca.myfin.budgets.FakeBudgetTransactionGateway
import com.afaneca.myfin.budgets.budgetTransaction
import java.math.BigDecimal
import kotlinx.coroutines.flow.*
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl

const val FIXTURE_USERNAME = "test-user"
const val FIXTURE_PASSWORD = "not-a-real-password"
fun account(id: Int = 1, name: String = "Everyday account", type: AccountType = AccountType.CHECKING) =
    UserAccount(id, name, "100.50".toBigDecimal(), type, "Account notes", "Ativa", "blue-gradient", false)
fun category(id: Int = 1, name: String = "Food") = Category(id, name, "Category notes", false, true,
    "blue-gradient", "groceries", "Ativa", "M")
fun entity(id: Int = 1, name: String = "Local shop") = Entity(id, name)

class FakeAccounts : AccountGateway {
    data class Write(val id: Int?, val name: String, val type: AccountType, val description: String?,
        val status: String, val exclude: Boolean, val color: String?, val initialBalance: BigDecimal? = null)
    var items = listOf(account(), account(2, "Savings account", AccountType.SAVINGS))
    var loads = 0
    val writes = mutableListOf<Write>()
    val deletions = mutableListOf<Int>()
    val digest = MutableStateFlow(BalanceDigest())
    var refreshedAccounts: List<UserAccount>? = null
    var loadResponse: suspend () -> Result<List<UserAccount>, DomainError> = { Result.Success(items) }
    var writeResult: Result<Unit, DomainError> = Result.Success(Unit)
    var beforeWrite: suspend () -> Unit = {}
    override fun refreshBalanceDigest(accounts: List<UserAccount>, expectedSessionVersion: Long): Boolean { refreshedAccounts = accounts; return true }
    override fun observeBalanceDigest(): Flow<BalanceDigest> = digest
    override suspend fun getAccounts(): Result<List<UserAccount>, DomainError> { loads++; return loadResponse() }
    val requestedPages = mutableListOf<Int>()
    override suspend fun getAccountPage(page: Int, pageSize: Int, search: String?, type: AccountType?): Result<AccountPage, DomainError> {
        requestedPages += page
        return when (val response = getAccounts()) {
            is Result.Error -> response
            is Result.Success -> {
                val matches = response.data.filter {
                    (type == null || it.type == type) && (search == null ||
                        it.name.contains(search, true) || it.description.orEmpty().contains(search, true))
                }
                Result.Success(AccountPage(matches.drop(page * pageSize).take(pageSize), matches.size))
            }
        }
    }
    override suspend fun createAccount(name: String, type: AccountType, description: String?, status: String,
        excludeFromBudgets: Boolean, currentBalance: BigDecimal, colorGradient: String?): Result<Unit, DomainError> {
        writes += Write(null, name, type, description, status, excludeFromBudgets, colorGradient, currentBalance)
        beforeWrite()
        if (writeResult is Result.Success) items = items + account(3, name, type).copy(description = description,
            status = status, colorGradient = colorGradient, isToExcludeFromBudgets = excludeFromBudgets)
        return writeResult
    }
    override suspend fun updateAccount(accountId: Int, name: String, type: AccountType, description: String?,
        status: String, excludeFromBudgets: Boolean, colorGradient: String?): Result<Unit, DomainError> {
        writes += Write(accountId, name, type, description, status, excludeFromBudgets, colorGradient)
        beforeWrite()
        if (writeResult is Result.Success) items = items.map { if (it.id == accountId) it.copy(name = name,
            type = type, description = description, status = status, colorGradient = colorGradient,
            isToExcludeFromBudgets = excludeFromBudgets) else it }
        return writeResult
    }
    override suspend fun deleteAccount(accountId: Int): Result<Unit, DomainError> {
        deletions += accountId; beforeWrite()
        if (writeResult is Result.Success) items = items.filterNot { it.id == accountId }
        return writeResult
    }
}

class FakeCategories : CategoryGateway {
    data class Write(val id: Int?, val name: String, val description: String?, val color: String,
        val icon: String, val status: String, val excluded: Boolean)
    var items = listOf(category(), category(2, "Travel"))
    var loads = 0
    val writes = mutableListOf<Write>()
    val deletions = mutableListOf<Int>()
    var loadResponse: suspend () -> Result<List<Category>, DomainError> = { Result.Success(items) }
    var writeResult: Result<Unit, DomainError> = Result.Success(Unit)
    var beforeWrite: suspend () -> Unit = {}
    override suspend fun getCategories(): Result<List<Category>, DomainError> { loads++; return loadResponse() }
    override suspend fun createCategory(name: String, description: String?, colorGradient: String, iconKey: String,
        status: String, excludeFromBudgets: Boolean): Result<Unit, DomainError> = save(null, name, description,
            colorGradient, iconKey, status, excludeFromBudgets)
    override suspend fun updateCategory(categoryId: Int, name: String, description: String?, colorGradient: String,
        iconKey: String, status: String, excludeFromBudgets: Boolean): Result<Unit, DomainError> = save(categoryId,
            name, description, colorGradient, iconKey, status, excludeFromBudgets)
    private suspend fun save(id: Int?, name: String, description: String?, color: String, icon: String,
        status: String, excluded: Boolean): Result<Unit, DomainError> {
        writes += Write(id, name, description, color, icon, status, excluded); beforeWrite()
        if (writeResult is Result.Success) {
            val updated = category(id ?: 3, name).copy(description = description, colorGradient = color,
                iconKey = icon, status = status, excludeFromBudgets = excluded)
            items = if (id == null) items + updated else items.map { if (it.categoryId == id) updated else it }
        }
        return writeResult
    }
    override suspend fun deleteCategory(categoryId: Int): Result<Unit, DomainError> {
        deletions += categoryId; beforeWrite()
        if (writeResult is Result.Success) items = items.filterNot { it.categoryId == categoryId }
        return writeResult
    }
}

class FakeEntities : EntityGateway {
    var items = listOf(entity(), entity(2, "Online shop"))
    var loads = 0
    val writes = mutableListOf<Pair<Int?, String>>()
    val deletions = mutableListOf<Int>()
    var loadResponse: suspend () -> Result<List<Entity>, DomainError> = { Result.Success(items) }
    var writeResult: Result<Unit, DomainError> = Result.Success(Unit)
    var beforeWrite: suspend () -> Unit = {}
    override suspend fun getEntities(): Result<List<Entity>, DomainError> { loads++; return loadResponse() }
    override suspend fun createEntity(name: String): Result<Unit, DomainError> = save(null, name)
    override suspend fun updateEntity(entityId: Int, name: String): Result<Unit, DomainError> = save(entityId, name)
    private suspend fun save(id: Int?, name: String): Result<Unit, DomainError> {
        writes += id to name; beforeWrite()
        if (writeResult is Result.Success) items = if (id == null) items + entity(3, name)
            else items.map { if (it.entityId == id) entity(id, name) else it }
        return writeResult
    }
    override suspend fun deleteEntity(entityId: Int): Result<Unit, DomainError> {
        deletions += entityId; beforeWrite()
        if (writeResult is Result.Success) items = items.filterNot { it.entityId == entityId }
        return writeResult
    }
}

class FakeTransactions : TransactionGateway by FakeBudgetTransactionGateway() {
    data class Page(val page: Int, val pageSize: Int, val query: String?)
    data class Write(val id: Int?, val type: TransactionType, val amount: BigDecimal, val description: String?,
        val entityId: Int?, val from: Int?, val to: Int?, val categoryId: Int?, val date: Long, val essential: Boolean)
    var items = listOf(budgetTransaction(), budgetTransaction(2, "Lunch"))
    var form = AddTransactionFormData(listOf(account(), account(2, "Savings account", AccountType.SAVINGS)),
        listOf(category(), category(2, "Inactive").copy(isActive = false)), listOf(entity()))
    var formLoads = 0
    var formResult: Result<AddTransactionFormData, DomainError>? = null
    val pages = mutableListOf<Page>()
    val writes = mutableListOf<Write>()
    val deletions = mutableListOf<Int>()
    var autoCalls = 0
    var suggestion: Result<AutoCatSuggestion, DomainError> = Result.Success(AutoCatSuggestion(1, 1))
    var pageResponse: suspend (Page) -> Result<FilteredResultsByPage<Transaction>, DomainError> = {
        val filtered = items.filter { item -> it.query.isNullOrBlank() || item.description.contains(it.query, true) }
        Result.Success(FilteredResultsByPage(filtered, filtered.size, items.size))
    }
    var writeResult: Result<Unit, DomainError> = Result.Success(Unit)
    var beforeWrite: suspend () -> Unit = {}
    override suspend fun getTransactionsListByPage(page: Int, pageSize: Int, query: String?, month: Int?, year: Int?)
        : Result<FilteredResultsByPage<Transaction>, DomainError> {
        val request = Page(page, pageSize, query); pages += request; return pageResponse(request)
    }
    override suspend fun getAddTransactionFormData(): Result<AddTransactionFormData, DomainError> {
        formLoads++; return formResult ?: Result.Success(form)
    }
    override suspend fun addTransaction(type: TransactionType, amount: BigDecimal, description: String?,
        entityId: Int?, accountFromId: Int?, accountToId: Int?, categoryId: Int?, dateTimestamp: Long,
        isEssential: Boolean): Result<Unit, DomainError> = save(null, type, amount, description, entityId,
            accountFromId, accountToId, categoryId, dateTimestamp, isEssential)
    override suspend fun updateTransaction(transactionId: Int, type: TransactionType, amount: BigDecimal,
        description: String?, entityId: Int?, accountFromId: Int?, accountToId: Int?, categoryId: Int?,
        dateTimestamp: Long, isEssential: Boolean): Result<Unit, DomainError> = save(transactionId, type,
            amount, description, entityId, accountFromId, accountToId, categoryId, dateTimestamp, isEssential)
    private suspend fun save(id: Int?, type: TransactionType, amount: BigDecimal, description: String?,
        entityId: Int?, from: Int?, to: Int?, categoryId: Int?, date: Long, essential: Boolean): Result<Unit, DomainError> {
        writes += Write(id, type, amount, description, entityId, from, to, categoryId, date, essential); beforeWrite()
        if (writeResult is Result.Success) {
            val updated = budgetTransaction(id ?: 3, description.orEmpty()).copy(type = type, amount = amount)
            items = if (id == null) items + updated else items.map { if (it.transactionId == id) updated else it }
        }
        return writeResult
    }
    override suspend fun deleteTransaction(transactionId: Int): Result<Unit, DomainError> {
        deletions += transactionId; beforeWrite()
        if (writeResult is Result.Success) items = items.filterNot { it.transactionId == transactionId }
        return writeResult
    }
    override suspend fun autoCategorizeTransaction(description: String, amount: BigDecimal, accountFromId: Int,
        accountToId: Int): Result<AutoCatSuggestion, DomainError> { autoCalls++; return suggestion }
}

class FakeAuth : AuthGateway, AuthenticationGateway {
    val authenticated = MutableStateFlow(false)
    val invalidation = MutableStateFlow(0L)
    var session: SessionData? = null
    var savedUser: String? = null
    var logoutCalls = 0
    val expectedOrigins = mutableListOf<String?>()
    val attempts = mutableListOf<Pair<String, String>>()
    var beforeLogin: suspend () -> Unit = {}
    var result: Result<LoginResult, DomainError> = Result.Success(LoginResult("synthetic-session", FIXTURE_USERNAME,
        0, listOf(account()), "EUR"))
    override suspend fun login(username: String, password: String, expectedBaseApiUrl: String?): Result<LoginResult, DomainError> {
        expectedOrigins += expectedBaseApiUrl
        attempts += username to password; beforeLogin()
        if (result is Result.Success) {
            session = SessionData(username, "synthetic-session", "EUR")
            authenticated.value = true; savedUser = username
        }
        return result
    }
    override fun getSessionKey(): String? = session?.sessionKey
    override fun getUsername(): String? = session?.username
    override suspend fun getSavedUsername(): String? = savedUser
    override suspend fun logout() { logoutCalls++; session = null; savedUser = null; authenticated.value = false }
    override fun observeSessionInvalidation(): Flow<Long> = invalidation
    override fun observeIsAuthenticated(): Flow<Boolean> = authenticated
}

class FakeBiometrics : BiometricGateway {
    var available = false
    var enrolled = false
    var enabled = false
    var credential: BiometricCredentials? = null
    var authentication: BiometricAuthResult = BiometricAuthResult.Cancelled
    var prompts = 0
    var beforeAuthentication: suspend () -> Unit = {}
    var disables = 0
    override fun isBiometricAvailable() = available
    override fun isBiometricEnrolled() = enrolled
    override suspend fun isBiometricEnabled() = enabled
    override suspend fun getBiometricCredentials() = credential
    var pendingSetup: BiometricSetupCredentials? = null
    override fun prepareSetup(username: String, password: String, expectedSessionVersion: Long): Boolean {
        pendingSetup = BiometricSetupCredentials(username, password, expectedSessionVersion)
        return true
    }
    override fun takeSetupCredentials(): BiometricSetupCredentials? = pendingSetup.also { pendingSetup = null }
    val savedSetups = mutableListOf<BiometricSetupCredentials>()
    var setupResult: BiometricAuthResult = BiometricAuthResult.EncryptionSuccess("synthetic", "synthetic")
    override suspend fun saveBiometricCredentials(username: String, password: String, activity: FragmentActivity,
        expectedSessionVersion: Long): BiometricAuthResult {
        savedSetups += BiometricSetupCredentials(username, password, expectedSessionVersion)
        return setupResult
    }
    override suspend fun authenticateWithBiometric(activity: FragmentActivity): BiometricAuthResult { prompts++; beforeAuthentication(); return authentication }
    override suspend fun disableBiometric() { disables++; enabled = false; credential = null; pendingSetup = null }
}

class FakeSettings : SettingsGateway {
    val dynamicTheme = MutableStateFlow(false)
    override fun observeUseDynamicTheme(): Flow<Boolean> = dynamicTheme
    override suspend fun getBaseApiUrl(): Result<HttpUrl, DomainError> = Result.Success("https://example.invalid/".toHttpUrl())
    override suspend fun setBaseApiUrl(url: String): Result<Boolean, DomainError> = Result.Success(true)
    override suspend fun getUseDynamicTheme(): Result<Boolean, DomainError> = Result.Success(dynamicTheme.value)
    override suspend fun setUseDynamicTheme(useDynamicTheme: Boolean): Result<Boolean, DomainError> {
        dynamicTheme.value = useDynamicTheme; return Result.Success(true)
    }
}

fun FakeAccounts.viewModel() = AccountsViewModel(GetAccountsUseCase(this), CreateAccountUseCase(this),
    UpdateAccountUseCase(this), DeleteAccountUseCase(this))
fun FakeCategories.viewModel() = CategoriesViewModel(GetCategoriesUseCase(this), CreateCategoryUseCase(this),
    UpdateCategoryUseCase(this), DeleteCategoryUseCase(this))
fun FakeEntities.viewModel() = EntitiesViewModel(GetEntitiesUseCase(this), CreateEntityUseCase(this),
    UpdateEntityUseCase(this), DeleteEntityUseCase(this))
fun FakeTransactions.listViewModel() = TransactionListViewModel(GetTransactionListByPageUseCase(this), DeleteTransactionUseCase(this))
fun FakeTransactions.formViewModel() = AddTransactionViewModel(GetAddTransactionFormDataUseCase(this), AddTransactionUseCase(this),
    UpdateTransactionUseCase(this), AutoCategorizeTransactionUseCase(this))
fun FakeAuth.loginViewModel(accounts: FakeAccounts = FakeAccounts(), bio: FakeBiometrics = FakeBiometrics(),
    handle: SavedStateHandle = SavedStateHandle()): LoginViewModel {
    val login = LoginUseCase(this, accounts)
    return LoginViewModel(handle, login, CheckLoginStatusUseCase(this, bio), BiometricLoginUseCase(bio, login), PrepareBiometricSetupUseCase(bio))
}
fun FakeAuth.mainViewModel(accounts: FakeAccounts = FakeAccounts(), bio: FakeBiometrics = FakeBiometrics(),
    settings: FakeSettings = FakeSettings(), onboarding: FakeOnboarding = FakeOnboarding(completed = true)) = MainViewModel(ObserveUseDynamicThemeUseCase(settings),
        ObserveBalanceDigestUseCase(accounts), ObserveAuthenticatedUseCase(this), ObserveSessionInvalidationUseCase(this), LogoutUseCase(this, bio),
        HasSessionDataUseCase(this), HasCompletedOnboardingUseCase(onboarding))

fun monthlyCategory(planned: String, spent: String, excluded: Boolean = false, id: Int = 1, name: String = "Food") = StatsMonthlyCategory(
    id = id, name = name, colorGradient = null, iconKey = null, income = BigDecimal.ZERO,
    expense = spent.toBigDecimal(), plannedExpense = planned.toBigDecimal(), isExcludedFromBudgets = excluded,
)

class FakeStats : StatsGateway {
    val monthRequests = mutableListOf<Pair<Int, Int>>()
    var monthResponse: suspend () -> Result<List<StatsMonthlyCategory>, DomainError> = {
        Result.Success(listOf(monthlyCategory(planned = "500", spent = "200")))
    }
    override suspend fun getMonthlyDistribution(month: Int, year: Int): Result<List<StatsMonthlyCategory>, DomainError> {
        monthRequests += month to year
        return monthResponse()
    }
    override suspend fun getDashboardStats(month: Int, year: Int, limit: Int): Result<StatsDashboardData, DomainError> =
        error("Not used")
    override suspend fun getEvolution(dimension: StatsDimension, id: Int): Result<List<StatsEvolutionPoint>, DomainError> =
        error("Not used")
}
