package credit.trace.feature.borrow

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.design.*
import credit.trace.feature.UiStateHost
import credit.trace.nav.ScreenNav
import credit.trace.resources.*
import credit.trace.ui.TcOverflowAction
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcTopBar
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Borrow — the primary money flow, so it gets the strongest hierarchy.
 *
 * The web page is a three-column grid. Here the credit headline leads, the amount field follows
 * immediately, and everything explanatory drops below the fold under stringResource(Res.string.borrow_why_this_limit). Active
 * loans are *not* duplicated — Portfolio owns that list and this links to it.
 */
@Composable
fun BorrowScreen(
    modifier: Modifier = Modifier,
    nav: ScreenNav = ScreenNav(),
    viewModel: BorrowViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val amount by viewModel.amount.collectAsStateWithLifecycle()
    val whyExpanded by viewModel.termsExpanded.collectAsStateWithLifecycle()

    UiStateHost(state, modifier, onRetry = { viewModel.onEvent(BorrowEvent.Refresh) }) {
        BorrowContent(
            state = it,
            amount = amount,
            error = viewModel.validate(it)?.readable(),
            whyExpanded = whyExpanded,
            onEvent = viewModel::onEvent,
            nav = nav,
            modifier = modifier,
        )
    }
}

@Composable
fun BorrowContent(
    state: BorrowUiState,
    amount: String,
    error: String?,
    whyExpanded: Boolean,
    onEvent: (BorrowEvent) -> Unit,
    modifier: Modifier = Modifier,
    nav: ScreenNav = ScreenNav(),
) {
    val amountValue = amount.toDoubleOrNull() ?: 0.0
    // Simple interest over the 30-day term at the tier's APR — the same formula the contract
    // applies, kept here only to preview the figure before the transaction is built.
    val interest = amountValue * (state.credit.interestRateBps / 10_000.0) * 30 / 365
    val preset = borrowPresets.indexOfFirst { it.amount == amount }

    Column(modifier.verticalScroll(rememberScrollState())) {
        TcTopBar(
            title = stringResource(Res.string.label_borrow),
            subtitle = stringResource(Res.string.borrow_subtitle),
            actions = { TcOverflowAction {} },
        )

        TcScreenBody {
            CreditHeadlineCard(state)
            NewBorrowCard(state, amount, amountValue, interest, preset, error, onEvent)
            WhyThisLimitCard(state, whyExpanded, onEvent, nav)
        }
    }
}
