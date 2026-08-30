package credit.trace.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * Every TraceCredit REST response is wrapped by the Nest response interceptor as
 * `{ success, data }`. This is the Kotlin equivalent of the axios interceptor in
 * `web/lib/api/client.ts`.
 */
@Serializable
data class ApiEnvelope(
    val success: Boolean = true,
    val data: JsonElement? = null,
    val message: String? = null,
)

class ApiException(val status: Int, override val message: String) : Exception(message)

/**
 * Environment configuration.
 *
 * `baseUrl` points at the Nest API's `/api/v1` prefix; `rpcUrl` is only used by
 * [credit.trace.chain.JsonRpcClient] for the pre-approve allowance check.
 */
data class ApiConfig(
    val baseUrl: String,
    val wsUrl: String,
    val rpcUrl: String,
    val enableLogging: Boolean = false,
) {
    companion object {
        /** Android emulator reaches the host machine at 10.0.2.2; iOS simulator uses localhost. */
        fun localDev(host: String) = ApiConfig(
            baseUrl = "http://$host:3001/api/v1",
            wsUrl = "ws://$host:3001/ws",
            rpcUrl = "https://sepolia.base.org",
            enableLogging = true,
        )
    }
}

val TcJson = Json {
    ignoreUnknownKeys = true      // API additions must never crash a shipped build
    isLenient = true
    explicitNulls = false
    coerceInputValues = true
}

expect fun httpClientEngine(): io.ktor.client.engine.HttpClientEngineFactory<*>

fun createHttpClient(config: ApiConfig): HttpClient =
    HttpClient(httpClientEngine()) {
        expectSuccess = false

        install(ContentNegotiation) { json(TcJson) }
        install(WebSockets)
        install(HttpTimeout) {
            requestTimeoutMillis = 20_000
            connectTimeoutMillis = 10_000
            socketTimeoutMillis = 20_000
        }
        if (config.enableLogging) {
            install(Logging) { level = LogLevel.INFO }
        }
        defaultRequest {
            contentType(ContentType.Application.Json)
        }
    }

/**
 * Thin wrapper that unwraps the envelope and turns non-2xx into [ApiException].
 * One instance per app; services take it as a constructor dependency.
 */
class ApiClient(
    private val http: HttpClient,
    private val config: ApiConfig,
) {
    suspend fun <T> get(
        path: String,
        serializer: KSerializer<T>,
        query: Map<String, Any?> = emptyMap(),
    ): T {
        val response = http.get("${config.baseUrl}$path") {
            query.forEach { (k, v) -> if (v != null) parameter(k, v) }
        }

        val envelope: ApiEnvelope = runCatching { response.body<ApiEnvelope>() }.getOrElse {
            throw ApiException(response.status.value, "Malformed response from $path")
        }

        if (response.status.value !in 200..299 || !envelope.success) {
            throw ApiException(response.status.value, envelope.message ?: "Request failed: $path")
        }

        val payload = envelope.data
            ?: throw ApiException(response.status.value, "Empty payload from $path")

        return TcJson.decodeFromJsonElement(serializer, payload)
    }
}
