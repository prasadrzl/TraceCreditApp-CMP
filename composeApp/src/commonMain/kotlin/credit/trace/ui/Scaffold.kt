package credit.trace.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import credit.trace.design.Tc
import credit.trace.design.TcStatChip
import credit.trace.design.TcTapTarget
import credit.trace.design.TcTone
import credit.trace.nav.TopLevelTab

/**
 * Screen chrome shared by all five tabs.
 *
 * The status bar is the OS's; only its inset is consumed here. The design set draws one for
 * realism, which is a thing to *not* build.
 */
@Composable
fun TcTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    statusLine: @Composable (() -> Unit)? = null,
    actions: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = Tc.dimens.gutter, end = Tc.dimens.gutter, top = 2.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = Tc.type.screenTitle, color = Tc.colors.ink)
            subtitle?.let { Text(it, style = Tc.type.caption, color = Tc.colors.inkSecondary) }
            statusLine?.invoke()
        }
        actions?.invoke()
    }
}

/** Green dot + "All systems operational" + last block, as on Home. */
@Composable
fun TcStatusLine(status: String, detail: String, modifier: Modifier = Modifier) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(Tc.colors.success))
        Text(
            status,
            style = Tc.type.caption.copy(fontWeight = FontWeight.Medium),
            color = Tc.colors.success,
        )
        Text(detail, style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
    }
}

/**
 * Sticky bottom action, sitting above the tab bar.
 *
 * Borrow and Lend both use it, and the [tone] parameter is why the colour rule survives
 * consolidation: violet means borrowing, green means lending, and it has to be passed
 * deliberately rather than defaulted.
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

/** Five-tab bottom bar. Markets sits in the app-bar overflow, not here. */
@Composable
fun TcBottomBar(
    selected: TopLevelTab,
    onSelect: (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().background(Tc.colors.card).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
        Row(Modifier.fillMaxWidth().height(Tc.dimens.tabBarHeight)) {
            TopLevelTab.entries.forEach { tab ->
                val active = tab == selected
                Column(
                    Modifier.weight(1f).fillMaxSize().clickable { onSelect(tab) },
                    horizontalArrangement(),
                    Alignment.CenterHorizontally,
                ) {
                    Text(
                        tab.glyph(),
                        style = Tc.type.emphasis,
                        color = if (active) Tc.colors.brand else Tc.colors.inkTertiary,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        tab.label,
                        style = Tc.type.micro.copy(fontWeight = FontWeight.Medium),
                        color = if (active) Tc.colors.brand else Tc.colors.inkTertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun horizontalArrangement() = Arrangement.Center

/**
 * Placeholder glyphs.
 *
 * The design uses line icons from a Lucide-style set; converting the ~30 actually used into
 * `ImageVector`s is its own task. These keep the bar readable and correctly positioned until then,
 * and swapping them out touches only this function.
 */
private fun TopLevelTab.glyph(): String = when (this) {
    TopLevelTab.HOME -> "⌂"
    TopLevelTab.BORROW -> "↓"
    TopLevelTab.LEND -> "↑"
    TopLevelTab.REPUTATION -> "◈"
    TopLevelTab.PORTFOLIO -> "▦"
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
    bottomBar: @Composable (() -> Unit)? = null,
    stickyAction: @Composable (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().background(Tc.colors.ground)) {
        Column(Modifier.weight(1f).statusBarsPadding(), content = content)
        stickyAction?.invoke()
        bottomBar?.invoke()
    }
}

internal val Transparent = Color.Transparent

/** App bar for pushed screens — back chevron, title, optional state chip. */
@Composable
fun TcDetailBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: () -> Unit = {},
    chip: @Composable (() -> Unit)? = null,
    actions: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = Tc.dimens.gutter, end = Tc.dimens.gutter, top = 2.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        TcTapTarget(onClick = onBack, minWidth = 40.dp, minHeight = 40.dp) {
            Text("‹", style = Tc.type.screenTitle, color = Tc.colors.ink)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = Tc.type.screenTitle, color = Tc.colors.ink)
                chip?.invoke()
            }
            subtitle?.let { Text(it, style = Tc.type.caption, color = Tc.colors.inkSecondary) }
        }
        actions?.invoke()
    }
}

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
