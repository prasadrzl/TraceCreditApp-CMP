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

/** Deployed contract addresses, injected per environment. */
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
)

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
