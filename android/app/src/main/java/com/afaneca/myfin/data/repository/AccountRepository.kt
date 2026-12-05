package com.afaneca.myfin.data.repository

import com.afaneca.myfin.data.model.toDomain
import com.afaneca.myfin.data.source.NetworkDataSource
import com.afaneca.myfin.data.source.TransientDataSource
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.model.AccountType
import com.afaneca.myfin.domain.model.BalanceDigest
import com.afaneca.myfin.domain.model.UserAccount
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.repository.AccountGateway
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import java.math.BigDecimal
import javax.inject.Inject

class AccountRepository @Inject constructor(
    private val networkDataSource: NetworkDataSource,
    private val transientDataSource: TransientDataSource,
) : AccountGateway {

    override fun refreshBalanceDigest(accounts: List<UserAccount>, expectedSessionVersion: Long): Boolean =
        synchronized(transientDataSource) {
            if (transientDataSource.sessionVersion != expectedSessionVersion) return false
            val session = transientDataSource.getSessionData() ?: return false
            val balanceDigest = BalanceDigest(
                netWorth = accounts.sumOf { it.balance },
                operatingFunds = accounts.filter {
                    it.type in listOf(
                        AccountType.CHECKING, AccountType.SAVINGS,
                        AccountType.MEAL, AccountType.WALLET,
                    )
                }.sumOf { it.balance },
                investing = accounts.filter { it.type == AccountType.INVESTMENT }.sumOf { it.balance },
                debt = accounts.filter { it.type == AccountType.CREDIT }.sumOf { it.balance },
                currency = session.currency,
            )
            transientDataSource.setBalanceDigest(balanceDigest, expectedSessionVersion)
        }

    override fun observeBalanceDigest(): Flow<BalanceDigest> {
        return transientDataSource.observeBalanceDigest()
    }

    override suspend fun getAccounts(): Result<List<UserAccount>, DomainError> {
        val version = transientDataSource.sessionVersion
        return when (val result = networkDataSource.getAccounts()) {
            is Result.Error -> result
            is Result.Success -> {
                val accounts = result.data.map { it.toDomain() }
                if (!refreshBalanceDigest(accounts, version)) {
                    throw CancellationException("Session changed before account publication")
                }
                Result.Success(accounts)
            }
        }
    }

    override suspend fun createAccount(
        name: String,
        type: AccountType,
        description: String?,
        status: String,
        excludeFromBudgets: Boolean,
        currentBalance: BigDecimal,
        colorGradient: String?,
    ): Result<Unit, DomainError> {
        return networkDataSource.createAccount(
            name = name,
            type = type.value,
            description = description,
            status = status,
            excludeFromBudgets = excludeFromBudgets,
            currentBalance = currentBalance.toPlainString(),
            colorGradient = colorGradient,
        )
    }

    override suspend fun updateAccount(
        accountId: Int,
        name: String,
        type: AccountType,
        description: String?,
        status: String,
        excludeFromBudgets: Boolean,
        colorGradient: String?,
    ): Result<Unit, DomainError> {
        return networkDataSource.updateAccount(
            accountId = accountId,
            name = name,
            type = type.value,
            description = description,
            status = status,
            excludeFromBudgets = excludeFromBudgets,
            colorGradient = colorGradient,
        )
    }

    override suspend fun deleteAccount(accountId: Int): Result<Unit, DomainError> {
        return networkDataSource.deleteAccount(accountId)
    }
}
