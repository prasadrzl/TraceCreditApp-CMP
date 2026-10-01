package credit.trace.feature

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton

/**
 * Loading, error, content — once, instead of in every screen.
 *
 * All ten screens carried the same four-line `when`, and the Loading and Error arms were byte-for
 * byte identical in each. That is not only repetition: it means a new screen can forget the error
 * arm entirely and nobody notices until the API is down. Here the compiler asks for the content
 * arm and supplies the other two.
 */
@Composable
fun <T> UiStateHost(
    state: UiState<T>,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
    loading: @Composable () -> Unit = { PortfolioSkeleton(modifier) },
    content: @Composable (T) -> Unit,
) {
    when (state) {
        is UiState.Loading -> loading()
        is UiState.Error -> NetworkError(modifier, state.reason, onRetry)
        is UiState.Content -> content(state.data)
    }
}
