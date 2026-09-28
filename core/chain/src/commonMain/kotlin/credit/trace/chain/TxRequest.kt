package credit.trace.chain

/**
 * An unsigned transaction handed to the user's wallet.
 *
 * The app builds it and never signs it — signing happens inside MetaMask / Rainbow / Coinbase
 * over WalletConnect. No private key, seed phrase, or signature ever enters this process.
 */
data class TxRequest(
    val from: Address,
    val to: Address,
    /** Hex-encoded calldata from [Calls]. */
    val data: String,
    /** Always "0x0" — TraceCredit moves USDC, never native ETH. */
    val value: String = "0x0",
    val chainId: Long,
)

/** Deployed contract addresses. Obtained through [ContractAddresses.of], never assembled by hand. */
data class ContractAddresses(
    val lendingPool: Address,
    val usdc: Address,
    val reputationSbt: Address,
    val scoreEngine: Address,
    val creditLineManager: Address,
    val rateLimiter: Address,
    val liquidationManager: Address,
    val feeCollector: Address,
    val reserveModule: Address,
) {
    companion object {
        /**
         * The deployment for a chain.
         *
         * Keyed by [ChainEnv] rather than handed in by the DI graph: an address set and a chain id
         * that disagree would send a transaction to a contract that does not exist at that address,
         * and nothing downstream could detect it. Selecting the chain selects the deployment.
         */
        fun of(env: ChainEnv): ContractAddresses = when (env) {
            ChainEnv.OPTIMISM_SEPOLIA -> OptimismSepolia
            // No deployment yet. The zero address makes an accidental write fail visibly rather
            // than send funds somewhere unintended.
            ChainEnv.BASE_SEPOLIA, ChainEnv.BASE -> Undeployed
        }

        /** Matches the API's `.env.development`. */
        private val OptimismSepolia = ContractAddresses(
            lendingPool = Address("0xccd89dcb2f15c669cc9cd582d010e6b092b4469e"),
            usdc = Address("0x378ac5c6c694fff2cb7a7d8b566391eb8cddcfce"),
            reputationSbt = Address("0x653e3d2f8d2eb9c3ecc20cdf0bd483027d32bf12"),
            scoreEngine = Address("0x53f93de20461ab4ad93f6974902d62a0d4cb50ed"),
            creditLineManager = Address("0x9d375cac2a383cd7237b9a373a243a9885ed06ac"),
            rateLimiter = Address("0x8a5d065c4b36dd8f847694e90055602e0719b712"),
            liquidationManager = Address("0xa5e35e136b659da390654a9df4272eb424cfac75"),
            feeCollector = Address("0x05c89efd3d3d8ec90bf5b03fc2a2b15f6c988377"),
            reserveModule = Address("0x4f6263ab0992a6e33fec99bf2768aca453d31f8f"),
        )

        private val Undeployed = ContractAddresses(
            lendingPool = Address.ZERO, usdc = Address.ZERO, reputationSbt = Address.ZERO,
            scoreEngine = Address.ZERO, creditLineManager = Address.ZERO, rateLimiter = Address.ZERO,
            liquidationManager = Address.ZERO, feeCollector = Address.ZERO, reserveModule = Address.ZERO,
        )
    }
}

/**
 * A chain, with everything that must agree about it in one place.
 *
 * [rpcUrl] lives here rather than in `ApiConfig` because it is not configuration — it is part of
 * what *being* this chain means. Held apart, the two drifted: the app ran on Optimism Sepolia
 * while the allowance check read Base Sepolia, so it queried balances on a network the contracts
 * were never deployed to.
 */
enum class ChainEnv(val chainId: Long, val label: String, val explorer: String, val rpcUrl: String) {
    OPTIMISM_SEPOLIA(
        chainId = 11_155_420L,
        label = "Optimism Sepolia",
        explorer = "https://sepolia-optimism.etherscan.io",
        rpcUrl = "https://sepolia.optimism.io",
    ),
    BASE_SEPOLIA(
        chainId = 84_532L,
        label = "Base Sepolia",
        explorer = "https://sepolia.basescan.org",
        rpcUrl = "https://sepolia.base.org",
    ),
    BASE(
        chainId = 8_453L,
        label = "Base",
        explorer = "https://basescan.org",
        rpcUrl = "https://mainnet.base.org",
    ),
    ;

    fun txUrl(hash: TxHash): String = "$explorer/tx/${hash.value}"
    fun addressUrl(address: Address): String = "$explorer/address/${address.value}"
}

/**
 * Builds the transactions behind the four money buttons in the design set.
 *
 * `repay` and `deposit` move USDC into the pool, so each may need an ERC-20 approve first —
 * [approvalFor] returns one only when the existing allowance is short, matching the web app's
 * behaviour of skipping the approve step when it can.
 */
class TxBuilder(private val addresses: ContractAddresses, private val env: ChainEnv) {
    fun borrow(from: Address, amount: Usdc) = TxRequest(
        from = from,
        to = addresses.lendingPool,
        data = Calls.borrow(amount),
        chainId = env.chainId,
    )

    fun repay(from: Address, loanId: com.ionspin.kotlin.bignum.integer.BigInteger, amount: Usdc) = TxRequest(
        from = from,
        to = addresses.lendingPool,
        data = Calls.repay(loanId, amount),
        chainId = env.chainId,
    )

    fun deposit(from: Address, assets: Usdc) = TxRequest(
        from = from,
        to = addresses.lendingPool,
        data = Calls.deposit(assets, from),
        chainId = env.chainId,
    )

    fun redeem(from: Address, shares: com.ionspin.kotlin.bignum.integer.BigInteger) = TxRequest(
        from = from,
        to = addresses.lendingPool,
        data = Calls.redeem(shares, from, from),
        chainId = env.chainId,
    )

    /** Null when the current allowance already covers [amount]. */
    fun approvalFor(from: Address, amount: Usdc, currentAllowance: Usdc): TxRequest? = if (currentAllowance >= amount) {
        null
    } else {
        TxRequest(
            from = from,
            to = addresses.usdc,
            data = Calls.approve(addresses.lendingPool, amount),
            chainId = env.chainId,
        )
    }
}
