package credit.trace.feature.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcStatStrip

/**
 * History — the full loan record.
 *
 * The web table becomes a card list; the filter row pins under the app bar. This is the only list
 * in the app that grows without bound, so it is the first candidate for paging — the trailing
 * skeleton row stands in for that.
 */
@Composable
fun HistoryScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onOpenLoan: (String) -> Unit = {},
) {
    var filter by remember { mutableIntStateOf(0) }

    val loans = when (PreviewDetail.historyFilters[filter]) {
        "Active" -> PreviewDetail.historyLoans.filter { it.state == PreviewData.LoanState.ACTIVE }
        "Grace" -> PreviewDetail.historyLoans.filter { it.state == PreviewData.LoanState.GRACE }
        "Repaid" -> PreviewDetail.historyLoans.filter { it.state == PreviewData.LoanState.REPAID }
        "Defaulted" -> PreviewDetail.historyLoans.filter { it.state == PreviewData.LoanState.DEFAULTED }
        else -> PreviewDetail.historyLoans
    }

    Column(modifier.verticalScroll(rememberScrollState())) {
        TcDetailBar(title = "History", subtitle = "Your complete loan record", onBack = onBack)
        TcStatStrip(PreviewDetail.historyStats)
        TcGap(12.dp)
        TcFilterChipRow(
            PreviewDetail.historyFilters, filter, { filter = it },
            modifier = Modifier.padding(horizontal = Tc.dimens.gutter),
        )
        TcGap(12.dp)

        TcScreenBody {
            if (loans.isEmpty()) {
                TcCard {
                    TcEmptyState(
                        icon = "☰",
                        title = "No ${PreviewDetail.historyFilters[filter].lowercase()} loans",
                        body = "You've never defaulted on a loan. Keep it that way.",
                        action = { TcSectionLink("Clear filter") { filter = 0 } },
                    )
                }
            } else {
                loans.forEach { loan ->
                    TcLoanCard(
                        id = loan.id,
                        state = when (loan.state) {
                            PreviewData.LoanState.ACTIVE -> "Active"
                            PreviewData.LoanState.GRACE -> "Grace period"
                            PreviewData.LoanState.REPAID -> "Repaid"
                            PreviewData.LoanState.DEFAULTED -> "Defaulted"
                            PreviewData.LoanState.LIQUIDATED -> "Liquidated"
                        },
                        stateTone = when (loan.state) {
                            PreviewData.LoanState.ACTIVE -> TcTone.SUCCESS
                            PreviewData.LoanState.GRACE -> TcTone.WARNING
                            PreviewData.LoanState.REPAID -> TcTone.NEUTRAL
                            else -> TcTone.DANGER
                        },
                        meta = loan.meta,
                        principal = loan.principal,
                        trailing = loan.trailing,
                        repaidFraction = loan.repaidBps / 10_000f,
                        scoreDelta = loan.scoreDelta,
                        onClick = { onOpenLoan(loan.id) },
                    )
                }
                // Paging placeholder — geometry-matched, never a spinner.
                TcCard {
                    TcSkeleton(width = 78.dp, height = 13.dp)
                    TcGap(11.dp)
                    TcSkeleton(width = 150.dp, height = 10.dp)
                    TcGap(11.dp)
                    TcSkeleton(height = 4.dp)
                }
            }
        }
    }
}
