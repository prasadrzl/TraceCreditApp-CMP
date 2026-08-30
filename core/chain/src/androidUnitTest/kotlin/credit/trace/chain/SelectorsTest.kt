package credit.trace.chain

import org.bouncycastle.crypto.digests.KeccakDigest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The only place keccak-256 is ever computed in this project.
 *
 * Shipped code treats selectors as constants, which is why the app needs no hashing library on
 * either platform. This JVM-only test re-derives each one from its signature so the table can
 * never silently drift from the contracts.
 *
 * Note: this is Keccak-256 (the pre-standard variant Ethereum uses), NOT SHA3-256. The JDK ships
 * SHA3-256 and it produces different output — hence BouncyCastle.
 */
class SelectorsTest {

    @Test
    fun `every selector matches keccak256 of its signature`() {
        Selectors.TABLE.forEach { (signature, expected) ->
            assertEquals(expected, selectorOf(signature), "Selector drift for $signature")
        }
    }

    @Test
    fun `table covers the entire write surface`() {
        // Six callable functions plus balanceOf. If this count changes, the ABI encoder's
        // "static types only" assumption needs re-checking before adding the new call.
        assertEquals(7, Selectors.TABLE.size)
    }

    private fun selectorOf(signature: String): String {
        val digest = KeccakDigest(256)
        val input = signature.toByteArray(Charsets.US_ASCII)
        digest.update(input, 0, input.size)
        val out = ByteArray(32)
        digest.doFinal(out, 0)
        return "0x" + out.take(4).joinToString("") { "%02x".format(it) }
    }
}
