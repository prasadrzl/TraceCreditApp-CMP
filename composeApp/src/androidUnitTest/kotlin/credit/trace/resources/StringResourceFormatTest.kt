package credit.trace.resources

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Guards the string table against malformed format specifiers.
 *
 * A bare `%` beside a placeholder — `"%1$s% of pool"` — is an incomplete conversion, and it throws
 * at composition time rather than at build time, so the screen renders blank. That shipped once;
 * this test is why it cannot ship twice.
 */
class StringResourceFormatTest {

    private val strings: Map<String, String> by lazy {
        val xml = File("src/commonMain/composeResources/values/strings.xml").readText()
        Regex("""<string name="([^"]+)">(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml)
            .associate { it.groupValues[1] to it.groupValues[2].unescapeXml() }
    }

    @Test
    fun the_table_is_not_empty() {
        assertTrue(strings.size > 100, "expected the full table, found ${strings.size}")
    }

    @Test
    fun every_argument_taking_string_uses_only_valid_specifiers() {
        val spec = Regex("""%(?:%|(?:\d+\$)?[sdfx])""")
        val broken = strings.filter { (_, value) ->
            val positions = value.indices.filter { value[it] == '%' }
            if (positions.isEmpty()) return@filter false
            val parsed = spec.findAll(value).map { it.range.first }.toSet()
            // Only strings that actually take arguments must be fully well-formed: a lone "%" in a
            // literal such as "10% of TVL" is never formatted, so it cannot throw.
            val takesArguments = spec.findAll(value).any { it.value != "%%" }
            takesArguments && positions.any { it !in parsed }
        }
        assertTrue(broken.isEmpty(), "malformed format strings: ${broken.keys}")
    }

    @Test
    fun placeholder_indices_start_at_one_and_run_without_gaps() {
        val indexed = Regex("""%(\d+)\$""")
        val broken = strings.filter { (_, value) ->
            val used = indexed.findAll(value).map { it.groupValues[1].toInt() }.toSortedSet()
            used.isNotEmpty() && used.toList() != (1..used.size).toList()
        }
        assertTrue(broken.isEmpty(), "non-contiguous placeholders: ${broken.keys}")
    }

    @Test
    fun every_declared_string_is_referenced_and_every_reference_is_declared() {
        val pattern = Regex("Res\\.string\\.(\\w+)")
        val referenced = File("src").walkTopDown()
            .filter { it.extension == "kt" && !it.path.contains("/build/") }
            .flatMap { pattern.findAll(it.readText()) }
            .map { it.groupValues[1] }
            .toSet()

        assertTrue(
            (strings.keys - referenced).isEmpty(),
            "declared but never shown: " + (strings.keys - referenced),
        )
        assertTrue(
            (referenced - strings.keys).isEmpty(),
            "referenced but never declared: " + (referenced - strings.keys),
        )
    }

    private fun String.unescapeXml() = replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&")
}
