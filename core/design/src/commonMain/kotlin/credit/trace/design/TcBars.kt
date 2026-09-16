package credit.trace.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Colour and inset defaults for the app bars.
 *
 * Mirrors the shape of `TopAppBarDefaults` / `NavigationBarDefaults` so the components read the
 * way a Compose developer expects: colours are a parameter with a sensible default, not baked in,
 * which is what lets the gallery render a bar against a fixed palette and lets a screen override
 * one colour without forking the component.
 */
object TcAppBarDefaults {

    val TopBarHeight: Dp = 76.dp
    val NavigationBarHeight: Dp = 56.dp

    /** The top band paints *behind* the status bar, so it consumes that inset itself. */
    val topBarWindowInsets: WindowInsets
        @Composable get() = WindowInsets.statusBars

    val navigationBarWindowInsets: WindowInsets
        @Composable get() = WindowInsets.navigationBars

    @Composable
    fun topBarColors(
        container: Color = Tc.colors.barBackground,
        title: Color = Tc.colors.onBar,
        subtitle: Color = Tc.colors.onBarMuted,
        status: Color = Tc.colors.barStatus,
        meta: Color = Tc.colors.onBarMuted,
        icon: Color = Tc.colors.onBarIcon,
    ) = TcTopBarColors(container, title, subtitle, status, meta, icon)

    @Composable
    fun navigationBarColors(
        container: Color = Tc.colors.navBackground,
        divider: Color = Tc.colors.navLine,
        selected: Color = Tc.colors.navActive,
        unselected: Color = Tc.colors.navInactive,
        handle: Color = Tc.colors.navHandle,
    ) = TcNavigationBarColors(container, divider, selected, unselected, handle)
}

@Immutable
data class TcTopBarColors(
    val container: Color,
    val title: Color,
    val subtitle: Color,
    val status: Color,
    val meta: Color,
    val icon: Color,
)

@Immutable
data class TcNavigationBarColors(
    val container: Color,
    val divider: Color,
    val selected: Color,
    val unselected: Color,
    val handle: Color,
)

/**
 * The dark violet app bar.
 *
 * Slot-based rather than parameter-soup: [navigationIcon], [actions] and [statusLine] are
 * composable slots so a screen supplies whatever it needs without the component growing a flag
 * per screen. Title and subtitle stay as plain strings because every screen in the set uses them
 * identically, and forcing a slot there would only add ceremony.
 *
 * It draws behind the status bar and consumes that inset itself — callers must therefore *not*
 * apply `statusBarsPadding()` above it, or the band gets a transparent strip at the top.
 */
@Composable
fun TcTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigationIcon: @Composable (() -> Unit)? = null,
    statusLine: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    colors: TcTopBarColors = TcAppBarDefaults.topBarColors(),
    windowInsets: WindowInsets = TcAppBarDefaults.topBarWindowInsets,
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.container)
            .windowInsetsPadding(windowInsets),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = TcAppBarDefaults.TopBarHeight)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navigationIcon?.invoke()
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = if (navigationIcon == null) 8.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    title,
                    style = Tc.type.screenTitle,
                    color = colors.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                subtitle?.let { Text(it, style = Tc.type.caption, color = colors.subtitle) }
                statusLine?.invoke()
            }
            actions()
        }
    }
}

/** Status dot + label + meta, in the top bar's on-dark colours. */
@Composable
fun TcTopBarStatus(
    status: String,
    meta: String,
    modifier: Modifier = Modifier,
    colors: TcTopBarColors = TcAppBarDefaults.topBarColors(),
) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(colors.status))
        Text(
            status,
            style = Tc.type.caption.copy(fontWeight = FontWeight.Medium),
            color = colors.status,
            maxLines = 1,
        )
        Text(
            meta,
            style = Tc.type.numericMicro,
            color = colors.meta,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Icon button sized to the platform minimum, tinted for the dark bar. */
@Composable
fun TcAppBarIcon(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TcAppBarDefaults.topBarColors().icon,
) {
    TcTapTarget(onClick = onClick, modifier = modifier, minWidth = 44.dp, minHeight = 44.dp) {
        Icon(icon, contentDescription, Modifier.size(22.dp), tint)
    }
}

/**
 * The navigation band.
 *
 * Takes items as a `RowScope` slot exactly as Material3's `NavigationBar` does, so it knows
 * nothing about this app's tabs — the mapping from a route enum to items lives in the app module
 * where it belongs, and this component stays reusable.
 */
@Composable
fun TcNavigationBar(
    modifier: Modifier = Modifier,
    colors: TcNavigationBarColors = TcAppBarDefaults.navigationBarColors(),
    windowInsets: WindowInsets = TcAppBarDefaults.navigationBarWindowInsets,
    // The platform draws its own home indicator inside the navigation-bar inset; the one in
    // the artboard is that, not something to reproduce. Off by default so they do not stack.
    showHandle: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().background(colors.container)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.divider))
        Column(Modifier.windowInsetsPadding(windowInsets)) {
            Row(
                Modifier.fillMaxWidth().height(TcAppBarDefaults.NavigationBarHeight),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
            if (showHandle) {
                Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .width(134.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.handle),
                    )
                }
            }
        }
    }
}

/**
 * One navigation destination.
 *
 * `selectable` with [Role.Tab] rather than `clickable`, so screen readers announce it as a tab and
 * report its selected state — the thing that separates a real navigation bar from a row of
 * buttons that happen to look like one.
 */
@Composable
fun RowScope.TcNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    colors: TcNavigationBarColors = TcAppBarDefaults.navigationBarColors(),
) {
    val tint = if (selected) colors.selected else colors.unselected
    Column(
        modifier
            .weight(1f)
            .fillMaxSize()
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            ),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, Modifier.size(22.dp), tint)
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            style = Tc.type.micro.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = tint,
        )
    }
}
