package credit.trace.chain

import com.ionspin.kotlin.bignum.integer.BigInteger
import com.ionspin.kotlin.bignum.integer.toBigInteger
import kotlin.jvm.JvmInline

/**
 * A 20-byte EVM address, stored lower-case with the 0x prefix.
 *
 * Deliberately NOT EIP-55 checksummed: checksumming needs keccak-256, and this app has no
 * address-input flow anywhere in its 45 screens — addresses only ever arrive from the API or
 * the connected wallet, and are only ever displayed shortened. Adding a keccak implementation
 * to satisfy a case that does not exist would be the wrong trade.
 */
@JvmInline
value class Address(val value: String) {
    init {
        require(value.length == 42 && value.startsWith("0x")) {
            "Not a 20-byte hex address: $value"
        }
    }

    /** The 40 hex characters without the 0x prefix. */
    val body: String get() = value.substring(2)

    /** Display form used throughout the design set: 0x3f2a…4e5f */
    fun short(lead: Int = 4, tail: Int = 4): String =
        "0x${body.take(lead)}…${body.takeLast(tail)}"

    companion object {
        val ZERO = Address("0x" + "0".repeat(40))

        fun parse(raw: String): Address = Address(raw.trim().lowercase())
        fun parseOrNull(raw: String): Address? = runCatching { parse(raw) }.getOrNull()
    }
}

/** A 32-byte transaction hash. */
@JvmInline
value class TxHash(val value: String) {
    fun short(): String = "0x${value.removePrefix("0x").take(4)}…${value.takeLast(4)}"
}

/**
 * A raw USDC amount — 6 decimals, exactly as the API and the contracts pass it around.
 *
 * Mirrors the discipline in the web app, which keeps raw 6-decimal strings everywhere and only
 * formats at the display edge. Never convert to Double for arithmetic.
 */
@JvmInline
value class Usdc(val raw: BigInteger) {
    operator fun plus(other: Usdc) = Usdc(raw + other.raw)
    operator fun minus(other: Usdc) = Usdc(raw - other.raw)
    operator fun compareTo(other: Usdc): Int = raw.compareTo(other.raw)

    val isZero: Boolean get() = raw.isZero()

    companion object {
        const val DECIMALS = 6
        val SCALE: BigInteger = 1_000_000.toBigInteger()

        val ZERO = Usdc(BigInteger.ZERO)

        /** Parse an API string such as "2423040000". */
        fun ofRaw(raw: String): Usdc = Usdc(BigInteger.parseString(raw.trim(), 10))

        /** Build from whole units — `Usdc.ofUnits("2423.04")`. */
        fun ofUnits(units: String): Usdc {
            val cleaned = units.trim().replace(",", "")
            val negative = cleaned.startsWith("-")
            val body = cleaned.removePrefix("-")
            val dot = body.indexOf('.')
            val whole = if (dot < 0) body else body.substring(0, dot)
            val frac = if (dot < 0) "" else body.substring(dot + 1)
            require(frac.length <= DECIMALS) { "USDC has $DECIMALS decimals, got '$units'" }
            val digits = (whole.ifEmpty { "0" } + frac.padEnd(DECIMALS, '0'))
            val value = BigInteger.parseString(digits, 10)
            return Usdc(if (negative) -value else value)
        }
    }
}
