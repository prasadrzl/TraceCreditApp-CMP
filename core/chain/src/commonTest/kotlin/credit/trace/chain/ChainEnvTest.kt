package credit.trace.chain

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The RPC endpoint and the chain id have to describe the same network.
 *
 * They lived in separate files once, and drifted: the app ran on Optimism Sepolia while the
 * allowance check queried Base Sepolia. Holding them on one enum makes that impossible; this
 * says so out loud.
 */
class ChainEnvTest {

    @Test
    fun every_chain_points_its_rpc_and_explorer_at_its_own_network() {
        val expected = mapOf(
            ChainEnv.OPTIMISM_SEPOLIA to "optimism",
            ChainEnv.BASE_SEPOLIA to "base",
            ChainEnv.BASE to "base",
        )
        expected.forEach { (env, network) ->
            assertTrue(network in env.rpcUrl, "${env.name} rpc ${env.rpcUrl} is not a $network endpoint")
            assertTrue(network in env.explorer, "${env.name} explorer ${env.explorer} is not a $network explorer")
        }
    }

    @Test
    fun testnets_and_mainnet_do_not_share_an_endpoint() {
        val urls = ChainEnv.entries.map { it.rpcUrl }
        assertTrue(urls.size == urls.toSet().size, "two chains share an RPC endpoint: $urls")
        assertTrue(ChainEnv.entries.map { it.chainId }.toSet().size == ChainEnv.entries.size)
    }
}
