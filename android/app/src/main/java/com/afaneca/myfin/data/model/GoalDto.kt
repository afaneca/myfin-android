package com.afaneca.myfin.data.model

import com.afaneca.myfin.domain.model.Goal
import com.afaneca.myfin.domain.model.GoalFundingAccount
import com.afaneca.myfin.domain.model.GoalFundingType
import com.afaneca.myfin.domain.model.GoalInput
import com.afaneca.myfin.domain.model.GoalUnallocatedFunding
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.math.BigDecimal

@JsonClass(generateAdapter = true)
data class GoalsResponseDto(
    @Json(name = "goals") val goals: List<GoalDto>?,
    @Json(name = "unallocated_funding") val unallocatedFunding: GoalUnallocatedFundingDto?,
)

@JsonClass(generateAdapter = true)
data class GoalDto(
    @Json(name = "goal_id") val goalId: Long?,
    @Json(name = "name") val name: String?,
    @Json(name = "description") val description: String?,
    @Json(name = "priority") val priority: Int?,
    @Json(name = "amount") val amount: Double?,
    @Json(name = "due_date") val dueDate: Long?,
    @Json(name = "is_archived") val isArchived: Boolean?,
    @Json(name = "currently_funded_amount") val currentlyFundedAmount: Double?,
    @Json(name = "is_underfunded") val isUnderfunded: Boolean?,
    @Json(name = "is_underfunded_by_priority") val isUnderfundedByPriority: Boolean?,
    @Json(name = "funding_accounts") val fundingAccounts: List<GoalFundingAccountDto>?,
    @Json(name = "icon_key") val iconKey: String?,
    @Json(name = "color_gradient") val colorGradient: String?,
)

@JsonClass(generateAdapter = true)
data class GoalFundingAccountDto(
    @Json(name = "account_id") val accountId: Int?,
    @Json(name = "funding_type") val fundingType: String?,
    @Json(name = "funding_amount") val fundingAmount: Double?,
    @Json(name = "current_funding") val currentFunding: Double?,
)

@JsonClass(generateAdapter = true)
data class GoalUnallocatedFundingDto(
    @Json(name = "total_amount") val totalAmount: Double?,
    @Json(name = "accounts") val accounts: List<GoalUnallocatedAccountDto>?,
)

@JsonClass(generateAdapter = true)
data class GoalUnallocatedAccountDto(
    @Json(name = "account_id") val accountId: Int?,
    @Json(name = "amount") val amount: Double?,
)

/**
 * The body of a create or update. Moshi leaves out null fields: a missing icon or colour keeps the saved one,
 * and older APIs, which reject fields they don't know, never see them. A missing due date clears it.
 */
@JsonClass(generateAdapter = true)
data class GoalRequestDto(
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String,
    @Json(name = "priority") val priority: Int,
    @Json(name = "amount") val amount: Double,
    @Json(name = "due_date") val dueDate: Long?,
    @Json(name = "is_archived") val isArchived: Boolean?,
    @Json(name = "funding_accounts") val fundingAccounts: List<GoalFundingRequestDto>,
    @Json(name = "icon_key") val iconKey: String?,
    @Json(name = "color_gradient") val colorGradient: String?,
)

@JsonClass(generateAdapter = true)
data class GoalFundingRequestDto(
    @Json(name = "account_id") val accountId: Int,
    @Json(name = "funding_type") val fundingType: String,
    @Json(name = "funding_amount") val fundingAmount: Double,
)

private fun Double?.toAmount(): BigDecimal = this?.let { BigDecimal.valueOf(it) } ?: BigDecimal.ZERO

fun GoalDto.toDomain(): Goal = Goal(
    id = goalId?.toInt() ?: 0,
    name = name.orEmpty(),
    description = description.orEmpty(),
    priority = priority ?: 1,
    amount = amount.toAmount(),
    dueDate = dueDate,
    isArchived = isArchived ?: false,
    currentlyFundedAmount = currentlyFundedAmount.toAmount(),
    isUnderfunded = isUnderfunded ?: true,
    isUnderfundedByPriority = isUnderfundedByPriority ?: false,
    fundingAccounts = fundingAccounts.orEmpty().mapNotNull { it.toDomain() },
    iconKey = iconKey?.takeIf { it.isNotBlank() },
    colorGradient = colorGradient?.takeIf { it.isNotBlank() },
)

fun GoalFundingAccountDto.toDomain(): GoalFundingAccount? {
    val id = accountId ?: return null
    return GoalFundingAccount(
        accountId = id,
        type = GoalFundingType.fromString(fundingType),
        amount = fundingAmount.toAmount(),
        currentFunding = currentFunding.toAmount(),
    )
}

fun GoalUnallocatedAccountDto.toDomain(): GoalUnallocatedFunding? {
    val id = accountId ?: return null
    return GoalUnallocatedFunding(accountId = id, amount = amount.toAmount())
}

/** [includeArchived] is false on create, which has no such field. */
fun GoalInput.toRequest(includeArchived: Boolean): GoalRequestDto = GoalRequestDto(
    name = name,
    description = description,
    priority = priority,
    amount = amount.toDouble(),
    dueDate = dueDate,
    isArchived = if (includeArchived) isArchived else null,
    fundingAccounts = fundingAccounts.map {
        GoalFundingRequestDto(
            accountId = it.accountId,
            fundingType = it.type.value,
            fundingAmount = it.amount.toDouble(),
        )
    },
    iconKey = iconKey,
    colorGradient = colorGradient,
)
