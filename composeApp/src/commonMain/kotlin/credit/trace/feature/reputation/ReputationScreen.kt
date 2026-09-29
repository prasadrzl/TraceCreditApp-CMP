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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.design.Tc
import credit.trace.design.TcAxisLabels
import credit.trace.design.TcCard
import credit.trace.design.TcCardHeader
import credit.trace.design.TcGap
import credit.trace.design.TcIconRow
import credit.trace.design.TcInsetPanel
import credit.trace.design.TcLineChart
import credit.trace.design.TcProgressRail
import credit.trace.design.TcSectionLink
import credit.trace.design.TcSignalBar
import credit.trace.design.TcStateChip
import credit.trace.design.TcSubTabBar
import credit.trace.design.TcTone
import credit.trace.design.toneColors
import credit.trace.domain.model.Attestation
import credit.trace.domain.model.AttestationStatus
import credit.trace.domain.model.DecayEntry
import credit.trace.domain.model.ScoreEvent
import credit.trace.feature.UiState
import credit.trace.feature.ago
import credit.trace.feature.glyph
import credit.trace.feature.longDate
import credit.trace.feature.shortDate
import credit.trace.feature.signedPoints
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.feature.toChartPoints
import credit.trace.feature.tone
import credit.trace.nav.OverflowDestination
import credit.trace.nav.ScreenNav
import credit.trace.resources.*
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcTopBar
import org.jetbrains.compose.resources.stringResource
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
        TcTopBar(title = stringResource(Res.string.reputation_title))
        TcSubTabBar(reputationTabs.map { stringResource(it) }, tab, { onEvent(ReputationEvent.SelectTab(it)) })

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
private val reputationTabs = listOf(
    Res.string.reputation_tab_score,
    Res.string.reputation_tab_signals,
    Res.string.reputation_tab_attestations,
    Res.string.reputation_tab_decay,
)

@Composable
private fun SignalsSection(state: ReputationUiState, nav: ScreenNav) = TcScreenBody {
    TcCard {
        TcCardHeader(
            stringResource(Res.string.reputation_score_history),
            note = stringResource(Res.string.note_30_days),
        )
        TcGap(Tc.dimens.cardGap)
        TcLineChart(state.history.toChartPoints(), height = 150.dp)
        TcGap(8.dp)
        TcAxisLabels(listOf(stringResource(Res.string.axis_d29), stringResource(Res.string.axis_today)))
        TcGap(Tc.dimens.cardGap)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallTile(
                stringResource(Res.string.reputation_30d_change),
                state.reputation.change30d.signedPoints(),
                Modifier.weight(1f),
                Tc.colors.success,
            )
            SmallTile(
                stringResource(Res.string.reputation_peak_score),
                state.reputation.peakScore.toString(),
                Modifier.weight(1f),
            )
            SmallTile(
                stringResource(Res.string.reputation_tab_signals),
                state.reputation.signalCount.toString(),
                Modifier.weight(1f),
            )
        }
    }

    TcCard {
        TcCardHeader(
            stringResource(Res.string.reputation_signal_breakdown),
            note = stringResource(Res.string.reputation_gain_curve),
        )
        TcGap(Tc.dimens.sectionGap)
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
        TcGap(Tc.dimens.cardGap)
        Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
        TcGap(Tc.dimens.cardGap)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(stringResource(Res.string.reputation_net_score), style = Tc.type.emphasis, color = Tc.colors.ink)
            Text(
                stringResource(Res.string.points_count, state.reputation.netSignalPoints),
                style = Tc.type.tileValue,
                color = Tc.colors.ink,
            )
        }
        Text(
            stringResource(Res.string.reputation_base_note, state.reputation.baseScore, state.reputation.score),
            style = Tc.type.numericMicro,
            color = Tc.colors.inkTertiary,
        )
    }

    TcCard {
        TcCardHeader(stringResource(Res.string.reputation_recent_events))
        TcGap(Tc.dimens.sectionGap)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            state.events.take(4).forEach { event -> ScoreEventRow(event) }
        }
        TcGap(Tc.dimens.cardGap)
        TcSectionLink(stringResource(Res.string.reputation_view_all_events)) {
            nav.toOverflow(OverflowDestination.SCORE_HISTORY)
        }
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
        TcCardHeader(stringResource(Res.string.reputation_attestation_sources)) {
            TcStateChip(stringResource(Res.string.reputation_quorum_chip), TcTone.BRAND)
        }
        TcGap(Tc.dimens.sectionGap)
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
                                stringResource(Res.string.reputation_attested_count, count, source.quorum),
                                style = Tc.type.micro,
                                color = Tc.colors.inkSecondary,
                            )
                        }
                    }
                }
                TcStateChip(source.status.label(), source.status.tone())
            }
            if (index != attestations.lastIndex) {
                TcGap(Tc.dimens.sectionGap)
                Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
                TcGap(Tc.dimens.sectionGap)
            }
        }
    }

    TcInsetPanel(background = Tc.colors.brandSubtle) {
        Text(
            stringResource(Res.string.reputation_quorum_note),
            style = Tc.type.caption,
            color = Tc.colors.inkSecondary,
        )
    }
}

// ── Decay ─────────────────────────────────────────────────────────────────────

@Composable
private fun DecaySection(schedule: List<DecayEntry>) = TcScreenBody {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(stringResource(Res.string.reputation_decay_title), style = Tc.type.sectionTitle, color = Tc.colors.ink)
        Text(
            stringResource(Res.string.reputation_decay_subtitle),
            style = Tc.type.caption,
            color = Tc.colors.inkSecondary,
        )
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
                    if (item.atRisk) TcStateChip(stringResource(Res.string.reputation_at_risk_chip), TcTone.WARNING)
                }
                Text(
                    item.points.signedPoints(),
                    style = Tc.type.numericEmphasis,
                    color = if (item.points >= 0) Tc.colors.success else Tc.colors.danger,
                )
            }
            TcGap(7.dp)
            Text(
                stringResource(
                    Res.string.reputation_decay_window,
                    item.startsAt.longDate(),
                    item.endsAt.longDate(),
                    item.windowMonths(),
                ),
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
                    stringResource(
                        Res.string.reputation_reattest_note,
                        item.endsAt.shortDate(),
                        item.points.signedPoints(),
                    ),
                    style = Tc.type.caption,
                    color = Tc.colors.inkSecondary,
                )
            }
        }
    }
}

// ── Presentation mapping ──────────────────────────────────────────────────────
// Domain states become labels and tones here, at the UI edge. `AttestationStatus.EXPIRING` is a
// protocol fact; that it reads stringResource(Res.string.attestation_expiring) in amber is a design decision, and keeping the two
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
        trailingSecondary = stringResource(Res.string.reputation_resulting_score, event.resultingScore),
        trailingTertiary = event.occurredAt.ago(),
    )
}

/** "Last signal: 2d ago · 3 signals" */
@Composable
private fun Attestation.detail(): String = when {
    lastSignalAt == null -> stringResource(Res.string.reputation_no_signals)
    attested == null -> stringResource(Res.string.reputation_last_signal, lastSignalAt!!.ago())
    else -> stringResource(Res.string.reputation_last_attestation, lastSignalAt!!.ago(), attested!!)
}

private fun DecayEntry.windowMonths(): Int = ((endsAt - startsAt).inWholeDays / 30).toInt().coerceAtLeast(1)

@Composable
private fun AttestationStatus.label(): String = when (this) {
    AttestationStatus.ACTIVE -> stringResource(Res.string.label_active)
    AttestationStatus.EXPIRING -> stringResource(Res.string.attestation_expiring)
    AttestationStatus.ABSENT -> stringResource(Res.string.attestation_not_attested)
}

private fun AttestationStatus.tone(): TcTone = when (this) {
    AttestationStatus.ACTIVE -> TcTone.SUCCESS
    AttestationStatus.EXPIRING -> TcTone.WARNING
    AttestationStatus.ABSENT -> TcTone.NEUTRAL
}
