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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.design.*
import credit.trace.domain.model.Tier
import credit.trace.domain.usecase.BorrowRejection
import credit.trace.feature.UiState
import credit.trace.feature.bpsPercent
import credit.trace.feature.glyph
import credit.trace.feature.longDate
import credit.trace.feature.money
import credit.trace.feature.signedPoints
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.feature.tone
import credit.trace.feature.untilLabel
import credit.trace.feature.whole
import credit.trace.nav.ScreenNav
import credit.trace.nav.TopLevelTab
import credit.trace.ui.TcOverflowAction
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcTopBar
import org.koin.compose.viewmodel.koinViewModel

/**
 * Borrow — the primary money flow, so it gets the strongest hierarchy.
 *
 * The web page is a three-column grid. Here the credit headline leads, the amount field follows
 * immediately, and everything explanatory drops below the fold under "Why this limit?". Active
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

    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier) { viewModel.onEvent(BorrowEvent.Refresh) }
        is UiState.Content<BorrowUiState> -> BorrowContent(
            state = s.data,
            amount = amount,
            error = viewModel.validate(s.data)?.readable(),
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
            title = "Borrow",
            subtitle = "Your on-chain reputation unlocks your credit line",
            actions = { TcOverflowAction {} },
        )

        TcScreenBody {
            // ── Credit headline — the hero ───────────────────────────────────
            TcCard {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
                    Column {
                        Text(
                            state.credit.available.whole(),
                            style = Tc.type.heroPrimary,
                            color = Tc.colors.ink,
                        )
                        Text("available to borrow", style = Tc.type.caption, color = Tc.colors.inkSecondary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            state.credit.interestRateBps.bpsPercent() + " APR",
                            style = Tc.type.tileValue,
                            color = Tc.colors.brand,
                        )
                        Text(
                            "${state.credit.tier.label} tier rate",
                            style = Tc.type.micro,
                            color = Tc.colors.inkTertiary,
                        )
                    }
                }
                TcGap(14.dp)
                TcProgressRail(state.credit.usedFraction, height = 8.dp)
                TcGap(7.dp)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text(
                        "${state.credit.used.whole()} used",
                        style = Tc.type.numericMicro,
                        color = Tc.colors.inkSecondary,
                    )
                    Text(
                        "${state.credit.limit.whole()} limit",
                        style = Tc.type.numericMicro,
                        color = Tc.colors.inkTertiary,
                    )
                }
                TcGap(14.dp)
                TcInsetPanel {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
                        Text("24H RATE LIMIT", style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                        Text(
                            "${state.rateLimit.used.whole()} / ${state.rateLimit.dailyLimit.whole()}",
                            style = Tc.type.numericBody,
                            color = Tc.colors.ink,
                        )
                    }
                    TcProgressRail(state.rateLimit.usedFraction, height = 5.dp)
                    Text(
                        state.rateLimit.resetsAt?.let { "resets in ${it.untilLabel()}" } ?: "rolling 24h window",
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
                    onValueChange = { onEvent(BorrowEvent.AmountChanged(it)) },
                    error = error,
                )
                TcGap(12.dp)
                TcPresetChips(
                    borrowPresets.map { it.label },
                    selectedIndex = preset,
                    onSelect = { onEvent(BorrowEvent.PresetSelected(it)) },
                )
                TcGap(12.dp)
                if (amountValue > 0 && error == null) {
                    TcInsetPanel {
                        TcKeyValueRow("Principal", money(amountValue))
                        TcKeyValueRow(
                            "Interest (30 days · ${state.credit.interestRateBps.bpsPercent()})",
                            money(interest),
                        )
                        Box(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                            Box(
                                Modifier.fillMaxWidth().size(Tc.dimens.hairline)
                                    .background(Tc.colors.line),
                            )
                        }
                        TcKeyValueRow("Total due", money(amountValue + interest))
                        TcKeyValueRow("Deadline", state.credit.nextDeadline?.longDate() ?: "\u2014")
                        TcKeyValueRow("Grace period", "+7 days after deadline")
                    }
                }
            }

            // ── Why this limit? ──────────────────────────────────────────────
            TcCard {
                TcDisclosureHeader("Why this limit?", whyExpanded, onToggle = { onEvent(BorrowEvent.ToggleTerms) })
                if (whyExpanded) {
                    TcGap(14.dp)
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TcArcGauge(score = state.reputation.score, size = 240.dp) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    state.reputation.score.toString(),
                                    style = Tc.type.heroPrimary,
                                    color = Tc.colors.ink,
                                )
                                Text("out of 1,000", style = Tc.type.caption, color = Tc.colors.inkTertiary)
                                TcGap(8.dp)
                                TcTierChip(state.reputation.tier)
                            }
                        }
                    }
                    TcGap(14.dp)
                    Tier.entries.forEach { tier -> TierRow(tier, state.reputation.tier) }
                    TcGap(12.dp)
                    TcInsetPanel {
                        Text(
                            state.nextTierNote,
                            style = Tc.type.caption,
                            color = Tc.colors.inkSecondary,
                        )
                    }
                    TcGap(14.dp)
                    TcCardHeader("Recent score signals", note = "last 30 days")
                    TcGap(12.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        state.reputation.signals.take(4).forEach { signal ->
                            TcIconRow(
                                title = signal.label,
                                subtitle = signal.detail,
                                icon = signal.kind.glyph(),
                                tone = signal.kind.tone(),
                                trailingPrimary = signal.points.signedPoints(),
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
                        "View your active loans",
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
private fun TierRow(tier: Tier, currentTier: Tier) {
    val current = tier == currentTier
    val locked = tier.ordinal > currentTier.ordinal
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
            style = if (current) {
                Tc.type.body.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                )
            } else {
                Tc.type.body
            },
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

/**
 * The quick-amount chips.
 *
 * UI copy, so it lives beside the screen rather than in the domain — the protocol has no opinion
 * about whether $250 is a convenient shortcut. `Max` carries no amount; the ViewModel resolves it
 * against the live credit line.
 */
private data class BorrowPreset(val label: String, val amount: String)

private val borrowPresets = listOf(
    BorrowPreset("$250", "250"),
    BorrowPreset("$500", "500"),
    BorrowPreset("$1,000", "1000"),
    BorrowPreset("Max", "max"),
)

/** The rule is domain's; how it reads is the screen's. */
private fun BorrowRejection.readable(): String = when (this) {
    BorrowRejection.ZeroOrLess -> "Enter an amount above $0"
    BorrowRejection.CreditFrozen -> "Your credit line is frozen"
    is BorrowRejection.AboveCredit -> "Above your available credit of ${available.whole()}"
    is BorrowRejection.AboveRateLimit ->
        "Above today's rate limit — ${remaining.whole()} left" +
            (resetsAt?.let { ", resets in ${it.untilLabel()}" } ?: "")
}
