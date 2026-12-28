package com.afaneca.myfin.data.repository

import com.afaneca.myfin.data.model.AccountListItemDto
import com.afaneca.myfin.data.model.AccountPageDto
import com.afaneca.myfin.data.network.MyFinApiServices
import com.afaneca.myfin.data.source.InMemoryDataSource
import com.afaneca.myfin.data.source.RetrofitNetworkDataSource
import com.afaneca.myfin.domain.model.BalanceDigest
import com.afaneca.myfin.domain.model.SessionData
import com.afaneca.myfin.domain.usecase.LoginUseCase
import com.afaneca.myfin.testing.FakeAuth
import com.afaneca.myfin.testing.account
import java.lang.reflect.Proxy
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AccountSessionPublicationTest {
    @Test fun acceptedResponseCannotOverwriteANewerUsersBalanceAfterCallerDispatch() = runBlocking {
        val memory = memory()
        val repository = repository(memory)
        val dispatcher = ManualDispatcher()
        val fetch = async(dispatcher) { repository.getAccounts() }
        dispatcher.next().run()
        val publish = dispatcher.next()
        memory.clearUserData()
        memory.setSessionData(SessionData("user-b", "synthetic-b", "USD", "https://second.invalid/"))
        memory.setAuthenticated()
        val current = BalanceDigest(netWorth = 20.toBigDecimal(), currency = "USD")
        memory.setBalanceDigest(current, memory.sessionVersion)
        publish.run()
        try { fetch.await(); fail("Old response must be canceled") } catch (_: CancellationException) { }
        assertEquals("user-b", memory.getSessionData()?.username)
        assertEquals(current, memory.observeBalanceDigest().first())
    }

    @Test fun acceptedResponseCannotRepopulateBalancesAfterLogout() = runBlocking {
        val memory = memory()
        val dispatcher = ManualDispatcher()
        val fetch = async(dispatcher) { repository(memory).getAccounts() }
        dispatcher.next().run()
        val publish = dispatcher.next()
        memory.clearUserData()
        publish.run()
        try { fetch.await(); fail("Logged-out response must be canceled") } catch (_: CancellationException) { }
        assertNull(memory.getSessionData())
        assertEquals(BalanceDigest(), memory.observeBalanceDigest().first())
    }

    @Test fun currentSessionCanPublishBalancesAndOldLoginResultsCannot() = runBlocking {
        val memory = memory()
        val repository = repository(memory)
        val version = memory.sessionVersion
        assertTrue(repository.refreshBalanceDigest(listOf(account()), version))
        assertEquals("100.50", memory.observeBalanceDigest().first().netWorth.toPlainString())
        val login = FakeAuth().apply {
            result = com.afaneca.myfin.domain.common.Result.Success(
                com.afaneca.myfin.domain.model.LoginResult("synthetic-a", "user-a", 0, listOf(account()), "EUR", version))
            beforeLogin = { memory.clearUserData() }
        }
        try { LoginUseCase(login, repository)(LoginUseCase.LoginParams("user-a", "synthetic")); fail("Stale login balance must be canceled") }
        catch (_: CancellationException) { }
        assertEquals(BalanceDigest(), memory.observeBalanceDigest().first())
    }

    @Test fun filteredPagesNeverPublishPartialBalancesAndFullReadsFetchEveryPage() = runBlocking {
        val memory = memory()
        val requests = mutableListOf<Int>()
        val rows = (1..101).map {
            AccountListItemDto(it, "Account $it", "CHEAC", null, "Ativa", null, 0, "1.25", 1)
        }
        val service = Proxy.newProxyInstance(MyFinApiServices::class.java.classLoader,
            arrayOf(MyFinApiServices::class.java)) { _, method, args ->
            check(method.name == "getAccountPage")
            val page = args[0] as Int
            val size = args[1] as Int
            requests += page
            val matches = if (args[2] == null) rows else rows.take(1)
            AccountPageDto(matches.drop(page * size).take(size), matches.size)
        } as MyFinApiServices
        val repository = AccountRepository(RetrofitNetworkDataSource(service, memory), memory)
        repository.getAccountPage(0, 20, "Account 1", null)
        assertEquals(BalanceDigest(), memory.observeBalanceDigest().first())
        repository.getAccounts()
        assertEquals(listOf(0, 0, 1), requests)
        assertEquals("126.25", memory.observeBalanceDigest().first().netWorth.toPlainString())
    }

    private fun memory() = InMemoryDataSource().apply {
        setSessionData(SessionData("user-a", "synthetic-a", "EUR", "https://first.invalid/"))
        setAuthenticated()
    }

    private fun repository(memory: InMemoryDataSource): AccountRepository {
        val account = AccountListItemDto(1, "User A account", null, null, "Ativa", null, 0, "777.00", 1)
        val service = Proxy.newProxyInstance(MyFinApiServices::class.java.classLoader,
            arrayOf(MyFinApiServices::class.java)) { _, method, _ ->
            check(method.name == "getAccountPage")
            AccountPageDto(listOf(account), 1)
        } as MyFinApiServices
        return AccountRepository(RetrofitNetworkDataSource(service, memory), memory)
    }

    private class ManualDispatcher : CoroutineDispatcher() {
        private val tasks = LinkedBlockingQueue<Runnable>()
        override fun dispatch(context: CoroutineContext, block: Runnable) { tasks.add(block) }
        fun next(): Runnable = requireNotNull(tasks.poll(10, TimeUnit.SECONDS)) { "Expected queued continuation" }
    }
}
