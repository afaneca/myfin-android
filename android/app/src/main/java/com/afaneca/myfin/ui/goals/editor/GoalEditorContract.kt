package com.afaneca.myfin.ui.goals.editor

import androidx.annotation.StringRes
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.Goal
import com.afaneca.myfin.domain.model.GoalFundingType
import com.afaneca.myfin.domain.model.GoalRank
import com.afaneca.myfin.domain.model.UserAccount
import com.afaneca.myfin.domain.model.configuredFunding
import com.afaneca.myfin.domain.model.goalRank
import com.afaneca.myfin.domain.model.monthlyAmountNeeded
import com.afaneca.myfin.domain.model.progressPercent
import java.math.BigDecimal
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object GoalEditorContract {
    const val DEFAULT_PRIORITY = 1

    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>

        fun triggerEvent(event: Event)
    }

    data class MainState(
        val isInitialized: Boolean = false,
        /** Null for a new goal. */
        val goalId: Int? = null,
        val isLoading: Boolean = false,
        val isSaving: Boolean = false,
        val original: Goal? = null,
        /** The user's active goals, which decide where this goal sits in the funding order. */
        val activeGoals: List<Goal> = emptyList(),
        val accounts: List<UserAccount> = emptyList(),
        val supportsAppearance: Boolean = false,
        val name: String = "",
        val description: String = "",
        val amount: String = "",
        val dueDate: Long? = null,
        val priority: String = DEFAULT_PRIORITY.toString(),
        /** Null until the user picks one, so an untouched goal keeps the icon and colour it has. */
        val chosenIconKey: String? = null,
        val chosenColorGradient: String? = null,
        val funding: List<FundingRow> = emptyList(),
    ) {
        val isEditing: Boolean
            get() = goalId != null

        val target: BigDecimal
            get() = amount.toBigDecimalOrNull() ?: BigDecimal.ZERO

        val priorityValue: Int
            get() = priority.toIntOrNull() ?: 0

        /** The icon shown: the chosen one, the saved one, or the default. */
        val iconKey: String
            get() = chosenIconKey ?: original?.displayIconKey ?: com.afaneca.myfin.domain.model.GoalAppearance.DEFAULT_ICON_KEY

        /** The colour shown, or null for a new goal with no colour picked, drawn in the theme colour. */
        val colorGradient: String?
            get() = chosenColorGradient ?: original?.displayColorGradient

        val rank: GoalRank
            get() = goalRank(
                goals = activeGoals,
                goalId = goalId,
                priority = priorityValue,
                isArchived = original?.isArchived ?: false,
            )

        val accountsById: Map<Int, UserAccount>
            get() = accounts.associateBy { it.id }

        val availableAccounts: List<UserAccount>
            get() = accounts.filter { account -> funding.none { it.accountId == account.id } }

        /** What each funding row would give, as a preview: the fixed amount, or the share of the balance. */
        fun gives(row: FundingRow): BigDecimal {
            val value = row.amount.toBigDecimalOrNull() ?: return BigDecimal.ZERO
            val balance = accountsById[row.accountId]?.balance ?: BigDecimal.ZERO
            return configuredFunding(row.type, value, balance)
        }

        val covered: BigDecimal
            get() = funding.fold(BigDecimal.ZERO) { total, row -> total + gives(row) }.min(target.max(BigDecimal.ZERO))

        val coveredPercent: Int
            get() = progressPercent(covered, target)

        val monthlyNeeded: BigDecimal?
            get() = dueDate?.let { monthlyAmountNeeded(target - covered, it) }

        @StringRes
        fun rowError(row: FundingRow): Int? {
            if (row.amount.isBlank()) return null
            val value = row.amount.toBigDecimalOrNull() ?: return R.string.goals_error_amount_required
            return when {
                value <= BigDecimal.ZERO -> R.string.goals_error_amount_required
                row.type == GoalFundingType.RELATIVE && value > BigDecimal(100) -> R.string.goals_error_percent
                row.type == GoalFundingType.ABSOLUTE && target > BigDecimal.ZERO && value > target ->
                    R.string.goals_error_above_target
                funding.count { it.accountId == row.accountId } > 1 -> R.string.goals_error_duplicate_account
                else -> null
            }
        }

        /** The first problem that stops saving, as on the web: name, amount above zero, valid funding rows. */
        @get:StringRes
        val validationError: Int?
            get() = when {
                name.isBlank() -> R.string.goals_error_name_required
                target <= BigDecimal.ZERO -> R.string.goals_error_amount_required
                priorityValue < 1 -> R.string.goals_error_priority
                funding.any { it.amount.isBlank() } -> R.string.goals_error_amount_required
                else -> funding.firstNotNullOfOrNull { rowError(it) }
            }

        val isValid: Boolean
            get() = validationError == null
    }

    data class FundingRow(
        val accountId: Int,
        val type: GoalFundingType = GoalFundingType.RELATIVE,
        /** A fixed amount or a percent, as typed. */
        val amount: String = "",
    )

    sealed interface Event {
        /** [goalId] is null for a new goal. */
        data class Init(val goalId: Int?) : Event
        data object BackClicked : Event
        data class NameUpdated(val name: String) : Event
        data class DescriptionUpdated(val description: String) : Event
        data class AmountUpdated(val amount: String) : Event
        data class DueDateUpdated(val dueDate: Long?) : Event
        data class PriorityUpdated(val priority: String) : Event
        data object PriorityIncreased : Event
        data object PriorityDecreased : Event
        data class IconSelected(val iconKey: String) : Event
        data class ColorSelected(val colorGradient: String) : Event
        data class AccountAdded(val accountId: Int) : Event
        data class AccountRemoved(val accountId: Int) : Event
        data class FundingTypeUpdated(val accountId: Int, val type: GoalFundingType) : Event
        data class FundingAmountUpdated(val accountId: Int, val amount: String) : Event
        data object SaveClicked : Event
    }

    sealed interface Effect {
        data object GoBack : Effect
        data class GoalSaved(val isNew: Boolean) : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
        data class ShowValidationError(@StringRes val errorMessage: Int) : Effect
    }
}
