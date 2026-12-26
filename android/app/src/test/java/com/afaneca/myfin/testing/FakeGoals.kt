package com.afaneca.myfin.testing

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.Goal
import com.afaneca.myfin.domain.model.GoalFundingAccount
import com.afaneca.myfin.domain.model.GoalFundingType
import com.afaneca.myfin.domain.model.GoalInput
import com.afaneca.myfin.domain.model.GoalsOverview
import com.afaneca.myfin.domain.repository.GoalGateway
import java.math.BigDecimal

fun goal(
    id: Int = 1,
    name: String = "Holiday",
    priority: Int = 10,
    amount: String = "1000",
    funded: String = "400",
    dueDate: Long? = null,
    isArchived: Boolean = false,
    iconKey: String? = "travel",
    colorGradient: String? = "blue-color",
    isUnderfundedByPriority: Boolean = false,
    fundingAccounts: List<GoalFundingAccount> = listOf(
        GoalFundingAccount(1, GoalFundingType.RELATIVE, BigDecimal("50"), BigDecimal(funded)),
    ),
) = Goal(
    id = id,
    name = name,
    description = "",
    priority = priority,
    amount = BigDecimal(amount),
    dueDate = dueDate,
    isArchived = isArchived,
    currentlyFundedAmount = BigDecimal(funded),
    isUnderfunded = BigDecimal(funded) < BigDecimal(amount),
    isUnderfundedByPriority = isUnderfundedByPriority,
    fundingAccounts = fundingAccounts,
    iconKey = iconKey,
    colorGradient = colorGradient,
)

class FakeGoals : GoalGateway {
    data class Write(val goalId: Int?, val goal: GoalInput)

    var items = listOf(goal(), goal(2, "Car", priority = 5, isArchived = true))
    var supportsAppearance = true
    val loads = mutableListOf<Boolean>()
    val writes = mutableListOf<Write>()
    val deletions = mutableListOf<Int>()
    var loadResponse: (Boolean) -> Result<GoalsOverview, DomainError> = { includeArchived ->
        Result.Success(
            GoalsOverview(
                goals = items.filter { includeArchived || !it.isArchived },
                unallocatedTotal = BigDecimal("120"),
                unallocatedAccounts = emptyList(),
                supportsAppearance = supportsAppearance,
            ),
        )
    }
    var writeResult: Result<Unit, DomainError> = Result.Success(Unit)

    override suspend fun getGoals(includeArchived: Boolean): Result<GoalsOverview, DomainError> {
        loads += includeArchived
        return loadResponse(includeArchived)
    }

    override suspend fun createGoal(goal: GoalInput): Result<Unit, DomainError> {
        writes += Write(null, goal)
        return writeResult
    }

    override suspend fun updateGoal(goalId: Int, goal: GoalInput): Result<Unit, DomainError> {
        writes += Write(goalId, goal)
        return writeResult
    }

    override suspend fun deleteGoal(goalId: Int): Result<Unit, DomainError> {
        deletions += goalId
        return writeResult
    }
}
