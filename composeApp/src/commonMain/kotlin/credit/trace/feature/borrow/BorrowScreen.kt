package credit.trace.feature.borrow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.nav.ScreenNav
import credit.trace.nav.TopLevelTab
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcTopBar

/**
 * Borrow — the primary money flow, so it gets the strongest hierarchy.
 *
 * The web page is a three-column grid. Here the credit headline leads, the amount field follows
 * immediately, and everything explanatory drops below the fold under "Why this limit?". Active
 * loans are *not* duplicated — Portfolio owns that list and this links to it.
 */
@Composable
fun BorrowScreen(modifier: Modifier = Modifier, nav: ScreenNav = ScreenNav()) {
    val available = 2120.0
    val presetAmounts = listOf("250", "500", "1000", available.toInt().toString())

    var amount by remember { mutableStateOf("500") }
    var whyExpanded by remember { mutableStateOf(true) }

    val preset = presetAmounts.indexOf(amount)
    val amountValue = amount.toDoubleOrNull() ?: 0.0
    val overLimit = amountValue > available
    val interest = amountValue * 0.14 * 30 / 365

    Column(modifier.verticalScroll(rememberScrollState())) {
        TcTopBar(
            title = "Borrow",
            subtitle = "Your on-chain reputation unlocks your credit line",
            actions = { Text("⋯", style = Tc.type.sectionTitle, color = Tc.colors.inkSecondary) },
        )

        TcScreenBody {
            // ── Credit headline — the hero ───────────────────────────────────
            TcCard {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
                    Column {
                        Text(
                            PreviewData.User.CREDIT_AVAILABLE,
                            style = Tc.type.heroPrimary,
                            color = Tc.colors.ink,
                        )
                        Text("available to borrow", style = Tc.type.caption, color = Tc.colors.inkSecondary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("14.0% APR", style = Tc.type.tileValue, color = Tc.colors.brand)
                        Text("Gold tier rate", style = Tc.type.micro, color = Tc.colors.inkTertiary)
                    }
                }
                TcGap(14.dp)
                TcProgressRail(PreviewData.User.CREDIT_USED_BPS / 10_000f, height = 8.dp)
                TcGap(7.dp)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("${PreviewData.User.CREDIT_USED} used", style = Tc.type.numericMicro, color = Tc.colors.inkSecondary)
                    Text("${PreviewData.User.CREDIT_LIMIT} limit", style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
                }
                TcGap(14.dp)
                TcInsetPanel {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
                        Text("24H RATE LIMIT", style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                        Text(
                            "${PreviewData.User.RATE_LIMIT_USED} / ${PreviewData.User.RATE_LIMIT_TOTAL}",
                            style = Tc.type.numericBody,
                            color = Tc.colors.ink,
                        )
                    }
                    TcProgressRail(0.20f, height = 5.dp)
                    Text(
                        "resets in ${PreviewData.User.RATE_LIMIT_RESET}",
                        style = Tc.type.numericMicro,
                        color = Tc.colors.inkTertiary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    )
                }
            }

            // ── New borrow ───────────────────────────────────────────────────
            TcCard {
                TcCardHeader("New borrow")
                TcGap(12.dp)
                Text("Amount", style = Tc.type.caption, color = Tc.colors.inkSecondary)
                TcGap(6.dp)
                TcAmountField(
                    value = amount,
                    onValueChange = { amount = it },
                    error = if (overLimit) "Exceeds available credit of ${PreviewData.User.CREDIT_AVAILABLE}" else null,
                )
                TcGap(12.dp)
                TcPresetChips(
                    PreviewScreens.borrowPresets,
                    selectedIndex = preset,
                    onSelect = { amount = presetAmounts[it] },
                )
                TcGap(12.dp)
                if (amountValue > 0 && !overLimit) TcInsetPanel {
                    TcKeyValueRow("Principal", money(amountValue))
                    TcKeyValueRow("Interest (30 days · 14%)", money(interest))
                    Box(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                        Box(
                            Modifier.fillMaxWidth().size(Tc.dimens.hairline)
                                .background(Tc.colors.line),
                        )
                    }
                    TcKeyValueRow("Total due", money(amountValue + interest))
                    TcKeyValueRow("Deadline", PreviewData.Accrual.DEADLINE)
                    TcKeyValueRow("Grace period", "+7 days after deadline")
                }
            }

            // ── Why this limit? ──────────────────────────────────────────────
            TcCard {
                TcDisclosureHeader("Why this limit?", whyExpanded, onToggle = { whyExpanded = !whyExpanded })
                if (whyExpanded) {
                    TcGap(14.dp)
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TcArcGauge(score = PreviewData.User.SCORE, size = 240.dp) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    PreviewData.User.SCORE.toString(),
                                    style = Tc.type.heroPrimary,
                                    color = Tc.colors.ink,
                                )
                                Text("out of 1,000", style = Tc.type.caption, color = Tc.colors.inkTertiary)
                                TcGap(8.dp)
                                TcTierChip(PreviewData.User.TIER)
                            }
                        }
                    }
                    TcGap(14.dp)
                    Tier.entries.forEach { tier -> TierRow(tier) }
                    TcGap(12.dp)
                    TcInsetPanel {
                        Text(
                            "Next tier unlocks $25,000 at 10% APR. " +
                                "Need +${PreviewData.User.POINTS_TO_NEXT} pts for Platinum.",
                            style = Tc.type.caption,
                            color = Tc.colors.inkSecondary,
                        )
                    }
                    TcGap(14.dp)
                    TcCardHeader("Recent score signals", note = "last 30 days")
                    TcGap(12.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PreviewScreens.recentSignals.forEach { signal ->
                            TcIconRow(
                                title = signal.label,
                                subtitle = signal.sub,
                                icon = signal.icon,
                                tone = signal.tone,
                                trailingPrimary = points(signal.points),
                                trailingPrimaryTone = if (signal.points >= 0) TcTone.SUCCESS else TcTone.DANGER,
                            )
                        }
                    }
                }
            }

            // Portfolio owns the loan list; linking beats duplicating it.
            // Portfolio owns the loan list; this links rather than duplicating it.
            TcCard(onClick = { nav.toTab(TopLevelTab.PORTFOLIO) }) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(
                        "View your 2 active loans",
                        style = Tc.type.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                        color = Tc.colors.brand,
                    )
                    Text("→", style = Tc.type.body, color = Tc.colors.brand)
                }
            }
        }
    }
}

@Composable
private fun TierRow(tier: Tier) {
    val current = tier == PreviewData.User.TIER
    val locked = tier.ordinal > PreviewData.User.TIER.ordinal
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (current) Tc.colors.brandSubtle else androidx.compose.ui.graphics.Color.Transparent)
            .padding(horizontal = if (current) 10.dp else 0.dp, vertical = 8.dp)
            .alpha(if (locked) 0.4f else 1f),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(Tc.colors.tier(tier).dot))
        Text(
            tier.label,
            style = if (current) Tc.type.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) else Tc.type.body,
            color = Tc.colors.ink,
            modifier = Modifier.weight(1f),
        )
        if (current) {
            Text("← you are here", style = Tc.type.chip, color = Tc.colors.brand)
            Spacer(Modifier.size(8.dp))
        }
        Text(
            "${tier.range.first}–${tier.range.last}",
            style = Tc.type.numericMicro,
            color = if (current) Tc.colors.ink else Tc.colors.inkTertiary,
        )
    }
}

private fun money(value: Double): String {
    val whole = value.toLong()
    val cents = ((value - whole) * 100).toLong().let { if (it < 0) -it else it }
    val grouped = whole.toString().reversed().chunked(3).joinToString(",").reversed()
    return "$$grouped.${cents.toString().padStart(2, '0')}"
}

internal fun points(value: Int): String =
    (if (value >= 0) "+" else "−") + kotlin.math.abs(value) + " pts"
