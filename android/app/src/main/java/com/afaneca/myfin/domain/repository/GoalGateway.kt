package com.afaneca.myfin.domain.repository

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.GoalInput
import com.afaneca.myfin.domain.model.GoalsOverview

interface GoalGateway {
    /** Archived goals are left out unless [includeArchived]. They then also take part in the funding. */
    suspend fun getGoals(includeArchived: Boolean): Result<GoalsOverview, DomainError>

    suspend fun createGoal(goal: GoalInput): Result<Unit, DomainError>

    suspend fun updateGoal(goalId: Int, goal: GoalInput): Result<Unit, DomainError>

    suspend fun deleteGoal(goalId: Int): Result<Unit, DomainError>
}
