package credit.trace.feature.portfolio

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import credit.trace.design.Tc
import credit.trace.design.TcAlertBanner
import credit.trace.design.TcCard
import credit.trace.design.TcCardHeader
import credit.trace.design.TcGap
import credit.trace.design.TcSectionLink
import credit.trace.design.TcStatChip
import credit.trace.design.TcTone
import credit.trace.feature.TcLoanRow
import credit.trace.feature.bpsPercent
import credit.trace.feature.money
import credit.trace.feature.remainingLabel
import credit.trace.feature.title
import credit.trace.feature.tone
import credit.trace.feature.whole
import credit.trace.nav.OverflowDestination
import credit.trace.nav.ScreenNav
import credit.trace.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * The cards above the fold: what the user is worth right now.
 *
 * Split out of `PortfolioContent`, which had grown to 420 lines in one function — every card's
 * layout, copy and state shared a scope, so touching one meant reading all of them.
 */
@Composable
internal fun NetPositionCard(state: PortfolioUiState, nav: ScreenNav) {
    TcCard {
        Text(
            stringResource(Res.string.portfolio_net_position_caps),
            style = Tc.type.microLabel,
            color = Tc.colors.inkTertiary,
        )
        Text(state.net.net.whole(), style = Tc.type.heroPrimary, color = Tc.colors.ink)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                stringResource(Res.string.portfolio_yield_earned, state.net.yieldEarned.whole()),
                style = Tc.type.numericCaption,
                color = Tc.colors.success,
            )
            Text(
                stringResource(Res.string.portfolio_net_formula),
                style = Tc.type.micro,
                color = Tc.colors.inkTertiary,
            )
        }
        TcGap(Tc.dimens.sectionGap)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PositionTile(
                stringResource(Res.string.portfolio_lp_position),
                state.position.value.money(),
                stringResource(Res.string.portfolio_apy, state.position.netApyBps.bpsPercent(2)),
                Tc.colors.surface,
            )
            PositionTile(
                stringResource(Res.string.portfolio_outstanding_debt),
                "−" + state.net.debt.whole(),
                stringResource(Res.string.portfolio_active_loans, state.activeLoans.size),
                Tc.colors.dangerSubtle,
                Tc.colors.danger,
            )
            PositionTile(
                stringResource(Res.string.portfolio_pending_yield),
                state.position.pendingYield.money(),
                stringResource(Res.string.portfolio_est_per_day, state.position.dailyYield.money()),
                Tc.colors.successSubtle,
                Tc.colors.success,
            )
            PositionTile(
                stringResource(Res.string.portfolio_sbt_stake_locked),
                state.reputation.sbt.stake.whole(),
                stringResource(Res.string.portfolio_unlock_delay, state.reputation.sbt.unlockDelayDays),
                Tc.colors.surface,
            )
        }
    }
}

@Composable
internal fun StatChipRow(state: PortfolioUiState, nav: ScreenNav) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TcStatChip(
            stringResource(Res.string.portfolio_rep_score),
            state.reputation.score.toString(),
            sub = state.reputation.tier.protocolName,
        )
        TcStatChip(
            stringResource(Res.string.label_credit_used),
            (state.credit.usedFraction * 1000).toInt().let { "${it / 10}.${it % 10}%" },
            sub = stringResource(
                Res.string.portfolio_used_of,
                state.credit.used.whole(),
                state.credit.limit.whole(),
            ),
        )
        TcStatChip(
            stringResource(Res.string.portfolio_health),
            if (state.reputation.history.defaults ==
                0
            ) {
                stringResource(Res.string.portfolio_health_good)
            } else {
                stringResource(Res.string.portfolio_health_at_risk)
            },
            valueTone = if (state.reputation.history.defaults == 0) TcTone.SUCCESS else TcTone.DANGER,
            sub = stringResource(
                Res.string.portfolio_defaults_repaid,
                state.reputation.history.defaults,
                state.reputation.history.repaidOnTime,
            ),
        )
        state.urgentLoan?.let {
            TcStatChip(
                stringResource(Res.string.portfolio_urgent),
                stringResource(Res.string.portfolio_one_loan),
                sub = stringResource(Res.string.portfolio_grace_remaining, it.remainingLabel()),
                emphasised = true,
            )
        }
        TcStatChip(
            stringResource(Res.string.portfolio_next_limit_up),
            stringResource(Res.string.portfolio_days_short, state.credit.limitIncreaseDays),
            sub = stringResource(Res.string.portfolio_tier_lockup, state.reputation.tier.protocolName),
        )
    }
}

@Composable
internal fun GraceAlert(state: PortfolioUiState, nav: ScreenNav) {
    // The loudest element on the screen, and only present when a loan actually needs it.
    state.urgentLoan?.let { loan ->
        TcAlertBanner(
            title = stringResource(Res.string.portfolio_grace_title, loan.id),
            body = loan.graceBody(),
            tone = TcTone.WARNING,
            action = {
                PillButton(stringResource(Res.string.portfolio_repay_now), TcTone.WARNING, filled = true) {
                    nav.toLoan(loan.id)
                }
            },
        )
    }
}

@Composable
internal fun BorrowPositionsCard(state: PortfolioUiState, nav: ScreenNav) {
    TcCard {
        TcCardHeader(
            stringResource(Res.string.portfolio_borrow_positions),
            note = stringResource(
                Res.string.portfolio_open_historical,
                state.activeLoans.size,
                state.closedLoans.size,
            ),
        )
        TcGap(Tc.dimens.cardGap)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            state.activeLoans.forEach { loan -> TcLoanRow(loan, onClick = { nav.toLoan(loan.id) }) }
        }
        TcGap(Tc.dimens.sectionGap)
        Text(
            stringResource(Res.string.portfolio_historical_loans_caps),
            style = Tc.type.microLabel,
            color = Tc.colors.inkTertiary,
        )
        TcGap(Tc.dimens.cardGap)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            state.closedLoans.take(2).forEach { loan -> TcLoanRow(loan, onClick = { nav.toLoan(loan.id) }) }
        }
        TcGap(Tc.dimens.cardGap)
        TcSectionLink(
            stringResource(Res.string.portfolio_view_all_loans, state.reputation.history.loansTotal),
        ) {
            nav.toOverflow(OverflowDestination.HISTORY)
        }
    }
}
