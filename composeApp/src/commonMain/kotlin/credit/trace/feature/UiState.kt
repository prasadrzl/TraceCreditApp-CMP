package credit.trace.feature

/**
 * What every screen's data can be in.
 *
 * A sealed hierarchy rather than a `data class(isLoading, data, error)` with three nullable
 * fields: that shape permits nonsense — loading *and* an error *and* data at once — and every
 * screen then re-derives which combination wins. Here the `when` is exhaustive and the compiler
 * checks that a screen renders all three.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>

    /**
     * [stale] marks data served from the last good response after a refresh failed — the app
     * keeps showing it behind the offline bar rather than blanking the screen.
     */
    data class Content<T>(val data: T, val stale: Boolean = false) : UiState<T>

    data class Error(val message: String, val retryable: Boolean = true) : UiState<Nothing>
}

inline fun <T, R> UiState<T>.map(transform: (T) -> R): UiState<R> = when (this) {
    is UiState.Loading -> UiState.Loading
    is UiState.Content -> UiState.Content(transform(data), stale)
    is UiState.Error -> this
}

val <T> UiState<T>.contentOrNull: T? get() = (this as? UiState.Content)?.data
