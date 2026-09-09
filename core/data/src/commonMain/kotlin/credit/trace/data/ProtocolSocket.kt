package credit.trace.data

import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlin.math.min
import kotlin.math.pow

/**
 * Real-time protocol events.
 *
 * The web app uses socket.io, which has no Kotlin Multiplatform client — Ktor speaks raw
 * WebSocket while Socket.IO adds Engine.IO framing, namespaces and acks on top. Rather than
 * reimplementing that protocol, the Nest API gains a second gateway that re-emits the same six
 * events as plain JSON frames:
 *
 * ```json
 * { "event": "score:updated", "data": { ... } }
 * ```
 *
 * The existing socket.io gateway is untouched, so the web app keeps working unchanged.
 */
class ProtocolSocket(
    private val http: HttpClient,
    private val config: ApiConfig,
    private val scope: CoroutineScope,
) {
    private val _connection = MutableStateFlow<SocketState>(SocketState.Disconnected)
    val connection: StateFlow<SocketState> = _connection.asStateFlow()

    private val _events = MutableSharedFlow<ProtocolEvent>(extraBufferCapacity = 64)
    val events: Flow<ProtocolEvent> = _events.asSharedFlow()

    private var session: io.ktor.websocket.WebSocketSession? = null
    private var subscribedWallet: String? = null

    inline fun <reified T : ProtocolEvent> eventsOf(): Flow<T> = events.filterIsInstance<T>()

    /** Any event that invalidates protocol-wide reads. */
    val poolChanged: Flow<Unit> = events.filter {
        it is ProtocolEvent.LoanCreated || it is ProtocolEvent.LoanRepaid ||
            it is ProtocolEvent.LoanLiquidated || it is ProtocolEvent.LoanDefaulted
    }.map { }

    /** Any event that invalidates a wallet's own reads. */
    val walletChanged: Flow<Unit> = events.map { }

    fun connect() {
        scope.launch {
            var attempt = 0
            while (isActive) {
                try {
                    _connection.value = SocketState.Connecting
                    http.webSocketSession(config.wsUrl).let { ws ->
                        session = ws
                        attempt = 0
                        _connection.value = SocketState.Connected
                        Logger.i { "Protocol socket connected" }

                        subscribedWallet?.let { send(ws, "subscribe:wallet", """{"wallet":"$it"}""") }

                        for (frame in ws.incoming) {
                            if (frame is Frame.Text) dispatch(frame.readText())
                        }
                    }
                } catch (t: Throwable) {
                    Logger.w(t) { "Protocol socket dropped" }
                } finally {
                    session = null
                    _connection.value = SocketState.Disconnected
                }

                // Exponential backoff, capped at 30s — the app stays usable on REST alone.
                attempt += 1
                val backoff = min(30_000.0, 500.0 * 2.0.pow(attempt)).toLong()
                delay(backoff)
            }
        }
    }

    /** Joins the per-wallet room so this device sees its own loan and score events. */
    fun subscribeWallet(wallet: String) {
        subscribedWallet = wallet.lowercase()
        session?.let { scope.launch { send(it, "subscribe:wallet", """{"wallet":"${wallet.lowercase()}"}""") } }
    }

    fun unsubscribeWallet() {
        val wallet = subscribedWallet ?: return
        subscribedWallet = null
        session?.let { scope.launch { send(it, "unsubscribe:wallet", """{"wallet":"$wallet"}""") } }
    }

    suspend fun disconnect() {
        session?.close()
        session = null
        _connection.value = SocketState.Disconnected
    }

    private suspend fun send(ws: io.ktor.websocket.WebSocketSession, event: String, payload: String) {
        ws.send(Frame.Text("""{"event":"$event","data":$payload}"""))
    }

    private suspend fun dispatch(raw: String) {
        val frame = runCatching { TcJson.decodeFromString(SocketFrame.serializer(), raw) }.getOrNull()
            ?: return Logger.w { "Unparseable socket frame" }

        val data = frame.data ?: return
        val event = runCatching {
            when (frame.event) {
                "score:updated" -> ProtocolEvent.ScoreUpdated(decode(ScoreUpdatedPayload.serializer(), data))
                "loan:created" -> ProtocolEvent.LoanCreated(decode(LoanPayload.serializer(), data))
                "loan:repaid" -> ProtocolEvent.LoanRepaid(decode(LoanPayload.serializer(), data))
                "loan:defaulted" -> ProtocolEvent.LoanDefaulted(decode(LoanPayload.serializer(), data))
                "loan:liquidated" -> ProtocolEvent.LoanLiquidated(decode(LoanPayload.serializer(), data))
                "circuit:breaker" -> ProtocolEvent.CircuitBreaker(decode(CircuitBreakerPayload.serializer(), data))
                else -> null
            }
        }.getOrNull() ?: return

        _events.emit(event)
    }

    private fun <T> decode(serializer: kotlinx.serialization.KSerializer<T>, element: JsonElement): T =
        TcJson.decodeFromJsonElement(serializer, element)
}

enum class SocketState { Disconnected, Connecting, Connected }

@Serializable
private data class SocketFrame(val event: String, val data: JsonElement? = null)

sealed interface ProtocolEvent {
    data class ScoreUpdated(val payload: ScoreUpdatedPayload) : ProtocolEvent
    data class LoanCreated(val payload: LoanPayload) : ProtocolEvent
    data class LoanRepaid(val payload: LoanPayload) : ProtocolEvent
    data class LoanDefaulted(val payload: LoanPayload) : ProtocolEvent
    data class LoanLiquidated(val payload: LoanPayload) : ProtocolEvent
    data class CircuitBreaker(val payload: CircuitBreakerPayload) : ProtocolEvent
}

@Serializable
data class ScoreUpdatedPayload(
    val wallet: String,
    val score: Int,
    val previousScore: Int = 0,
    val tier: String = "",
    val timestamp: Long = 0,
)

@Serializable
data class LoanPayload(
    val loanId: String,
    val borrower: String,
    val amount: String = "0",
    val txHash: String? = null,
    val timestamp: Long = 0,
)

@Serializable
data class CircuitBreakerPayload(
    val contract: String,
    val event: String,
    val details: String,
    val timestamp: Long = 0,
)
