package com.afaneca.myfin.ui.login

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.data.biometric.BiometricAuthManager
import com.afaneca.myfin.domain.usecase.BiometricLoginUseCase
import com.afaneca.myfin.domain.usecase.PrepareBiometricSetupUseCase
import com.afaneca.myfin.domain.usecase.CheckLoginStatusUseCase
import com.afaneca.myfin.domain.usecase.LoginUseCase
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import com.afaneca.myfin.ui.main.MainContract
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

private const val KEY_MAIN_STATE = "mainState"
private const val KEY_BIOMETRIC_USERNAME = "biometricUsername"
private const val KEY_CAN_USE_BIOMETRIC = "canUseBiometric"

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val loginUseCase: LoginUseCase,
    private val checkLoginStatusUseCase: CheckLoginStatusUseCase,
    private val biometricLoginUseCase: BiometricLoginUseCase,
    private val prepareBiometricSetupUseCase: PrepareBiometricSetupUseCase,
) : ViewModel(), LoginContract.ViewModel {

    private val _mainState = MutableStateFlow(LoginContract.MainState(
        usernameInput = savedStateHandle["usernameInput"],
    ))

    init { savedStateHandle.remove<Any>(KEY_MAIN_STATE) }
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<LoginContract.Effect>()
    override val effect = _effect.asSharedFlow()

    /** The user whose login is saved for biometrics, or null when biometric login is off. */
    private var biometricUsername: String?
        get() = savedStateHandle[KEY_BIOMETRIC_USERNAME]
        set(value) {
            savedStateHandle[KEY_BIOMETRIC_USERNAME] = value
        }

    /** Biometrics only ever log in as the user they were set up for, so they show only for that username. */
    private fun isBiometricUser(usernameInput: String?): Boolean {
        val biometricUser = biometricUsername ?: return false
        return usernameInput?.trim()?.equals(biometricUser, ignoreCase = true) == true
    }

    private var canUseBiometric: Boolean
        get() = savedStateHandle[KEY_CAN_USE_BIOMETRIC] ?: false
        set(value) {
            savedStateHandle[KEY_CAN_USE_BIOMETRIC] = value
        }

    private var automaticBiometricAttempted = false

    override fun triggerEvent(event: LoginContract.Event) {
        when (event) {
            is LoginContract.Event.Init -> init(event.activity)
            is LoginContract.Event.ScreenResumed -> startAutomaticBiometricLoginIfReady(event.activity)

            LoginContract.Event.LoginClicked -> attemptLogin()

            is LoginContract.Event.BiometricLoginClicked -> performBiometricLogin(event.activity)

            is LoginContract.Event.PasswordUpdated -> {
                _mainState.update {
                    it.copy(
                        passwordInput = event.input,
                        isLoginButtonEnabled = isInputValid(
                            passwordInput = event.input,
                        ),
                    )
                }
            }

            is LoginContract.Event.UsernameUpdated -> {
                savedStateHandle["usernameInput"] = event.input
                _mainState.update {
                    it.copy(
                        usernameInput = event.input,
                        isLoginButtonEnabled = isInputValid(
                            usernameInput = event.input,
                        ),
                        isBiometricEnabled = isBiometricUser(event.input),
                    )
                }
            }
        }
    }

    private fun init(activity: FragmentActivity) = viewModelScope.launch {
        val statusResult = try {
            checkLoginStatusUseCase(Unit)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            Result.Error(CheckLoginStatusUseCase.FeatureError.GenericError)
        }
        val status = (statusResult as? Result.Success)?.data
        val savedUsername = status?.savedUsername
        canUseBiometric = status?.biometricStatus?.canUseBiometric ?: false
        biometricUsername = status?.biometricStatus?.takeIf { it.isEnabled }?.username

        _mainState.update {
            val usernameInput = it.usernameInput ?: savedUsername
            it.copy(
                isInitialized = true,
                isLoading = false,
                isBiometricEnabled = isBiometricUser(usernameInput),
                usernameInput = usernameInput,
            )
        }

    }

    private fun startAutomaticBiometricLoginIfReady(activity: FragmentActivity) {
        val state = mainState.value
        if (automaticBiometricAttempted || state.isBiometricEnabled.not() || state.isLoading) {
            return
        }

        automaticBiometricAttempted = true
        performBiometricLogin(activity)
    }

    private fun isInputValid(
        usernameInput: String? = mainState.value.usernameInput,
        passwordInput: String? = mainState.value.passwordInput,
    ): Boolean {
        return usernameInput?.isNotBlank() == true && passwordInput?.isNotBlank() == true
    }

    private fun attemptLogin() {
        val state = mainState.value
        if (state.isLoading || !isInputValid()) return
        val username = state.usernameInput.orEmpty()
        val password = state.passwordInput.orEmpty()
        _mainState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val params = LoginUseCase.LoginParams(username, password)
            val result = loginUseCase(params)
            _mainState.update { it.copy(isLoading = false) }
            when (result) {
                is Result.Error -> handleLoginError(error = result.error)
                is Result.Success -> {
                    // Check if this is first login (biometric not enabled yet)
                    // Use state value which reflects whether current username has biometric enabled
                    _mainState.update { it.copy(passwordInput = null, isLoginButtonEnabled = false) }
                    val isBiometricEnabled = mainState.value.isBiometricEnabled

                    if (!isBiometricEnabled && canUseBiometric) {
                        // First login - redirect to biometric setup
                        if (prepareBiometricSetupUseCase(result.data.username, password, result.data.sessionVersion)) {
                            _mainState.update { it.copy(isFirstLogin = true) }
                            _effect.tryEmit(LoginContract.Effect.GoToBiometricSetup)
                        }
                    } else {
                        // Not first login or biometric not available - go directly to home
                        _effect.tryEmit(LoginContract.Effect.GoToHome)
                    }
                }
            }
        }
    }

    private fun performBiometricLogin(activity: FragmentActivity) = viewModelScope.launch {
        _mainState.update { it.copy(isLoading = true) }

        val result = try {
            biometricLoginUseCase(BiometricLoginUseCase.Params(activity))
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            Result.Error(BiometricLoginUseCase.FeatureError.UnexpectedError)
        } finally {
            _mainState.update { it.copy(isLoading = false) }
        }

        when (result) {
            is Result.Success -> {
                _effect.tryEmit(LoginContract.Effect.GoToHome)
            }

            is Result.Error -> {
                when (result.error) {
                    BiometricLoginUseCase.FeatureError.Cancelled -> {
                        // User cancelled, do nothing
                    }

                    is BiometricLoginUseCase.FeatureError.AuthenticationFailed -> {
                        // Check if key was invalidated
                        if (result.error.errorCode == BiometricAuthManager.ERROR_KEY_INVALIDATED) {
                            biometricUsername = null
                            _mainState.update { it.copy(isBiometricEnabled = false) }
                            _effect.tryEmit(LoginContract.Effect.ShowBiometricKeyInvalidatedError)
                        } else {
                            _effect.tryEmit(LoginContract.Effect.ShowBiometricError)
                        }
                    }

                    BiometricLoginUseCase.FeatureError.SecureConnection -> {
                        _effect.tryEmit(LoginContract.Effect.ShowSecureConnectionError)
                    }

                    BiometricLoginUseCase.FeatureError.SavedLoginRejected -> {
                        // The saved login was removed; the next password login offers biometric setup again.
                        biometricUsername = null
                        _mainState.update { it.copy(isBiometricEnabled = false) }
                        _effect.tryEmit(LoginContract.Effect.ShowBiometricSavedLoginRejectedError)
                    }

                    BiometricLoginUseCase.FeatureError.CredentialsNotFound,
                    BiometricLoginUseCase.FeatureError.LoginFailed,
                    BiometricLoginUseCase.FeatureError.UnexpectedError,
                        -> {
                        _effect.tryEmit(LoginContract.Effect.ShowBiometricError)
                    }
                }
            }
        }
    }

    override fun onCleared() {
        _mainState.update { it.copy(passwordInput = null, isLoginButtonEnabled = false) }
        super.onCleared()
    }

    private fun handleLoginError(error: LoginUseCase.FeatureError) {
        _effect.tryEmit(
            when (error) {
                LoginUseCase.FeatureError.SecureConnection -> LoginContract.Effect.ShowSecureConnectionError
                LoginUseCase.FeatureError.GenericError -> LoginContract.Effect.ShowGenericError
                LoginUseCase.FeatureError.InvalidCredentials -> LoginContract.Effect.ShowInvalidCredentialsError
            },
        )
    }
}
