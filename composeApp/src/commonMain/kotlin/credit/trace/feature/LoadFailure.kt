package credit.trace.feature

import credit.trace.data.ApiException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.io.IOException

/**
 * Why a screen could not load, as a case rather than as a sentence.
 *
 * The same reasoning as [credit.trace.wallet.WalletError]: the failure is a fact, the wording is
 * a design decision, and the two should not be soldered together. Before this every failure
 * reached the user as "Can't reach TraceCredit" — a 500, a malformed payload and a dropped
 * connection were indistinguishable, which made a bug report impossible to act on.
 */
sealed interface LoadFailure {
    data object NoConnection : LoadFailure

    data object Timeout : LoadFailure

    /** The API answered, unhappily. [status] is the HTTP code. */
    data class Server(val status: Int) : LoadFailure

    /** The API answered with something we could not read — a contract mismatch, not an outage. */
    data object Malformed : LoadFailure

    data class Unexpected(val message: String?) : LoadFailure

    /**
     * Whether trying again could plausibly help.
     *
     * A 4xx is the client asking the wrong question, and a malformed payload means the two sides
     * disagree about the contract; neither is fixed by pressing a button again.
     */
    val retryable: Boolean
        get() = when (this) {
            is Server -> status !in 400..499
            Malformed -> false
            else -> true
        }
}

/** Maps what the data layer actually throws onto the cases above. */
fun Throwable.toLoadFailure(): LoadFailure = when {
    this is ApiException -> LoadFailure.Server(status)
    this is HttpRequestTimeoutException -> LoadFailure.Timeout
    this is IOException -> LoadFailure.NoConnection
    // Ktor's connect/socket timeouts are platform types, so match on the name rather than the
    // class: on Native they are not the JVM ones and a typed check would silently miss them.
    this::class.simpleName?.contains("Timeout", ignoreCase = true) == true -> LoadFailure.Timeout
    this::class.simpleName?.contains("Serialization", ignoreCase = true) == true -> LoadFailure.Malformed
    this::class.simpleName?.contains("JsonConvert", ignoreCase = true) == true -> LoadFailure.Malformed
    else -> LoadFailure.Unexpected(message)
}
