package credit.trace.wallet

import android.app.Application
import co.touchlab.kermit.Logger
import com.reown.android.Core
import com.reown.android.CoreClient
import com.reown.android.relay.ConnectionType
import com.reown.appkit.client.AppKit
import com.reown.appkit.client.Modal
import com.reown.appkit.client.models.request.Request
import credit.trace.chain.Address
import credit.trace.chain.TxHash
import credit.trace.chain.TxRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Reown AppKit, the native equivalent of the web app's RainbowKit/wagmi stack.
 *
 * Both speak WalletConnect v2 and share one Reown Cloud project id, so a wallet paired on the web
 * is the same session type here. The app never sees a private key: [sendTransaction] hands an
 * unsigned request to the wallet app, which signs and broadcasts.
 */
internal class ReownWalletConnector(
    private val application: Application,
    private val config: WalletConfig,
) : WalletConnector {

    private val _state = MutableStateFlow<WalletState>(WalletState.Disconnected)
    override val state: StateFlow<WalletState> = _state.asStateFlow()

    private var pendingConnect: ((Result<WalletSession>) -> Unit)? = null
    private var pendingRequest: ((Result<TxHash>) -> Unit)? = null

    fun initialise(onError: (Throwable) -> Unit) {
        CoreClient.initialize(
            application = application,
            projectId = config.projectId,
            metaData = Core.Model.AppMetaData(
                name = config.appName,
                description = config.appDescription,
                url = config.appUrl,
                icons = emptyList(),
                redirect = "${config.redirectScheme}://wallet",
            ),
            connectionType = ConnectionType.AUTOMATIC,
        ) { onError(IllegalStateException(it.throwable.message)) }

        AppKit.initialize(
            init = Modal.Params.Init(core = CoreClient),
            onSuccess = { AppKit.setDelegate(delegate) },
            onError = { onError(IllegalStateException(it.throwable.message)) },
        )
    }

    private val delegate = object : AppKit.ModalDelegate {
        override fun onSessionApproved(approvedSession: Modal.Model.ApprovedSession) {
            val address = AppKit.getAccount()?.address?.let { Address.parseOrNull(it) }
            if (address == null) {
                finishConnect(Result.failure(IllegalStateException("Wallet returned no address")))
                return
            }
            val session = WalletSession(
                address = address,
                chainId = config.chainId,
                walletName = null,
                topic = (approvedSession as? Modal.Model.ApprovedSession.WalletConnectSession)?.topic.orEmpty(),
            )
            _state.value = WalletState.Connected(session)
            finishConnect(Result.success(session))
        }

        override fun onSessionRejected(rejectedSession: Modal.Model.RejectedSession) {
            _state.value = WalletState.Failed(WalletError.UserRejected)
            finishConnect(Result.failure(WalletException(WalletError.UserRejected)))
        }

        override fun onSessionRequestResponse(response: Modal.Model.SessionRequestResponse) {
            when (val result = response.result) {
                is Modal.Model.JsonRpcResponse.JsonRpcResult ->
                    finishRequest(Result.success(TxHash(result.result.trim('"'))))
                is Modal.Model.JsonRpcResponse.JsonRpcError ->
                    finishRequest(Result.failure(IllegalStateException(result.message)))
            }
        }

        override fun onSessionDelete(deletedSession: Modal.Model.DeletedSession) {
            _state.value = WalletState.Disconnected
        }

        override fun onProposalExpired(proposal: Modal.Model.ExpiredProposal) {
            finishConnect(Result.failure(IllegalStateException("The connection request expired")))
        }

        override fun onRequestExpired(request: Modal.Model.ExpiredRequest) {
            finishRequest(Result.failure(IllegalStateException("The signature request expired")))
        }

        override fun onSessionUpdate(updatedSession: Modal.Model.UpdatedSession) = Unit
        override fun onSessionEvent(sessionEvent: Modal.Model.SessionEvent) = Unit
        override fun onSessionEvent(sessionEvent: Modal.Model.Event) = Unit
        override fun onSessionExtend(session: Modal.Model.Session) = Unit
        override fun onSessionAuthenticateResponse(response: Modal.Model.SessionAuthenticateResponse) = Unit
        override fun onSIWEAuthenticationResponse(response: Modal.Model.SIWEAuthenticateResponse) = Unit
        override fun onConnectionStateChange(state: Modal.Model.ConnectionState) = Unit
        override fun onError(error: Modal.Model.Error) {
            Logger.w(error.throwable) { "AppKit error" }
        }
    }

    override suspend fun connect(): Result<WalletSession> = suspendCancellableCoroutine { cont ->
        _state.value = WalletState.Connecting(null)
        pendingConnect = { if (cont.isActive) cont.resume(it) }

        AppKit.connect(
            connect = Modal.Params.Connect(
                namespaces = mapOf(
                    "eip155" to Modal.Model.Namespace.Proposal(
                        chains = listOf("eip155:${config.chainId}"),
                        methods = listOf("eth_sendTransaction", "personal_sign", "wallet_switchEthereumChain"),
                        events = listOf("chainChanged", "accountsChanged"),
                    ),
                ),
                optionalNamespaces = emptyMap(),
                properties = null,
                pairing = CoreClient.Pairing.create() ?: error("Could not create a pairing"),
            ),
            onSuccess = { Logger.i { "Pairing opened" } },
            onError = { finishConnect(Result.failure(IllegalStateException(it.throwable.message))) },
        )
        cont.invokeOnCancellation { pendingConnect = null }
    }

    override suspend fun sendTransaction(request: TxRequest): Result<TxHash> =
        suspendCancellableCoroutine { cont ->
            pendingRequest = { if (cont.isActive) cont.resume(it) }

            AppKit.request(
                request = Request(
                    method = "eth_sendTransaction",
                    // Values are hex-quantity encoded, as eth_sendTransaction expects.
                    params = """[{"from":"${request.from.value}","to":"${request.to.value}",""" +
                        """"data":"${request.data}","value":"${request.value}"}]""",
                ),
                onSuccess = { _: com.reown.appkit.client.models.request.SentRequestResult ->
                    Logger.i { "Signature request sent" }
                },
                onError = { error: Throwable -> finishRequest(Result.failure(error)) },
            )
            cont.invokeOnCancellation { pendingRequest = null }
        }

    /** AppKit exposes chain selection only through its own modal, so this is not ours to drive. */
    override suspend fun switchChain(chainId: Long): Result<Unit> =
        Result.failure(WalletException(WalletError.WrongChain(chainId, config.chainId)))

    override suspend fun disconnect() {
        AppKit.disconnect(
            onSuccess = { _state.value = WalletState.Disconnected },
            onError = { Logger.w(it) { "Disconnect failed" } },
        )
        _state.value = WalletState.Disconnected
    }

    private fun finishConnect(result: Result<WalletSession>) {
        pendingConnect?.invoke(result)
        pendingConnect = null
    }

    private fun finishRequest(result: Result<TxHash>) {
        pendingRequest?.invoke(result)
        pendingRequest = null
    }
}
