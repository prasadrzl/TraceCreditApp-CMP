package credit.trace.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import credit.trace.domain.model.Tier

/**
 * The container primitive. 12dp radius, hairline border, 16dp padding, never a shadow.
 * Used roughly 60 times across the design set.
 */
@Composable
fun TcCard(
    modifier: Modifier = Modifier,
    padding: Dp = Tc.dimens.cardPadding,
    background: Color = Tc.colors.card,
    border: Color = Tc.colors.line,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Tc.dimens.radiusCard)
    Column(
        modifier = modifier
            .clip(shape)
            .background(background, shape)
            .border(BorderStroke(Tc.dimens.hairline, border), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** The `#F1EFF9` inset used inside cards for summary rows and sub-tiles. */
@Composable
fun TcInsetPanel(
    modifier: Modifier = Modifier,
    background: Color = Tc.colors.surface,
    padding: Dp = Tc.dimens.insetPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Tc.dimens.radiusInset)
    Column(
        modifier = modifier.clip(shape).background(background, shape).padding(padding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/**
 * A small labelled figure on an inset ground.
 *
 * One component because three screens grew their own — `Tile`, `SmallTile` and `MiniTile` — which
 * had drifted to 8/3/3dp spacing and inset/10/11dp padding. Identical-looking tiles that are not
 * identical is exactly what a design system is for.
 */
@Composable
fun TcMiniTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    tone: TcTone = TcTone.NEUTRAL,
    valueColor: Color? = null,
    sub: String? = null,
) {
    // Only WARNING tints the ground; the rest colour the figure alone, as the originals did.
    val emphasised = tone == TcTone.WARNING
    Column(
        modifier
            .clip(RoundedCornerShape(Tc.dimens.radiusInset))
            .background(if (emphasised) Tc.colors.warningSubtle else Tc.colors.surface)
            .padding(Tc.dimens.insetPadding),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            label.uppercase(),
            style = Tc.type.microLabel,
            color = if (emphasised) Tc.colors.warning else Tc.colors.inkTertiary,
        )
        Text(value, style = Tc.type.tileValue, color = valueColor ?: tone.toneColors().first)
        sub?.let {
            Text(it, style = Tc.type.micro, color = if (emphasised) Tc.colors.warning else Tc.colors.inkTertiary)
        }
    }
}

/**
 * Tier badge — dot in [TierColors.dot], label in [TierColors.onSubtle] on [TierColors.subtle].
 * The three-value split is what keeps Gold and Silver legible.
 */
@Composable
fun TcTierChip(tier: Tier, modifier: Modifier = Modifier, compact: Boolean = false) {
    val c = Tc.colors.tier(tier)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Tc.dimens.radiusPill))
            .background(c.subtle)
            .padding(horizontal = if (compact) 7.dp else 9.dp, vertical = if (compact) 2.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(Modifier.size(if (compact) 5.dp else 6.dp).clip(RoundedCornerShape(50)).background(c.dot))
        Text(tier.protocolName, style = Tc.type.chip, color = c.onSubtle)
    }
}

/** Semantic status pill — Active, Grace period, Repaid, Liquidated, Expiring soon. */
@Composable
fun TcStateChip(label: String, tone: TcTone, modifier: Modifier = Modifier) {
    val (fg, bg) = tone.toneColors()
    Text(
        text = label,
        style = Tc.type.chip,
        color = fg,
        modifier = modifier
            .clip(RoundedCornerShape(Tc.dimens.radiusPill))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

enum class TcTone { NEUTRAL, BRAND, SUCCESS, WARNING, DANGER }

/** Uppercase mono micro-label + value + optional signed delta. Home and Liquidations 2×2 grids. */
@Composable
fun TcStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    delta: String? = null,
    deltaTone: TcTone = TcTone.SUCCESS,
) {
    TcCard(modifier = modifier, padding = 14.dp) {
        Text(label.uppercase(), style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
        Spacer(Modifier.height(5.dp))
        Text(value, style = Tc.type.statValue, color = Tc.colors.ink)
        if (delta != null) {
            Spacer(Modifier.height(5.dp))
            Text(delta, style = Tc.type.numericMicro, color = deltaTone.toneColors().first)
        }
    }
}

/** Track + fill. Heights of 4/5/6/8/10dp all appear in the design set. */
@Composable
fun TcProgressRail(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    fill: Color = Tc.colors.brand,
    track: Color = Tc.colors.surface,
) {
    val shape = RoundedCornerShape(50)
    Box(modifier.fillMaxWidth().height(height).clip(shape).background(track)) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .clip(shape)
                .background(fill),
        )
    }
}

/** Label left, mono value right — the most repeated row in the app. */
@Composable
fun TcKeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Tc.colors.ink,
    trailing: @Composable (RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = Tc.type.body, color = Tc.colors.inkSecondary)
        if (trailing != null) {
            trailing()
        } else {
            Text(value, style = Tc.type.numericBody, color = valueColor)
        }
    }
}

/** 48dp filled action. Violet borrows, green lends — never the other way round. */
@Composable
fun TcButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: TcTone = TcTone.BRAND,
    enabled: Boolean = true,
) {
    val bg = when (tone) {
        TcTone.BRAND -> Tc.colors.brand
        TcTone.SUCCESS -> Tc.colors.success
        TcTone.WARNING -> Tc.colors.warning
        TcTone.DANGER -> Tc.colors.danger
        TcTone.NEUTRAL -> Tc.colors.surface
    }
    val shape = RoundedCornerShape(Tc.dimens.radiusCard)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(Tc.dimens.buttonHeight)
            .clip(shape)
            .background(if (enabled) bg else bg.copy(alpha = 0.4f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = Tc.type.button,
            color = if (tone == TcTone.NEUTRAL) Tc.colors.ink else Color.White,
            textAlign = TextAlign.Center,
        )
    }
}

/** Outline variant — Withdraw, Retry, secondary confirms. */
@Composable
fun TcOutlineButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val shape = RoundedCornerShape(Tc.dimens.radiusCard)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(Tc.dimens.buttonHeight)
            .clip(shape)
            .border(BorderStroke(1.dp, Tc.colors.line), shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = Tc.type.button, color = Tc.colors.ink)
    }
}

/** Tinted banner with a 3dp leading edge — grace period, frozen SBT, at-risk decay. */
@Composable
fun TcAlertBanner(
    title: String,
    body: String,
    tone: TcTone,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null,
) {
    val (fg, bg) = tone.toneColors()
    val shape = RoundedCornerShape(Tc.dimens.radiusCard)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(BorderStroke(Tc.dimens.hairline, fg.copy(alpha = 0.25f)), shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(3.dp).height(72.dp).background(fg))
        Column(
            Modifier.weight(1f).padding(horizontal = 13.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(title, style = Tc.type.emphasis, color = Tc.colors.ink)
            Text(body, style = Tc.type.caption, color = Tc.colors.inkSecondary)
        }
        if (action != null) {
            Box(Modifier.padding(end = 13.dp)) { action() }
        }
    }
}
