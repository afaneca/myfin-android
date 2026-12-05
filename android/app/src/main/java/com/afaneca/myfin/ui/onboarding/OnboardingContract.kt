package com.afaneca.myfin.ui.onboarding

import com.afaneca.myfin.domain.usecase.CompleteOnboardingUseCase
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object OnboardingContract {
    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>
        fun triggerEvent(event: Event)
    }

    enum class Step { Welcome, Theme, Instance }

    data class MainState(
        val step: Step = Step.Welcome,
        val apiUrl: String = "",
        val useDynamicTheme: Boolean = true,
        val isLoading: Boolean = false,
    ) {
        val canContinue: Boolean get() = !isLoading &&
            (step != Step.Instance || CompleteOnboardingUseCase.normalizeUrl(apiUrl) != null)
    }

    sealed interface Event {
        data object Init : Event
        data object Continue : Event
        data object Back : Event
        data class UrlChanged(val value: String) : Event
        data class ThemeChanged(val dynamic: Boolean) : Event
    }

    sealed interface Effect {
        data object GoToLogin : Effect
        data object ShowConnectionError : Effect
        data object ShowInvalidUrl : Effect
        data object ShowGenericError : Effect
    }
}
