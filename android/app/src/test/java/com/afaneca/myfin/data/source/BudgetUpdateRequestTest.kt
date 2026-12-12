package com.afaneca.myfin.data.source

import android.app.Application
import com.afaneca.myfin.budgets.budgetCategory
import com.afaneca.myfin.budgets.budgetDetails
import com.afaneca.myfin.budgets.budgetItem
import com.afaneca.myfin.data.model.BudgetUpdateRequestDto
import com.afaneca.myfin.data.network.MyFinApiServices
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.BudgetBreakdownUpdate
import com.afaneca.myfin.domain.model.SessionData
import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.HttpException
import retrofit2.Response

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class BudgetUpdateRequestTest {
    private val items = listOf(budgetItem("Electricity", "62.50"), budgetItem("Water", "28"))
    private val budget = budgetDetails(categories = listOf(
        budgetCategory(id = 1, plannedExpenses = "90.50", expenseItems = items,
            incomeItems = listOf(budgetItem("Refund", "200"))),
        budgetCategory(id = 2, expenseItems = listOf(budgetItem("Fuel", "100"))),
    ))

    @Test fun savingTotalsLeavesEveryCategorysItemsOut() {
        val categories = send(breakdown = null)

        assertEquals(2, categories.length())
        repeat(2) { index ->
            assertFalse(categories.getJSONObject(index).has("expense_items"))
            assertFalse(categories.getJSONObject(index).has("income_items"))
        }
    }

    @Test fun onlyTheEditedCategoryAndDirectionSendsItsItems() {
        val categories = send(BudgetBreakdownUpdate(categoryId = 1, isExpenses = true, items = items))

        val edited = categories.getJSONObject(0)
        assertEquals("90.50", edited.getString("planned_value_debit"))
        assertFalse(edited.has("income_items"))
        val sent = edited.getJSONArray("expense_items").objects()
        assertEquals(listOf("Electricity", "Water"), sent.map { it.getString("label") })
        assertEquals(listOf("62.50", "28"), sent.map { it.getString("amount") })
        assertEquals(listOf(0, 1), sent.map { it.getInt("sort_order") })
        assertFalse(categories.getJSONObject(1).has("expense_items"))
        assertEquals("100", categories.getJSONObject(1).getString("planned_value_debit"))
    }

    @Test fun switchingToASingleAmountSendsAnEmptyListForThatDirection() {
        val edited = send(BudgetBreakdownUpdate(categoryId = 1, isExpenses = false, items = emptyList()))
            .getJSONObject(0)

        assertEquals(0, edited.getJSONArray("income_items").length())
        assertFalse(edited.has("expense_items"))
    }

    @Test fun onlyTheBreakdownConflictCodeBecomesAConflict() {
        assertEquals(DomainError.Conflict, failWith("""{"rationale":"BUDGET_BREAKDOWN_CONFLICT"}"""))
        assertEquals(DomainError.Unknown, failWith("""{"rationale":"BUDGET_BREAKDOWN_INVALID"}"""))
    }

    private fun send(breakdown: BudgetBreakdownUpdate?): JSONArray {
        var request: BudgetUpdateRequestDto? = null
        val source = source { request = it; "" }
        val result = runBlocking { source.updateBudget(42, budget, "Notes", breakdown) }
        assertEquals(Result.Success(Unit), result)
        return JSONArray(request!!.categoryValues)
    }

    private fun failWith(body: String): DomainError {
        val source = source { throw HttpException(Response.error<String>(400, body.toResponseBody())) }
        return (runBlocking { source.updateBudget(42, budget, "Notes") } as Result.Error).error
    }

    private fun source(respond: (BudgetUpdateRequestDto) -> String): NetworkDataSource {
        val service = Proxy.newProxyInstance(
            MyFinApiServices::class.java.classLoader,
            arrayOf(MyFinApiServices::class.java),
        ) { _, method, arguments ->
            check(method.name == "updateBudget")
            respond(arguments[0] as BudgetUpdateRequestDto)
        } as MyFinApiServices
        val memory = InMemoryDataSource().apply {
            setSessionData(SessionData("user", "synthetic", "EUR", "https://first.invalid/"))
            setAuthenticated()
        }
        return RetrofitNetworkDataSource(service, memory)
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map(::getJSONObject)
}
