package com.afaneca.myfin.data.repository

import com.afaneca.myfin.data.common.isApiVersionAtLeast
import com.afaneca.myfin.data.model.GoalsResponseDto
import com.afaneca.myfin.data.model.toDomain
import com.afaneca.myfin.data.model.toRequest
import com.afaneca.myfin.data.source.NetworkDataSource
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.common.map
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.GoalInput
import com.afaneca.myfin.domain.model.GoalsOverview
import com.afaneca.myfin.domain.repository.GoalGateway
import java.math.BigDecimal
import javax.inject.Inject

/**
 * The first myfin-api version that accepts goal icons and colours. Older APIs reject the fields with a 400.
 * TODO: set this to the exact myfin-api release that ships goal icons and colours.
 */
internal const val MIN_GOAL_APPEARANCE_API_VERSION = "5.9.0"

class GoalRepository @Inject constructor(
    private val networkDataSource: NetworkDataSource,
) : GoalGateway {
    override suspend fun getGoals(includeArchived: Boolean): Result<GoalsOverview, DomainError> =
        networkDataSource.getGoals(onlyActive = !includeArchived).map { (response, apiVersion) ->
            response.toOverview(apiVersion)
        }

    override suspend fun createGoal(goal: GoalInput): Result<Unit, DomainError> =
        networkDataSource.createGoal(goal.toRequest(includeArchived = false))

    override suspend fun updateGoal(goalId: Int, goal: GoalInput): Result<Unit, DomainError> =
        networkDataSource.updateGoal(goalId, goal.toRequest(includeArchived = true))

    override suspend fun deleteGoal(goalId: Int): Result<Unit, DomainError> =
        networkDataSource.deleteGoal(goalId)
}

internal fun GoalsResponseDto.toOverview(apiVersion: String?): GoalsOverview {
    val goals = goals.orEmpty().map { it.toDomain() }
    return GoalsOverview(
        goals = goals,
        unallocatedTotal = unallocatedFunding?.totalAmount?.let { BigDecimal.valueOf(it) } ?: BigDecimal.ZERO,
        unallocatedAccounts = unallocatedFunding?.accounts.orEmpty().mapNotNull { it.toDomain() },
        // A user with no goals can't show support through the data, so the version decides as well.
        supportsAppearance = isApiVersionAtLeast(apiVersion, MIN_GOAL_APPEARANCE_API_VERSION) ||
            goals.any { it.iconKey != null },
    )
}
