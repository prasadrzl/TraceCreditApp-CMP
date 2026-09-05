package credit.trace.design

import credit.trace.domain.model.Tier
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A labelled threshold on a utilisation rail — KINK · 70%, CAP · 90%. */
data class RailMarker(val fraction: Float, val label: String, val color: Color)

/**
 * Pool utilisation with threshold markers.
 *
 * The markers are the point of this component: a bare percentage does not tell a lender whether
 * the pool is about to cross the kink and reprice. Ticks overshoot the rail vertically so they
 * read as thresholds rather than as part of the fill.
 */
@Composable
fun TcUtilisationRail(
    fraction: Float,
    markers: List<RailMarker>,
    modifier: Modifier = Modifier,
    fill: Color = Tc.colors.brand,
    height: Dp = 10.dp,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.fillMaxWidth().height(height + 10.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(height)
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(50))
                    .background(Tc.colors.surface),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .height(height)
                        .clip(RoundedCornerShape(50))
                        .background(fill),
                )
            }
            markers.forEach { marker ->
                FractionPosition(marker.fraction) {
                    Box(
                        Modifier
                            .width(1.5.dp)
                            .height(height + 10.dp)
                            .background(marker.color),
                    )
                }
            }
        }
        if (markers.isNotEmpty()) {
            Box(Modifier.fillMaxWidth().height(14.dp)) {
                markers.forEachIndexed { index, marker ->
                    // Last label pins to the container edge; the design does the same, and it stops
                    // 70% and 90% labels from crowding each other.
                    val anchor = if (index == markers.lastIndex) Anchor.CONTAINER_END else Anchor.END
                    FractionPosition(marker.fraction, anchor) {
                        Text(
                            marker.label,
                            style = Tc.type.microLabel.copy(letterSpacing = 0.5.sp),
                            color = marker.color,
                        )
                    }
                }
            }
        }
    }
}

private enum class Anchor { CENTER, END, CONTAINER_END }

/**
 * Places content at [fraction] of the parent width.
 *
 * Ticks are centred on their threshold; labels anchor their *right* edge just short of it. With
 * markers only 20% apart, centred labels overlap — "KINK · 70%" and "CAP · 90%" ran together into
 * one unreadable string before this distinction existed.
 */
@Composable
private fun FractionPosition(
    fraction: Float,
    anchor: Anchor = Anchor.CENTER,
    content: @Composable () -> Unit,
) {
    Layout(content = content) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints.copy(minWidth = 0))
        layout(constraints.maxWidth, placeable.height) {
            val at = (constraints.maxWidth * fraction).toInt()
            val target = when (anchor) {
                Anchor.CENTER -> at - placeable.width / 2
                Anchor.END -> at - placeable.width - 4
                Anchor.CONTAINER_END -> constraints.maxWidth - placeable.width
            }
            placeable.place(target.coerceIn(0, constraints.maxWidth - placeable.width), 0)
        }
    }
}

/**
 * Tier-gradient rail with a position marker — "Progress to Platinum".
 *
 * The gradient runs bronze → gold across the filled portion, so the bar itself communicates how
 * far through the tier ladder the score sits, not just a percentage.
 */
@Composable
fun TcGradientRail(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    showMarker: Boolean = true,
) {
    val c = Tc.colors
    Box(modifier.fillMaxWidth().height(height + 6.dp), contentAlignment = Alignment.CenterStart) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(c.surface),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(height)
                    .background(
                        Brush.horizontalGradient(
                            listOf(c.bronze.dot, c.silver.dot, c.gold.dot),
                        ),
                    ),
            )
        }
        if (showMarker) {
            FractionPosition(fraction.coerceIn(0f, 1f)) {
                Box(Modifier.width(2.dp).height(height + 6.dp).background(c.ink))
            }
        }
    }
}

/** Single horizontal bar split into coloured segments — Borrowers by tier, recovery split. */
@Composable
fun TcStackedBar(
    segments: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50)),
    ) {
        segments.forEach { (weight, color) ->
            if (weight > 0f) Box(Modifier.weight(weight).fillMaxWidth().height(height).background(color))
        }
    }
}

/** Three evenly divided figures inside a surface panel — Supplied / Borrowed / Available. */
@Composable
fun TcTripleStat(
    items: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
) {
    TcInsetPanel(modifier) {
        Row(Modifier.fillMaxWidth()) {
            items.forEachIndexed { index, (label, value) ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(label.uppercase(), style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                    Text(value, style = Tc.type.numericEmphasis, color = Tc.colors.ink)
                }
                if (index != items.lastIndex) {
                    Box(Modifier.width(Tc.dimens.hairline).height(34.dp).background(Tc.colors.line))
                }
            }
        }
    }
}

/** Small spacer helper used by screens to keep vertical rhythm explicit. */
@Composable
fun TcGap(height: Dp = 12.dp) = Spacer(Modifier.height(height))
