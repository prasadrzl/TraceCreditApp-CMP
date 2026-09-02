package credit.trace.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Segmented control on a surface track — 7D/30D/90D, Deposit/Withdraw, the four Markets charts.
 *
 * [tone] colours the selected label, which is how Lend keeps its green identity while Home stays
 * neutral.
 */
@Composable
fun TcSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tone: TcTone = TcTone.NEUTRAL,
    compact: Boolean = false,
) {
    val height = if (compact) 28.dp else 36.dp
    Row(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Tc.colors.surface)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .height(height)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) Tc.colors.card else Color.Transparent)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = (if (compact) Tc.type.numericMicro else Tc.type.caption).copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = when {
                        !selected -> Tc.colors.inkTertiary
                        tone == TcTone.NEUTRAL -> Tc.colors.ink
                        else -> tone.toneColors().first
                    },
                )
            }
        }
    }
}

/** Underlined sub-tabs pinned under the app bar — Reputation's four sections. */
@Composable
fun TcSubTabBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().background(Tc.colors.ground)) {
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Column(
                    Modifier.weight(1f).clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        label,
                        style = Tc.type.body.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (selected) Tc.colors.brand else Tc.colors.inkTertiary,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(if (selected) Tc.colors.brand else Color.Transparent),
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
    }
}

/**
 * Large amount entry — a real text field, not a display.
 *
 * Making this editable is what lets the over-limit state actually occur: with a read-only field
 * the error branch is unreachable, so it can never be seen or tested. Decimal keyboard, single
 * line, and the caret tinted to the flow's tone.
 */
@Composable
fun TcAmountField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    unit: String = "USDC",
    placeholder: String = "0.00",
    error: String? = null,
    tone: TcTone = TcTone.BRAND,
    trailing: @Composable (() -> Unit)? = null,
) {
    val hasError = error != null
    val shape = RoundedCornerShape(Tc.dimens.radiusCard)
    val caret = if (hasError) Tc.colors.danger else tone.toneColors().first

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        BasicTextField(
            value = value,
            // Digits and a single separator only — rejecting at the source beats validating after.
            onValueChange = { raw ->
                val cleaned = raw.filter { it.isDigit() || it == '.' }
                if (cleaned.count { it == '.' } <= 1) onValueChange(cleaned)
            },
            textStyle = Tc.type.hero.copy(
                color = if (hasError) Tc.colors.danger else Tc.colors.ink,
            ),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            cursorBrush = SolidColor(caret),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Tc.colors.card)
                        .border(
                            BorderStroke(1.dp, if (hasError) Tc.colors.danger else Tc.colors.line),
                            shape,
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            Text(placeholder, style = Tc.type.hero, color = Tc.colors.inkTertiary)
                        }
                        inner()
                    }
                    if (trailing != null) trailing()
                    else Text(unit, style = Tc.type.numericBody, color = Tc.colors.inkTertiary)
                }
            },
        )
        error?.let {
            Text(it, style = Tc.type.caption.copy(fontWeight = FontWeight.Medium), color = Tc.colors.danger)
        }
    }
}

/** Four equal preset pills. Selected takes a tinted fill and a matching border. */
@Composable
fun TcPresetChips(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tone: TcTone = TcTone.BRAND,
) {
    val (fg, bg) = tone.toneColors()
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val shape = RoundedCornerShape(50)
            Box(
                Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .height(Tc.dimens.chipHeight)
                    .clip(shape)
                    .background(if (selected) bg else Color.Transparent)
                    .border(BorderStroke(1.dp, if (selected) fg else Tc.colors.line), shape)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = Tc.type.numericMicro.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (selected) fg else Tc.colors.inkSecondary,
                )
            }
        }
    }
}

/** Rounded rectangle chip used for MAX inside the amount field. */
@Composable
fun TcMaxChip(tone: TcTone = TcTone.BRAND, onClick: () -> Unit = {}) {
    val (fg, bg) = tone.toneColors()
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .background(bg)
            .border(BorderStroke(1.dp, fg), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text("MAX", style = Tc.type.microLabel, color = fg)
    }
}

/** Pulsing "real-time" badge on the live activity card. */
@Composable
fun TcLiveBadge(label: String = "real-time", modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier.clip(shape).background(Tc.colors.successSubtle).padding(horizontal = 9.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(50))
                .background(Tc.colors.success),
        )
        Text(label, style = Tc.type.chip, color = Tc.colors.success)
    }
}

/** Collapsible section header — "Why this limit?" on Borrow, Protocol health on Home. */
@Composable
fun TcDisclosureHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onToggle),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = Tc.type.sectionTitle, color = Tc.colors.ink)
        Text(
            if (expanded) "▲" else "▼",
            style = Tc.type.micro,
            color = Tc.colors.inkTertiary,
        )
    }
}

/** Centred empty state — no repayments, no defaulted loans, no wallet. */
@Composable
fun TcEmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: String = "",
    action: @Composable (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.height(56.dp).clip(RoundedCornerShape(50)).background(Tc.colors.surface)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(icon, style = Tc.type.sectionTitle, color = Tc.colors.inkTertiary)
        }
        Text(title, style = Tc.type.sectionTitle, color = Tc.colors.ink)
        Text(
            body,
            style = Tc.type.body,
            color = Tc.colors.inkSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        action?.let {
            Spacer(Modifier.height(2.dp))
            it()
        }
    }
}
