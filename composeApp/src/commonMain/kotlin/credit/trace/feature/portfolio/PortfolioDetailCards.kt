package credit.trace.feature.portfolio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import credit.trace.design.Tc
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
import credit.trace.design.TcTapTarget
import credit.trace.design.TcTierChip
import credit.trace.design.TcTone
import credit.trace.design.toneColors
import credit.trace.domain.model.Loan
import credit.trace.feature.ago
import credit.trace.feature.amountLabel
import credit.trace.feature.bpsPercent
import credit.trace.feature.detail
import credit.trace.feature.glyph
import credit.trace.feature.money
import credit.trace.feature.now
import credit.trace.feature.percent
import credit.trace.feature.shortDate
import credit.trace.feature.signed
import credit.trace.feature.signedPoints
import credit.trace.feature.title
import credit.trace.feature.tone
import credit.trace.feature.tx.TxSheetState
import credit.trace.nav.OverflowDestination
import credit.trace.nav.ScreenNav
import credit.trace.nav.TopLevelTab
import credit.trace.resources.*
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/**
 * The cards below the fold: history, lending and reputation, plus the pieces they share.
 */
@Composable
internal fun NetPositionChartCard(state: PortfolioUiState, nav: ScreenNav) {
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
}

@Composable
internal fun LpPositionCard(state: PortfolioUiState, nav: ScreenNav) {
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
}

@Composable
internal fun ReputationSnapshotCard(state: PortfolioUiState, nav: ScreenNav) {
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
}

@Composable
internal fun RecentActivityCard(state: PortfolioUiState, nav: ScreenNav) {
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

@Composable
internal fun PositionTile(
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
internal fun PillButton(label: String, tone: TcTone, filled: Boolean, onClick: () -> Unit = {}) {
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
internal fun Loan.graceBody(): String {
    val days = remaining(now())?.inWholeDays
    return when {
        days == null || days == 0L -> stringResource(Res.string.portfolio_grace_body_today, outstanding.money())
        days > 0 -> stringResource(Res.string.portfolio_grace_body_in, days, outstanding.money())
        else -> stringResource(Res.string.portfolio_grace_body_overdue, abs(days), outstanding.money())
    }
}
