package com.afaneca.myfin.ui.login.biometric

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.CheckLoginStatusUseCase
import com.afaneca.myfin.domain.usecase.TakeBiometricSetupCredentialsUseCase
import com.afaneca.myfin.domain.model.BiometricSetupCredentials
import com.afaneca.myfin.domain.usecase.SaveBiometricCredentialsUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BiometricSetupViewModel @Inject constructor(
    private val checkLoginStatusUseCase: CheckLoginStatusUseCase,
    private val saveBiometricCredentialsUseCase: SaveBiometricCredentialsUseCase,
    private val takeSetupCredentialsUseCase: TakeBiometricSetupCredentialsUseCase,
) : ViewModel(), BiometricSetupContract.ViewModel {

    private val _mainState = MutableStateFlow(BiometricSetupContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<BiometricSetupContract.Effect>()
    override val effect = _effect.asSharedFlow()

    private var credentials: BiometricSetupCredentials? = null

    override fun triggerEvent(event: BiometricSetupContract.Event) {
        when (event) {
            BiometricSetupContract.Event.Init -> init()
            is BiometricSetupContract.Event.EnableBiometricClicked -> performBiometricSetup(event.activity)
            BiometricSetupContract.Event.SkipClicked -> skip()
        }
    }

    private fun init() = viewModelScope.launch {
        if (mainState.value.isInitialized) return@launch

        credentials = takeSetupCredentialsUseCase()
        if (credentials == null) {
            _effect.tryEmit(BiometricSetupContract.Effect.GoToLogin)
            return@launch
        }

        val isBiometricAvailable = when (val statusResult = checkLoginStatusUseCase(Unit)) {
            is Result.Success -> statusResult.data.biometricStatus.canUseBiometric
            is Result.Error -> false
        }

        _mainState.update {
            it.copy(
                isInitialized = true,
                isBiometricAvailable = isBiometricAvailable
            )
        }

        // If biometric is not available, skip to home automatically
        if (!isBiometricAvailable) {
            skip()
        }
    }

    private fun performBiometricSetup(activity: FragmentActivity) = viewModelScope.launch {
        if (mainState.value.isLoading) return@launch
        val setup = credentials ?: return@launch
        _mainState.update { it.copy(isLoading = true) }

        val params = SaveBiometricCredentialsUseCase.Params(
            username = setup.username,
            password = setup.password,
            activity = activity,
            sessionVersion = setup.sessionVersion
        )

        val saveResult = when (val useCaseResult = saveBiometricCredentialsUseCase(params)) {
            is Result.Success -> useCaseResult.data
            is Result.Error -> {
                _mainState.update { it.copy(isLoading = false) }
                _effect.tryEmit(BiometricSetupContract.Effect.ShowBiometricError)
                return@launch
            }
        }

        _mainState.update { it.copy(isLoading = false) }

        when (saveResult) {
            SaveBiometricCredentialsUseCase.SaveResult.Success -> {
                credentials = null
                _effect.tryEmit(BiometricSetupContract.Effect.GoToHome)
            }
            SaveBiometricCredentialsUseCase.SaveResult.NotAvailable -> {
                _effect.tryEmit(BiometricSetupContract.Effect.ShowBiometricNotAvailableError)
            }
            SaveBiometricCredentialsUseCase.SaveResult.NotEnrolled -> {
                _effect.tryEmit(BiometricSetupContract.Effect.ShowBiometricNotEnrolledError)
            }
            SaveBiometricCredentialsUseCase.SaveResult.Cancelled -> {
                // User cancelled, do nothing and let them retry
            }
            is SaveBiometricCredentialsUseCase.SaveResult.Failure -> {
                _effect.tryEmit(BiometricSetupContract.Effect.ShowBiometricError)
            }
        }
    }

    override fun onCleared() {
        credentials = null
        super.onCleared()
    }

    private fun skip() {
        credentials = null
        _effect.tryEmit(BiometricSetupContract.Effect.GoToHome)
    }
}
