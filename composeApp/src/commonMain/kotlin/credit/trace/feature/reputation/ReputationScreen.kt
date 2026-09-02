package credit.trace.feature.reputation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.nav.OverflowDestination
import credit.trace.nav.ScreenNav
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcTopBar

/**
 * Reputation — the product's central idea, and the longest screen in the app.
 *
 * Stacked naively this would be a 4,000pt scroll, so it is split behind a sticky sub-tab bar.
 * Each section is its own composable and shares components with Score history, which reuses the
 * trend chart and signal breakdown verbatim.
 */
@Composable
fun ReputationScreen(modifier: Modifier = Modifier, nav: ScreenNav = ScreenNav()) {
    var tab by remember { mutableIntStateOf(0) }

    Column(modifier) {
        TcTopBar(title = "Reputation")
        TcSubTabBar(PreviewScreens.reputationTabs, tab, { tab = it })

        Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 16.dp)) {
            when (tab) {
                0 -> ScoreSection()
                1 -> SignalsSection(nav)
                2 -> AttestationsSection()
                else -> DecaySection()
            }
        }
    }
}

// ── Score ─────────────────────────────────────────────────────────────────────

@Composable
private fun ScoreSection() = TcScreenBody {
    TcCard {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TcArcGauge(score = PreviewData.User.SCORE, size = 260.dp) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        PreviewData.User.SCORE.toString(),
                        style = Tc.type.gaugeValue,
                        color = Tc.colors.ink,
                    )
                    Text("out of 1,000", style = Tc.type.caption, color = Tc.colors.inkTertiary)
                    TcGap(8.dp)
                    TcTierChip(PreviewData.User.TIER)
                }
            }
        }
        TcGap(14.dp)
        Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
        TcGap(12.dp)
        Row(Modifier.fillMaxWidth()) {
            Tier.entries.forEach { tier -> TierPip(tier, Modifier.weight(1f)) }
        }
    }

    TcCard {
        TcCardHeader("Progress to Platinum") {
            Text(
                "+${PreviewData.User.POINTS_TO_NEXT} pts needed",
                style = Tc.type.numericBody,
                color = Tc.colors.brand,
            )
        }
        TcGap(12.dp)
        // 590 sits between Gold's 401 and Platinum's 601 — 94.5% of the way through the tier.
        TcGradientRail(fraction = 0.945f)
        TcGap(8.dp)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text("Gold · 401", style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
            Text("You · ${PreviewData.User.SCORE}", style = Tc.type.numericMicro, color = Tc.colors.ink)
            Text("Platinum · 601", style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
        }
        TcGap(12.dp)
        TcTripleStat(
            listOf(
                "Unlocks" to "$25,000",
                "Rate" to "10% APR",
                "Lockup" to "30 days",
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
                    PreviewData.User.SCORE.toString(),
                    style = Tc.type.tileValue,
                    color = Tc.colors.brand,
                )
                Text("SCORE", style = Tc.type.microLabel, color = Tc.colors.brand)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Soulbound Token", style = Tc.type.sectionTitle, color = Tc.colors.ink)
                TcStateChip("Non-transferable · ERC-5192", TcTone.BRAND)
                Text(
                    PreviewData.User.ADDRESS_SHORT,
                    style = Tc.type.numericCaption,
                    color = Tc.colors.inkSecondary,
                )
            }
        }
        TcGap(12.dp)
        Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
        TcGap(12.dp)
        TcKeyValueRow("Token ID", PreviewData.User.SBT_TOKEN_ID)
        TcGap(9.dp)
        TcKeyValueRow("Minted", PreviewData.User.SBT_MINTED)
        TcGap(9.dp)
        TcKeyValueRow("Stake locked", PreviewData.User.SBT_STAKE)
        TcGap(9.dp)
        TcKeyValueRow("Status", "Active", valueColor = Tc.colors.success)
        TcGap(9.dp)
        TcKeyValueRow("Frozen", "No")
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
            TcKeyValueRow("Current tier", "", trailing = { TcTierChip(PreviewData.User.TIER, compact = true) })
            TcKeyValueRow("Credit limit", PreviewData.User.CREDIT_LIMIT)
            TcKeyValueRow("Used", PreviewData.User.CREDIT_USED, valueColor = Tc.colors.warning)
            TcKeyValueRow("Available", PreviewData.User.CREDIT_AVAILABLE)
            TcKeyValueRow("Interest rate", "14% APR")
            TcKeyValueRow("Limit increase", "In ${PreviewData.User.LIMIT_INCREASE_DAYS} days")
            TcKeyValueRow("Active loans", "2")
            TcKeyValueRow(
                "Loans repaid",
                "${PreviewData.User.LOANS_REPAID_ON_TIME} on time",
                valueColor = Tc.colors.success,
            )
            TcKeyValueRow("Defaults", PreviewData.User.DEFAULTS.toString())
            TcKeyValueRow("Last activity", "2d ago")
        }
        TcGap(12.dp)
        TcInsetPanel(background = Tc.colors.brandSubtle) {
            Text("SBT PROTECTION", style = Tc.type.microLabel, color = Tc.colors.brand)
            TcKeyValueRow("Guardian set", "3-of-5 multisig")
            TcKeyValueRow("Stake vault", "50 USDC locked")
            TcKeyValueRow("Unlock delay", "30 days")
        }
    }
}

@Composable
private fun TierPip(tier: Tier, modifier: Modifier = Modifier) {
    val current = tier == PreviewData.User.TIER
    val passed = tier.ordinal < PreviewData.User.TIER.ordinal
    val locked = tier.ordinal > PreviewData.User.TIER.ordinal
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
private fun SignalsSection(nav: ScreenNav) = TcScreenBody {
    TcCard {
        TcCardHeader("Score history", note = "30 days")
        TcGap(12.dp)
        TcLineChart(PreviewScreens.scoreHistory, height = 150.dp)
        TcGap(8.dp)
        TcAxisLabels(listOf("D-29", "Today"))
        TcGap(12.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallTile("30d change", "+${PreviewData.User.CHANGE_30D} pts", Modifier.weight(1f), Tc.colors.success)
            SmallTile("Peak score", PreviewData.User.PEAK_SCORE.toString(), Modifier.weight(1f))
            SmallTile("Signals", PreviewData.User.SIGNAL_COUNT.toString(), Modifier.weight(1f))
        }
    }

    TcCard {
        TcCardHeader("Signal breakdown", note = "log₂ gain curve")
        TcGap(14.dp)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PreviewData.signalBreakdown.forEach { signal ->
                TcSignalBar(
                    label = signal.label,
                    points = signal.points,
                    magnitude = signal.magnitudeBps / 10_000f,
                    icon = if (signal.points >= 0) "✓" else "!",
                )
            }
        }
        TcGap(12.dp)
        Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
        TcGap(12.dp)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Net score", style = Tc.type.emphasis, color = Tc.colors.ink)
            Text("${PreviewData.User.NET_SIGNAL_POINTS} pts", style = Tc.type.tileValue, color = Tc.colors.ink)
        }
        Text(
            "Base ${PreviewData.User.BASE_SCORE} + current tier bonus = ${PreviewData.User.SCORE} displayed",
            style = Tc.type.numericMicro,
            color = Tc.colors.inkTertiary,
        )
    }

    TcCard {
        TcCardHeader("Recent events")
        TcGap(14.dp)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            PreviewScreens.scoreEvents.forEach { event ->
                TcIconRow(
                    title = event.title,
                    subtitle = event.sub,
                    icon = event.icon,
                    tone = event.tone,
                    trailingPrimary = credit.trace.feature.borrow.points(event.points),
                    trailingPrimaryTone = if (event.points >= 0) TcTone.SUCCESS else TcTone.DANGER,
                    trailingSecondary = "→ ${event.resulting}",
                    trailingTertiary = event.ago,
                )
            }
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
private fun AttestationsSection() = TcScreenBody {
    TcCard {
        TcCardHeader("Attestation sources") {
            TcStateChip("Quorum: 3-of-5", TcTone.BRAND)
        }
        TcGap(14.dp)
        PreviewScreens.attestations.forEachIndexed { index, source ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                        .background(source.tone.toneColors().second),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("◈", style = Tc.type.caption, color = source.tone.toneColors().first)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(source.name, style = Tc.type.emphasis, color = Tc.colors.ink)
                    Text(source.sub, style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
                    source.attested?.takeIf { it > 0 || source.quorum > 0 }?.let { count ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                repeat(source.quorum) { i ->
                                    Box(
                                        Modifier.size(7.dp).clip(CircleShape).background(
                                            if (i < count) source.tone.toneColors().first
                                            else Tc.colors.line,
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
                TcStateChip(source.status, source.tone)
            }
            if (index != PreviewScreens.attestations.lastIndex) {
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
private fun DecaySection() = TcScreenBody {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("Signal decay schedule", style = Tc.type.sectionTitle, color = Tc.colors.ink)
        Text("Active penalties and expiries", style = Tc.type.caption, color = Tc.colors.inkSecondary)
    }

    // The web version is a four-column table; at 390pt each entry becomes its own card.
    PreviewScreens.decaySchedule.forEach { item ->
        TcCard(
            background = if (item.atRisk) Tc.colors.warningSubtle else Tc.colors.card,
            border = if (item.atRisk) Tc.colors.warning.copy(alpha = 0.22f) else Tc.colors.line,
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(item.signal, style = Tc.type.emphasis, color = Tc.colors.ink)
                    if (item.atRisk) TcStateChip("at risk", TcTone.WARNING)
                }
                Text(
                    credit.trace.feature.borrow.points(item.points),
                    style = Tc.type.numericEmphasis,
                    color = if (item.points >= 0) Tc.colors.success else Tc.colors.danger,
                )
            }
            TcGap(7.dp)
            Text(
                item.window,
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
            item.note?.let {
                TcGap(8.dp)
                Text(it, style = Tc.type.caption, color = Tc.colors.inkSecondary)
            }
        }
    }
}
