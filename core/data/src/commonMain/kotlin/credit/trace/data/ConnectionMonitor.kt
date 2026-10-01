package credit.trace.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Whether the app is currently reaching the API.
 *
 * [poll] deliberately swallows every failure after the first — blanking a loaded screen because
 * one refresh missed would be worse than showing figures a few seconds old. But swallowing it
 * *silently* leaves a green "real-time" badge over data that stopped updating minutes ago, which
 * is a quieter kind of lie.
 *
 * So pollers report here and the scaffold shows the offline bar. One instance per process, since
 * reachability belongs to the device rather than to any one screen; injected rather than global
 * so a test can drive it.
 */
class ConnectionMonitor {

    private val _unreachable = MutableStateFlow(emptySet<String>())

    /** The sources whose last fetch failed. Named so a log can say which endpoint is down. */
    val unreachable: StateFlow<Set<String>> = _unreachable.asStateFlow()

    /**
     * True while any poller is serving a cached value.
     *
     * Derived rather than stored: two pollers reporting at once would race a cached boolean, and
     * the set is the only thing either of them actually knows.
     */
    val degraded: Flow<Boolean> = unreachable.map { it.isNotEmpty() }.distinctUntilChanged()

    fun reportReachable(source: String) = _unreachable.update { it - source }

    fun reportUnreachable(source: String) = _unreachable.update { it + source }
}
