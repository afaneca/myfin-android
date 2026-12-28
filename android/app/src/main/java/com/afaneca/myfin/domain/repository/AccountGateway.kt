package com.afaneca.myfin.domain.repository

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.AccountPage
import com.afaneca.myfin.domain.model.AccountType
import com.afaneca.myfin.domain.model.BalanceDigest
import com.afaneca.myfin.domain.model.UserAccount
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

interface AccountGateway {
    fun refreshBalanceDigest(accounts: List<UserAccount>, expectedSessionVersion: Long): Boolean
    fun observeBalanceDigest() : Flow<BalanceDigest>

    suspend fun getAccounts(): Result<List<UserAccount>, DomainError>

    suspend fun getAccountPage(
        page: Int,
        pageSize: Int,
        search: String?,
        type: AccountType?,
    ): Result<AccountPage, DomainError>

    suspend fun createAccount(
        name: String,
        type: AccountType,
        description: String?,
        status: String,
        excludeFromBudgets: Boolean,
        currentBalance: BigDecimal,
        colorGradient: String?,
    ): Result<Unit, DomainError>

    suspend fun updateAccount(
        accountId: Int,
        name: String,
        type: AccountType,
        description: String?,
        status: String,
        excludeFromBudgets: Boolean,
        colorGradient: String?,
    ): Result<Unit, DomainError>

    suspend fun deleteAccount(accountId: Int): Result<Unit, DomainError>
}
