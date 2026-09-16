package credit.trace.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * The most repeated row in the app — live activity, score signals, recent events, transaction
 * history, portfolio activity, onboarding next-steps.
 *
 * Tinted circle, title, mono sub-line, then a right column that stacks up to three values
 * (amount / resulting score / relative time), which is what the design does everywhere.
 */
@Composable
fun TcIconRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: String = "",
    tone: TcTone = TcTone.NEUTRAL,
    trailingPrimary: String? = null,
    trailingPrimaryTone: TcTone? = null,
    trailingSecondary: String? = null,
    trailingTertiary: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val (fg, bg) = tone.toneColors()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier.size(Tc.dimens.rowIconSize).clip(CircleShape).background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Text(icon, style = Tc.type.caption, color = fg, textAlign = TextAlign.Center)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = Tc.type.body.copy(fontWeight = MediumWeight), color = Tc.colors.ink)
            Text(subtitle, style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            trailingPrimary?.let {
                Text(
                    it,
                    style = Tc.type.numericBody.copy(fontWeight = SemiBoldWeight),
                    color = (trailingPrimaryTone ?: tone).toneColors().first,
                )
            }
            trailingSecondary?.let {
                Text(it, style = Tc.type.numericMicro, color = Tc.colors.inkSecondary)
            }
            trailingTertiary?.let {
                Text(it, style = Tc.type.micro, color = Tc.colors.inkTertiary)
            }
        }
    }
}

private val MediumWeight = androidx.compose.ui.text.font.FontWeight.Medium
private val SemiBoldWeight = androidx.compose.ui.text.font.FontWeight.SemiBold

/** Foreground and tint for a semantic tone — `(fg, bg)`. Public: screens tint icons with it. */
@Composable
fun TcTone.toneColors(): Pair<Color, Color> = when (this) {
    TcTone.NEUTRAL -> Tc.colors.inkSecondary to Tc.colors.surface
    TcTone.BRAND -> Tc.colors.brand to Tc.colors.brandSubtle
    TcTone.SUCCESS -> Tc.colors.success to Tc.colors.successSubtle
    TcTone.WARNING -> Tc.colors.warning to Tc.colors.warningSubtle
    TcTone.DANGER -> Tc.colors.danger to Tc.colors.dangerSubtle
}

/**
 * Signal breakdown row — icon, label, magnitude bar, signed points.
 *
 * The bar is scaled against the largest absolute contribution rather than the total, so a −50
 * penalty reads as visually significant next to +310 instead of collapsing to a sliver.
 */
@Composable
fun TcSignalBar(
    label: String,
    points: Int,
    magnitude: Float,
    modifier: Modifier = Modifier,
    icon: String = "",
    barColor: Color = Tc.colors.success,
) {
    val positive = points >= 0
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(Tc.dimens.rowIconSize).clip(CircleShape)
                .background(if (positive) Tc.colors.successSubtle else Tc.colors.dangerSubtle),
            contentAlignment = Alignment.Center,
        ) {
            Text(icon, style = Tc.type.caption, color = if (positive) Tc.colors.success else Tc.colors.danger)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, style = Tc.type.body.copy(fontWeight = MediumWeight), color = Tc.colors.ink)
            TcProgressRail(
                progress = magnitude,
                height = 4.dp,
                fill = if (positive) barColor else Tc.colors.danger,
            )
        }
        Text(
            text = (if (positive) "+" else "−") + kotlin.math.abs(points).toString(),
            style = Tc.type.numericBody.copy(fontWeight = SemiBoldWeight),
            color = if (positive) Tc.colors.success else Tc.colors.danger,
            textAlign = TextAlign.End,
            modifier = Modifier.width(52.dp),
        )
    }
}

/** Loan card — Portfolio and History. Grace period gets the amber treatment. */
@Composable
fun TcLoanCard(
    id: String,
    state: String,
    stateTone: TcTone,
    meta: String,
    principal: String,
    trailing: String,
    repaidFraction: Float,
    modifier: Modifier = Modifier,
    interest: String? = null,
    scoreDelta: Int? = null,
    onClick: (() -> Unit)? = null,
) {
    val urgent = stateTone == TcTone.WARNING
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (urgent) Tc.colors.warningSubtle else Tc.colors.card)
            .border(
                BorderStroke(Tc.dimens.hairline, if (urgent) Tc.colors.warning.copy(alpha = 0.3f) else Tc.colors.line),
                shape,
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Loan $id", style = Tc.type.numericEmphasis, color = Tc.colors.ink)
            TcStateChip(state, stateTone)
            Spacer(Modifier.weight(1f))
            Text(
                trailing,
                style = Tc.type.numericMicro,
                color = if (urgent) Tc.colors.warning else Tc.colors.inkSecondary,
            )
        }
        Text(
            meta,
            style = Tc.type.numericMicro,
            color = if (urgent) Tc.colors.warning else Tc.colors.inkTertiary,
        )
        TcProgressRail(
            progress = repaidFraction,
            height = 5.dp,
            fill = when {
                urgent -> Tc.colors.warning
                repaidFraction >= 1f -> Tc.colors.success
                else -> Tc.colors.brand
            },
            track = if (urgent) Tc.colors.warning.copy(alpha = 0.18f) else Tc.colors.surface,
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "${(repaidFraction * 100).toInt()}% repaid",
                    style = Tc.type.micro,
                    color = if (urgent) Tc.colors.warning else Tc.colors.inkTertiary,
                )
                scoreDelta?.let {
                    Text(
                        (if (it >= 0) "+$it" else "−${kotlin.math.abs(it)}") + " pts",
                        style = Tc.type.numericMicro.copy(fontWeight = SemiBoldWeight),
                        color = if (it >= 0) Tc.colors.success else Tc.colors.danger,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(principal, style = Tc.type.tileValue, color = Tc.colors.ink)
                interest?.let {
                    Text("+$it interest", style = Tc.type.micro, color = Tc.colors.inkTertiary)
                }
            }
        }
    }
}

/** Pill in a horizontally scrolling row — Markets, History, Portfolio stat strips. */
@Composable
fun TcStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
    valueTone: TcTone = TcTone.NEUTRAL,
    emphasised: Boolean = false,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .clip(shape)
            .background(if (emphasised) Tc.colors.warningSubtle else Tc.colors.card)
            .border(
                BorderStroke(
                    Tc.dimens.hairline,
                    if (emphasised) Tc.colors.warning.copy(alpha = 0.25f) else Tc.colors.line,
                ),
                shape,
            )
            .padding(horizontal = 13.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = Tc.type.micro,
            color = if (emphasised) Tc.colors.warning else Tc.colors.inkSecondary,
        )
        Text(
            value,
            style = Tc.type.numericCaption.copy(fontWeight = SemiBoldWeight),
            color = if (emphasised) {
                Tc.colors.warning
            } else {
                valueTone.toneColors().first
                    .takeIf { valueTone != TcTone.NEUTRAL } ?: Tc.colors.ink
            },
        )
        sub?.let { Text(it, style = Tc.type.micro, color = Tc.colors.inkTertiary) }
    }
}

/** Section footer link — "View all activity", "View all 10 loans". */
@Composable
fun TcSectionLink(
    label: String,
    modifier: Modifier = Modifier,
    tone: TcTone = TcTone.BRAND,
    onClick: () -> Unit = {},
) {
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
        // The whole strip below the rule is the target, not just the glyphs — a 19dp line of
        // text is roughly a third of the platform minimum and misses far more often than it hits.
        TcTapTarget(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Tc.dimens.radiusInset),
        ) {
            Text(
                label,
                style = Tc.type.body.copy(fontWeight = SemiBoldWeight),
                color = tone.toneColors().first,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Card header — title left, muted note right. */
@Composable
fun TcCardHeader(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = Tc.type.sectionTitle, color = Tc.colors.ink)
        if (trailing != null) {
            trailing()
        } else {
            note?.let { Text(it, style = Tc.type.numericMicro, color = Tc.colors.inkTertiary) }
        }
    }
}
