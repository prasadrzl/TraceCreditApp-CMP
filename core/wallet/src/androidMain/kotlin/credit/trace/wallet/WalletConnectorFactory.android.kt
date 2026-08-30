package credit.trace.wallet

import android.content.Context
import credit.trace.chain.TxHash
import credit.trace.chain.TxRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Android implementation, backed by Reown AppKit.
 *
 * AppKit's modal is already Compose, so it drops straight into the CMP tree — no interop view
 * required. The Reown dependency is commented out in this module's build file until Phase 5;
 * [PendingWalletConnector] keeps the app compiling and running against the read-only screens in
 * the meantime, and fails loudly rather than silently if a write path is reached early.
 */
actual class WalletConnectorFactory(private val context: Context) {
    actual fun create(config: WalletConfig): WalletConnector {
        // Phase 5:
        //   AppKit.initialize(Modal.Params.Init(core = CoreClient, ...))
        //   return ReownWalletConnector(context, config)
        return PendingWalletConnector(config)
    }
}

internal class PendingWalletConnector(
    @Suppress("unused") private val config: WalletConfig,
) : WalletConnector {

    private val _state = MutableStateFlow<WalletState>(WalletState.Disconnected)
    override val state: StateFlow<WalletState> = _state.asStateFlow()

    override suspend fun connect(): Result<WalletSession> =
        Result.failure(NotWiredYet("connect"))

    override suspend fun sendTransaction(request: TxRequest): Result<TxHash> =
        Result.failure(NotWiredYet("sendTransaction"))

    override suspend fun switchChain(chainId: Long): Result<Unit> =
        Result.failure(NotWiredYet("switchChain"))

    override suspend fun disconnect() {
        _state.value = WalletState.Disconnected
    }
}

internal class NotWiredYet(operation: String) : IllegalStateException(
    "WalletConnector.$operation is not wired yet — Reown AppKit lands in Phase 5. " +
        "Read-only screens work without it.",
)
