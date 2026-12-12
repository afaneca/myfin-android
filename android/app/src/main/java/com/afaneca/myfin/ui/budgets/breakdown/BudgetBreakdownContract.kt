package com.afaneca.myfin.ui.budgets.breakdown

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.BudgetCategory
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.domain.model.BudgetItem
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object BudgetBreakdownContract {
    const val MAX_LABEL_LENGTH = 255
    private const val MAX_AMOUNT_DECIMALS = 2

    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>

        fun triggerEvent(event: Event)
    }

    data class MainState(
        val isLoading: Boolean = false,
        val hasLoadFailed: Boolean = false,
        val isSaving: Boolean = false,
        val budgetId: Int? = null,
        val categoryId: Int? = null,
        val showExpenses: Boolean = true,
        val budget: BudgetDetails? = null,
        val items: List<ItemDraft> = emptyList(),
    ) {
        private val category: BudgetCategory?
            get() = budget?.categories?.firstOrNull { it.id == categoryId }

        val isEditable: Boolean
            get() = budget?.isOpen == true && !isSaving

        /** The planned amount the items add up to. Amounts that aren't valid yet don't count. */
        val total: BigDecimal
            get() = items.mapNotNull { it.validAmount }.fold(BigDecimal.ZERO, BigDecimal::add)

        /** The last item can only go away by switching to a single amount. */
        val canRemoveItems: Boolean
            get() = isEditable && items.size > 1

        val canSave: Boolean
            get() = isEditable && items.isNotEmpty() && items.all { it.isValid } && hasChanges

        val canUseSingleAmount: Boolean
            get() = isEditable && items.isNotEmpty() && items.all { it.validAmount != null }

        private val hasChanges: Boolean
            get() {
                val saved = category?.items(showExpenses) ?: return false
                return saved.size != items.size || saved.zip(items).any { (item, draft) ->
                    item.label != draft.label.trim() || draft.validAmount?.compareTo(item.amount) != 0
                }
            }
    }

    data class ItemDraft(
        val key: Int,
        val label: String = "",
        val amount: String = "",
        val isLabelTouched: Boolean = false,
        val isAmountTouched: Boolean = false,
    ) {
        val isLabelTooLong: Boolean
            get() = label.trim().length > MAX_LABEL_LENGTH

        val isLabelMissing: Boolean
            get() = label.isBlank()

        val validAmount: BigDecimal?
            get() = amount.replace(',', '.').toBigDecimalOrNull()
                ?.takeIf { it.signum() >= 0 && it.stripTrailingZeros().scale() <= MAX_AMOUNT_DECIMALS }

        val isValid: Boolean
            get() = !isLabelMissing && !isLabelTooLong && validAmount != null

        fun toItem(): BudgetItem? = validAmount?.let { BudgetItem(label = label.trim(), amount = it) }
    }

    fun BigDecimal.toAmountInput(): String {
        val decimals = if (stripTrailingZeros().scale() <= 0) 0 else MAX_AMOUNT_DECIMALS
        return setScale(decimals, RoundingMode.HALF_UP).toPlainString()
    }

    sealed interface Event {
        data class Init(
            val budgetId: Int,
            val categoryId: Int,
            val showExpenses: Boolean,
        ) : Event

        data object Retry : Event
        data object ItemAdded : Event
        data class LabelUpdated(val key: Int, val label: String) : Event
        data class LabelLeft(val key: Int) : Event
        data class AmountUpdated(val key: Int, val amount: String) : Event
        data class AmountLeft(val key: Int) : Event
        data class ItemMovedUp(val key: Int) : Event
        data class ItemMovedDown(val key: Int) : Event
        data class ItemRemoved(val key: Int) : Event
        data object SaveClicked : Event
        data object SingleAmountConfirmed : Event
    }

    sealed interface Effect {
        data object Saved : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }
}
