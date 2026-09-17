package credit.trace.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import credit.trace.chain.Address
import credit.trace.domain.repository.SessionRepository
import credit.trace.domain.repository.WalletController
import credit.trace.wallet.WalletError
import credit.trace.wallet.WalletException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Owns the wallet handshake, so the screen only renders what it reports. */
class OnboardingViewModel(private val wallet: WalletController, session: SessionRepository) : ViewModel() {

    val connecting: StateFlow<Boolean> =
        wallet.connecting.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val connected: StateFlow<Address?> =
        session.currentWallet().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _error = MutableStateFlow<WalletError?>(null)
    val error: StateFlow<WalletError?> = _error.asStateFlow()

    fun connect() {
        viewModelScope.launch {
            _error.value = null
            wallet.connect().onFailure {
                _error.value = (it as? WalletException)?.error ?: WalletError.Unknown(it.message.orEmpty())
            }
        }
    }

    fun dismissError() {
        _error.value = null
    }
}
