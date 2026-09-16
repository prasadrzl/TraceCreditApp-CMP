package credit.trace.data.repository

import co.touchlab.kermit.Logger
import credit.trace.chain.Address
import credit.trace.domain.repository.SessionRepository
import credit.trace.domain.repository.WalletController
import credit.trace.wallet.WalletConnector
import credit.trace.wallet.WalletState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WalletSessionRepository(
    private val connector: WalletConnector,
    scope: CoroutineScope,
    devWallet: Address? = null,
) : SessionRepository,
    WalletController {

    private val wallet = MutableStateFlow(devWallet)
    private val _connecting = MutableStateFlow(false)

    init {
        scope.launch {
            connector.state.collect { state ->
                when (state) {
                    is WalletState.Connected -> wallet.value = state.session.address
                    is WalletState.Disconnected -> if (devWallet == null) wallet.value = null
                    else -> Unit
                }
                _connecting.value = state is WalletState.Connecting
            }
        }
    }

    override fun currentWallet(): Flow<Address?> = wallet.asStateFlow()
    override val connecting: Flow<Boolean> = _connecting.asStateFlow()

    override suspend fun connect(): Result<Address> {
        _connecting.value = true
        return connector.connect()
            .map { it.address }
            .onFailure { Logger.w(it) { "Wallet connect failed" } }
            .also { _connecting.value = false }
    }

    override suspend fun disconnect() {
        connector.disconnect()
        wallet.value = null
    }
}
