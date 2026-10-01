package credit.trace.data

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The offline bar is driven entirely by this, so the thing to pin down is that it goes down only
 * when *every* source has recovered — one healthy poller must not hide another that is still out.
 */
class ConnectionMonitorTest {

    @Test
    fun a_fresh_monitor_is_not_degraded() = runTest {
        ConnectionMonitor().degraded.test {
            assertFalse(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun one_failing_source_degrades_the_connection() = runTest {
        val monitor = ConnectionMonitor()
        monitor.degraded.test {
            assertFalse(awaitItem())
            monitor.reportUnreachable("pool.stats")
            assertTrue(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun recovery_needs_every_source_back_not_just_one() = runTest {
        val monitor = ConnectionMonitor()
        monitor.reportUnreachable("pool.stats")
        monitor.reportUnreachable("loan.credit")

        monitor.reportReachable("pool.stats")
        assertEquals(setOf("loan.credit"), monitor.unreachable.value, "the other source is still out")

        monitor.degraded.test {
            assertTrue(awaitItem())
            monitor.reportReachable("loan.credit")
            assertFalse(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun repeated_reports_from_one_source_do_not_stack_up() = runTest {
        val monitor = ConnectionMonitor()
        repeat(3) { monitor.reportUnreachable("pool.stats") }
        assertEquals(setOf("pool.stats"), monitor.unreachable.value)

        monitor.reportReachable("pool.stats")
        assertEquals(emptySet(), monitor.unreachable.value)
    }
}
