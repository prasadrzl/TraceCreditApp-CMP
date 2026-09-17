package credit.trace.feature

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import credit.trace.design.TcLoanCard
import credit.trace.design.TcTone
import credit.trace.domain.model.ActivityItem
import credit.trace.domain.model.ActivityKind
import credit.trace.domain.model.Loan
import credit.trace.domain.model.LoanState
import credit.trace.domain.model.SignalKind
import credit.trace.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * One loan, rendered the same way everywhere.
 *
 * Portfolio, History and the states gallery all list loans. Before this, each mapped `LoanState`
 * to a label and a tone itself, which is exactly how "Grace period" ends up amber on one screen
 * and red on another. The mapping is stated once and the row is a single call.
 */
@Composable
fun TcLoanRow(loan: Loan, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TcLoanCard(
        id = loan.id,
        state = loan.state.label(),
        stateTone = loan.state.tone(),
        meta = loan.openedLabel(),
        principal = loan.principal.whole(),
        trailing = loan.remainingLabel(),
        repaidFraction = loan.repaidFraction,
        interest = loan.accruedInterest.takeIf { !it.raw.isZero() }?.money(),
        scoreDelta = loan.scoreDelta,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
fun LoanState.label(): String = stringResource(
    when (this) {
        LoanState.ACTIVE -> Res.string.loan_state_active
        LoanState.GRACE -> Res.string.loan_state_grace
        LoanState.REPAID -> Res.string.loan_state_repaid
        LoanState.DEFAULTED -> Res.string.loan_state_defaulted
        LoanState.LIQUIDATED -> Res.string.loan_state_liquidated
    },
)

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

/** "Repaid $21,402" — the live-feed headline. */
@Composable
fun ActivityItem.headline(): String = listOfNotNull(kind.verb(), amount?.compact()).joinToString(" ")

/** "Loan #38 · +22 pts" — what the event was about. */
@Composable
fun ActivityItem.detail(): String = listOfNotNull(
    reference?.let { if (it.startsWith("#")) stringResource(Res.string.loan_ref, it) else it },
    scoreDelta?.signedPoints(),
).joinToString(" · ").ifEmpty { kind.title() }

/** "−$3,148" or "Score +12" — the trailing figure on a portfolio row. */
@Composable
fun ActivityItem.amountLabel(): String? = amount?.let { (if (kind.outflow) "−" else "+") + it.whole() }
    ?: scoreDelta?.let { stringResource(Res.string.score_delta, it.signed()) }

private val ActivityKind.outflow: Boolean
    get() = this == ActivityKind.REPAID || this == ActivityKind.WITHDRAWN || this == ActivityKind.LIQUIDATED

@Composable
fun ActivityKind.verb(): String = stringResource(
    when (this) {
        ActivityKind.REPAID -> Res.string.activity_verb_repaid
        ActivityKind.BORROWED -> Res.string.activity_verb_borrowed
        ActivityKind.DEPOSITED -> Res.string.activity_verb_deposited
        ActivityKind.WITHDRAWN -> Res.string.activity_verb_withdrew
        ActivityKind.LIQUIDATED -> Res.string.activity_verb_liquidated
        ActivityKind.ATTESTATION -> Res.string.activity_verb_attested
        ActivityKind.PENALTY -> Res.string.activity_verb_penalised
    },
)

@Composable
fun ActivityKind.title(): String = stringResource(
    when (this) {
        ActivityKind.REPAID -> Res.string.activity_title_repaid
        ActivityKind.BORROWED -> Res.string.activity_title_borrow
        ActivityKind.DEPOSITED -> Res.string.activity_title_deposit
        ActivityKind.WITHDRAWN -> Res.string.activity_title_withdrawal
        ActivityKind.LIQUIDATED -> Res.string.activity_title_liquidation
        ActivityKind.ATTESTATION -> Res.string.activity_title_attestation
        ActivityKind.PENALTY -> Res.string.activity_title_penalty
    },
)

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
