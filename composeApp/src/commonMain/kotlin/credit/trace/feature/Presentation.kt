package credit.trace.feature

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import credit.trace.design.TcLoanCard
import credit.trace.design.TcTone
import credit.trace.domain.model.ActivityKind
import credit.trace.domain.model.Loan
import credit.trace.domain.model.LoanState
import credit.trace.domain.model.SignalKind

/**
 * One loan, rendered the same way everywhere.
 *
 * Portfolio, History and the states gallery all list loans. Before this, each mapped `LoanState`
 * to a label and a tone itself, which is exactly how "Grace period" ends up amber on one screen
 * and red on another. The mapping is stated once and the row is a single call.
 */
@Composable
fun TcLoanRow(
    loan: Loan,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TcLoanCard(
        id = loan.id,
        state = loan.state.label(),
        stateTone = loan.state.tone(),
        meta = loan.openedLabel,
        principal = loan.principal.whole(),
        trailing = loan.remainingLabel,
        repaidFraction = loan.repaidFraction,
        interest = loan.accruedInterest.takeIf { !it.raw.isZero() }?.money(),
        scoreDelta = loan.scoreDelta,
        onClick = onClick,
        modifier = modifier,
    )
}

fun LoanState.label(): String = when (this) {
    LoanState.ACTIVE -> "Active"
    LoanState.GRACE -> "Grace period"
    LoanState.REPAID -> "Repaid"
    LoanState.DEFAULTED -> "Defaulted"
    LoanState.LIQUIDATED -> "Liquidated"
}

fun LoanState.tone(): TcTone = when (this) {
    LoanState.ACTIVE -> TcTone.SUCCESS
    LoanState.GRACE -> TcTone.WARNING
    LoanState.REPAID -> TcTone.NEUTRAL
    LoanState.DEFAULTED, LoanState.LIQUIDATED -> TcTone.DANGER
}

// Domain enums to glyph and tone. Stated once so screens cannot disagree about what a
// penalty looks like.

fun ActivityKind.glyph(): String = when (this) {
    ActivityKind.REPAID -> "\u2713"
    ActivityKind.BORROWED, ActivityKind.WITHDRAWN -> "\u2193"
    ActivityKind.DEPOSITED -> "\u2191"
    ActivityKind.LIQUIDATED, ActivityKind.PENALTY -> "!"
    ActivityKind.ATTESTATION -> "\u21c4"
}

fun ActivityKind.tone(): TcTone = when (this) {
    ActivityKind.REPAID, ActivityKind.DEPOSITED, ActivityKind.ATTESTATION -> TcTone.SUCCESS
    ActivityKind.BORROWED -> TcTone.BRAND
    ActivityKind.WITHDRAWN -> TcTone.NEUTRAL
    ActivityKind.LIQUIDATED, ActivityKind.PENALTY -> TcTone.DANGER
}

fun SignalKind.glyph(): String = when (this) {
    SignalKind.REPAYMENT -> "\u2713"
    SignalKind.ATTESTATION -> "\u21c4"
    SignalKind.GOVERNANCE -> "\u25ae"
    SignalKind.HOLDINGS, SignalKind.STAKE -> "\u25c8"
    SignalKind.WALLET_AGE -> "\u25f7"
    SignalKind.PENALTY -> "!"
    SignalKind.DECAY -> "\u2193"
}

fun SignalKind.tone(): TcTone = when (this) {
    SignalKind.REPAYMENT -> TcTone.SUCCESS
    SignalKind.PENALTY -> TcTone.DANGER
    SignalKind.DECAY -> TcTone.WARNING
    else -> TcTone.BRAND
}
