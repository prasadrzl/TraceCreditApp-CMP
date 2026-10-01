package credit.trace.feature

import credit.trace.data.ApiException
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Which failures a retry button can plausibly help with.
 *
 * The mapping matters more than it looks: offering "Retry" on a 404 or on a contract mismatch
 * trains people to press a button that cannot work.
 */
class LoadFailureTest {

    @Test
    fun an_api_error_keeps_its_status() {
        assertEquals(LoadFailure.Server(503), ApiException(503, "down").toLoadFailure())
        assertEquals(LoadFailure.Server(404), ApiException(404, "no such wallet").toLoadFailure())
    }

    @Test
    fun a_dropped_connection_is_not_an_unexpected_error() {
        assertEquals(LoadFailure.NoConnection, IOException("closed").toLoadFailure())
    }

    @Test
    fun anything_unrecognised_carries_its_message_for_the_bug_report() {
        assertEquals(LoadFailure.Unexpected("socket closed"), IllegalStateException("socket closed").toLoadFailure())
    }

    @Test
    fun server_faults_are_retryable_but_client_mistakes_are_not() {
        assertTrue(LoadFailure.Server(500).retryable)
        assertTrue(LoadFailure.Server(503).retryable)
        assertFalse(LoadFailure.Server(404).retryable, "asking the wrong question twice gets the same answer")
        assertFalse(LoadFailure.Server(401).retryable)
    }

    @Test
    fun a_contract_mismatch_is_not_worth_retrying() {
        assertFalse(LoadFailure.Malformed.retryable)
    }

    @Test
    fun connection_and_timeout_faults_are_worth_another_go() {
        assertTrue(LoadFailure.NoConnection.retryable)
        assertTrue(LoadFailure.Timeout.retryable)
        assertTrue(LoadFailure.Unexpected(null).retryable)
    }
}
