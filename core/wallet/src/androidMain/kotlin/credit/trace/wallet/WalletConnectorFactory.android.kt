package credit.trace.wallet

import android.app.Application
import android.content.Context
import co.touchlab.kermit.Logger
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
    /** Falls back to [PendingWalletConnector] with no project id, so read-only screens still run. */
    actual fun create(config: WalletConfig): WalletConnector {
        val application = context.applicationContext as? Application
        if (config.projectId.isBlank() || application == null) return PendingWalletConnector(config)

        return ReownWalletConnector(application, config).apply {
            initialise { Logger.e(it) { "AppKit failed to initialise" } }
        }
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
    "Cannot $operation: no Reown Cloud project id is configured. " +
        "Set WALLETCONNECT_PROJECT_ID to enable the wallet.",
)
