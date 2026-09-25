package credit.trace.wallet

import credit.trace.chain.Address
import credit.trace.chain.TxHash
import credit.trace.chain.TxRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * iOS implementation — a thin shim over a Swift object supplied by `iosApp`.
 *
 * `reown-swift` is Swift-only, so the Swift side conforms to [WalletBridge] and is injected at
 * `ComposeUIViewController` construction. This file contains no wallet logic of its own: it
 * exists purely to turn callback-style Swift into suspending Kotlin.
 *
 * Swift conforms like this:
 *
 * ```swift
 * final class ReownWalletBridge: WalletBridge {
 *     func connect(onResult: @escaping (BridgeSession?, String?) -> Void) { ... }
 *     func sendTransaction(from: String, to: String, data: String, value: String,
 *                          chainId: Int64, onResult: @escaping (String?, String?) -> Void) { ... }
 * }
 * ```
 */
actual class WalletConnectorFactory(private val bridge: WalletBridge) {
    actual fun create(config: WalletConfig): WalletConnector = IosWalletConnector(bridge, config)
}

/** Implemented in Swift. Keep every signature callback-based — Swift cannot see `suspend`. */
interface WalletBridge {
    fun connect(onResult: (BridgeSession?, String?) -> Unit)
    fun sendTransaction(
        from: String,
        to: String,
        data: String,
        value: String,
        chainId: Long,
        onResult: (String?, String?) -> Unit,
    )

    /**
     * Null error means the chain was switched.
     *
     * Deliberately not `(Boolean, String?)`: a Kotlin `Boolean` sitting in a function-type
     * parameter cannot be a primitive in an Objective-C block, so it exports as a boxed
     * `KotlinBoolean` and the Swift side has to spell that out. The flag carried no information
     * the error did not already carry, so dropping it removes the box and matches the shape the
     * other two callbacks already use.
     */
    fun switchChain(chainId: Long, onResult: (String?) -> Unit)
    fun disconnect()
}

/** Plain data so the type crosses the Kotlin/Swift boundary without ceremony. */
data class BridgeSession(val address: String, val chainId: Long, val walletName: String?, val topic: String)

internal class IosWalletConnector(private val bridge: WalletBridge, private val config: WalletConfig) :
    WalletConnector {

    private val _state = MutableStateFlow<WalletState>(WalletState.Disconnected)
    override val state: StateFlow<WalletState> = _state.asStateFlow()

    override suspend fun connect(): Result<WalletSession> {
        _state.value = WalletState.Connecting(null)
        return suspendCoroutine { cont ->
            bridge.connect { session, error ->
                if (session != null) {
                    val parsed = Address.parseOrNull(session.address)
                    if (parsed == null) {
                        val err = WalletError.Unknown("Wallet returned a malformed address")
                        _state.value = WalletState.Failed(err)
                        cont.resume(Result.failure(WalletException(err)))
                    } else {
                        val ws = WalletSession(parsed, session.chainId, session.walletName, session.topic)
                        _state.value = WalletState.Connected(ws)
                        cont.resume(Result.success(ws))
                    }
                } else {
                    val err = error.toWalletError()
                    _state.value = WalletState.Failed(err)
                    cont.resume(Result.failure(WalletException(err)))
                }
            }
        }
    }

    override suspend fun sendTransaction(request: TxRequest): Result<TxHash> = suspendCoroutine { cont ->
        bridge.sendTransaction(
            from = request.from.value,
            to = request.to.value,
            data = request.data,
            value = request.value,
            chainId = request.chainId,
        ) { hash, error ->
            cont.resume(
                if (hash != null) {
                    Result.success(TxHash(hash))
                } else {
                    Result.failure(WalletException(error.toWalletError()))
                },
            )
        }
    }

    override suspend fun switchChain(chainId: Long): Result<Unit> = suspendCoroutine { cont ->
        bridge.switchChain(chainId) { error ->
            cont.resume(
                if (error == null) {
                    Result.success(Unit)
                } else {
                    Result.failure(WalletException(error.toWalletError()))
                },
            )
        }
    }

    override suspend fun disconnect() {
        bridge.disconnect()
        _state.value = WalletState.Disconnected
    }
}

/** Maps Swift's error strings onto the typed cases the UI knows how to render. */
private fun String?.toWalletError(): WalletError {
    val raw = this ?: return WalletError.Unknown("unknown")
    val lower = raw.lowercase()
    return when {
        "not wired" in lower || "project id" in lower -> WalletError.NotConfigured
        "reject" in lower || "cancel" in lower || "denied" in lower -> WalletError.UserRejected
        "no wallet" in lower || "not installed" in lower -> WalletError.NoWalletInstalled
        "expired" in lower || "no session" in lower -> WalletError.SessionExpired
        "gas" in lower || "insufficient funds" in lower -> WalletError.InsufficientGas
        "revert" in lower -> WalletError.Reverted(null)
        else -> WalletError.Unknown(raw)
    }
}
