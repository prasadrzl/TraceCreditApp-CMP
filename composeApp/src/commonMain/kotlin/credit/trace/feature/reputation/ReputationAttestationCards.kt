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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.domain.model.Attestation
import credit.trace.domain.model.AttestationStatus
import credit.trace.domain.model.DecayEntry
import credit.trace.feature.ago
import credit.trace.feature.longDate
import credit.trace.feature.shortDate
import credit.trace.feature.signedPoints
import credit.trace.resources.*
import credit.trace.ui.TcScreenBody
import org.jetbrains.compose.resources.stringResource

/**
 * The Attestations and Decay tabs.
 *
 * Kept together because they are two views of the same thing — which sources vouch for a score,
 * and how long that vouching lasts — and they share the status vocabulary below.
 */
@Composable
internal fun AttestationsSection(attestations: List<Attestation>) = TcScreenBody {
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
internal fun DecaySection(schedule: List<DecayEntry>) = TcScreenBody {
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
