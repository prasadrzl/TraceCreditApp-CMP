package credit.trace.feature

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import credit.trace.chain.Address
import credit.trace.domain.repository.SessionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * Wraps a content flow in [UiState], adding the Loading head and the Error tail every screen needs.
 *
 * Written once here rather than repeated in each ViewModel — the `catch` in particular is easy to
 * forget, and forgetting it turns a dropped connection into a crash instead of a retry button.
 */
fun <T> Flow<T>.asUiState(): Flow<UiState<T>> = map<T, UiState<T>> { UiState.Content(it) }
    .onStart { emit(UiState.Loading) }
    .catch { emit(UiState.Error(it.toLoadFailure())) }

/**
 * A piece of screen state the ViewModel writes and the screen only reads.
 *
 * Replaces the `private val _x = MutableStateFlow(v)` / `val x: StateFlow<T> = _x.asStateFlow()`
 * pair that had been written out fourteen times. It *is* a [StateFlow] by delegation, so screens
 * collect it exactly as before; only the ViewModel can call [set], which is the property the two
 * fields were there to express in the first place.
 */
class ScreenState<T> private constructor(private val backing: MutableStateFlow<T>) : StateFlow<T> by backing {

    constructor(initial: T) : this(MutableStateFlow(initial))

    fun set(value: T) {
        backing.value = value
    }

    fun update(transform: (T) -> T) = backing.update(transform)
}

/**
 * The load / refresh / error cycle, shared by every screen-level ViewModel.
 *
 * Subclasses supply [source] — one `combine` of the repositories they need — and get [uiState],
 * [refreshing] and [refresh] for free. Pull-to-refresh works by re-collecting through
 * `flatMapLatest`, so a refresh cancels the in-flight load rather than racing it; the previous
 * version restarted a second collector on every pull and leaked one per gesture.
 *
 * `WhileSubscribed(5_000)` keeps the data alive across a rotation but stops polling when the
 * screen genuinely goes away.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class TcViewModel<S> : ViewModel() {

    private val refreshes = MutableStateFlow(0)

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    /** The screen's data, as one flow. Re-collected on every refresh. */
    protected abstract fun source(): Flow<S>

    val uiState: StateFlow<UiState<S>> by lazy {
        refreshes
            .flatMapLatest { source().asUiState() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)
    }

    /** Re-runs [block] whenever the connected wallet changes, and waits while there is none. */
    protected fun <T> SessionRepository.scoped(block: (Address) -> Flow<T>): Flow<T> =
        currentWallet().filterNotNull().distinctUntilChanged().flatMapLatest(block)

    fun refresh() {
        viewModelScope.launch {
            _refreshing.value = true
            refreshes.value += 1
            // Bumping the counter only restarts the collector; the fetch happens after this
            // returns. Dropping the spinner here made it flash for a frame instead of running
            // until data arrived, so wait for the restart's Loading and then for what follows it.
            withTimeoutOrNull(REFRESH_SPINNER_TIMEOUT) {
                uiState.dropWhile { it !is UiState.Loading }.dropWhile { it is UiState.Loading }.first()
            }
            _refreshing.value = false
        }
    }

    private companion object {
        /** A stuck fetch must not leave the spinner turning for ever. */
        val REFRESH_SPINNER_TIMEOUT = 30.seconds
    }
}
