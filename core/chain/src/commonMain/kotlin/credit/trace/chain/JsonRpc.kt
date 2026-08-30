package credit.trace.chain

import com.ionspin.kotlin.bignum.integer.BigInteger
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/**
 * The whole "provider" layer.
 *
 * Everything the screens display comes from the TraceCredit REST API, which already reads chain
 * state server-side. Direct RPC is needed for exactly one thing in the happy path — checking
 * `allowance()` before deciding whether an approve transaction is required — plus receipt
 * polling as a fallback if the wallet does not report confirmation.
 *
 * That is why there is no provider abstraction, no contract wrapper, and no event log decoding
 * here. Adding them would be building an ethers.js this app never calls.
 */
class JsonRpcClient(
    private val http: HttpClient,
    private val rpcUrl: String,
) {
    // Ktor matches each response to its own call, so the id is informational only.
    private var nextId = 1

    /** Returns the raw result, which is legitimately absent for some methods. */
    private suspend fun callOrNull(method: String, params: List<JsonElement>): JsonElement? {
        val response: RpcResponse = http.post(rpcUrl) {
            contentType(ContentType.Application.Json)
            setBody(RpcRequest(id = nextId++, method = method, params = params))
        }.body()

        response.error?.let { throw RpcException(it.code, it.message) }
        return response.result?.takeUnless { it is JsonNull }
    }

    /** For methods where a missing result is genuinely an error. */
    private suspend fun call(method: String, params: List<JsonElement>): JsonElement =
        callOrNull(method, params) ?: throw RpcException(-1, "Empty result for $method")

    /** Read-only contract call against the latest block. */
    suspend fun ethCall(to: Address, data: String): String {
        val result = call(
            "eth_call",
            listOf(
                buildCallObject(to, data),
                JsonPrimitive("latest"),
            ),
        )
        return (result as JsonPrimitive).content
    }

    suspend fun allowance(token: Address, owner: Address, spender: Address): Usdc =
        Usdc(AbiDecoder.uint256(ethCall(token, Calls.allowance(owner, spender))))

    suspend fun balanceOf(token: Address, owner: Address): Usdc =
        Usdc(AbiDecoder.uint256(ethCall(token, Calls.balanceOf(owner))))

    suspend fun chainId(): Long {
        val hex = (call("eth_chainId", emptyList()) as JsonPrimitive).content
        return BigInteger.parseString(hex.removePrefix("0x"), 16).longValue()
    }

    /**
     * Null until the transaction is mined.
     *
     * A pending transaction legitimately returns JSON `null` here, so this uses [callOrNull] —
     * routing it through [call] would raise "Empty result" for the entirely normal case of asking
     * about a transaction that has not been mined yet.
     */
    suspend fun transactionReceipt(hash: TxHash): TxReceipt? {
        val result = callOrNull("eth_getTransactionReceipt", listOf(JsonPrimitive(hash.value)))
            ?: return null
        return runCatching { json.decodeFromJsonElement(TxReceipt.serializer(), result) }.getOrNull()
    }

    private fun buildCallObject(to: Address, data: String): JsonElement =
        json.encodeToJsonElement(CallObject.serializer(), CallObject(to = to.value, data = data))

    private companion object {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    }
}

class RpcException(val code: Int, override val message: String) : Exception("RPC $code: $message")

@Serializable
private data class RpcRequest(
    val jsonrpc: String = "2.0",
    val id: Int,
    val method: String,
    val params: List<JsonElement>,
)

@Serializable
private data class RpcResponse(
    val result: JsonElement? = null,
    val error: RpcError? = null,
)

@Serializable
private data class RpcError(val code: Int, val message: String)

@Serializable
private data class CallObject(val to: String, val data: String)

@Serializable
data class TxReceipt(
    @SerialName("transactionHash") val transactionHash: String,
    @SerialName("blockNumber") val blockNumber: String? = null,
    /** "0x1" success, "0x0" reverted. */
    val status: String? = null,
) {
    val succeeded: Boolean get() = status == "0x1"
}
