package credit.trace.chain

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JsonRpcTest {

    private val usdc = Address("0x036cbd53842c5426634e7929541ec2318f3dcf7e")
    private val owner = Address("0x3f2a000000000000000000000000000000004e5f")
    private val pool = Address("0x1111111111111111111111111111111111111111")

    private fun clientReturning(body: String): JsonRpcClient {
        val engine = MockEngine {
            respond(
                content = body,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val http = HttpClient(engine) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        return JsonRpcClient(http, "https://rpc.invalid")
    }

    @Test
    fun `allowance decodes a uint256 result`() = runTest {
        val encoded = "0x" + "0".repeat(56) + "3b9aca00" // 1_000_000_000 = 1000 USDC
        val rpc = clientReturning("""{"jsonrpc":"2.0","id":1,"result":"$encoded"}""")
        assertEquals(Usdc.ofUnits("1000").raw, rpc.allowance(usdc, owner, pool).raw)
    }

    /**
     * Regression: a pending transaction returns JSON `null`, which is a normal answer meaning
     * "not mined yet" — not an error. Routing it through the throwing path made receipt polling
     * blow up on every call before the transaction landed.
     */
    @Test
    fun `pending receipt returns null rather than throwing`() = runTest {
        val rpc = clientReturning("""{"jsonrpc":"2.0","id":1,"result":null}""")
        assertNull(rpc.transactionReceipt(TxHash("0x8d4100000000000000000000000000000000000000000000000000000000b2e7")))
    }

    @Test
    fun `mined receipt reports success`() = runTest {
        val rpc = clientReturning(
            """{"jsonrpc":"2.0","id":1,"result":{"transactionHash":"0xabc","blockNumber":"0x1234","status":"0x1"}}""",
        )
        val receipt = rpc.transactionReceipt(TxHash("0xabc"))
        assertTrue(receipt != null && receipt.succeeded)
    }

    @Test
    fun `reverted receipt reports failure`() = runTest {
        val rpc = clientReturning(
            """{"jsonrpc":"2.0","id":1,"result":{"transactionHash":"0xabc","blockNumber":"0x1234","status":"0x0"}}""",
        )
        assertEquals(false, rpc.transactionReceipt(TxHash("0xabc"))?.succeeded)
    }

    @Test
    fun `rpc errors surface as RpcException`() = runTest {
        val rpc = clientReturning(
            """{"jsonrpc":"2.0","id":1,"error":{"code":-32000,"message":"execution reverted"}}""",
        )
        val thrown = assertFailsWith<RpcException> { rpc.chainId() }
        assertEquals(-32000, thrown.code)
    }

    @Test
    fun `chainId parses hex`() = runTest {
        val rpc = clientReturning("""{"jsonrpc":"2.0","id":1,"result":"0x14a34"}""")
        assertEquals(ChainEnv.BASE_SEPOLIA.chainId, rpc.chainId())
    }
}
