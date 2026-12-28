package com.afaneca.myfin.ui.accounts

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.AccountType
import com.afaneca.myfin.domain.model.UserAccount
import com.afaneca.myfin.ui.utils.DEFAULT_COLOR_GRADIENT
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object AccountsContract {
    const val PAGE_SIZE = 20
    const val ACTIVE_STATUS = "Ativa"
    const val INACTIVE_STATUS = "Inativa"

    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>

        fun triggerEvent(event: Event)
    }

    data class MainState(
        val isInitialized: Boolean = false,
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val isLoadingMore: Boolean = false,
        val hasMore: Boolean = false,
        val failedPage: Int? = null,
        val isSaving: Boolean = false,
        val isDeleting: Boolean = false,
        val query: String = "",
        val selectedType: AccountType? = null,
        val accounts: List<UserAccount> = emptyList(),
        val editor: EditorState? = null,
        val accountPendingDeletion: UserAccount? = null,
    )

    data class EditorState(
        val account: UserAccount? = null,
        val name: String = "",
        val type: AccountType = AccountType.CHECKING,
        val colorGradient: String? = DEFAULT_COLOR_GRADIENT,
        val description: String = "",
        val status: String = ACTIVE_STATUS,
        val excludeFromBudgets: Boolean = false,
    ) {
        val isEditing: Boolean
            get() = account != null

        val isValid: Boolean
            get() = name.isNotBlank()
    }

    sealed interface Event {
        data object Init : Event
        data object Refresh : Event
        data object LoadMore : Event
        data object Retry : Event
        data object NavigationIconClicked : Event
        data object ToolbarSettingsClicked : Event
        data class QueryUpdated(val query: String) : Event
        data object ClearQueryClicked : Event
        data class TypeFilterUpdated(val type: AccountType?) : Event
        data object AddAccountClicked : Event
        data class EditAccountClicked(val account: UserAccount) : Event
        data object DismissEditor : Event
        data class EditorNameUpdated(val name: String) : Event
        data class EditorTypeUpdated(val type: AccountType) : Event
        data class EditorColorGradientUpdated(val colorGradient: String?) : Event
        data class EditorDescriptionUpdated(val description: String) : Event
        data class EditorStatusUpdated(val status: String) : Event
        data class EditorExcludeFromBudgetsUpdated(val exclude: Boolean) : Event
        data object SaveClicked : Event
        data class RemoveAccountClicked(val account: UserAccount) : Event
        data object DismissRemoveConfirmation : Event
        data object ConfirmRemoveClicked : Event
    }

    sealed interface Effect {
        data object OpenNavigationDrawer : Effect
        data object GoToSettings : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
        data class ShowValidationError(@StringRes val errorMessage: Int) : Effect
        data class ShowAccountSaved(val isEditing: Boolean) : Effect
        data object ShowAccountDeleted : Effect
    }
}

