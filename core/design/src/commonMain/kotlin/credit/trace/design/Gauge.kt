package credit.trace.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * The reputation arc — a 240° gauge whose fill runs through the five tier colours.
 *
 * The design draws this as four SVG arcs each carrying a linear gradient between adjacent tier
 * colours. Compose has no equivalent of a gradient that follows a stroke, and `sweepGradient`
 * starts at 3 o'clock rather than the arc's own origin, so this walks the arc in short segments
 * and interpolates the colour per segment. Visually identical, and it keeps the tier stops exactly
 * where the design puts them.
 *
 * Used at three sizes: 260dp hero (Reputation), 104dp snapshot (Portfolio), 56dp (success sheet).
 */
@Composable
fun TcArcGauge(
    score: Int,
    modifier: Modifier = Modifier,
    size: Dp = 260.dp,
    strokeWidth: Dp = 16.dp,
    maxScore: Int = 1000,
    showIndicator: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val colors = Tc.colors
    val track = colors.surface
    val stops = listOf(
        colors.bronze.dot,
        colors.silver.dot,
        colors.gold.dot,
        colors.platinum.dot,
        colors.diamond.dot,
    )
    val progress = (score.toFloat() / maxScore).coerceIn(0f, 1f)

    // A 150°→30° arc reaches only 0.75 of the way down its bounding square, so a square box
    // leaves a visible gap beneath it. Crop the box and nudge the label back onto the arc's centre.
    Box(
        modifier.width(size).height(size * 0.80f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.width(size).height(size).align(Alignment.TopCenter)) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(inset, inset)

            // 150° → 30°, sweeping clockwise through the top. Compose measures from 3 o'clock.
            val start = START_ANGLE
            val total = SWEEP_ANGLE

            drawArc(
                color = track,
                startAngle = start,
                sweepAngle = total,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            if (progress > 0f) {
                val filled = total * progress
                val steps = (filled / 2f).toInt().coerceAtLeast(1)
                val step = filled / steps
                repeat(steps) { i ->
                    val t = if (steps == 1) 0f else i / (steps - 1f)
                    drawArc(
                        color = tierLerp(stops, t * progress),
                        startAngle = start + step * i,
                        // Overlap by a hair so antialiasing does not leave seams between segments.
                        sweepAngle = step + 0.6f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(
                            width = stroke,
                            cap = if (i == 0) StrokeCap.Round else StrokeCap.Butt,
                        ),
                    )
                }

                if (showIndicator) {
                    val angle = (start + filled) * PI_OVER_180
                    val r = (arcSize.minDimension) / 2f
                    val cx = this.size.width / 2f + cos(angle) * r
                    val cy = this.size.height / 2f + sin(angle) * r
                    drawCircle(Color.White, radius = stroke * 0.5f, center = Offset(cx, cy))
                    drawCircle(
                        color = colors.ink,
                        radius = stroke * 0.5f,
                        center = Offset(cx, cy),
                        style = Stroke(width = stroke * 0.16f),
                    )
                }
            }
        }
        Box(
            Modifier.offset(y = size * 0.08f),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

private const val START_ANGLE = 150f
private const val SWEEP_ANGLE = 240f
private const val PI_OVER_180 = 0.017453292f

/** Position [t] (0..1) across the five tier colours. */
private fun tierLerp(stops: List<Color>, t: Float): Color {
    if (t <= 0f) return stops.first()
    if (t >= 1f) return stops.last()
    val scaled = t * (stops.size - 1)
    val i = scaled.toInt().coerceIn(0, stops.size - 2)
    return lerp(stops[i], stops[i + 1], scaled - i)
}
