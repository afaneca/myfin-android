package com.afaneca.myfin.ui.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.model.AccountType
import com.afaneca.myfin.domain.usecase.CreateAccountUseCase
import com.afaneca.myfin.domain.usecase.DeleteAccountUseCase
import com.afaneca.myfin.domain.usecase.GetAccountsUseCase
import com.afaneca.myfin.domain.usecase.UpdateAccountUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import java.math.BigDecimal
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

@HiltViewModel
class AccountsViewModel @Inject constructor(
    private val getAccountsUseCase: GetAccountsUseCase,
    private val createAccountUseCase: CreateAccountUseCase,
    private val updateAccountUseCase: UpdateAccountUseCase,
    private val deleteAccountUseCase: DeleteAccountUseCase,
) : ViewModel(), AccountsContract.ViewModel {
    private val _mainState = MutableStateFlow(AccountsContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<AccountsContract.Effect>()
    override val effect = _effect.asSharedFlow()

    private var request: Job? = null
    private var nextPage = 0

    override fun triggerEvent(event: AccountsContract.Event) {
        when (event) {
            AccountsContract.Event.Init -> init()
            AccountsContract.Event.Refresh -> loadPage(0)
            AccountsContract.Event.LoadMore -> {
                val state = mainState.value
                if (state.hasMore && state.failedPage == null && request?.isActive != true) {
                    loadPage(nextPage)
                }
            }
            AccountsContract.Event.Retry -> mainState.value.failedPage?.let { loadPage(it) }
            AccountsContract.Event.NavigationIconClicked -> {
                _effect.tryEmit(AccountsContract.Effect.OpenNavigationDrawer)
            }
            AccountsContract.Event.ToolbarSettingsClicked -> {
                _effect.tryEmit(AccountsContract.Effect.GoToSettings)
            }
            is AccountsContract.Event.QueryUpdated -> updateFilters(query = event.query)
            AccountsContract.Event.ClearQueryClicked -> updateFilters(query = "")
            is AccountsContract.Event.TypeFilterUpdated -> updateFilters(type = event.type)
            AccountsContract.Event.AddAccountClicked -> {
                _mainState.update { it.copy(editor = AccountsContract.EditorState()) }
            }
            is AccountsContract.Event.EditAccountClicked -> {
                _mainState.update { it.copy(editor = event.account.toEditorState()) }
            }
            AccountsContract.Event.DismissEditor -> {
                _mainState.update { it.copy(editor = null) }
            }
            is AccountsContract.Event.EditorNameUpdated -> updateEditor { it.copy(name = event.name) }
            is AccountsContract.Event.EditorTypeUpdated -> updateEditor { it.copy(type = event.type) }
            is AccountsContract.Event.EditorColorGradientUpdated -> {
                updateEditor { it.copy(colorGradient = event.colorGradient) }
            }
            is AccountsContract.Event.EditorDescriptionUpdated -> {
                updateEditor { it.copy(description = event.description) }
            }
            is AccountsContract.Event.EditorStatusUpdated -> {
                updateEditor { it.copy(status = event.status) }
            }
            is AccountsContract.Event.EditorExcludeFromBudgetsUpdated -> {
                updateEditor { it.copy(excludeFromBudgets = event.exclude) }
            }
            AccountsContract.Event.SaveClicked -> saveEditor()
            is AccountsContract.Event.RemoveAccountClicked -> {
                _mainState.update { it.copy(accountPendingDeletion = event.account) }
            }
            AccountsContract.Event.DismissRemoveConfirmation -> {
                _mainState.update { it.copy(accountPendingDeletion = null) }
            }
            AccountsContract.Event.ConfirmRemoveClicked -> removeAccount()
        }
    }

    private fun init() {
        if (mainState.value.isInitialized) return
        _mainState.update { it.copy(isInitialized = true) }
        loadPage(0)
    }

    private fun updateFilters(
        query: String = mainState.value.query,
        type: AccountType? = mainState.value.selectedType,
    ) {
        val old = mainState.value
        _mainState.update { it.copy(query = query, selectedType = type) }
        if (!old.isInitialized || (old.query.trim() == query.trim() && old.selectedType == type)) return
        loadPage(0, reset = true, debounce = query.isNotBlank() && old.selectedType == type)
    }

    private fun loadPage(page: Int, reset: Boolean = false, debounce: Boolean = false) {
        request?.cancel()
        val state = mainState.value
        val append = page > 0
        val initial = state.accounts.isEmpty() && !reset
        _mainState.update {
            it.copy(
                accounts = if (reset) emptyList() else it.accounts,
                isLoading = initial,
                isRefreshing = !append && !initial,
                isLoadingMore = append,
                hasMore = false,
                failedPage = null,
            )
        }
        request = viewModelScope.launch {
            if (debounce) delay(300)
            val result = getAccountsUseCase.page(page, AccountsContract.PAGE_SIZE, state.query, state.selectedType)
            ensureActive()
            when (result) {
                is Result.Error -> {
                    _mainState.update {
                        it.copy(isLoading = false, isRefreshing = false, isLoadingMore = false, failedPage = page)
                    }
                    _effect.tryEmit(AccountsContract.Effect.ShowGenericError())
                }
                is Result.Success -> {
                    val batch = result.data
                    nextPage = page + 1
                    _mainState.update {
                        val rows = if (append) it.accounts + batch.results else batch.results
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            accounts = rows.distinctBy { account -> account.id },
                            hasMore = batch.results.isNotEmpty() && nextPage * AccountsContract.PAGE_SIZE < batch.count,
                        )
                    }
                }
            }
        }
    }

    private fun reloadAfterWrite() {
        loadPage(0)
        // The shared balance digest must never be calculated from a filtered page.
        viewModelScope.launch { getAccountsUseCase(Unit) }
    }

    private fun updateEditor(transform: (AccountsContract.EditorState) -> AccountsContract.EditorState) {
        _mainState.update { state ->
            state.editor?.let { editor ->
                state.copy(editor = transform(editor))
            } ?: state
        }
    }

    private fun saveEditor() {
        if (mainState.value.isSaving) return
        val editor = mainState.value.editor ?: return
        val name = editor.name.trim()
        if (!editor.isValid) {
            _effect.tryEmit(AccountsContract.Effect.ShowValidationError(R.string.account_name_required))
            return
        }


        _mainState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = if (editor.isEditing) {
                updateAccountUseCase(
                    UpdateAccountUseCase.Params(
                        accountId = editor.account?.id ?: return@launch,
                        name = name,
                        type = editor.type,
                        description = editor.description.trim().ifBlank { null },
                        status = editor.status,
                        excludeFromBudgets = editor.excludeFromBudgets,
                        colorGradient = editor.colorGradient,
                    ),
                )
            } else {
                createAccountUseCase(
                    CreateAccountUseCase.Params(
                        name = name,
                        type = editor.type,
                        description = editor.description.trim().ifBlank { null },
                        status = editor.status,
                        excludeFromBudgets = editor.excludeFromBudgets,
                        currentBalance = BigDecimal.ZERO,
                        colorGradient = editor.colorGradient,
                    ),
                )
            }

            when (result) {
                is Result.Error -> {
                    _mainState.update { it.copy(isSaving = false) }
                    _effect.tryEmit(AccountsContract.Effect.ShowGenericError())
                }
                is Result.Success -> {
                    reloadAfterWrite()
                    _mainState.update {
                        it.copy(isSaving = false, editor = null)
                    }
                    _effect.tryEmit(AccountsContract.Effect.ShowAccountSaved(editor.isEditing))
                }
            }
        }
    }

    private fun removeAccount() {
        if (mainState.value.isDeleting) return
        val account = mainState.value.accountPendingDeletion ?: return
        _mainState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            when (deleteAccountUseCase(DeleteAccountUseCase.Params(account.id))) {
                is Result.Error -> {
                    _mainState.update { it.copy(isDeleting = false) }
                    _effect.tryEmit(AccountsContract.Effect.ShowGenericError())
                }
                is Result.Success -> {
                    _mainState.update {
                        it.copy(
                            isDeleting = false,
                            accountPendingDeletion = null,
                            editor = null,
                        )
                    }
                    reloadAfterWrite()
                    _effect.tryEmit(AccountsContract.Effect.ShowAccountDeleted)
                }
            }
        }
    }
}

private fun com.afaneca.myfin.domain.model.UserAccount.toEditorState(): AccountsContract.EditorState {
    return AccountsContract.EditorState(
        account = this,
        name = name,
        type = type.takeUnless { it == AccountType.UNKNOWN } ?: AccountType.CHECKING,
        colorGradient = colorGradient,
        description = description.orEmpty(),
        status = status.takeIf {
            it == AccountsContract.ACTIVE_STATUS || it == AccountsContract.INACTIVE_STATUS
        } ?: AccountsContract.ACTIVE_STATUS,
        excludeFromBudgets = isToExcludeFromBudgets == true,
    )
}

