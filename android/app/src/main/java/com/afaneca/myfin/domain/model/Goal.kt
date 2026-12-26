package com.afaneca.myfin.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

data class Goal(
    val id: Int,
    val name: String,
    val description: String,
    val priority: Int,
    val amount: BigDecimal,
    /** Unix seconds of the due day, or null when the goal has no deadline. */
    val dueDate: Long?,
    val isArchived: Boolean,
    val currentlyFundedAmount: BigDecimal,
    val isUnderfunded: Boolean,
    val isUnderfundedByPriority: Boolean,
    val fundingAccounts: List<GoalFundingAccount>,
    /** Null when the API is older than goal icons. */
    val iconKey: String?,
    /** Null when the API is older than goal colours. */
    val colorGradient: String?,
) {
    val isFunded: Boolean
        get() = !isUnderfunded

    val remainingAmount: BigDecimal
        get() = (amount - currentlyFundedAmount).max(BigDecimal.ZERO)

    /** Whole percent funded, rounded down so 100 means funded. */
    val progressPercent: Int
        get() = progressPercent(currentlyFundedAmount, amount)

    val displayIconKey: String
        get() = iconKey ?: GoalAppearance.DEFAULT_ICON_KEY

    val displayColorGradient: String
        get() = colorGradient ?: GoalAppearance.autoColorGradient(id)
}

data class GoalFundingAccount(
    val accountId: Int,
    val type: GoalFundingType,
    /** A fixed amount, or a percent of the account balance. */
    val amount: BigDecimal,
    val currentFunding: BigDecimal,
)

enum class GoalFundingType(val value: String) {
    ABSOLUTE("absolute"),
    RELATIVE("relative");

    companion object {
        fun fromString(value: String?): GoalFundingType =
            entries.find { it.value == value } ?: ABSOLUTE
    }
}

data class GoalUnallocatedFunding(
    val accountId: Int,
    val amount: BigDecimal,
)

data class GoalsOverview(
    val goals: List<Goal>,
    val unallocatedTotal: BigDecimal,
    val unallocatedAccounts: List<GoalUnallocatedFunding>,
    /** Whether the server accepts goal icons and colours. */
    val supportsAppearance: Boolean,
)

/** What a create or update sends. A null icon or colour is left out, so the saved one stays. */
data class GoalInput(
    val name: String,
    val description: String,
    val priority: Int,
    val amount: BigDecimal,
    val dueDate: Long?,
    val isArchived: Boolean,
    val fundingAccounts: List<GoalFundingInput>,
    val iconKey: String? = null,
    val colorGradient: String? = null,
)

data class GoalFundingInput(
    val accountId: Int,
    val type: GoalFundingType,
    val amount: BigDecimal,
)

fun Goal.toInput(isArchived: Boolean = this.isArchived) = GoalInput(
    name = name,
    description = description,
    priority = priority,
    amount = amount,
    dueDate = dueDate,
    isArchived = isArchived,
    fundingAccounts = fundingAccounts.map { GoalFundingInput(it.accountId, it.type, it.amount) },
)

object GoalAppearance {
    const val DEFAULT_ICON_KEY = "goal"

    /** The colours the API gives goals with no saved colour, picked by goal id. */
    val autoColorGradients = listOf(
        "blue-color",
        "teal-color",
        "pink-color",
        "orange-color",
        "green-color",
        "coral-color",
        "aqua-color",
        "yellow-color",
    )

    fun autoColorGradient(goalId: Int): String =
        autoColorGradients[Math.floorMod(goalId, autoColorGradients.size)]
}

fun progressPercent(funded: BigDecimal, target: BigDecimal): Int {
    if (target <= BigDecimal.ZERO) return 0
    return funded.multiply(BigDecimal(100))
        .divide(target, 0, RoundingMode.DOWN)
        .toInt()
        .coerceIn(0, 100)
}

/** What a funding account gives at most: the fixed amount, or its share of the balance. */
fun configuredFunding(type: GoalFundingType, amount: BigDecimal, balance: BigDecimal): BigDecimal =
    when (type) {
        GoalFundingType.ABSOLUTE -> amount
        GoalFundingType.RELATIVE -> balance.max(BigDecimal.ZERO)
            .multiply(amount)
            .divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
    }
