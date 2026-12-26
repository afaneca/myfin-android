package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.GoalInput
import com.afaneca.myfin.domain.model.GoalsOverview
import com.afaneca.myfin.domain.repository.GoalGateway
import javax.inject.Inject

class GetGoalsUseCase @Inject constructor(
    private val goalGateway: GoalGateway,
) : BaseUseCase<GetGoalsUseCase.Params, GoalsOverview, DomainError> {
    override suspend fun invoke(params: Params): Result<GoalsOverview, DomainError> =
        goalGateway.getGoals(params.includeArchived)

    data class Params(val includeArchived: Boolean = false)
}

class SaveGoalUseCase @Inject constructor(
    private val goalGateway: GoalGateway,
) : BaseUseCase<SaveGoalUseCase.Params, Unit, DomainError> {
    override suspend fun invoke(params: Params): Result<Unit, DomainError> =
        params.goalId?.let { goalGateway.updateGoal(it, params.goal) } ?: goalGateway.createGoal(params.goal)

    /** [goalId] is null for a new goal. */
    data class Params(val goalId: Int?, val goal: GoalInput)
}

class DeleteGoalUseCase @Inject constructor(
    private val goalGateway: GoalGateway,
) : BaseUseCase<DeleteGoalUseCase.Params, Unit, DomainError> {
    override suspend fun invoke(params: Params): Result<Unit, DomainError> =
        goalGateway.deleteGoal(params.goalId)

    data class Params(val goalId: Int)
}
