package com.afaneca.myfin.ui.onboarding

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.CompleteOnboardingUseCase
import com.afaneca.myfin.domain.usecase.ObserveUseDynamicThemeUseCase
import com.afaneca.myfin.domain.usecase.SetUseDynamicThemeUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val completeOnboardingUseCase: CompleteOnboardingUseCase,
    private val setUseDynamicThemeUseCase: SetUseDynamicThemeUseCase,
    private val observeUseDynamicThemeUseCase: ObserveUseDynamicThemeUseCase,
) : ViewModel(), OnboardingContract.ViewModel {
    private val _mainState = MutableStateFlow(OnboardingContract.MainState(
        step = OnboardingContract.Step.entries.getOrElse(savedStateHandle["step"] ?: 0) {
            OnboardingContract.Step.Welcome
        },
        apiUrl = savedStateHandle["apiUrl"] ?: "",
    ))
    override val mainState = _mainState.asStateFlow()
    private val _effect = EffectMutableSharedFlow<OnboardingContract.Effect>()
    override val effect = _effect.asSharedFlow()
    private var initialized = false

    override fun triggerEvent(event: OnboardingContract.Event) {
        if (mainState.value.isLoading) return
        when (event) {
            OnboardingContract.Event.Init -> if (!initialized) {
                initialized = true
                viewModelScope.launch {
                    observeUseDynamicThemeUseCase().collect { dynamic ->
                        _mainState.update { it.copy(useDynamicTheme = dynamic) }
                    }
                }
            }
            OnboardingContract.Event.Back -> setStep(
                OnboardingContract.Step.entries[(mainState.value.step.ordinal - 1).coerceAtLeast(0)],
            )
            OnboardingContract.Event.Continue -> when (mainState.value.step) {
                OnboardingContract.Step.Welcome -> setStep(OnboardingContract.Step.Theme)
                OnboardingContract.Step.Theme -> setStep(OnboardingContract.Step.Instance)
                OnboardingContract.Step.Instance -> connect()
            }
            is OnboardingContract.Event.UrlChanged -> {
                savedStateHandle["apiUrl"] = event.value
                _mainState.update { it.copy(apiUrl = event.value) }
            }
            is OnboardingContract.Event.ThemeChanged -> {
                _mainState.update { it.copy(isLoading = true) }
                viewModelScope.launch {
                    val result = setUseDynamicThemeUseCase(SetUseDynamicThemeUseCase.Params(event.dynamic))
                    if (result is Result.Error) _effect.emit(OnboardingContract.Effect.ShowGenericError)
                    else _mainState.update { it.copy(useDynamicTheme = event.dynamic) }
                    _mainState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    private fun setStep(step: OnboardingContract.Step) {
        savedStateHandle["step"] = step.ordinal
        _mainState.update { it.copy(step = step) }
    }

    private fun connect() {
        val url = mainState.value.apiUrl
        _mainState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val result = completeOnboardingUseCase(url)
            _mainState.update { it.copy(isLoading = false) }
            _effect.emit(when (result) {
                is Result.Success -> OnboardingContract.Effect.GoToLogin
                is Result.Error -> when (result.error) {
                    CompleteOnboardingUseCase.FeatureError.InvalidUrl -> OnboardingContract.Effect.ShowInvalidUrl
                    CompleteOnboardingUseCase.FeatureError.Inaccessible -> OnboardingContract.Effect.ShowConnectionError
                    CompleteOnboardingUseCase.FeatureError.SaveFailed -> OnboardingContract.Effect.ShowGenericError
                }
            })
        }
    }
}
