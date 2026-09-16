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
import credit.trace.feature.TcLoanRow
import credit.trace.feature.UiState
import credit.trace.feature.ago
import credit.trace.feature.amountLabel
import credit.trace.feature.detail
import credit.trace.feature.glyph
import credit.trace.feature.money
import credit.trace.feature.remainingLabel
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
import credit.trace.ui.TcBarButton
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcTopBar
import org.koin.compose.viewmodel.koinViewModel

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
            title = "Portfolio",
            subtitle = "Your position across borrowing, lending, and reputation",
            actions = {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    TcBarButton("Borrow", filled = false) { nav.toTab(TopLevelTab.BORROW) }
                    TcBarButton("Deposit", filled = true) { nav.toTab(TopLevelTab.LEND) }
                }
            },
        )

        TcScreenBody {
            // ── Net position hero ────────────────────────────────────────────
            TcCard {
                Text("NET PROTOCOL POSITION", style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                Text(state.net.net.whole(), style = Tc.type.heroPrimary, color = Tc.colors.ink)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
                    Text(
                        "↗ +${state.net.yieldEarned.whole()} yield earned",
                        style = Tc.type.numericCaption,
                        color = Tc.colors.success,
                    )
                    Text("· LP value − outstanding debt", style = Tc.type.micro, color = Tc.colors.inkTertiary)
                }
                TcGap(14.dp)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PositionTile(
                        "LP position",
                        state.position.value.money(),
                        "${state.position.netApyBps / 100.0}% APY",
                        Tc.colors.surface,
                    )
                    PositionTile(
                        "Outstanding debt",
                        "−" + state.net.debt.whole(),
                        "${state.activeLoans.size} active loans",
                        Tc.colors.dangerSubtle,
                        Tc.colors.danger,
                    )
                    PositionTile(
                        "Pending yield",
                        state.position.pendingYield.money(),
                        "est. ${state.position.dailyYield.money()} / day",
                        Tc.colors.successSubtle,
                        Tc.colors.success,
                    )
                    PositionTile(
                        "SBT stake locked",
                        state.reputation.sbt.stake.whole(),
                        "${state.reputation.sbt.unlockDelayDays}-day unlock delay",
                        Tc.colors.surface,
                    )
                }
            }

            // ── Stat chips ───────────────────────────────────────────────────
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TcStatChip("Rep score", state.reputation.score.toString(), sub = state.reputation.tier.label)
                TcStatChip(
                    "Credit used",
                    (state.credit.usedFraction * 1000).toInt().let { "${it / 10}.${it % 10}%" },
                    sub = "${state.credit.used.whole()} of ${state.credit.limit.whole()}",
                )
                TcStatChip(
                    "Health",
                    if (state.reputation.history.defaults == 0) "Good" else "At risk",
                    valueTone = if (state.reputation.history.defaults == 0) TcTone.SUCCESS else TcTone.DANGER,
                    sub = "${state.reputation.history.defaults} defaults · " +
                        "${state.reputation.history.repaidOnTime} repaid",
                )
                state.urgentLoan?.let {
                    TcStatChip("Urgent", "1 loan", sub = "Grace · ${it.remainingLabel()}", emphasised = true)
                }
                TcStatChip(
                    "Next limit up",
                    "${state.credit.limitIncreaseDays}d",
                    sub = "${state.reputation.tier.label} · 60-day lockup",
                )
            }

            // ── Grace period alert ───────────────────────────────────────────
            // The loudest element on the screen, and only present when a loan actually needs it.
            state.urgentLoan?.let { loan ->
                TcAlertBanner(
                    title = "Loan ${loan.id} is in grace period.",
                    body = "Expires in ${loan.remainingLabel()}. Repay ${loan.outstanding.money()} " +
                        "to avoid −200 pts and a 12-month credit freeze.",
                    tone = TcTone.WARNING,
                    action = { PillButton("Repay now", TcTone.WARNING, filled = true) { nav.toLoan(loan.id) } },
                )
            }

            // ── Borrow positions ─────────────────────────────────────────────
            TcCard {
                TcCardHeader(
                    "Borrow positions",
                    note = "${state.activeLoans.size} open · ${state.closedLoans.size} historical",
                )
                TcGap(12.dp)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.activeLoans.forEach { loan -> TcLoanRow(loan, onClick = { nav.toLoan(loan.id) }) }
                }
                TcGap(14.dp)
                Text("HISTORICAL LOANS", style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                TcGap(12.dp)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.closedLoans.take(2).forEach { loan -> TcLoanRow(loan, onClick = { nav.toLoan(loan.id) }) }
                }
                TcGap(12.dp)
                TcSectionLink("View all ${state.reputation.history.loansTotal} loans") {
                    nav.toOverflow(OverflowDestination.HISTORY)
                }
            }

            // ── Net position over time ───────────────────────────────────────
            TcCard {
                TcCardHeader("Net position over time", note = "30 days")
                TcGap(12.dp)
                Box {
                    TcAreaChart(
                        net = state.series.first,
                        lp = state.series.second,
                        debt = state.series.third,
                        height = 152.dp,
                    )
                    // Pinned rather than hover-triggered: there is no pointer-over on a phone.
                    TcScrubReadout(
                        caption = "May 18 · drag to scrub",
                        value = "Net $7,120",
                        detail = "LP $10,401 · debt $3,281",
                        modifier = Modifier.padding(start = 90.dp, top = 6.dp),
                    )
                }
                TcGap(8.dp)
                TcAxisLabels(listOf("D-29", "Today"))
                TcGap(12.dp)
                TcLegend(
                    listOf(
                        "LP value" to Tc.colors.success,
                        "Debt" to Tc.colors.danger,
                        "Net" to Tc.colors.brand,
                    ),
                )
            }

            // ── LP position ──────────────────────────────────────────────────
            TcCard {
                TcCardHeader("LP position") {
                    TcTapTarget(
                        onClick = { nav.toTab(TopLevelTab.LEND) },
                        minWidth = 64.dp,
                        minHeight = 40.dp,
                    ) {
                        Text(
                            "Manage",
                            style = Tc.type.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = Tc.colors.success,
                        )
                    }
                }
                TcGap(13.dp)
                TcIconRow(
                    title = "USDC vault · ERC-4626",
                    subtitle = "${state.position.shares} LP shares · ${state.position.poolSharePercent}% of pool",
                    icon = "▤",
                    tone = TcTone.SUCCESS,
                    trailingPrimary = state.position.value.money(),
                    trailingPrimaryTone = TcTone.NEUTRAL,
                    trailingSecondary = "+${state.net.yieldEarned.money()} since deposit",
                )
                TcGap(13.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PositionTile(
                        "Net APY",
                        "${state.position.netApyBps / 100.0}%",
                        null,
                        Tc.colors.surface,
                        Tc.colors.success,
                        Modifier.weight(1f),
                    )
                    PositionTile(
                        "Daily yield",
                        state.position.dailyYield.money(),
                        null,
                        Tc.colors.surface,
                        modifier = Modifier.weight(1f),
                    )
                    PositionTile(
                        "Pending",
                        state.position.pendingYield.money(),
                        null,
                        Tc.colors.surface,
                        modifier = Modifier.weight(1f),
                    )
                }
                TcGap(13.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TcOutlineButton(
                        "Withdraw",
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
                    TcButton("Deposit more", {
                        nav.toTab(TopLevelTab.LEND)
                    }, Modifier.weight(1f), tone = TcTone.SUCCESS)
                }
            }

            // ── Reputation snapshot ──────────────────────────────────────────
            TcCard {
                TcCardHeader("Reputation snapshot")
                TcGap(14.dp)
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
                            Text("out of 1,000", style = Tc.type.micro, color = Tc.colors.inkTertiary)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text(
                                "To ${state.reputation.tier.next?.label ?: "the top"}",
                                style = Tc.type.caption,
                                color = Tc.colors.inkSecondary,
                            )
                            Text(
                                "+${state.reputation.pointsToNextTier} pts needed",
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
                                "30d change ${state.reputation.change30d.signedPoints()}",
                                style = Tc.type.numericMicro,
                                color = Tc.colors.success,
                            )
                        }
                    }
                }
                TcGap(12.dp)
                Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
                TcGap(12.dp)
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
                                (if (points >= 0) "+" else "−") + kotlin.math.abs(points),
                                style = Tc.type.numericCaption,
                                color = if (points >= 0) Tc.colors.success else Tc.colors.danger,
                                modifier = Modifier.width(42.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                            )
                        }
                    }
                }
                TcGap(14.dp)
                TcButton("View full reputation", { nav.toTab(TopLevelTab.REPUTATION) }, tone = TcTone.BRAND)
            }

            // ── Recent activity ──────────────────────────────────────────────
            TcCard {
                TcCardHeader("Recent activity", note = "all positions")
                TcGap(14.dp)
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
                TcGap(12.dp)
                TcSectionLink("View all activity") { nav.toOverflow(OverflowDestination.HISTORY) }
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
