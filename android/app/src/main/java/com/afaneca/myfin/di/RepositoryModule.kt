package com.afaneca.myfin.di

import com.afaneca.myfin.data.repository.OnboardingRepository
import com.afaneca.myfin.data.source.InstanceNetworkDataSource
import com.afaneca.myfin.data.source.RetrofitInstanceNetworkDataSource
import com.afaneca.myfin.domain.repository.OnboardingGateway
import com.afaneca.myfin.data.repository.AccountRepository
import com.afaneca.myfin.data.repository.AnnualPlanRepository
import com.afaneca.myfin.data.repository.AuthRepository
import com.afaneca.myfin.data.repository.AuthenticationRepository
import com.afaneca.myfin.data.repository.BiometricRepository
import com.afaneca.myfin.data.repository.BudgetRepository
import com.afaneca.myfin.data.repository.CategoryRepository
import com.afaneca.myfin.data.repository.EntityRepository
import com.afaneca.myfin.data.repository.GoalRepository
import com.afaneca.myfin.data.repository.SettingsRepository
import com.afaneca.myfin.data.repository.StatsRepository
import com.afaneca.myfin.data.repository.TransactionRepository
import com.afaneca.myfin.domain.repository.AccountGateway
import com.afaneca.myfin.domain.repository.AnnualPlanGateway
import com.afaneca.myfin.domain.repository.AuthGateway
import com.afaneca.myfin.domain.repository.AuthenticationGateway
import com.afaneca.myfin.domain.repository.BiometricGateway
import com.afaneca.myfin.domain.repository.BudgetGateway
import com.afaneca.myfin.domain.repository.CategoryGateway
import com.afaneca.myfin.domain.repository.EntityGateway
import com.afaneca.myfin.domain.repository.GoalGateway
import com.afaneca.myfin.domain.repository.SettingsGateway
import com.afaneca.myfin.domain.repository.StatsGateway
import com.afaneca.myfin.domain.repository.TransactionGateway
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindOnboardingRepository(impl: OnboardingRepository): OnboardingGateway

    @Binds
    @Singleton
    abstract fun bindInstanceNetworkDataSource(impl: RetrofitInstanceNetworkDataSource): InstanceNetworkDataSource

    @Binds
    @Singleton
    abstract fun bindAuthRepository(authRepositoryImpl: AuthRepository): AuthGateway

    @Binds
    @Singleton
    abstract fun bindAuthenticationRepository(authenticationRepositoryImpl: AuthenticationRepository): AuthenticationGateway

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(settingsRepositoryImpl: SettingsRepository): SettingsGateway

    @Binds
    @Singleton
    abstract fun bindAccountRepository(accountRepositoryImpl: AccountRepository): AccountGateway

    @Binds
    @Singleton
    abstract fun bindTransactionRepository(transactionRepositoryImpl: TransactionRepository): TransactionGateway

    @Binds
    @Singleton
    abstract fun bindBiometricRepository(biometricRepositoryImpl: BiometricRepository): BiometricGateway
    @Binds
    @Singleton
    abstract fun bindBudgetRepository(budgetRepositoryImpl: BudgetRepository): BudgetGateway

    @Binds
    @Singleton
    abstract fun bindCategoryRepository(categoryRepositoryImpl: CategoryRepository): CategoryGateway

    @Binds
    @Singleton
    abstract fun bindEntityRepository(entityRepositoryImpl: EntityRepository): EntityGateway

    @Binds
    @Singleton
    abstract fun bindGoalRepository(goalRepositoryImpl: GoalRepository): GoalGateway

    @Binds
    @Singleton
    abstract fun bindAnnualPlanRepository(annualPlanRepositoryImpl: AnnualPlanRepository): AnnualPlanGateway

    @Binds
    @Singleton
    abstract fun bindStatsRepository(statsRepositoryImpl: StatsRepository): StatsGateway
}
