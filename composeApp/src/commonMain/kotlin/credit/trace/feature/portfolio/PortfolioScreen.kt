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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.feature.tx.TxSheetState
import credit.trace.nav.OverflowDestination
import credit.trace.nav.ScreenNav
import credit.trace.nav.TopLevelTab
import credit.trace.ui.TcBarButton
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcTopBar

/**
 * Portfolio — the user's complete position.
 *
 * The grace-period alert is the loudest element on the screen by design, and on mobile it should
 * also fire a local notification scheduled off the loan deadline. That is the one capability the
 * web app structurally cannot have, and the strongest argument for this app existing; the banner
 * here is the in-app half of it.
 */
@Composable
fun PortfolioScreen(modifier: Modifier = Modifier, nav: ScreenNav = ScreenNav()) {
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
                Text(PreviewData.User.NET_POSITION, style = Tc.type.heroPrimary, color = Tc.colors.ink)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
                    Text(
                        "↗ ${PreviewData.User.YIELD_EARNED} yield earned",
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
                    PositionTile("LP position", PreviewData.User.LP_VALUE, "10B shares · 4.76% APY", Tc.colors.surface)
                    PositionTile("Outstanding debt", PreviewData.User.OUTSTANDING_DEBT, "2 active loans", Tc.colors.dangerSubtle, Tc.colors.danger)
                    PositionTile("Pending yield", PreviewData.User.LP_PENDING, "est. $1.31 / day", Tc.colors.successSubtle, Tc.colors.success)
                    PositionTile("SBT stake locked", "$50", "30-day unlock delay", Tc.colors.surface)
                }
            }

            // ── Stat chips ───────────────────────────────────────────────────
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TcStatChip("Rep score", PreviewData.User.SCORE.toString(), sub = PreviewData.User.TIER.label)
                TcStatChip("Credit used", "57.6%", sub = "$2,880 of $5,000")
                TcStatChip("Health", "Good", valueTone = TcTone.SUCCESS, sub = "No defaults · 8 repaid")
                TcStatChip("Urgent", "1 loan", sub = "Grace · 1d left", emphasised = true)
                TcStatChip("Next limit up", "42d", sub = "Gold · 60-day lockup")
            }

            // ── Grace period alert ───────────────────────────────────────────
            TcAlertBanner(
                title = "Loan #39 is in grace period.",
                body = "Expires May 24 (1 day). Repay $492.40 to avoid −200 pts and a 12-month credit freeze.",
                tone = TcTone.WARNING,
                action = { PillButton("Repay now", TcTone.WARNING, filled = true) { nav.toLoan("#39") } },
            )

            // ── Borrow positions ─────────────────────────────────────────────
            TcCard {
                TcCardHeader("Borrow positions", note = "2 open · 8 historical")
                TcGap(12.dp)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PreviewData.loans.take(2).forEach { loan -> LoanRow(loan, nav) }
                }
                TcGap(14.dp)
                Text("HISTORICAL LOANS", style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                TcGap(12.dp)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PreviewData.loans.drop(2).forEach { loan -> LoanRow(loan, nav) }
                }
                TcGap(12.dp)
                TcSectionLink("View all ${PreviewData.User.LOANS_TOTAL} loans") { nav.toOverflow(OverflowDestination.HISTORY) }
            }

            // ── Net position over time ───────────────────────────────────────
            TcCard {
                TcCardHeader("Net position over time", note = "30 days")
                TcGap(12.dp)
                Box {
                    TcAreaChart(
                        net = PreviewScreens.netSeries,
                        lp = PreviewScreens.lpValueSeries,
                        debt = PreviewScreens.debtValueSeries,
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
                    subtitle = "10B LP shares · ${PreviewData.User.LP_POOL_SHARE} of pool",
                    icon = "▤",
                    tone = TcTone.SUCCESS,
                    trailingPrimary = "$10,416.66",
                    trailingPrimaryTone = TcTone.NEUTRAL,
                    trailingSecondary = "+$416.66 since deposit",
                )
                TcGap(13.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PositionTile("Net APY", "4.76%", null, Tc.colors.surface, Tc.colors.success, Modifier.weight(1f))
                    PositionTile("Daily yield", "$1.31", null, Tc.colors.surface, modifier = Modifier.weight(1f))
                    PositionTile("Pending", PreviewData.User.LP_PENDING, null, Tc.colors.surface, modifier = Modifier.weight(1f))
                }
                TcGap(13.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TcOutlineButton(
                        "Withdraw",
                        { nav.openSheet(TxSheetState.WithdrawConfirm(PreviewData.User.LP_VALUE, PreviewData.User.LP_SHARES)) },
                        Modifier.weight(1f),
                    )
                    TcButton("Deposit more", { nav.toTab(TopLevelTab.LEND) }, Modifier.weight(1f), tone = TcTone.SUCCESS)
                }
            }

            // ── Reputation snapshot ──────────────────────────────────────────
            TcCard {
                TcCardHeader("Reputation snapshot")
                TcGap(14.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    TcArcGauge(
                        score = PreviewData.User.SCORE,
                        size = 104.dp,
                        strokeWidth = 10.dp,
                        showIndicator = false,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                PreviewData.User.SCORE.toString(),
                                style = Tc.type.tileValue,
                                color = Tc.colors.ink,
                            )
                            Text("out of 1,000", style = Tc.type.micro, color = Tc.colors.inkTertiary)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text("To Platinum", style = Tc.type.caption, color = Tc.colors.inkSecondary)
                            Text(
                                "+${PreviewData.User.POINTS_TO_NEXT} pts needed",
                                style = Tc.type.numericCaption,
                                color = Tc.colors.brand,
                            )
                        }
                        TcGradientRail(fraction = 0.945f, height = 6.dp, showMarker = false)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            TcTierChip(PreviewData.User.TIER, compact = true)
                            Text(
                                "30d change +${PreviewData.User.CHANGE_30D} pts",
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
                    PreviewScreens.reputationSnapshotBars.forEach { (label, points, magnitude) ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, style = Tc.type.caption, color = Tc.colors.ink, modifier = Modifier.width(112.dp))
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
                    PreviewScreens.portfolioActivity.forEach { item ->
                        TcIconRow(
                            title = item.title,
                            subtitle = item.sub,
                            icon = item.icon,
                            tone = item.tone,
                            trailingPrimary = item.amount,
                            trailingPrimaryTone = item.tone,
                            trailingTertiary = item.ago,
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
private fun LoanRow(loan: PreviewData.Loan, nav: ScreenNav) {
    val tone = when (loan.state) {
        PreviewData.LoanState.ACTIVE -> TcTone.SUCCESS
        PreviewData.LoanState.GRACE -> TcTone.WARNING
        PreviewData.LoanState.REPAID -> TcTone.NEUTRAL
        PreviewData.LoanState.DEFAULTED, PreviewData.LoanState.LIQUIDATED -> TcTone.DANGER
    }
    val label = when (loan.state) {
        PreviewData.LoanState.ACTIVE -> "Active"
        PreviewData.LoanState.GRACE -> "Grace period"
        PreviewData.LoanState.REPAID -> "Repaid"
        PreviewData.LoanState.DEFAULTED -> "Defaulted"
        PreviewData.LoanState.LIQUIDATED -> "Liquidated"
    }
    TcLoanCard(
        id = loan.id,
        state = label,
        stateTone = tone,
        meta = loan.meta,
        principal = loan.principal,
        trailing = loan.trailing,
        repaidFraction = loan.repaidBps / 10_000f,
        interest = loan.interest.takeIf { it != "$0" },
        scoreDelta = loan.scoreDelta,
        onClick = { nav.toLoan(loan.id) },
    )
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
                if (filled) Modifier
                else Modifier.border(
                    BorderStroke(1.dp, fg.copy(alpha = 0.4f)),
                    shape,
                ),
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
