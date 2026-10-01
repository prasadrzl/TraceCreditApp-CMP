package credit.trace.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import credit.trace.design.Tc
import credit.trace.design.TcAppBarIcon
import credit.trace.design.TcIcons
import credit.trace.design.TcNavigationBar
import credit.trace.design.TcNavigationBarItem
import credit.trace.design.TcStatChip
import credit.trace.design.TcTone
import credit.trace.design.TcTopAppBar
import credit.trace.design.TcTopBarStatus
import credit.trace.nav.TopLevelTab
import credit.trace.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * App-level chrome, thin wrappers over the design-system bars.
 *
 * The bars themselves live in :core:design and know nothing about this app's routes; these
 * wrappers supply the app's icons and destinations. That split is what keeps `TcNavigationBar`
 * reusable — it takes items as a slot, exactly as Material3's own does.
 */
@Composable
fun TcTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    statusLine: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TcTopAppBar(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        statusLine = statusLine,
        actions = actions,
    )
}

/** Overflow affordance, pre-tinted for the dark bar. */
@Composable
fun TcOverflowAction(onClick: () -> Unit) {
    TcAppBarIcon(TcIcons.Overflow, contentDescription = stringResource(Res.string.more_title), onClick = onClick)
}

/** Pushed-screen bar: back affordance, optional state chip. */
@Composable
fun TcDetailBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: () -> Unit = {},
    chip: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TcTopAppBar(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        navigationIcon = {
            TcAppBarIcon(TcIcons.Back, contentDescription = stringResource(Res.string.action_back), onClick = onBack)
        },
        actions = {
            chip?.invoke()
            actions()
        },
    )
}

/** Status dot + label + last block, in the top bar's on-dark palette. */
@Composable
fun TcStatusLine(status: String, detail: String, modifier: Modifier = Modifier) {
    TcTopBarStatus(status = status, meta = detail, modifier = modifier)
}

/**
 * Sticky bottom action, sitting above the navigation band.
 *
 * [tone] is why the colour rule survives sharing this component: violet means borrowing, green
 * means lending, and it has to be passed deliberately rather than defaulted.
 */
@Composable
fun TcStickyAction(
    label: String,
    tone: TcTone,
    modifier: Modifier = Modifier,
    caption: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit = {},
) {
    Column(modifier.fillMaxWidth().background(Tc.colors.card)) {
        Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
        Column(
            Modifier.padding(horizontal = Tc.dimens.gutter, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            credit.trace.design.TcButton(label, onClick, tone = tone, enabled = enabled)
            caption?.let {
                Text(
                    it,
                    style = Tc.type.numericMicro,
                    color = Tc.colors.inkTertiary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

/** Maps this app's five tabs onto the reusable navigation band. */
@Composable
fun TcBottomBar(selected: TopLevelTab, onSelect: (TopLevelTab) -> Unit, modifier: Modifier = Modifier) {
    TcNavigationBar(modifier) {
        TopLevelTab.entries.forEach { tab ->
            TcNavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = tab.icon(),
                label = stringResource(tab.label),
            )
        }
    }
}

private fun TopLevelTab.icon() = when (this) {
    TopLevelTab.HOME -> TcIcons.Home
    TopLevelTab.BORROW -> TcIcons.Borrow
    TopLevelTab.LEND -> TcIcons.Lend
    TopLevelTab.REPUTATION -> TcIcons.Reputation
    TopLevelTab.PORTFOLIO -> TcIcons.Portfolio
}

/** Scrollable screen body with the standard gutters and card rhythm. */
@Composable
fun TcScreenBody(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Tc.dimens.gutter)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(Tc.dimens.cardGap),
        content = content,
    )
}

/** Root container that owns the status-bar inset and page ground. */
@Composable
fun TcScreenScaffold(
    modifier: Modifier = Modifier,
    /** Sits above the content, below the app bar — currently the offline notice. */
    banner: @Composable (() -> Unit)? = null,
    bottomBar: @Composable (() -> Unit)? = null,
    stickyAction: @Composable (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().background(Tc.colors.ground)) {
        // No statusBarsPadding here — TcTopAppBar paints behind the status bar and consumes
        // that inset itself. Applying it twice leaves a transparent strip above the band.
        Column(Modifier.weight(1f), content = content)
        banner?.invoke()
        stickyAction?.invoke()
        bottomBar?.invoke()
    }
}

internal val Transparent = Color.Transparent

/** Horizontally scrolling stat pills — Markets, History. */
@Composable
fun TcStatStrip(items: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Tc.dimens.gutter),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { (label, value) -> TcStatChip(label, value) }
    }
}

/**
 * Pill label for the top bar.
 *
 * The light-ground chips (`successSubtle` on `#E1F5EE`) have almost no contrast against the
 * violet band, so anything sitting in the bar gets its own on-dark treatment rather than reusing
 * a component tuned for the page.
 */
@Composable
fun TcBarChip(label: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(6.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Tc.colors.barStatus),
        )
        Text(label, style = Tc.type.chip, color = Tc.colors.onBar)
    }
}

/** Compact action for the top bar — Portfolio's Borrow / Deposit pair. */
@Composable
fun TcBarButton(label: String, filled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier
            .heightIn(min = 36.dp)
            .clip(shape)
            .background(if (filled) Color.White else Color.Transparent)
            .then(
                if (filled) {
                    Modifier
                } else {
                    Modifier.border(
                        androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                        shape,
                    )
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = Tc.type.caption.copy(fontWeight = FontWeight.SemiBold),
            color = if (filled) Tc.colors.barBackground else Color.White,
        )
    }
}
