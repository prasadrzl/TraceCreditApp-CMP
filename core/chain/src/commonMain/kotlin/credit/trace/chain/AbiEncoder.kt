package credit.trace.chain

import com.ionspin.kotlin.bignum.integer.BigInteger

/**
 * Minimal ABI encoder for TraceCredit's write surface.
 *
 */
object AbiEncoder {

    /** 32-byte word, big-endian, zero-padded on the left. */
    fun uint256(value: BigInteger): String {
        require(!value.isNegative) { "uint256 cannot be negative: $value" }
        val hex = value.toString(16)
        require(hex.length <= 64) { "Value exceeds uint256: $value" }
        return hex.padStart(64, '0')
    }

    fun uint256(value: Usdc): String = uint256(value.raw)

    fun uint256(value: Long): String = uint256(BigInteger.fromLong(value))

    /** Addresses are right-aligned in their 32-byte word. */
    fun address(value: Address): String = value.body.lowercase().padStart(64, '0')

    fun bool(value: Boolean): String = uint256(if (value) BigInteger.ONE else BigInteger.ZERO)

    /** Assemble `0x` + selector + words. */
    fun encodeCall(selector: String, vararg words: String): String {
        require(selector.length == 10 && selector.startsWith("0x")) {
            "Selector must be 0x + 8 hex chars, got '$selector'"
        }
        words.forEach { require(it.length == 64) { "Encoded word must be 32 bytes, got ${it.length / 2}" } }
        return selector + words.joinToString("")
    }
}

/**
 * Function selectors — the first four bytes of keccak256(signature).
 *
 * These are compile-time constants, so the shipped app needs no keccak implementation at all.
 * `SelectorsTest` re-derives every entry from its signature and fails if the table drifts;
 * that test is the only place keccak is ever computed.
 */
object Selectors {
    const val BORROW    = "0xc5ebeaec" // borrow(uint256)
    const val REPAY     = "0xd8aed145" // repay(uint256,uint256)
    const val DEPOSIT   = "0x6e553f65" // deposit(uint256,address)
    const val REDEEM    = "0xba087652" // redeem(uint256,address,address)
    const val APPROVE   = "0x095ea7b3" // approve(address,uint256)
    const val ALLOWANCE = "0xdd62ed3e" // allowance(address,address)
    const val BALANCE_OF = "0x70a08231" // balanceOf(address)

    /** signature -> selector, used by the drift test. */
    val TABLE: Map<String, String> = mapOf(
        "borrow(uint256)"                 to BORROW,
        "repay(uint256,uint256)"          to REPAY,
        "deposit(uint256,address)"        to DEPOSIT,
        "redeem(uint256,address,address)" to REDEEM,
        "approve(address,uint256)"        to APPROVE,
        "allowance(address,address)"      to ALLOWANCE,
        "balanceOf(address)"              to BALANCE_OF,
    )
}

/** Typed builders for every call the app can make. One per write path, plus two reads. */
object Calls {

    fun borrow(amount: Usdc): String =
        AbiEncoder.encodeCall(Selectors.BORROW, AbiEncoder.uint256(amount))

    fun repay(loanId: BigInteger, amount: Usdc): String =
        AbiEncoder.encodeCall(
            Selectors.REPAY,
            AbiEncoder.uint256(loanId),
            AbiEncoder.uint256(amount),
        )

    fun deposit(assets: Usdc, receiver: Address): String =
        AbiEncoder.encodeCall(
            Selectors.DEPOSIT,
            AbiEncoder.uint256(assets),
            AbiEncoder.address(receiver),
        )

    fun redeem(shares: BigInteger, receiver: Address, owner: Address): String =
        AbiEncoder.encodeCall(
            Selectors.REDEEM,
            AbiEncoder.uint256(shares),
            AbiEncoder.address(receiver),
            AbiEncoder.address(owner),
        )

    fun approve(spender: Address, amount: Usdc): String =
        AbiEncoder.encodeCall(
            Selectors.APPROVE,
            AbiEncoder.address(spender),
            AbiEncoder.uint256(amount),
        )

    fun allowance(owner: Address, spender: Address): String =
        AbiEncoder.encodeCall(
            Selectors.ALLOWANCE,
            AbiEncoder.address(owner),
            AbiEncoder.address(spender),
        )

    fun balanceOf(owner: Address): String =
        AbiEncoder.encodeCall(Selectors.BALANCE_OF, AbiEncoder.address(owner))
}

/** Decode a single 32-byte return word — enough for allowance() and balanceOf(). */
object AbiDecoder {
    fun uint256(hexResult: String): BigInteger {
        val body = hexResult.removePrefix("0x")
        require(body.isNotEmpty()) { "Empty eth_call result" }
        return BigInteger.parseString(body.takeLast(64).trimStart('0').ifEmpty { "0" }, 16)
    }
}
