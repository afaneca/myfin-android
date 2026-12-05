package com.afaneca.myfin.ui.entities

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.Entity
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object EntitiesContract {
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
        val entities: List<Entity> = emptyList(),
        val editor: EditorState? = null,
        val entityPendingDeletion: Entity? = null,
    )

    data class EditorState(
        val entity: Entity? = null,
        val name: String = "",
    ) {
        val isEditing: Boolean
            get() = entity != null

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
        data object AddEntityClicked : Event
        data class EditEntityClicked(val entity: Entity) : Event
        data object DismissEditor : Event
        data class EditorNameUpdated(val name: String) : Event
        data object SaveClicked : Event
        data class RemoveEntityClicked(val entity: Entity) : Event
        data object DismissRemoveConfirmation : Event
        data object ConfirmRemoveClicked : Event
    }

    sealed interface Effect {
        data object OpenNavigationDrawer : Effect
        data object GoToSettings : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
        data class ShowValidationError(@StringRes val errorMessage: Int) : Effect
        data class ShowEntitySaved(val isEditing: Boolean) : Effect
        data object ShowEntityDeleted : Effect
    }
}
