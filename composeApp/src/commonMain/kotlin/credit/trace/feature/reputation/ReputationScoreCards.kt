package credit.trace.feature.reputation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.domain.model.SbtToken
import credit.trace.domain.model.Tier
import credit.trace.feature.ago
import credit.trace.feature.bpsPercent
import credit.trace.feature.longDate
import credit.trace.feature.whole
import credit.trace.resources.*
import credit.trace.ui.TcScreenBody
import org.jetbrains.compose.resources.stringResource

/**
 * The Score tab: the gauge, tier progress, the SBT card and the credit snapshot.
 *
 * Split out of [ReputationScreen] for the same reason Portfolio's and Lend's cards were — one
 * 686-line file made the tab dispatch impossible to see among the things it dispatches to.
 */
// ── Score ─────────────────────────────────────────────────────────────────────

@Composable
internal fun ScoreSection(state: ReputationUiState) = TcScreenBody {
    TcCard {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TcArcGauge(score = state.reputation.score, size = 260.dp) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        state.reputation.score.toString(),
                        style = Tc.type.gaugeValue,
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
        Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
        TcGap(Tc.dimens.cardGap)
        Row(Modifier.fillMaxWidth()) {
            Tier.entries.forEach { tier -> TierPip(tier, state.reputation.tier, Modifier.weight(1f)) }
        }
    }

    TcCard {
        TcCardHeader(
            stringResource(
                Res.string.reputation_progress_to,
                state.reputation.tier.next?.protocolName ?: stringResource(Res.string.reputation_the_top),
            ),
        ) {
            Text(
                stringResource(Res.string.reputation_pts_needed, state.reputation.pointsToNextTier),
                style = Tc.type.numericBody,
                color = Tc.colors.brand,
            )
        }
        TcGap(Tc.dimens.cardGap)
        // How far through the current tier the score sits — derived, so it cannot drift from it.
        TcGradientRail(fraction = state.reputation.tierProgress)
        TcGap(8.dp)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            val tier = state.reputation.tier
            Text(
                stringResource(Res.string.reputation_tier_floor, tier.protocolName, tier.range.first),
                style = Tc.type.numericMicro,
                color = Tc.colors.inkTertiary,
            )
            Text(
                stringResource(Res.string.reputation_you_at, state.reputation.score),
                style = Tc.type.numericMicro,
                color = Tc.colors.ink,
            )
            tier.next?.let {
                Text(
                    stringResource(Res.string.reputation_tier_floor, it.protocolName, it.range.first),
                    style = Tc.type.numericMicro,
                    color = Tc.colors.inkTertiary,
                )
            }
        }
        TcGap(Tc.dimens.cardGap)
        TcTripleStat(
            listOf(
                stringResource(Res.string.reputation_unlocks) to (state.nextTierTerms?.creditLimit?.whole() ?: "—"),
                stringResource(Res.string.label_rate) to
                    (
                        state.nextTierTerms?.interestRateBps?.let {
                            stringResource(Res.string.apr_value, it.bpsPercent(decimals = 0))
                        }
                            ?: "—"
                        ),
                stringResource(Res.string.reputation_lockup) to
                    stringResource(Res.string.days_count, state.reputation.sbt.unlockDelayDays),
            ),
        )
    }

    // ── Soulbound token ──────────────────────────────────────────────────────
    TcCard {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Tc.colors.brandSubtle),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    state.reputation.score.toString(),
                    style = Tc.type.tileValue,
                    color = Tc.colors.brand,
                )
                Text(stringResource(Res.string.label_score_caps), style = Tc.type.microLabel, color = Tc.colors.brand)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(Res.string.reputation_soulbound_token),
                    style = Tc.type.sectionTitle,
                    color = Tc.colors.ink,
                )
                TcStateChip(stringResource(Res.string.reputation_non_transferable_chip), TcTone.BRAND)
                Text(
                    state.reputation.wallet.short(),
                    style = Tc.type.numericCaption,
                    color = Tc.colors.inkSecondary,
                )
            }
        }
        TcGap(Tc.dimens.cardGap)
        Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
        TcGap(Tc.dimens.cardGap)
        TcKeyValueRow(stringResource(Res.string.reputation_token_id), state.reputation.sbt.tokenId ?: "\u2014")
        TcGap(9.dp)
        TcKeyValueRow(stringResource(Res.string.reputation_minted), state.reputation.sbt.mintedLabel())
        TcGap(9.dp)
        TcKeyValueRow(
            stringResource(Res.string.reputation_stake_locked),
            stringResource(Res.string.usdc_amount, state.reputation.sbt.stake.whole()),
        )
        TcGap(9.dp)
        TcKeyValueRow(
            stringResource(Res.string.label_status),
            if (state.reputation.sbt.frozen) {
                stringResource(
                    Res.string.reputation_frozen,
                )
            } else {
                stringResource(Res.string.label_active)
            },
            valueColor = if (state.reputation.sbt.frozen) Tc.colors.danger else Tc.colors.success,
        )
        TcGap(9.dp)
        TcKeyValueRow(
            stringResource(Res.string.reputation_frozen),
            if (state.reputation.sbt.frozen) {
                stringResource(
                    Res.string.label_yes,
                )
            } else {
                stringResource(Res.string.label_no)
            },
        )
        TcGap(Tc.dimens.sectionGap)
        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(Tc.dimens.radiusCard))
                .background(Tc.colors.dangerSubtle),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(Res.string.reputation_request_freeze),
                style = Tc.type.body.copy(fontWeight = FontWeight.SemiBold),
                color = Tc.colors.danger,
            )
        }
    }

    // ── Credit snapshot ──────────────────────────────────────────────────────
    TcCard {
        TcCardHeader(stringResource(Res.string.reputation_credit_snapshot))
        TcGap(Tc.dimens.cardGap)
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            TcKeyValueRow(stringResource(Res.string.reputation_current_tier), "", trailing = {
                TcTierChip(state.reputation.tier, compact = true)
            })
            TcKeyValueRow(stringResource(Res.string.reputation_credit_limit), state.credit.limit.whole())
            TcKeyValueRow(
                stringResource(Res.string.label_used),
                state.credit.used.whole(),
                valueColor = Tc.colors.warning,
            )
            TcKeyValueRow(stringResource(Res.string.label_available), state.credit.available.whole())
            TcKeyValueRow(
                stringResource(Res.string.label_interest_rate),
                stringResource(Res.string.apr_value, state.credit.interestRateBps.bpsPercent(decimals = 0)),
            )
            TcKeyValueRow(
                stringResource(Res.string.reputation_limit_increase),
                stringResource(Res.string.reputation_in_days, state.credit.limitIncreaseDays),
            )
            TcKeyValueRow(
                stringResource(Res.string.reputation_active_loans),
                state.reputation.history.activeLoans.toString(),
            )
            TcKeyValueRow(
                stringResource(Res.string.reputation_loans_repaid),
                stringResource(Res.string.reputation_on_time, state.reputation.history.repaidOnTime),
                valueColor = Tc.colors.success,
            )
            TcKeyValueRow(stringResource(Res.string.reputation_defaults), state.reputation.history.defaults.toString())
            TcKeyValueRow(
                stringResource(Res.string.reputation_last_activity),
                state.reputation.history.lastActivityAt?.ago() ?: "\u2014",
            )
        }
        TcGap(Tc.dimens.cardGap)
        TcInsetPanel(background = Tc.colors.brandSubtle) {
            Text(
                stringResource(Res.string.reputation_sbt_protection_caps),
                style = Tc.type.microLabel,
                color = Tc.colors.brand,
            )
            TcKeyValueRow(
                stringResource(Res.string.reputation_guardian_set),
                stringResource(
                    Res.string.reputation_guardian_multisig,
                    state.reputation.sbt.guardianThreshold,
                    state.reputation.sbt.guardianCount,
                ),
            )
            TcKeyValueRow(
                stringResource(Res.string.reputation_stake_vault),
                stringResource(Res.string.reputation_usdc_locked, state.reputation.sbt.stake.whole()),
            )
            TcKeyValueRow("Unlock delay", stringResource(Res.string.days_count, state.reputation.sbt.unlockDelayDays))
        }
    }
}

@Composable
private fun TierPip(tier: Tier, currentTier: Tier, modifier: Modifier = Modifier) {
    val current = tier == currentTier
    val passed = tier.ordinal < currentTier.ordinal
    val locked = tier.ordinal > currentTier.ordinal
    Column(
        modifier.alpha(if (locked) 0.4f else 1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            Modifier
                .size(if (current) 34.dp else 26.dp)
                .clip(CircleShape)
                .background(if (passed || current) Tc.colors.tier(tier).dot else Tc.colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (passed) "✓" else tier.protocolName.take(1),
                style = Tc.type.chip,
                color = if (passed || current) Tc.colors.card else Tc.colors.tier(tier).onSubtle,
            )
        }
        Text(
            tier.protocolName,
            style = Tc.type.micro.copy(fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium),
            color = if (current) Tc.colors.tier(tier).onSubtle else Tc.colors.ink,
            textAlign = TextAlign.Center,
        )
        Text(
            "${tier.range.first}–${tier.range.last}",
            style = Tc.type.micro,
            color = Tc.colors.inkTertiary,
            textAlign = TextAlign.Center,
        )
    }
}

// ── Signals ───────────────────────────────────────────────────────────────────

@Composable
private fun SbtToken.mintedLabel(): String = when {
    !minted -> stringResource(Res.string.reputation_not_minted)
    mintedAt != null -> mintedAt!!.longDate()
    else -> stringResource(Res.string.reputation_minted)
}
