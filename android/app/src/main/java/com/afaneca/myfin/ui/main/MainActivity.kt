package com.afaneca.myfin.ui.main

import com.afaneca.myfin.ui.onboarding.OnboardingScreen
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.SinglePaneSceneStrategy
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.Transaction
import com.afaneca.myfin.domain.model.TransactionType
import com.afaneca.myfin.domain.model.AccountType
import com.afaneca.myfin.ui.common.nav.BottomSheetSceneStrategy
import com.afaneca.myfin.ui.budgets.year.BudgetYearScreen
import com.afaneca.myfin.ui.budgets.year.YearPlanScreen
import com.afaneca.myfin.ui.budgets.year.category.YearCategoryScreen
import com.afaneca.myfin.ui.common.MFLoadingOverlay
import com.afaneca.myfin.ui.common.MFNavigationDrawerItem
import com.afaneca.myfin.ui.common.MFModalNavigationDrawer
import com.afaneca.myfin.ui.common.nav.MFNavDisplay
import com.afaneca.myfin.ui.common.nav.Navigator
import com.afaneca.myfin.ui.common.nav.rememberNavigationState
import com.afaneca.myfin.ui.common.nav.toEntries
import com.afaneca.myfin.ui.budgets.BudgetsScreen
import com.afaneca.myfin.ui.budgets.details.BudgetDetailsScreen
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownScreen
import com.afaneca.myfin.ui.budgets.categories.BudgetCategoryFilter
import com.afaneca.myfin.ui.budgets.categories.BudgetCategoriesScreen
import com.afaneca.myfin.ui.budgets.categorytransactions.BudgetCategoryTransactionsScreen
import com.afaneca.myfin.ui.accounts.AccountsScreen
import com.afaneca.myfin.ui.categories.CategoriesScreen
import com.afaneca.myfin.ui.entities.EntitiesScreen
import com.afaneca.myfin.ui.goals.details.GoalDetailsScreen
import com.afaneca.myfin.ui.goals.editor.GoalEditorScreen
import com.afaneca.myfin.ui.goals.list.GoalsScreen
import com.afaneca.myfin.ui.login.LoginScreen
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.login.biometric.BiometricSetupScreen
import com.afaneca.myfin.ui.dashboard.DashboardScreen
import com.afaneca.myfin.ui.settings.SettingsScreen
import com.afaneca.myfin.ui.theme.AppTheme
import com.afaneca.myfin.ui.transactions.add.AddTransactionScreen
import com.afaneca.myfin.ui.transactions.list.TransactionListScreen
import com.afaneca.myfin.ui.stats.StatsScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.serialization.Serializable

@Serializable
enum class AccountsAggregateFilter {
    CHECKING,
    DEBT,
    INVESTING,
}

private fun AccountsAggregateFilter.toAccountType(): AccountType {
    return when (this) {
        AccountsAggregateFilter.CHECKING -> AccountType.CHECKING
        AccountsAggregateFilter.DEBT -> AccountType.CREDIT
        AccountsAggregateFilter.INVESTING -> AccountType.INVESTMENT
    }
}

sealed interface AppRoute : NavKey {
    @Serializable
    data object Login : AppRoute

    @Serializable
    data object BiometricSetup : AppRoute

    @Serializable
    data object Onboarding : AppRoute

    @Serializable
    data object Settings : AppRoute

    @Serializable
    data object Home : AppRoute

    @Serializable
    data object Stats : AppRoute

    @Serializable
    data object Transactions : AppRoute

    @Serializable
    data object Accounts : AppRoute
    @Serializable
    data object Categories : AppRoute
    @Serializable
    data object Entities : AppRoute
    @Serializable
    data object Budgets : AppRoute
    @Serializable
    data class BudgetDetails(val budgetId: Int) : AppRoute

    @Serializable
    data object Goals : AppRoute

    @Serializable
    data class GoalDetails(val goalId: Int) : AppRoute

    /** [goalId] is null for a new goal. */
    @Serializable
    data class GoalEditor(val goalId: Int? = null) : AppRoute

    @Serializable
    data class BudgetYear(val year: Int) : AppRoute

    @Serializable
    data class YearPlan(val year: Int, val categoryId: Int? = null) : AppRoute

    @Serializable
    data class YearCategory(val year: Int, val categoryId: Int) : AppRoute

    @Serializable
    data class BudgetCategories(
        val budgetId: Int,
        val showExpenses: Boolean,
        val categoryId: Int? = null,
        val filter: BudgetCategoryFilter = BudgetCategoryFilter.ALL,
    ) : AppRoute

    @Serializable
    data class BudgetBreakdown(
        val budgetId: Int,
        val categoryId: Int,
        val categoryName: String,
        val showExpenses: Boolean,
    ) : AppRoute

    @Serializable
    data class BudgetCategoryTransactions(
        val month: Int,
        val year: Int,
        val categoryId: Int,
        val categoryName: String,
        val categoryIconKey: String? = null,
        val showExpenses: Boolean,
    ) : AppRoute
    @Serializable
    data class AccountsFiltered(val filter: AccountsAggregateFilter) : AppRoute

    @Serializable
    data object AddTransaction : AppRoute

    @Serializable
    data class EditTransaction(
        val transactionId: Int,
        val amount: String,
        val type: String,
        val description: String,
        val dateTimestamp: Long,
        val accountFromId: String?,
        val accountToId: String?,
        val categoryId: String?,
        val entityId: String?,
        val isEssential: Boolean,
    ) : AppRoute
}

private fun Transaction.toEditTransactionRoute(): AppRoute.EditTransaction {
    return AppRoute.EditTransaction(
        transactionId = transactionId,
        amount = amount.toPlainString(),
        type = type.value,
        description = description,
        dateTimestamp = dateTimestamp,
        accountFromId = accountsAccountFromId,
        accountToId = accountsAccountToId,
        categoryId = categoriesCategoryId,
        entityId = entityId,
        isEssential = isEssential,
    )
}

private fun AppRoute.EditTransaction.toTransaction(): Transaction {
    return Transaction(
        accountFromName = null,
        accountToName = null,
        accountsAccountFromId = accountFromId,
        accountsAccountToId = accountToId,
        amount = amount.toBigDecimal(),
        categoriesCategoryId = categoryId,
        categoryName = null,
        dateTimestamp = dateTimestamp,
        description = description,
        entityId = entityId,
        entityName = null,
        transactionId = transactionId,
        type = TransactionType.fromString(type),
        isEssential = isEssential,
    )
}

@AndroidEntryPoint

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        var startupReady = false
        splashScreen.setKeepOnScreenCondition { !startupReady }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val lifecycleOwner = LocalLifecycleOwner.current
            val uiState by viewModel.mainState.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { viewModel.triggerEvent(MainContract.Event.Init) }
            startupReady = uiState.hasCompletedOnboarding != null
            if (!startupReady) return@setContent
            val initialRoute = remember {
                if (uiState.hasCompletedOnboarding == true) AppRoute.Login else AppRoute.Onboarding
            }
            val navigationState = rememberNavigationState(
                initialStartRoute = initialRoute,
                topLevelRoutes = setOf(
                    AppRoute.Onboarding,
                    AppRoute.Login,
                    AppRoute.Home,
                    AppRoute.Stats,
                    AppRoute.Transactions,
                    AppRoute.Accounts,
                    AppRoute.Budgets,
                ),
            )
            val transactionAddedEvents = remember {
                MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
            }
            // A channel keeps the event until the categories screen is shown again behind the editor.
            val breakdownSavedChannel = remember { Channel<Unit>(Channel.CONFLATED) }
            val breakdownSavedEvents = remember { breakdownSavedChannel.receiveAsFlow() }

            val navigator = remember(navigationState) { Navigator(navigationState) }
            val hasPrivateEntries = navigationState.backStacks.values.any { stack ->
                stack.any { it != AppRoute.Login && it != AppRoute.Onboarding && it != AppRoute.Settings }
            }
            val lastInvalidation = rememberSaveable { mutableStateOf(uiState.sessionInvalidation) }
            val mustClearSession = lastInvalidation.value != uiState.sessionInvalidation ||
                (!uiState.isAuthenticated && hasPrivateEntries)
            LaunchedEffect(mustClearSession, uiState.sessionInvalidation) {
                if (mustClearSession) {
                    lastInvalidation.value = uiState.sessionInvalidation
                    navigator.reset(AppRoute.Login)
                }
            }

            val isPrivateRoute = when (navigationState.topLevelRoute) {
                AppRoute.Login, AppRoute.Settings, AppRoute.Onboarding, is AppRoute.BiometricSetup -> false
                else -> true
            }

            val drawerState = rememberDrawerState(DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            val snackbarHostState = remember { SnackbarHostState() }
            val sceneStrategy = remember { BottomSheetSceneStrategy<NavKey>() then SinglePaneSceneStrategy() }

            LaunchedEffect(lifecycleOwner) {
                viewModel.effect
                    .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
                    .collect { effect ->
                        when (effect) {
                            MainContract.Effect.OpenNavigationDrawer -> {
                                scope.launch { drawerState.open() }
                            }

                            MainContract.Effect.GoToLogin -> {
                                navigator.reset(AppRoute.Login)
                            }

                            MainContract.Effect.ShowUnauthorizedError -> {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        getString(R.string.session_invalid_error),
                                    )
                                }
                            }
                        }
                    }
            }

            fun openNavigationDrawer() {
                viewModel.triggerEvent(MainContract.Event.NavDrawerIconClicked)
            }

            fun navigateToAccounts(filter: AccountsAggregateFilter? = null) {
                navigator.navigate(AppRoute.Accounts)
                while (navigationState.currentRoute != AppRoute.Accounts) {
                    navigator.goBack()
                }
                filter?.let { navigator.navigate(AppRoute.AccountsFiltered(it)) }
                scope.launch { drawerState.close() }
            }

            AppTheme(
                dynamicColor = uiState.useDynamicTheme,
            ) {

                CompositionLocalProvider(
                    LocalLoadingState provides MainContract.LoadingState(
                        isLoading = uiState.isLoading,
                        setLoading = { viewModel.triggerEvent(MainContract.Event.UpdateLoading(it)) },
                    ),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        MFModalNavigationDrawer(
                            drawerState = drawerState,
                            gesturesEnabled = isPrivateRoute,
                            balanceDigest = uiState.balanceDigest,
                            onSettingsClicked = {
                                navigator.navigate(AppRoute.Settings)
                                scope.launch { drawerState.close() }
                            },
                            itemContent = {
                                MFNavigationDrawerItem(
                                    label = stringResource(R.string.dashboard),
                                    icon = R.drawable.dashboard_24,
                                    selected = navigationState.currentRoute == AppRoute.Home,
                                    onClick = {
                                        navigator.navigate(
                                            route = AppRoute.Home,
                                        )
                                        scope.launch { drawerState.close() }
                                    },
                                )
                                MFNavigationDrawerItem(
                                    label = stringResource(R.string.transactions),
                                    icon = R.drawable.list_alt_24,
                                    selected = navigationState.currentRoute == AppRoute.Transactions,
                                    onClick = {
                                        navigator.navigate(AppRoute.Transactions)
                                        scope.launch { drawerState.close() }
                                    },
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                MFNavigationDrawerItem(
                                    label = stringResource(R.string.budgets),
                                    icon = R.drawable.dashboard_24,
                                    selected = navigationState.currentRoute == AppRoute.Budgets,
                                    onClick = {
                                        navigator.navigate(AppRoute.Budgets)
                                        scope.launch { drawerState.close() }
                                    },
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                MFNavigationDrawerItem(
                                    label = stringResource(R.string.goals),
                                    icon = R.drawable.track_changes_24,
                                    selected = navigationState.currentRoute == AppRoute.Goals,
                                    onClick = {
                                        navigator.navigate(AppRoute.Goals)
                                        scope.launch { drawerState.close() }
                                    },
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                MFNavigationDrawerItem(
                                    label = stringResource(R.string.accounts),
                                    icon = R.drawable.account_balance_wallet_24,
                                    selected = navigationState.currentRoute == AppRoute.Accounts || navigationState.currentRoute is AppRoute.AccountsFiltered,
                                    onClick = {
                                        navigateToAccounts()
                                    },
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                MFNavigationDrawerItem(
                                    label = stringResource(R.string.categories),
                                    icon = R.drawable.sell_24,
                                    selected = navigationState.currentRoute == AppRoute.Categories,
                                    onClick = {
                                        navigator.navigate(AppRoute.Categories)
                                        scope.launch { drawerState.close() }
                                    },
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                MFNavigationDrawerItem(
                                    label = stringResource(R.string.entities),
                                    icon = R.drawable.business_24,
                                    selected = navigationState.currentRoute == AppRoute.Entities,
                                    onClick = {
                                        navigator.navigate(AppRoute.Entities)
                                        scope.launch { drawerState.close() }
                                    },
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                MFNavigationDrawerItem(
                                    label = stringResource(R.string.stats),
                                    icon = R.drawable.trending_up_24,
                                    selected = navigationState.currentRoute == AppRoute.Stats,
                                    onClick = {
                                        navigator.navigateToTopLevelRoot(AppRoute.Stats)
                                        scope.launch { drawerState.close() }
                                    },
                                )
                            },
                            footerContent = {
                                MFNavigationDrawerItem(
                                    label = stringResource(R.string.logout),
                                    icon = R.drawable.logout_24,
                                    selected = false,
                                    onClick = {
                                        viewModel.triggerEvent(MainContract.Event.LogoutClicked)
                                        scope.launch { drawerState.close() }
                                    },
                                    supportingText = stringResource(R.string.drawer_logout_subtitle),
                                    contentColor = MaterialTheme.colorScheme.error,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                )
                            },
                            onNetWorthClicked = { navigateToAccounts() },
                            onOpFundsClicked = {
                                navigateToAccounts(AccountsAggregateFilter.CHECKING)
                            },
                            onInvestingClicked = {
                                navigateToAccounts(AccountsAggregateFilter.INVESTING)
                            },
                            onDebtClicked = {
                                navigateToAccounts(AccountsAggregateFilter.DEBT)
                            },
                        ) {
                            val entryProvider = entryProvider {
                                publicNav(
                                    goToLogin = {
                                        navigator.reset(AppRoute.Login)
                                    },
                                    goToHome = {
                                        navigator.reset(AppRoute.Home)
                                    },
                                    goToBiometricSetup = {
                                        navigator.navigate(
                                            route = AppRoute.BiometricSetup,
                                            removeCurrentFromBackStack = true,
                                        )
                                    },
                                    goToSettings = { navigator.navigate(AppRoute.Settings) },
                                )
                                privateNav(
                                    openNavigationDrawer = { openNavigationDrawer() },
                                     transactionAddedEvents = transactionAddedEvents,
                                     onTransactionAdded = { isEditing -> transactionAddedEvents.tryEmit(isEditing) },
                                    goToSettings = { navigator.navigate(AppRoute.Settings) },
                                    goToTransactions = { navigator.navigate(AppRoute.Transactions) },
                                    goToAccounts = { navigateToAccounts() },
                                    goToBudgets = { navigator.navigate(AppRoute.Budgets) },
                                    goToBudgetDetails = { budgetId -> navigator.navigate(AppRoute.BudgetDetails(budgetId)) },
                                    goToBudgetYear = { year -> navigator.navigate(AppRoute.BudgetYear(year)) },
                                    goToYearPlan = { year, categoryId -> navigator.navigate(AppRoute.YearPlan(year, categoryId)) },
                                    goToYearCategory = { year, categoryId ->
                                        navigator.navigate(AppRoute.YearCategory(year, categoryId))
                                    },
                                    goToAddTransaction = { navigator.navigate(AppRoute.AddTransaction) },
                                    goToBudgetCategories = { budgetId, showExpenses, categoryId, filter ->
                                        navigator.navigate(
                                            AppRoute.BudgetCategories(
                                                budgetId = budgetId,
                                                showExpenses = showExpenses,
                                                categoryId = categoryId,
                                                filter = filter,
                                            ),
                                        )
                                    },
                                    goToBudgetBreakdown = { budgetId, categoryId, categoryName, showExpenses ->
                                        navigator.navigate(
                                            AppRoute.BudgetBreakdown(
                                                budgetId = budgetId,
                                                categoryId = categoryId,
                                                categoryName = categoryName,
                                                showExpenses = showExpenses,
                                            ),
                                        )
                                    },
                                    breakdownSavedEvents = breakdownSavedEvents,
                                    onBreakdownSaved = { breakdownSavedChannel.trySend(Unit) },
                                    goToCategoryTransactions = { month, year, categoryId, categoryName, categoryIconKey, showExpenses ->
                                        navigator.navigate(
                                            AppRoute.BudgetCategoryTransactions(
                                                month = month,
                                                year = year,
                                                categoryId = categoryId,
                                                categoryName = categoryName,
                                                categoryIconKey = categoryIconKey,
                                                showExpenses = showExpenses,
                                            ),
                                        )
                                    },
                                    currency = uiState.balanceDigest.currency,
                                    goToGoalDetails = { goalId -> navigator.navigate(AppRoute.GoalDetails(goalId)) },
                                    goToGoalEditor = { goalId -> navigator.navigate(AppRoute.GoalEditor(goalId)) },
                                    showAppMessage = { message ->
                                        scope.launch { snackbarHostState.showSnackbar(getString(message)) }
                                    },
                                    goToEditTransaction = { transaction ->
                                        navigator.navigate(
                                            route = transaction.toEditTransactionRoute(),
                                        )
                                    },
                                    goBack = { navigator.goBack() },
                                )
                            }

                            MFNavDisplay(
                                entries = navigationState.toEntries(entryProvider) { route ->
                                    uiState.isAuthenticated || route == AppRoute.Login ||
                                        route == AppRoute.Onboarding || route == AppRoute.Settings
                                },
                                onBack = {
                                    if (drawerState.isOpen) {
                                        scope.launch { drawerState.close() }
                                        return@MFNavDisplay
                                    }
                                    if (!navigator.goBack()) {
                                        finish()
                                    }
                                },
                                sceneStrategy = sceneStrategy,
                            )
                        }

                        MFLoadingOverlay(isLoading = uiState.isLoading)

                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding(),
                        )
                    }
                }
            }
        }
    }

    private fun EntryProviderScope<NavKey>.publicNav(
        goToLogin: () -> Unit,
        goToHome: () -> Unit,
        goToBiometricSetup: () -> Unit,
        goToSettings: () -> Unit,
    ) {
        entry<AppRoute.Onboarding> {
            OnboardingScreen(goToLogin = goToLogin)
        }
        entry<AppRoute.Login> { key ->
            LoginScreen(
                goToHome = goToHome,
                goToBiometricSetup = goToBiometricSetup,
                goToSettings = goToSettings,
                showError = {},
            )
        }

        entry<AppRoute.BiometricSetup> { key ->
            BiometricSetupScreen(
                goToHome = goToHome,
                goToLogin = goToLogin,
            )
        }

        entry<AppRoute.Settings> { key ->
            SettingsScreen(goToLogin = goToLogin)
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    private fun EntryProviderScope<NavKey>.privateNav(
        openNavigationDrawer: () -> Unit,
        goToSettings: () -> Unit,
        goToTransactions: () -> Unit,
        goToAccounts: () -> Unit,
        goToBudgets: () -> Unit,
        goToBudgetDetails: (Int) -> Unit,
        goToBudgetYear: (Int) -> Unit,
        goToYearPlan: (year: Int, categoryId: Int?) -> Unit,
        goToYearCategory: (year: Int, categoryId: Int) -> Unit,
        goToBudgetCategories: (Int, Boolean, Int?, BudgetCategoryFilter) -> Unit,
        goToBudgetBreakdown: (Int, Int, String, Boolean) -> Unit,
        breakdownSavedEvents: Flow<Unit>,
        onBreakdownSaved: () -> Unit,
        goToCategoryTransactions: (Int, Int, Int, String, String?, Boolean) -> Unit,
        currency: String,
        goToGoalDetails: (Int) -> Unit,
        goToGoalEditor: (Int?) -> Unit,
        showAppMessage: (Int) -> Unit,
        goToAddTransaction: () -> Unit,
        transactionAddedEvents: Flow<Boolean>,
        onTransactionAdded: (Boolean) -> Unit,
        goToEditTransaction: (Transaction) -> Unit,
        goBack: () -> Unit,
    ) {
        entry<AppRoute.Home> { key ->
            DashboardScreen(
                openNavigationDrawer = openNavigationDrawer,
                goToSettings = goToSettings,
                goToAddTransaction = goToAddTransaction,
                goToTransactions = goToTransactions,
                goToAccounts = goToAccounts,
                goToBudgets = goToBudgets,
                goToBudgetDetails = goToBudgetDetails,
                goToBudgetYear = goToBudgetYear,
                goToYearCategory = goToYearCategory,
                transactionAddedEvents = transactionAddedEvents,
            )
        }

        entry<AppRoute.Stats> { key ->
            StatsScreen(
                openNavigationDrawer = openNavigationDrawer,
                goToSettings = goToSettings,
                goToTransactions = goToTransactions,
                goToAccounts = goToAccounts,
                goToBudgets = goToBudgets,
                goToAddTransaction = goToAddTransaction,
            )
        }
        entry<AppRoute.Budgets> { key ->
            BudgetsScreen(
                currency = currency,
                openNavigationDrawer = openNavigationDrawer,
                goToSettings = goToSettings,
                goToBudgetDetails = goToBudgetDetails,
                goToBudgetYear = goToBudgetYear,
            )
        }
        entry<AppRoute.BudgetYear> { key ->
            BudgetYearScreen(
                year = key.year,
                currency = currency,
                goBack = goBack,
                goToYearPlan = { year -> goToYearPlan(year, null) },
                goToCategory = goToYearCategory,
                goToBudget = goToBudgetDetails,
            )
        }
        entry<AppRoute.YearCategory> { key ->
            YearCategoryScreen(
                year = key.year,
                categoryId = key.categoryId,
                currency = currency,
                goBack = goBack,
                goToBudget = goToBudgetDetails,
                goToYearPlan = goToYearPlan,
            )
        }
        entry<AppRoute.YearPlan> { key ->
            YearPlanScreen(
                year = key.year,
                categoryId = key.categoryId,
                currency = currency,
                goBack = goBack,
            )
        }
        entry<AppRoute.BudgetDetails> { key ->
            BudgetDetailsScreen(
                budgetId = key.budgetId,
                currency = currency,
                goBack = goBack,
                goToTransactions = goToTransactions,
                goToBudgetCategories = { showExpenses, categoryId, filter ->
                    goToBudgetCategories(key.budgetId, showExpenses, categoryId, filter)
                },
            )
        }
        entry<AppRoute.BudgetCategories> { key ->
            BudgetCategoriesScreen(
                budgetId = key.budgetId,
                currency = currency,
                initialShowExpenses = key.showExpenses,
                initialCategoryId = key.categoryId,
                initialFilter = key.filter,
                goBack = goBack,
                goToCategoryTransactions = { month, year, categoryId, categoryName, categoryIconKey, showExpenses ->
                    goToCategoryTransactions(
                        month,
                        year,
                        categoryId,
                        categoryName,
                        categoryIconKey,
                        showExpenses,
                    )
                },
                goToBudgetYear = goToBudgetYear,
                goToBreakdown = { categoryId, categoryName, showExpenses ->
                    goToBudgetBreakdown(key.budgetId, categoryId, categoryName, showExpenses)
                },
                breakdownSavedEvents = breakdownSavedEvents,
            )
        }
        entry<AppRoute.BudgetBreakdown> { key ->
            BudgetBreakdownScreen(
                budgetId = key.budgetId,
                categoryId = key.categoryId,
                categoryName = key.categoryName,
                showExpenses = key.showExpenses,
                currency = currency,
                goBack = goBack,
                onSaved = onBreakdownSaved,
            )
        }
        entry<AppRoute.BudgetCategoryTransactions> { key ->
            BudgetCategoryTransactionsScreen(
                month = key.month,
                year = key.year,
                categoryId = key.categoryId,
                categoryName = key.categoryName,
                categoryIconKey = key.categoryIconKey,
                showExpenses = key.showExpenses,
                goBack = goBack,
                transactionAddedEvents = transactionAddedEvents,
                goToEditTransaction = goToEditTransaction,
            )
        }
        entry<AppRoute.Goals> { _ ->
            GoalsScreen(
                currency = currency,
                openNavigationDrawer = openNavigationDrawer,
                goToGoal = goToGoalDetails,
                goToNewGoal = { goToGoalEditor(null) },
            )
        }
        entry<AppRoute.GoalDetails> { key ->
            GoalDetailsScreen(
                goalId = key.goalId,
                currency = currency,
                goBack = goBack,
                goToEdit = goToGoalEditor,
                onGoalDeleted = {
                    showAppMessage(R.string.goals_deleted)
                    goBack()
                },
            )
        }
        entry<AppRoute.GoalEditor> { key ->
            GoalEditorScreen(
                goalId = key.goalId,
                currency = currency,
                goBack = goBack,
                onSaved = { isNew -> showAppMessage(if (isNew) R.string.goals_added else R.string.goals_updated) },
            )
        }
        entry<AppRoute.Accounts> { key ->
            AccountsScreen(
                currency = currency,
                openNavigationDrawer = openNavigationDrawer,
                goToSettings = goToSettings,
            )
        }
        entry<AppRoute.AccountsFiltered> { key ->
            AccountsScreen(
                currency = currency,
                openNavigationDrawer = openNavigationDrawer,
                goToSettings = goToSettings,
                initialTypeFilter = key.filter.toAccountType(),
            )
        }
        entry<AppRoute.Categories> { _ ->
            CategoriesScreen(
                openNavigationDrawer = openNavigationDrawer,
                goToSettings = goToSettings,
            )
        }
        entry<AppRoute.Entities> { _ ->
            EntitiesScreen(
                openNavigationDrawer = openNavigationDrawer,
                goToSettings = goToSettings,
            )
        }
        entry<AppRoute.Transactions> { key ->
            TransactionListScreen(
                openNavigationDrawer = openNavigationDrawer,
                goToSettings = goToSettings,
                goToAddTransaction = goToAddTransaction,
                transactionAddedEvents = transactionAddedEvents,
                goToEditTransaction = goToEditTransaction,
            )
        }

        entry<AppRoute.AddTransaction>(
            metadata = BottomSheetSceneStrategy.bottomSheet(),
        ) { key ->
            AddTransactionScreen(
                onTransactionSaved = onTransactionAdded,
                goBackToList = { goBack() },
            )
        }
        entry<AppRoute.EditTransaction>(
            metadata = BottomSheetSceneStrategy.bottomSheet(),
        ) { key ->
            AddTransactionScreen(
                initialTransaction = key.toTransaction(),
                onTransactionSaved = onTransactionAdded,
                goBackToList = { goBack() },
            )
        }
    }
}
