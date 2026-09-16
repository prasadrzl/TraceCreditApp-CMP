package credit.trace.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** One node of a lifecycle stepper. */
data class LifecycleStep(val label: String, val detail: String = "—", val state: StepState)

enum class StepState { DONE, CURRENT, PENDING }

/**
 * Loan lifecycle: Requested → Active → Grace period → Defaulted → Repaid.
 *
 * Deliberately horizontal. Five nodes fit at 390pt with 10sp labels, and the left-to-right read is
 * what makes the loan's position legible at a glance — rotating it to a vertical list, which is the
 * usual mobile reflex, throws that away.
 */
@Composable
fun TcLifecycleStepper(steps: List<LifecycleStep>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        steps.forEachIndexed { index, step ->
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(Modifier.fillMaxWidth().height(24.dp), contentAlignment = Alignment.Center) {
                    // Connectors are drawn behind the node so the line meets the circle edge.
                    if (index > 0) {
                        Box(
                            Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxWidth(0.5f)
                                .height(2.dp)
                                .background(if (step.state != StepState.PENDING) Tc.colors.success else Tc.colors.line),
                        )
                    }
                    if (index < steps.lastIndex) {
                        Box(
                            Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxWidth(0.5f)
                                .height(2.dp)
                                .background(
                                    if (steps[index + 1].state != StepState.PENDING) {
                                        Tc.colors.success
                                    } else {
                                        Tc.colors.line
                                    },
                                ),
                        )
                    }
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(
                                when (step.state) {
                                    StepState.DONE -> Tc.colors.success
                                    StepState.CURRENT -> Tc.colors.brand
                                    StepState.PENDING -> Tc.colors.card
                                },
                            )
                            .then(
                                if (step.state == StepState.PENDING) {
                                    Modifier.border(BorderStroke(1.5.dp, Tc.colors.line), CircleShape)
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            when (step.state) {
                                StepState.DONE -> "✓"
                                StepState.CURRENT -> "⚡"
                                StepState.PENDING -> "🔒"
                            },
                            style = Tc.type.micro,
                            color = if (step.state == StepState.PENDING) Tc.colors.inkTertiary else Color.White,
                        )
                    }
                }
                Text(
                    step.label,
                    style = Tc.type.micro.copy(
                        fontWeight = if (step.state == StepState.CURRENT) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = when (step.state) {
                        StepState.CURRENT -> Tc.colors.brand
                        StepState.PENDING -> Tc.colors.inkTertiary
                        else -> Tc.colors.ink
                    },
                    textAlign = TextAlign.Center,
                )
                Text(
                    step.detail,
                    style = Tc.type.micro,
                    color = Tc.colors.inkTertiary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Hairline-divided cell grid — Loan detail's interest accrual block.
 *
 * Two columns at 390pt keeps every figure on one line; three would wrap "$2,427.60 USDC".
 */
@Composable
fun TcCellGrid(cells: List<Triple<String, String, Color?>>, modifier: Modifier = Modifier, columns: Int = 2) {
    Column(
        modifier
            .fillMaxWidth()
            .border(BorderStroke(Tc.dimens.hairline, Tc.colors.line), RoundedCornerShape(Tc.dimens.radiusInset))
            .clip(RoundedCornerShape(Tc.dimens.radiusInset)),
    ) {
        cells.chunked(columns).forEachIndexed { rowIndex, row ->
            if (rowIndex > 0) {
                Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                row.forEachIndexed { colIndex, (label, value, tint) ->
                    if (colIndex > 0) {
                        Box(Modifier.width(Tc.dimens.hairline).height(52.dp).background(Tc.colors.line))
                    }
                    Column(
                        Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(label.uppercase(), style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                        Text(value, style = Tc.type.numericEmphasis, color = tint ?: Tc.colors.ink)
                    }
                }
                repeat(columns - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

/** Pinned filter row — History and Score history. */
@Composable
fun TcFilterChipRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val shape = RoundedCornerShape(50)
            Box(
                Modifier
                    .minimumInteractiveComponentSize()
                    .clip(shape)
                    .background(if (selected) Tc.colors.brand else Tc.colors.card)
                    .then(
                        if (selected) {
                            Modifier
                        } else {
                            Modifier.border(BorderStroke(Tc.dimens.hairline, Tc.colors.line), shape)
                        },
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    label,
                    style = Tc.type.chip,
                    color = if (selected) Color.White else Tc.colors.inkSecondary,
                )
            }
        }
    }
}

/** Full-bleed strip under the app bar — offline, wrong network. */
@Composable
fun TcSystemBar(
    message: String,
    tone: TcTone,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null,
) {
    val (fg, bg) = tone.toneColors()
    Row(
        modifier
            .fillMaxWidth()
            .background(bg)
            .padding(horizontal = Tc.dimens.gutter, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("⚠", style = Tc.type.caption, color = fg)
        Text(
            message,
            style = Tc.type.caption.copy(fontWeight = FontWeight.Medium),
            color = Tc.colors.ink,
            modifier = Modifier.weight(1f),
        )
        action?.invoke()
    }
}

/**
 * Pulsing placeholder block.
 *
 * Matched to the geometry of whatever it stands in for — never a spinner. A skeleton that mirrors
 * the real layout makes the wait feel like loading; a spinner makes it feel like nothing happened.
 */
@Composable
fun TcSkeleton(
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 12.dp,
    width: androidx.compose.ui.unit.Dp? = null,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(4.dp),
) {
    Box(
        modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
            .height(height)
            .clip(shape)
            .background(Tc.colors.surface),
    )
}

/** Quorum indicator — n of 5 dots filled. */
@Composable
fun TcQuorumDots(filled: Int, total: Int = 5, color: Color = Tc.colors.success, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(total) { i ->
            Box(
                Modifier.size(7.dp).clip(CircleShape)
                    .background(if (i < filled) color else Tc.colors.line),
            )
        }
    }
}

/** Page indicator for the onboarding pager — active pill, inactive dots. */
@Composable
fun TcPageIndicator(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            Box(
                Modifier
                    .width(if (i == current) 18.dp else 6.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (i == current) Tc.colors.brand else Tc.colors.line),
            )
        }
    }
}

/**
 * Enforces the platform minimum touch target around content that is visually smaller.
 *
 * Several links in this app are a single line of text — a section footer is ~19dp tall, a back
 * chevron ~26dp. Both are well under the 48dp minimum, so taps land just outside and the link
 * reads as broken even though its handler is wired correctly. The visual size is unchanged; only
 * the hit area grows.
 */
@Composable
fun TcTapTarget(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minWidth: androidx.compose.ui.unit.Dp = 48.dp,
    minHeight: androidx.compose.ui.unit.Dp = 48.dp,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(50),
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .sizeIn(minWidth = minWidth, minHeight = minHeight)
            .clip(shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
