package com.afaneca.myfin.ui.categories

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.Category
import com.afaneca.myfin.ui.utils.DEFAULT_COLOR_GRADIENT
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object CategoriesContract {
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
        val isSaving: Boolean = false,
        val isDeleting: Boolean = false,
        val query: String = "",
        val categories: List<Category> = emptyList(),
        val editor: EditorState? = null,
        val categoryPendingDeletion: Category? = null,
    )

    data class EditorState(
        val category: Category? = null,
        val name: String = "",
        val description: String = "",
        val colorGradient: String? = DEFAULT_COLOR_GRADIENT,
        val iconKey: String = "category",
        val status: String = ACTIVE_STATUS,
        val excludeFromBudgets: Boolean = false,
    ) {
        val isEditing: Boolean
            get() = category != null

        val isValid: Boolean
            get() = name.isNotBlank()
    }

    sealed interface Event {
        data object Init : Event
        data object Refresh : Event
        data object NavigationIconClicked : Event
        data object ToolbarSettingsClicked : Event
        data class QueryUpdated(val query: String) : Event
        data object ClearQueryClicked : Event
        data object AddCategoryClicked : Event
        data class EditCategoryClicked(val category: Category) : Event
        data object DismissEditor : Event
        data class EditorNameUpdated(val name: String) : Event
        data class EditorDescriptionUpdated(val description: String) : Event
        data class EditorColorGradientUpdated(val colorGradient: String?) : Event
        data class EditorIconKeyUpdated(val iconKey: String) : Event
        data class EditorStatusUpdated(val status: String) : Event
        data class EditorExcludeFromBudgetsUpdated(val exclude: Boolean) : Event
        data object SaveClicked : Event
        data class RemoveCategoryClicked(val category: Category) : Event
        data object DismissRemoveConfirmation : Event
        data object ConfirmRemoveClicked : Event
    }

    sealed interface Effect {
        data object OpenNavigationDrawer : Effect
        data object GoToSettings : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
        data class ShowValidationError(@StringRes val errorMessage: Int) : Effect
        data class ShowCategorySaved(val isEditing: Boolean) : Effect
        data object ShowCategoryDeleted : Effect
    }
}
