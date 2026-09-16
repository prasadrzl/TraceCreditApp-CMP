package credit.trace.wallet

import credit.trace.chain.Address
import credit.trace.chain.TxHash
import credit.trace.chain.TxRequest
import kotlinx.coroutines.flow.StateFlow

/**
 * The single wallet abstraction the whole app talks to.
 *
 * There is no multiplatform WalletConnect SDK — Reown ships a Kotlin SDK for Android and a Swift
 * SDK for iOS with no shared binding — so this is the one genuine `expect`/`actual` seam in the
 * project. Keep the surface exactly this small: every type crossing it must also cross the
 * Kotlin/Swift boundary on iOS.
 *
 * **This app never holds a private key.** [sendTransaction] hands an unsigned [TxRequest] to the
 * user's wallet app, which signs and broadcasts it. Only the WalletConnect session topic is ever
 * persisted, into Keychain / EncryptedSharedPreferences.
 */
interface WalletConnector {

    val state: StateFlow<WalletState>

    /** Opens the platform wallet picker. Suspends until connected, cancelled, or failed. */
    suspend fun connect(): Result<WalletSession>

    /**
     * Sends an unsigned transaction to the connected wallet for signing.
     *
     * The user leaves the app to approve, so callers must survive backgrounding and a possible
     * process death before this returns.
     */
    suspend fun sendTransaction(request: TxRequest): Result<TxHash>

    /** Asks the wallet to switch to [chainId]; wallets may decline. */
    suspend fun switchChain(chainId: Long): Result<Unit>

    suspend fun disconnect()
}

sealed interface WalletState {
    data object Disconnected : WalletState

    /** The user is in their wallet app. Survives process death via the persisted pairing topic. */
    data class Connecting(val walletName: String?) : WalletState

    data class Connected(val session: WalletSession) : WalletState

    data class Failed(val reason: WalletError) : WalletState
}

data class WalletSession(
    val address: Address,
    val chainId: Long,
    val walletName: String?,
    /** WalletConnect pairing topic — persisted so a killed process can resume. */
    val topic: String,
)

/**
 * Plain-language failure cases.
 *
 * The design set's failed-transaction sheet shows human copy, never a raw revert string, so the
 * mapping to readable text happens here rather than at each call site.
 */
sealed interface WalletError {
    data object UserRejected : WalletError
    data object NoWalletInstalled : WalletError
    data object SessionExpired : WalletError
    data class WrongChain(val actual: Long, val expected: Long) : WalletError
    data object InsufficientGas : WalletError
    data class Reverted(val reason: String?) : WalletError
    data class Unknown(val message: String) : WalletError

    fun readable(): String = when (this) {
        UserRejected -> "You cancelled the request in your wallet."
        NoWalletInstalled -> "No compatible wallet found. Install MetaMask, Rainbow, or Coinbase Wallet to continue."
        SessionExpired -> "Your wallet session expired. Reconnect to continue."
        is WrongChain -> "Your wallet is on another network. TraceCredit runs on Base."
        InsufficientGas ->
            "Insufficient gas. Your wallet needs a small amount of ETH on Base to pay for the transaction."
        is Reverted -> reason ?: "The network rejected the transaction. Nothing was charged."
        is Unknown -> "Something went wrong talking to your wallet. Try again."
    }
}

/** Per-platform construction. Android needs a Context; iOS needs the Swift bridge from `iosApp`. */
expect class WalletConnectorFactory {
    fun create(config: WalletConfig): WalletConnector
}

data class WalletConfig(
    /** Reown Cloud project id. */
    val projectId: String,
    val appName: String = "TraceCredit",
    val appDescription: String = "Borrow USDC with your reputation, not your collateral.",
    val appUrl: String = "https://tracecredit.xyz",
    /** Deep link the wallet returns to after signing. */
    val redirectScheme: String = "tracecredit",
    val chainId: Long,
)

class WalletException(val error: WalletError) : Exception(error.readable())
