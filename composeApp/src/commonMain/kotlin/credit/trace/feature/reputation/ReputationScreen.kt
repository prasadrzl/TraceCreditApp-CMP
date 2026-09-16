package credit.trace.feature.reputation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.design.Tc
import credit.trace.design.TcArcGauge
import credit.trace.design.TcAxisLabels
import credit.trace.design.TcCard
import credit.trace.design.TcCardHeader
import credit.trace.design.TcGap
import credit.trace.design.TcGradientRail
import credit.trace.design.TcIconRow
import credit.trace.design.TcInsetPanel
import credit.trace.design.TcKeyValueRow
import credit.trace.design.TcLineChart
import credit.trace.design.TcProgressRail
import credit.trace.design.TcSectionLink
import credit.trace.design.TcSignalBar
import credit.trace.design.TcStateChip
import credit.trace.design.TcSubTabBar
import credit.trace.design.TcTierChip
import credit.trace.design.TcTone
import credit.trace.design.TcTripleStat
import credit.trace.design.toneColors
import credit.trace.domain.model.Attestation
import credit.trace.domain.model.AttestationStatus
import credit.trace.domain.model.DecayEntry
import credit.trace.domain.model.SbtToken
import credit.trace.domain.model.ScoreEvent
import credit.trace.domain.model.Tier
import credit.trace.feature.UiState
import credit.trace.feature.ago
import credit.trace.feature.bpsPercent
import credit.trace.feature.glyph
import credit.trace.feature.longDate
import credit.trace.feature.shortDate
import credit.trace.feature.signedPoints
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.feature.toChartPoints
import credit.trace.feature.tone
import credit.trace.feature.whole
import credit.trace.nav.OverflowDestination
import credit.trace.nav.ScreenNav
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcTopBar
import org.koin.compose.viewmodel.koinViewModel

/**
 * Reputation — the product's central idea, and the longest screen in the app.
 *
 * Stacked naively this would be a 4,000pt scroll, so it is split behind a sticky sub-tab bar.
 * Each section is its own composable and shares components with Score history, which reuses the
 * trend chart and signal breakdown verbatim.
 */
@Composable
fun ReputationScreen(
    modifier: Modifier = Modifier,
    nav: ScreenNav = ScreenNav(),
    viewModel: ReputationViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tab by viewModel.tab.collectAsStateWithLifecycle()

    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier) { viewModel.onEvent(ReputationEvent.Refresh) }
        is UiState.Content<ReputationUiState> ->
            ReputationContent(s.data, tab, viewModel::onEvent, nav, modifier)
    }
}

@Composable
fun ReputationContent(
    state: ReputationUiState,
    tab: Int,
    onEvent: (ReputationEvent) -> Unit,
    nav: ScreenNav = ScreenNav(),
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        TcTopBar(title = "Reputation")
        TcSubTabBar(reputationTabs, tab, { onEvent(ReputationEvent.SelectTab(it)) })

        Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 16.dp)) {
            when (tab) {
                0 -> ScoreSection(state)
                1 -> SignalsSection(state, nav)
                2 -> AttestationsSection(state.attestations)
                else -> DecaySection(state.decay)
            }
        }
    }
}

/** Sub-tab labels — UI copy, so they live with the screen rather than in the domain. */
private val reputationTabs = listOf("Score", "Signals", "Attestations", "Decay")

// ── Score ─────────────────────────────────────────────────────────────────────

@Composable
private fun ScoreSection(state: ReputationUiState) = TcScreenBody {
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
                    Text("out of 1,000", style = Tc.type.caption, color = Tc.colors.inkTertiary)
                    TcGap(8.dp)
                    TcTierChip(state.reputation.tier)
                }
            }
        }
        TcGap(14.dp)
        Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
        TcGap(12.dp)
        Row(Modifier.fillMaxWidth()) {
            Tier.entries.forEach { tier -> TierPip(tier, state.reputation.tier, Modifier.weight(1f)) }
        }
    }

    TcCard {
        TcCardHeader("Progress to ${state.reputation.tier.next?.label ?: "the top"}") {
            Text(
                "+${state.reputation.pointsToNextTier} pts needed",
                style = Tc.type.numericBody,
                color = Tc.colors.brand,
            )
        }
        TcGap(12.dp)
        // How far through the current tier the score sits — derived, so it cannot drift from it.
        TcGradientRail(fraction = state.reputation.tierProgress)
        TcGap(8.dp)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            val tier = state.reputation.tier
            Text("${tier.label} · ${tier.range.first}", style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
            Text("You · ${state.reputation.score}", style = Tc.type.numericMicro, color = Tc.colors.ink)
            tier.next?.let {
                Text("${it.label} · ${it.range.first}", style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
            }
        }
        TcGap(12.dp)
        TcTripleStat(
            listOf(
                "Unlocks" to (state.nextTierTerms?.creditLimit?.whole() ?: "—"),
                "Rate" to (state.nextTierTerms?.interestRateBps?.bpsPercent(decimals = 0)?.plus(" APR") ?: "—"),
                "Lockup" to "${state.reputation.sbt.unlockDelayDays} days",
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
                Text("SCORE", style = Tc.type.microLabel, color = Tc.colors.brand)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Soulbound Token", style = Tc.type.sectionTitle, color = Tc.colors.ink)
                TcStateChip("Non-transferable · ERC-5192", TcTone.BRAND)
                Text(
                    state.reputation.wallet.short(),
                    style = Tc.type.numericCaption,
                    color = Tc.colors.inkSecondary,
                )
            }
        }
        TcGap(12.dp)
        Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
        TcGap(12.dp)
        TcKeyValueRow("Token ID", state.reputation.sbt.tokenId ?: "\u2014")
        TcGap(9.dp)
        TcKeyValueRow("Minted", state.reputation.sbt.mintedLabel())
        TcGap(9.dp)
        TcKeyValueRow("Stake locked", state.reputation.sbt.stake.whole() + " USDC")
        TcGap(9.dp)
        TcKeyValueRow(
            "Status",
            if (state.reputation.sbt.frozen) "Frozen" else "Active",
            valueColor = if (state.reputation.sbt.frozen) Tc.colors.danger else Tc.colors.success,
        )
        TcGap(9.dp)
        TcKeyValueRow("Frozen", if (state.reputation.sbt.frozen) "Yes" else "No")
        TcGap(14.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(Tc.dimens.radiusCard))
                .background(Tc.colors.dangerSubtle),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Request SBT freeze",
                style = Tc.type.body.copy(fontWeight = FontWeight.SemiBold),
                color = Tc.colors.danger,
            )
        }
    }

    // ── Credit snapshot ──────────────────────────────────────────────────────
    TcCard {
        TcCardHeader("Credit snapshot")
        TcGap(12.dp)
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            TcKeyValueRow("Current tier", "", trailing = { TcTierChip(state.reputation.tier, compact = true) })
            TcKeyValueRow("Credit limit", state.credit.limit.whole())
            TcKeyValueRow("Used", state.credit.used.whole(), valueColor = Tc.colors.warning)
            TcKeyValueRow("Available", state.credit.available.whole())
            TcKeyValueRow("Interest rate", state.credit.interestRateBps.bpsPercent(decimals = 0) + " APR")
            TcKeyValueRow("Limit increase", "In ${state.credit.limitIncreaseDays} days")
            TcKeyValueRow("Active loans", state.reputation.history.activeLoans.toString())
            TcKeyValueRow(
                "Loans repaid",
                "${state.reputation.history.repaidOnTime} on time",
                valueColor = Tc.colors.success,
            )
            TcKeyValueRow("Defaults", state.reputation.history.defaults.toString())
            TcKeyValueRow("Last activity", state.reputation.history.lastActivityAt?.ago() ?: "\u2014")
        }
        TcGap(12.dp)
        TcInsetPanel(background = Tc.colors.brandSubtle) {
            Text("SBT PROTECTION", style = Tc.type.microLabel, color = Tc.colors.brand)
            TcKeyValueRow("Guardian set", state.reputation.sbt.guardianSet)
            TcKeyValueRow("Stake vault", state.reputation.sbt.stake.whole() + " USDC locked")
            TcKeyValueRow("Unlock delay", "${state.reputation.sbt.unlockDelayDays} days")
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
                if (passed) "✓" else tier.label.take(1),
                style = Tc.type.chip,
                color = if (passed || current) Tc.colors.card else Tc.colors.tier(tier).onSubtle,
            )
        }
        Text(
            tier.label,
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
private fun SignalsSection(state: ReputationUiState, nav: ScreenNav) = TcScreenBody {
    TcCard {
        TcCardHeader("Score history", note = "30 days")
        TcGap(12.dp)
        TcLineChart(state.history.toChartPoints(), height = 150.dp)
        TcGap(8.dp)
        TcAxisLabels(listOf("D-29", "Today"))
        TcGap(12.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallTile("30d change", state.reputation.change30d.signedPoints(), Modifier.weight(1f), Tc.colors.success)
            SmallTile("Peak score", state.reputation.peakScore.toString(), Modifier.weight(1f))
            SmallTile("Signals", state.reputation.signalCount.toString(), Modifier.weight(1f))
        }
    }

    TcCard {
        TcCardHeader("Signal breakdown", note = "log₂ gain curve")
        TcGap(14.dp)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            state.reputation.signals.forEach { signal ->
                TcSignalBar(
                    label = signal.label,
                    points = signal.points,
                    magnitude = signal.magnitude,
                    icon = if (signal.points >= 0) "✓" else "!",
                )
            }
        }
        TcGap(12.dp)
        Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
        TcGap(12.dp)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Net score", style = Tc.type.emphasis, color = Tc.colors.ink)
            Text("${state.reputation.netSignalPoints} pts", style = Tc.type.tileValue, color = Tc.colors.ink)
        }
        Text(
            "Base ${state.reputation.baseScore} + current tier bonus = ${state.reputation.score} displayed",
            style = Tc.type.numericMicro,
            color = Tc.colors.inkTertiary,
        )
    }

    TcCard {
        TcCardHeader("Recent events")
        TcGap(14.dp)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            state.events.take(4).forEach { event -> ScoreEventRow(event) }
        }
        TcGap(12.dp)
        TcSectionLink("View all ScoreUpdated events") { nav.toOverflow(OverflowDestination.SCORE_HISTORY) }
    }
}

@Composable
private fun SmallTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = Tc.colors.ink,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(Tc.dimens.radiusInset))
            .background(Tc.colors.surface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(label.uppercase(), style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
        Text(value, style = Tc.type.tileValue, color = valueColor)
    }
}

// ── Attestations ──────────────────────────────────────────────────────────────

@Composable
private fun AttestationsSection(attestations: List<Attestation>) = TcScreenBody {
    TcCard {
        TcCardHeader("Attestation sources") {
            TcStateChip("Quorum: 3-of-5", TcTone.BRAND)
        }
        TcGap(14.dp)
        attestations.forEachIndexed { index, source ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                        .background(source.status.tone().toneColors().second),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("◈", style = Tc.type.caption, color = source.status.tone().toneColors().first)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(source.source, style = Tc.type.emphasis, color = Tc.colors.ink)
                    Text(source.detail(), style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
                    source.attested?.takeIf { it > 0 || source.quorum > 0 }?.let { count ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                repeat(source.quorum) { i ->
                                    Box(
                                        Modifier.size(7.dp).clip(CircleShape).background(
                                            if (i < count) {
                                                source.status.tone().toneColors().first
                                            } else {
                                                Tc.colors.line
                                            },
                                        ),
                                    )
                                }
                            }
                            Text(
                                "$count/${source.quorum} attested",
                                style = Tc.type.micro,
                                color = Tc.colors.inkSecondary,
                            )
                        }
                    }
                }
                TcStateChip(source.status.label(), source.status.tone())
            }
            if (index != attestations.lastIndex) {
                TcGap(14.dp)
                Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
                TcGap(14.dp)
            }
        }
    }

    TcInsetPanel(background = Tc.colors.brandSubtle) {
        Text(
            "Three of five sources must attest before a signal counts toward your score. " +
                "Adding ENS raises your quorum coverage.",
            style = Tc.type.caption,
            color = Tc.colors.inkSecondary,
        )
    }
}

// ── Decay ─────────────────────────────────────────────────────────────────────

@Composable
private fun DecaySection(schedule: List<DecayEntry>) = TcScreenBody {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("Signal decay schedule", style = Tc.type.sectionTitle, color = Tc.colors.ink)
        Text("Active penalties and expiries", style = Tc.type.caption, color = Tc.colors.inkSecondary)
    }

    // The web version is a four-column table; at 390pt each entry becomes its own card.
    schedule.forEach { item ->
        TcCard(
            background = if (item.atRisk) Tc.colors.warningSubtle else Tc.colors.card,
            border = if (item.atRisk) Tc.colors.warning.copy(alpha = 0.22f) else Tc.colors.line,
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(item.signal, style = Tc.type.emphasis, color = Tc.colors.ink)
                    if (item.atRisk) TcStateChip("at risk", TcTone.WARNING)
                }
                Text(
                    item.points.signedPoints(),
                    style = Tc.type.numericEmphasis,
                    color = if (item.points >= 0) Tc.colors.success else Tc.colors.danger,
                )
            }
            TcGap(7.dp)
            Text(
                "${item.startsAt.longDate()} \u2192 ${item.endsAt.longDate()} \u00b7 ${item.windowMonths()} mo",
                style = Tc.type.numericMicro,
                color = if (item.atRisk) Tc.colors.warning else Tc.colors.inkTertiary,
            )
            TcGap(7.dp)
            TcProgressRail(
                progress = item.elapsed,
                height = 4.dp,
                fill = when {
                    item.atRisk -> Tc.colors.warning
                    item.points >= 0 -> Tc.colors.success
                    else -> Tc.colors.danger
                },
                track = if (item.atRisk) Tc.colors.warning.copy(alpha = 0.18f) else Tc.colors.surface,
            )
            if (item.atRisk && item.points > 0) {
                TcGap(8.dp)
                Text(
                    "Re-attest before ${item.endsAt.shortDate()} to keep these points. " +
                        "Expiry removes ${item.points.signedPoints()} from your score.",
                    style = Tc.type.caption,
                    color = Tc.colors.inkSecondary,
                )
            }
        }
    }
}

// ── Presentation mapping ──────────────────────────────────────────────────────
// Domain states become labels and tones here, at the UI edge. `AttestationStatus.EXPIRING` is a
// protocol fact; that it reads "Expiring soon" in amber is a design decision, and keeping the two
// apart is what lets the copy change without touching the model.

@Composable
private fun ScoreEventRow(event: ScoreEvent) {
    TcIconRow(
        title = event.title,
        subtitle = event.detail,
        icon = event.kind.glyph(),
        tone = event.kind.tone(),
        trailingPrimary = event.points.signedPoints(),
        trailingPrimaryTone = if (event.points >= 0) TcTone.SUCCESS else TcTone.DANGER,
        trailingSecondary = "→ ${event.resultingScore}",
        trailingTertiary = event.occurredAt.ago(),
    )
}

private fun SbtToken.mintedLabel(): String = when {
    !minted -> "Not minted"
    mintedAt != null -> mintedAt!!.longDate()
    else -> "Minted"
}

/** "Last signal: 2d ago · 3 signals" */
private fun Attestation.detail(): String = when {
    lastSignalAt == null -> "No signals yet"
    attested == null -> "Last signal: ${lastSignalAt!!.ago()}"
    else -> "Last attestation: ${lastSignalAt!!.ago()} · $attested signals"
}

private fun DecayEntry.windowMonths(): Int = ((endsAt - startsAt).inWholeDays / 30).toInt().coerceAtLeast(1)

private fun AttestationStatus.label(): String = when (this) {
    AttestationStatus.ACTIVE -> "Active"
    AttestationStatus.EXPIRING -> "Expiring soon"
    AttestationStatus.ABSENT -> "Not attested"
}

private fun AttestationStatus.tone(): TcTone = when (this) {
    AttestationStatus.ACTIVE -> TcTone.SUCCESS
    AttestationStatus.EXPIRING -> TcTone.WARNING
    AttestationStatus.ABSENT -> TcTone.NEUTRAL
}
