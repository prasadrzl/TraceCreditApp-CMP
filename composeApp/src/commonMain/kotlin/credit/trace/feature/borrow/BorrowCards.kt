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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.domain.model.Tier
import credit.trace.domain.usecase.BorrowRejection
import credit.trace.feature.bpsPercent
import credit.trace.feature.glyph
import credit.trace.feature.longDate
import credit.trace.feature.money
import credit.trace.feature.signedPoints
import credit.trace.feature.tone
import credit.trace.feature.untilLabel
import credit.trace.feature.whole
import credit.trace.nav.ScreenNav
import credit.trace.nav.TopLevelTab
import credit.trace.resources.*
import org.jetbrains.compose.resources.stringResource

// The borrow form and the cards that explain the limit behind it.

// ── Credit headline — the hero ───────────────────────────────────

@Composable
internal fun CreditHeadlineCard(state: BorrowUiState) {
    TcCard {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
            Column {
                Text(
                    state.credit.available.whole(),
                    style = Tc.type.heroPrimary,
                    color = Tc.colors.ink,
                )
                Text(
                    stringResource(Res.string.borrow_available_to_borrow),
                    style = Tc.type.caption,
                    color = Tc.colors.inkSecondary,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    stringResource(Res.string.borrow_apr, state.credit.interestRateBps.bpsPercent()),
                    style = Tc.type.tileValue,
                    color = Tc.colors.brand,
                )
                Text(
                    stringResource(Res.string.borrow_tier_rate, state.credit.tier.protocolName),
                    style = Tc.type.micro,
                    color = Tc.colors.inkTertiary,
                )
            }
        }
        TcGap(Tc.dimens.sectionGap)
        TcProgressRail(state.credit.usedFraction, height = 8.dp)
        TcGap(7.dp)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(
                stringResource(Res.string.borrow_used, state.credit.used.whole()),
                style = Tc.type.numericMicro,
                color = Tc.colors.inkSecondary,
            )
            Text(
                stringResource(Res.string.borrow_limit, state.credit.limit.whole()),
                style = Tc.type.numericMicro,
                color = Tc.colors.inkTertiary,
            )
        }
        TcGap(Tc.dimens.sectionGap)
        TcInsetPanel {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
                Text(
                    stringResource(Res.string.borrow_rate_limit_caps),
                    style = Tc.type.microLabel,
                    color = Tc.colors.inkTertiary,
                )
                Text(
                    "${state.rateLimit.used.whole()} / ${state.rateLimit.dailyLimit.whole()}",
                    style = Tc.type.numericBody,
                    color = Tc.colors.ink,
                )
            }
            TcProgressRail(state.rateLimit.usedFraction, height = 5.dp)
            Text(
                state.rateLimit.resetsAt?.let { stringResource(Res.string.borrow_resets_in, it.untilLabel()) }
                    ?: stringResource(Res.string.borrow_rolling_window),
                style = Tc.type.numericMicro,
                color = Tc.colors.inkTertiary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
            )
        }
    }
}

// ── New borrow ───────────────────────────────────────────────────

@Composable
internal fun NewBorrowCard(
    state: BorrowUiState,
    amount: String,
    amountValue: Double,
    interest: Double,
    preset: Int,
    error: String?,
    onEvent: (BorrowEvent) -> Unit,
) {
    TcCard {
        TcCardHeader(stringResource(Res.string.borrow_new_borrow))
        TcGap(Tc.dimens.cardGap)
        Text(stringResource(Res.string.label_amount), style = Tc.type.caption, color = Tc.colors.inkSecondary)
        TcGap(6.dp)
        TcAmountField(
            value = amount,
            onValueChange = { onEvent(BorrowEvent.AmountChanged(it)) },
            error = error,
        )
        TcGap(Tc.dimens.cardGap)
        TcPresetChips(
            borrowPresets.map { it.label ?: stringResource(Res.string.borrow_preset_max) },
            selectedIndex = preset,
            onSelect = { onEvent(BorrowEvent.PresetSelected(it)) },
        )
        TcGap(Tc.dimens.cardGap)
        if (amountValue > 0 && error == null) {
            TcInsetPanel {
                TcKeyValueRow(stringResource(Res.string.label_principal), money(amountValue))
                TcKeyValueRow(
                    stringResource(Res.string.borrow_interest_row, state.credit.interestRateBps.bpsPercent()),
                    money(interest),
                )
                Box(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                    Box(
                        Modifier.fillMaxWidth().size(Tc.dimens.hairline)
                            .background(Tc.colors.line),
                    )
                }
                TcKeyValueRow(stringResource(Res.string.label_total_due), money(amountValue + interest))
                TcKeyValueRow(
                    stringResource(Res.string.label_deadline),
                    state.credit.nextDeadline?.longDate() ?: "\u2014",
                )
                TcKeyValueRow(
                    stringResource(Res.string.label_grace_period),
                    stringResource(Res.string.borrow_grace_after_deadline),
                )
            }
        }
    }
}

// ── Why this limit? ──────────────────────────────────────────────

@Composable
internal fun WhyThisLimitCard(
    state: BorrowUiState,
    whyExpanded: Boolean,
    onEvent: (BorrowEvent) -> Unit,
    nav: ScreenNav,
) {
    TcCard {
        TcDisclosureHeader(stringResource(Res.string.borrow_why_this_limit), whyExpanded, onToggle = {
            onEvent(BorrowEvent.ToggleTerms)
        })
        if (whyExpanded) {
            TcGap(Tc.dimens.sectionGap)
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
                        Text(
                            stringResource(Res.string.borrow_out_of_1000),
                            style = Tc.type.caption,
                            color = Tc.colors.inkTertiary,
                        )
                        TcGap(8.dp)
                        TcTierChip(state.reputation.tier)
                    }
                }
            }
            TcGap(Tc.dimens.sectionGap)
            Tier.entries.forEach { tier -> TierRow(tier, state.reputation.tier) }
            TcGap(Tc.dimens.cardGap)
            TcInsetPanel {
                Text(
                    state.reputation.tier.next?.let {
                        stringResource(
                            Res.string.borrow_next_tier_note,
                            state.reputation.pointsToNextTier,
                            it.protocolName,
                        )
                    } ?: stringResource(Res.string.borrow_top_tier_note),
                    style = Tc.type.caption,
                    color = Tc.colors.inkSecondary,
                )
            }
            TcGap(Tc.dimens.sectionGap)
            TcCardHeader(
                stringResource(Res.string.borrow_recent_signals),
                note = stringResource(Res.string.borrow_last_30_days),
            )
            TcGap(Tc.dimens.cardGap)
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
                stringResource(Res.string.borrow_view_active_loans),
                style = Tc.type.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                color = Tc.colors.brand,
            )
            Text("→", style = Tc.type.body, color = Tc.colors.brand)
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
            tier.protocolName,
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
            Text(stringResource(Res.string.borrow_you_are_here), style = Tc.type.chip, color = Tc.colors.brand)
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
internal data class BorrowPreset(val label: String?, val amount: String)

internal val borrowPresets = listOf(
    BorrowPreset("$250", "250"),
    BorrowPreset("$500", "500"),
    BorrowPreset("$1,000", "1000"),
    BorrowPreset(null, "max"),
)

/** The rule is domain's; how it reads is the screen's. */
@Composable
internal fun BorrowRejection.readable(): String = when (this) {
    BorrowRejection.ZeroOrLess -> stringResource(Res.string.borrow_error_zero)
    BorrowRejection.CreditFrozen -> stringResource(Res.string.borrow_error_frozen)
    is BorrowRejection.AboveCredit -> stringResource(Res.string.borrow_error_above_credit, available.whole())
    is BorrowRejection.AboveRateLimit ->
        resetsAt
            ?.let { stringResource(Res.string.borrow_error_rate_limit_resets, remaining.whole(), it.untilLabel()) }
            ?: stringResource(Res.string.borrow_error_rate_limit, remaining.whole())
}
