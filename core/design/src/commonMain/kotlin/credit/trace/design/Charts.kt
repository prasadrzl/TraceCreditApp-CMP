package credit.trace.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The chart kit.
 *
 * Recharts covers seven shapes across the design set, all simple — grouped bars, line, area,
 * histogram, stacked bar, arc, rail. Drawing them on Canvas is a few hundred lines total and gives
 * exact control over the hairline-and-tabular-numeral aesthetic; a charting library would cost
 * more in theme-fighting than it saves.
 *
 * Hover has no touch equivalent, so charts that carried a Recharts tooltip get [TcScrubReadout]
 * instead — a pinned callout rather than something that only appears on pointer-over.
 */

/** Two series side by side per slot — borrow vs repay, daily yield vs borrow volume. */
@Composable
fun TcGroupedBars(
    series: List<Pair<Float, Float>>,
    modifier: Modifier = Modifier,
    height: Dp = 120.dp,
    firstColor: Color = Tc.colors.brand,
    secondColor: Color = Tc.colors.success,
) {
    Canvas(modifier.fillMaxWidth().height(height)) {
        if (series.isEmpty()) return@Canvas
        val slot = size.width / series.size
        val gap = slot * 0.18f
        val barWidth = ((slot - gap) / 2f).coerceAtLeast(1f)
        val radius = androidx.compose.ui.geometry.CornerRadius(barWidth * 0.18f)

        series.forEachIndexed { index, (a, b) ->
            val x = slot * index
            listOf(a to firstColor, b to secondColor).forEachIndexed { i, (value, color) ->
                val h = (size.height * value.coerceIn(0f, 1f)).coerceAtLeast(1f)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x + i * barWidth, size.height - h),
                    size = Size(barWidth * 0.92f, h),
                    cornerRadius = radius,
                )
            }
        }
    }
}

/** A point on a line chart, plus how it should be marked. */
data class ChartPoint(
    val value: Float,
    val marker: MarkerStyle = MarkerStyle.NONE,
)

enum class MarkerStyle { NONE, HOLLOW, DANGER, CURRENT }

/**
 * Score history / trend line.
 *
 * Markers carry meaning rather than decoration: hollow is a routine score event, red is a penalty,
 * filled brand is the latest value — the same encoding the design uses.
 */
@Composable
fun TcLineChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp,
    lineColor: Color = Tc.colors.brand,
    gridLines: Int = 3,
) {
    val grid = Tc.colors.line
    val danger = Tc.colors.danger
    val card = Tc.colors.card
    Canvas(modifier.fillMaxWidth().height(height)) {
        if (points.size < 2) return@Canvas
        val min = points.minOf { it.value }
        val max = points.maxOf { it.value }
        val span = (max - min).takeIf { it > 0.0001f } ?: 1f
        val stepX = size.width / (points.size - 1)
        fun y(v: Float) = size.height - ((v - min) / span) * size.height

        repeat(gridLines) { i ->
            val gy = size.height * i / (gridLines - 1).coerceAtLeast(1)
            drawLine(grid, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
        }

        val path = Path().apply {
            points.forEachIndexed { i, p ->
                if (i == 0) moveTo(0f, y(p.value)) else lineTo(stepX * i, y(p.value))
            }
        }
        drawPath(path, lineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

        points.forEachIndexed { i, p ->
            val c = Offset(stepX * i, y(p.value))
            when (p.marker) {
                MarkerStyle.NONE -> Unit
                MarkerStyle.HOLLOW -> {
                    drawCircle(card, 3.5.dp.toPx(), c)
                    drawCircle(lineColor, 3.5.dp.toPx(), c, style = Stroke(2f))
                }
                MarkerStyle.DANGER -> drawCircle(danger, 4.dp.toPx(), c)
                MarkerStyle.CURRENT -> drawCircle(lineColor, 4.5.dp.toPx(), c)
            }
        }
    }
}

/** Multi-series area — Portfolio's LP value / debt / net. */
@Composable
fun TcAreaChart(
    net: List<Float>,
    lp: List<Float>,
    debt: List<Float>,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp,
) {
    val c = Tc.colors
    Canvas(modifier.fillMaxWidth().height(height)) {
        val all = net + lp + debt
        if (all.size < 3) return@Canvas
        val min = all.min()
        val max = all.max()
        val span = (max - min).takeIf { it > 0.0001f } ?: 1f
        fun y(v: Float) = size.height - ((v - min) / span) * size.height
        fun stepX(count: Int) = size.width / (count - 1).coerceAtLeast(1)

        // Net, as a filled area — the headline series.
        val sx = stepX(net.size)
        val area = Path().apply {
            moveTo(0f, size.height)
            net.forEachIndexed { i, v -> lineTo(sx * i, y(v)) }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(area, c.brand.copy(alpha = 0.16f))

        fun line(values: List<Float>, color: Color, width: Float, dashed: Boolean = false) {
            val s = stepX(values.size)
            val path = Path().apply {
                values.forEachIndexed { i, v -> if (i == 0) moveTo(0f, y(v)) else lineTo(s * i, y(v)) }
            }
            drawPath(
                path,
                color,
                style = Stroke(
                    width = width,
                    cap = StrokeCap.Round,
                    pathEffect = if (dashed) {
                        androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 7f))
                    } else null,
                ),
            )
        }

        line(lp, c.success, 2.dp.toPx())
        line(debt, c.danger, 1.6.dp.toPx(), dashed = true)
        line(net, c.brand, 2.dp.toPx())
    }
}

/** Chart legend entry. */
@Composable
fun TcLegend(items: List<Pair<String, Color>>, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        items.forEach { (label, color) ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(9.dp).clip(RoundedCornerShape(2.dp)).background(color))
                Text(label, style = Tc.type.micro, color = Tc.colors.inkSecondary)
            }
        }
    }
}

/**
 * The dark callout that replaces every Recharts hover tooltip.
 *
 * Pinned rather than transient: on a phone there is no pointer-over, so the reading has to be
 * visible without interaction and move under the user's finger when they scrub.
 */
@Composable
fun TcScrubReadout(
    caption: String,
    value: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Tc.colors.ink)
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(caption, style = Tc.type.numericMicro, color = Tc.colors.ground.copy(alpha = 0.65f))
        Text(value, style = Tc.type.numericCaption, color = Tc.colors.ground)
        detail?.let { Text(it, style = Tc.type.micro, color = Tc.colors.success) }
    }
}

/** X-axis tick row, thinned to the labels the design keeps. */
@Composable
fun TcAxisLabels(labels: List<String>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        labels.forEach { Text(it, style = Tc.type.micro, color = Tc.colors.inkTertiary) }
    }
}
