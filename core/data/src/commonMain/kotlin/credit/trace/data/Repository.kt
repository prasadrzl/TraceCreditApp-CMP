package credit.trace.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.retryWhen
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * What TanStack Query does for the web app, in about forty lines.
 *
 * `staleTime` + `refetchInterval` is a polling flow with a last-good-value cache, so that is what
 * this is. Store5 was considered and left out: it earns its complexity when you need offline
 * reads, and every screen here is live protocol data.
 *
 * Intervals mirror `web/lib/constants.ts`.
 */
object RefetchIntervals {
    val FAST: Duration = 20.seconds // credit line, active loans, pool state
    val SLOW: Duration = 60.seconds // score signals, analytics
    val STATIC: Duration = 300.seconds // pool config, tier table
}

/** One fetch, with its loading and error states — the shape screens collect. */
sealed interface Resource<out T> {
    data object Loading : Resource<Nothing>
    data class Success<T>(val data: T, val stale: Boolean = false) : Resource<T>
    data class Failure(val error: Throwable, val lastGood: Any? = null) : Resource<Nothing>
}

/**
 * Emits [Resource.Loading], then a value every [interval] until cancelled.
 *
 * On failure it keeps serving the last good value marked `stale = true`, which is what drives
 * the "Offline — showing last known data" bar in the System states artboards rather than
 * blanking the screen.
 */
fun <T> pollingFlow(interval: Duration = RefetchIntervals.FAST, fetch: suspend () -> T): Flow<Resource<T>> = flow {
    emit(Resource.Loading)
    var lastGood: T? = null

    while (true) {
        try {
            val value = fetch()
            lastGood = value
            emit(Resource.Success(value))
        } catch (t: Throwable) {
            Logger.w(t) { "Poll failed" }
            val cached = lastGood
            if (cached != null) {
                emit(Resource.Success(cached, stale = true))
            } else {
                emit(Resource.Failure(t))
            }
        }
        delay(interval)
    }
}

/** Single-shot fetch with bounded retry — for config and other rarely-changing reads. */
fun <T> onceFlow(retries: Int = 2, fetch: suspend () -> T): Flow<Resource<T>> = flow {
    emit(Resource.Loading)
    emit(Resource.Success(fetch()))
}.retryWhen { cause, attempt ->
    if (attempt < retries) {
        delay(500L * (attempt + 1))
        true
    } else {
        emit(Resource.Failure(cause))
        false
    }
}

/**
 * Polls [fetch], emitting values. The first failure propagates so the screen can offer a retry;
 * later ones keep the last good value rather than blanking the screen.
 */
fun <T> poll(
    monitor: ConnectionMonitor,
    source: String,
    interval: Duration = RefetchIntervals.FAST,
    fetch: suspend () -> T,
): Flow<T> = flow {
    var lastGood: T? = null
    while (true) {
        try {
            val value = fetch()
            lastGood = value
            monitor.reportReachable(source)
            emit(value)
        } catch (t: Throwable) {
            if (lastGood == null) throw t
            // Keep serving the cached value, but say so — this is what raises the offline bar.
            monitor.reportUnreachable(source)
            Logger.w(t) { "Refresh of $source failed; keeping last good value" }
        }
        delay(interval)
    }
}

/**
 * Polls, and refetches immediately whenever [trigger] fires.
 *
 * The socket pushes an event long before the next poll is due, so this is what makes a repayment
 * appear at once rather than up to 20 seconds later.
 */
fun <T> pollOn(
    trigger: Flow<Unit>,
    monitor: ConnectionMonitor,
    source: String,
    interval: Duration = RefetchIntervals.FAST,
    fetch: suspend () -> T,
): Flow<T> = merge(
    poll(monitor, source, interval, fetch),
    trigger.mapNotNull { runCatching { fetch() }.getOrNull() },
)
