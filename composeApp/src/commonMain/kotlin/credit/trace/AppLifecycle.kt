package credit.trace

import credit.trace.data.ProtocolSocket
import credit.trace.domain.repository.SessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Starts the protocol socket and keeps its per-wallet subscription in step with the session.
 *
 * Called once from each platform entry point after Koin starts. The socket reconnects on its own
 * with backoff, and every screen still polls, so a dropped socket degrades rather than breaks.
 */
class AppLifecycle(
    private val socket: ProtocolSocket,
    private val session: SessionRepository,
    private val scope: CoroutineScope,
) {
    fun start() {
        socket.connect()
        scope.launch {
            session.currentWallet().distinctUntilChanged().collect { wallet ->
                if (wallet != null) socket.subscribeWallet(wallet.value) else socket.unsubscribeWallet()
            }
        }
    }
}
