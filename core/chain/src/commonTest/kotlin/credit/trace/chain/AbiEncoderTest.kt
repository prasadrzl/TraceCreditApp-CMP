package credit.trace.chain

import com.ionspin.kotlin.bignum.integer.BigInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AbiEncoderTest {

    private val wallet = Address("0x3f2a000000000000000000000000000000004e5f")
    private val pool = Address("0x1111111111111111111111111111111111111111")
    private val usdc = Address("0x2222222222222222222222222222222222222222")

    @Test
    fun `uint256 pads to 32 bytes`() {
        val encoded = AbiEncoder.uint256(BigInteger.fromLong(10_000_000_000L))
        assertEquals(64, encoded.length)
        assertEquals("0".repeat(55) + "2540be400", encoded)
    }

    @Test
    fun `address is right aligned in its word`() {
        assertEquals(
            "0".repeat(24) + "3f2a000000000000000000000000000000004e5f",
            AbiEncoder.address(wallet),
        )
    }

    @Test
    fun `negative values are rejected`() {
        assertFailsWith<IllegalArgumentException> {
            AbiEncoder.uint256(BigInteger.fromLong(-1L))
        }
    }

    @Test
    fun `borrow of 500 USDC encodes to selector plus one word`() {
        val data = Calls.borrow(Usdc.ofUnits("500"))
        // 500 USDC at 6 decimals = 500_000_000 = 0x1DCD6500
        assertEquals("0xc5ebeaec" + "0".repeat(56) + "1dcd6500", data)
        assertEquals(2 + 8 + 64, data.length)
    }

    @Test
    fun `deposit encodes amount then receiver`() {
        val data = Calls.deposit(Usdc.ofUnits("1000"), wallet)
        assertTrue(data.startsWith(Selectors.DEPOSIT))
        assertEquals(2 + 8 + 128, data.length)
        assertEquals(AbiEncoder.address(wallet), data.takeLast(64))
    }

    @Test
    fun `redeem encodes three words`() {
        val data = Calls.redeem(BigInteger.fromLong(10_000_000_000L), wallet, wallet)
        assertEquals(2 + 8 + 192, data.length)
    }

    // ── Usdc ──────────────────────────────────────────────────────────────────

    @Test
    fun `ofUnits handles the canonical repay amount`() {
        assertEquals(BigInteger.fromLong(2_423_040_000L), Usdc.ofUnits("2423.04").raw)
    }

    @Test
    fun `ofUnits pads short fractions`() {
        assertEquals(BigInteger.fromLong(500_000L), Usdc.ofUnits("0.5").raw)
        assertEquals(BigInteger.fromLong(1L), Usdc.ofUnits("0.000001").raw)
    }

    @Test
    fun `ofUnits rejects more than six decimals`() {
        assertFailsWith<IllegalArgumentException> { Usdc.ofUnits("1.0000001") }
    }

    @Test
    fun `ofUnits strips thousands separators`() {
        assertEquals(Usdc.ofUnits("10417").raw, Usdc.ofUnits("10,417.00").raw)
    }

    // ── Address ───────────────────────────────────────────────────────────────

    @Test
    fun `short renders the design set format`() {
        assertEquals("0x3f2a…4e5f", wallet.short())
    }

    @Test
    fun `malformed addresses are rejected`() {
        assertFailsWith<IllegalArgumentException> { Address("0xabc") }
        assertNull(Address.parseOrNull("nope"))
    }

    // ── Approval skipping ─────────────────────────────────────────────────────

    @Test
    fun `approval is skipped when allowance already covers the amount`() {
        val builder = TxBuilder(addresses(), ChainEnv.BASE_SEPOLIA)
        val needed = Usdc.ofUnits("1000")
        assertNull(builder.approvalFor(wallet, needed, currentAllowance = Usdc.ofUnits("1000")))
        assertNull(builder.approvalFor(wallet, needed, currentAllowance = Usdc.ofUnits("5000")))
    }

    @Test
    fun `approval is required when allowance is short`() {
        val builder = TxBuilder(addresses(), ChainEnv.BASE_SEPOLIA)
        val tx = builder.approvalFor(wallet, Usdc.ofUnits("1000"), Usdc.ofUnits("999.999999"))
        assertTrue(tx != null && tx.to == usdc && tx.data.startsWith(Selectors.APPROVE))
    }

    @Test
    fun `transactions never carry native value`() {
        val builder = TxBuilder(addresses(), ChainEnv.BASE_SEPOLIA)
        assertEquals("0x0", builder.borrow(wallet, Usdc.ofUnits("500")).value)
        assertEquals("0x0", builder.deposit(wallet, Usdc.ofUnits("500")).value)
    }

    @Test
    fun `decoder reads a single return word`() {
        val encoded = "0x" + "0".repeat(56) + "1dcd6500"
        assertEquals(BigInteger.fromLong(500_000_000L), AbiDecoder.uint256(encoded))
        assertEquals(BigInteger.ZERO, AbiDecoder.uint256("0x" + "0".repeat(64)))
    }

    private fun addresses() = ContractAddresses(
        lendingPool = pool,
        usdc = usdc,
        reputationSbt = pool,
        scoreEngine = pool,
        creditLineManager = pool,
        rateLimiter = pool,
        liquidationManager = pool,
        feeCollector = pool,
        reserveModule = pool,
    )
}
