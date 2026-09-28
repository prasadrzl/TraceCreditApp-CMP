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

    @Test
    fun the_deployed_chain_carries_a_full_set_of_addresses() {
        val deployed = ContractAddresses.of(ChainEnv.OPTIMISM_SEPOLIA)
        val every = listOf(
            deployed.lendingPool, deployed.usdc, deployed.reputationSbt, deployed.scoreEngine,
            deployed.creditLineManager, deployed.rateLimiter, deployed.liquidationManager,
            deployed.feeCollector, deployed.reserveModule,
        )
        assertTrue(every.none { it == Address.ZERO }, "a live chain must not carry a zero address")
        assertTrue(every.size == every.toSet().size, "two contracts share an address")
    }

    @Test
    fun a_chain_with_no_deployment_zeroes_every_address_rather_than_borrowing_anothers() {
        val undeployed = ContractAddresses.of(ChainEnv.BASE)
        assertTrue(undeployed.lendingPool == Address.ZERO)
        assertTrue(undeployed.usdc == Address.ZERO)
    }
}
