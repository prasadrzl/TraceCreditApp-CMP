package credit.trace.feature.portfolio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.design.Tc
import credit.trace.design.TcAlertBanner
import credit.trace.design.TcArcGauge
import credit.trace.design.TcAreaChart
import credit.trace.design.TcAxisLabels
import credit.trace.design.TcButton
import credit.trace.design.TcCard
import credit.trace.design.TcCardHeader
import credit.trace.design.TcGap
import credit.trace.design.TcGradientRail
import credit.trace.design.TcIconRow
import credit.trace.design.TcLegend
import credit.trace.design.TcOutlineButton
import credit.trace.design.TcProgressRail
import credit.trace.design.TcScrubReadout
import credit.trace.design.TcSectionLink
import credit.trace.design.TcStatChip
import credit.trace.design.TcTapTarget
import credit.trace.design.TcTierChip
import credit.trace.design.TcTone
import credit.trace.design.toneColors
import credit.trace.domain.model.Loan
import credit.trace.feature.TcLoanRow
import credit.trace.feature.UiState
import credit.trace.feature.ago
import credit.trace.feature.amountLabel
import credit.trace.feature.bpsPercent
import credit.trace.feature.detail
import credit.trace.feature.glyph
import credit.trace.feature.money
import credit.trace.feature.now
import credit.trace.feature.percent
import credit.trace.feature.remainingLabel
import credit.trace.feature.shortDate
import credit.trace.feature.signed
import credit.trace.feature.signedPoints
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.feature.title
import credit.trace.feature.tone
import credit.trace.feature.tx.TxSheetState
import credit.trace.feature.whole
import credit.trace.nav.OverflowDestination
import credit.trace.nav.ScreenNav
import credit.trace.nav.TopLevelTab
import credit.trace.resources.*
import credit.trace.ui.TcBarButton
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcTopBar
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs

/**
 * Portfolio — the user's complete position.
 *
 * The grace-period alert is the loudest element on the screen by design, and on mobile it should
 * also fire a local notification scheduled off the loan deadline. That is the one capability the
 * web app structurally cannot have, and the strongest argument for this app existing; the banner
 * here is the in-app half of it.
 */
@Composable
fun PortfolioScreen(
    modifier: Modifier = Modifier,
    nav: ScreenNav = ScreenNav(),
    viewModel: PortfolioViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier) { viewModel.onEvent(PortfolioEvent.Refresh) }
        is UiState.Content<PortfolioUiState> -> PortfolioContent(s.data, nav, modifier)
    }
}

@Composable
fun PortfolioContent(state: PortfolioUiState, nav: ScreenNav = ScreenNav(), modifier: Modifier = Modifier) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        TcTopBar(
            title = stringResource(Res.string.portfolio_title),
            subtitle = stringResource(Res.string.portfolio_subtitle),
            actions = {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    TcBarButton(stringResource(Res.string.label_borrow), filled = false) {
                        nav.toTab(TopLevelTab.BORROW)
                    }
                    TcBarButton(stringResource(Res.string.label_deposit), filled = true) { nav.toTab(TopLevelTab.LEND) }
                }
            },
        )

        TcScreenBody {
            // ── Net position hero ────────────────────────────────────────────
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

            // ── Stat chips ───────────────────────────────────────────────────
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

            // ── Grace period alert ───────────────────────────────────────────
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

            // ── Borrow positions ─────────────────────────────────────────────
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

            // ── Net position over time ───────────────────────────────────────
            TcCard {
                TcCardHeader(
                    stringResource(Res.string.portfolio_net_over_time),
                    note = stringResource(Res.string.note_30_days),
                )
                TcGap(Tc.dimens.cardGap)
                Box {
                    TcAreaChart(
                        net = state.series.first,
                        lp = state.series.second,
                        debt = state.series.third,
                        height = 152.dp,
                    )
                    // Pinned rather than hover-triggered: there is no pointer-over on a phone, so
                    // it reads the newest point rather than one the user picked.
                    state.latestPoint?.let { point ->
                        TcScrubReadout(
                            caption = stringResource(Res.string.portfolio_scrub_caption, now().shortDate()),
                            value = stringResource(Res.string.portfolio_scrub_value, money(point.net.toDouble())),
                            detail = stringResource(
                                Res.string.portfolio_scrub_detail,
                                money(point.lp.toDouble()),
                                money(point.debt.toDouble()),
                            ),
                            modifier = Modifier.padding(start = 90.dp, top = 6.dp),
                        )
                    }
                }
                TcGap(8.dp)
                TcAxisLabels(listOf(stringResource(Res.string.axis_d29), stringResource(Res.string.axis_today)))
                TcGap(Tc.dimens.cardGap)
                TcLegend(
                    listOf(
                        stringResource(Res.string.portfolio_lp_value) to Tc.colors.success,
                        stringResource(Res.string.portfolio_debt) to Tc.colors.danger,
                        stringResource(Res.string.portfolio_net) to Tc.colors.brand,
                    ),
                )
            }

            // ── LP position ──────────────────────────────────────────────────
            TcCard {
                TcCardHeader(stringResource(Res.string.portfolio_lp_position)) {
                    TcTapTarget(
                        onClick = { nav.toTab(TopLevelTab.LEND) },
                        minWidth = 64.dp,
                        minHeight = 40.dp,
                    ) {
                        Text(
                            stringResource(Res.string.action_manage),
                            style = Tc.type.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = Tc.colors.success,
                        )
                    }
                }
                TcGap(13.dp)
                TcIconRow(
                    title = stringResource(Res.string.portfolio_vault_title),
                    subtitle = stringResource(
                        Res.string.portfolio_shares_of_pool,
                        state.position.shares,
                        state.position.poolSharePercent.percent(),
                    ),
                    icon = "▤",
                    tone = TcTone.SUCCESS,
                    trailingPrimary = state.position.value.money(),
                    trailingPrimaryTone = TcTone.NEUTRAL,
                    trailingSecondary = stringResource(
                        Res.string.portfolio_since_deposit,
                        state.net.yieldEarned.money(),
                    ),
                )
                TcGap(13.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PositionTile(
                        stringResource(Res.string.portfolio_net_apy),
                        state.position.netApyBps.bpsPercent(2),
                        null,
                        Tc.colors.surface,
                        Tc.colors.success,
                        Modifier.weight(1f),
                    )
                    PositionTile(
                        stringResource(Res.string.portfolio_daily_yield),
                        state.position.dailyYield.money(),
                        null,
                        Tc.colors.surface,
                        modifier = Modifier.weight(1f),
                    )
                    PositionTile(
                        stringResource(Res.string.label_pending),
                        state.position.pendingYield.money(),
                        null,
                        Tc.colors.surface,
                        modifier = Modifier.weight(1f),
                    )
                }
                TcGap(13.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TcOutlineButton(
                        stringResource(Res.string.label_withdraw),
                        {
                            nav.openSheet(
                                TxSheetState.WithdrawConfirm(
                                    amount = state.position.value,
                                    shares = state.position.shares,
                                    availableLiquidity = state.net.lpValue,
                                ),
                            )
                        },
                        Modifier.weight(1f),
                    )
                    TcButton(stringResource(Res.string.portfolio_deposit_more), {
                        nav.toTab(TopLevelTab.LEND)
                    }, Modifier.weight(1f), tone = TcTone.SUCCESS)
                }
            }

            // ── Reputation snapshot ──────────────────────────────────────────
            TcCard {
                TcCardHeader(stringResource(Res.string.portfolio_reputation_snapshot))
                TcGap(Tc.dimens.sectionGap)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TcArcGauge(
                        score = state.reputation.score,
                        size = 104.dp,
                        strokeWidth = 10.dp,
                        showIndicator = false,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                state.reputation.score.toString(),
                                style = Tc.type.tileValue,
                                color = Tc.colors.ink,
                            )
                            Text(
                                stringResource(Res.string.borrow_out_of_1000),
                                style = Tc.type.micro,
                                color = Tc.colors.inkTertiary,
                            )
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text(
                                stringResource(
                                    Res.string.portfolio_to_tier,
                                    state.reputation.tier.next?.protocolName
                                        ?: stringResource(Res.string.reputation_the_top),
                                ),
                                style = Tc.type.caption,
                                color = Tc.colors.inkSecondary,
                            )
                            Text(
                                stringResource(Res.string.reputation_pts_needed, state.reputation.pointsToNextTier),
                                style = Tc.type.numericCaption,
                                color = Tc.colors.brand,
                            )
                        }
                        TcGradientRail(fraction = state.reputation.tierProgress, height = 6.dp, showMarker = false)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TcTierChip(state.reputation.tier, compact = true)
                            Text(
                                stringResource(
                                    Res.string.portfolio_30d_change,
                                    state.reputation.change30d.signedPoints(),
                                ),
                                style = Tc.type.numericMicro,
                                color = Tc.colors.success,
                            )
                        }
                    }
                }
                TcGap(Tc.dimens.cardGap)
                Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
                TcGap(Tc.dimens.cardGap)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // The four largest contributions — the full breakdown lives on Reputation.
                    state.topSignals.forEach { signal ->
                        val label = signal.label
                        val points = signal.points
                        val magnitude = signal.magnitude
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                label,
                                style = Tc.type.caption,
                                color = Tc.colors.ink,
                                modifier = Modifier.width(112.dp),
                            )
                            TcProgressRail(
                                progress = magnitude,
                                modifier = Modifier.weight(1f),
                                height = 4.dp,
                                fill = if (points >= 0) Tc.colors.success else Tc.colors.danger,
                            )
                            Text(
                                points.signed(),
                                style = Tc.type.numericCaption,
                                color = if (points >= 0) Tc.colors.success else Tc.colors.danger,
                                modifier = Modifier.width(42.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                            )
                        }
                    }
                }
                TcGap(Tc.dimens.sectionGap)
                TcButton(stringResource(Res.string.portfolio_view_full_reputation), {
                    nav.toTab(TopLevelTab.REPUTATION)
                }, tone = TcTone.BRAND)
            }

            // ── Recent activity ──────────────────────────────────────────────
            TcCard {
                TcCardHeader(
                    stringResource(Res.string.portfolio_recent_activity),
                    note = stringResource(Res.string.portfolio_all_positions),
                )
                TcGap(Tc.dimens.sectionGap)
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    state.activity.forEach { item ->
                        TcIconRow(
                            title = item.kind.title(),
                            subtitle = item.detail(),
                            icon = item.kind.glyph(),
                            tone = item.kind.tone(),
                            trailingPrimary = item.amountLabel(),
                            trailingPrimaryTone = item.kind.tone(),
                            trailingTertiary = item.occurredAt.ago(),
                        )
                    }
                }
                TcGap(Tc.dimens.cardGap)
                TcSectionLink(stringResource(Res.string.action_view_all_activity)) {
                    nav.toOverflow(OverflowDestination.HISTORY)
                }
            }
        }
    }
}

@Composable
private fun PositionTile(
    label: String,
    value: String,
    sub: String?,
    background: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color = Tc.colors.ink,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .then(if (modifier == Modifier) Modifier.width(132.dp) else Modifier)
            .clip(RoundedCornerShape(Tc.dimens.radiusInset))
            .background(background)
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(label.uppercase(), style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
        Text(value, style = Tc.type.tileValue, color = valueColor)
        sub?.let { Text(it, style = Tc.type.micro, color = Tc.colors.inkTertiary) }
    }
}

@Composable
private fun PillButton(label: String, tone: TcTone, filled: Boolean, onClick: () -> Unit = {}) {
    val (fg, _) = tone.toneColors()
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .clip(shape)
            .background(if (filled) fg else androidx.compose.ui.graphics.Color.Transparent)
            .then(
                if (filled) {
                    Modifier
                } else {
                    Modifier.border(
                        BorderStroke(1.dp, fg.copy(alpha = 0.4f)),
                        shape,
                    )
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = Tc.type.caption.copy(fontWeight = FontWeight.SemiBold),
            color = if (filled) Tc.colors.card else fg,
        )
    }
}

/**
 * The grace banner's body.
 *
 * Built from the day count rather than the countdown label: that label is a complete phrase
 * ("due today", "3d overdue"), so dropping it into "Expires in …" produced "Expires in due today".
 */
@Composable
private fun Loan.graceBody(): String {
    val days = remaining(now())?.inWholeDays
    return when {
        days == null || days == 0L -> stringResource(Res.string.portfolio_grace_body_today, outstanding.money())
        days > 0 -> stringResource(Res.string.portfolio_grace_body_in, days, outstanding.money())
        else -> stringResource(Res.string.portfolio_grace_body_overdue, abs(days), outstanding.money())
    }
}
