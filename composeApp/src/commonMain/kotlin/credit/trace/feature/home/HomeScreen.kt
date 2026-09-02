package credit.trace.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import credit.trace.design.*
import credit.trace.nav.OverflowDestination
import credit.trace.nav.ScreenNav
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcStatusLine
import credit.trace.ui.TcTopBar

/**
 * Home — protocol overview, no wallet required.
 *
 * Two adaptations from the web dashboard carry the most weight here: the five-column at-risk table
 * becomes two-line rows, and the Refresh button becomes pull-to-refresh (the gesture is wired when
 * the repositories land; the button is deliberately absent rather than ported).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(modifier: Modifier = Modifier, nav: ScreenNav = ScreenNav()) {
    // The web dashboard's Refresh button has no place on a phone — pull-to-refresh is the
    // platform gesture, so the button is deliberately absent rather than ported.
    val scope = rememberCoroutineScope()
    var refreshing by remember { mutableStateOf(false) }
    var volumeRange by remember { mutableIntStateOf(1) }
    var atRiskTab by remember { mutableIntStateOf(0) }
    var healthExpanded by remember { mutableStateOf(false) }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            scope.launch {
                // Stands in for invalidating the polling repositories, as the web app's
                // queryClient.invalidateQueries(['dash']) does.
                delay(1_200)
                refreshing = false
            }
        },
        modifier = modifier,
    ) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        TcTopBar(
            title = "Dashboard",
            statusLine = {
                TcStatusLine(
                    status = "All systems operational",
                    detail = "· Last block #${PreviewData.Protocol.LAST_BLOCK} · 4s ago",
                )
            },
            actions = {
                Text(
                    "⋯",
                    style = Tc.type.sectionTitle,
                    color = Tc.colors.inkSecondary,
                    modifier = Modifier.clickable { nav.openMore() },
                )
            },
        )

        TcScreenBody {
            // ── Stat tiles, 2×2 ──────────────────────────────────────────────
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TcStatTile(
                    "Total value locked", PreviewData.Protocol.TVL,
                    Modifier.weight(1f), PreviewData.Protocol.TVL_DELTA,
                )
                TcStatTile(
                    "Total borrowed", PreviewData.Protocol.BORROWED,
                    Modifier.weight(1f), PreviewData.Protocol.BORROWED_DELTA,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TcStatTile(
                    "Active borrowers", PreviewData.Protocol.ACTIVE_BORROWERS.toString(),
                    Modifier.weight(1f), "+18 vs last week",
                )
                TcStatTile(
                    "Average score", PreviewData.Protocol.AVERAGE_SCORE.toString(),
                    Modifier.weight(1f), "−3 across all tiers", TcTone.DANGER,
                )
            }

            // ── Pool utilisation ─────────────────────────────────────────────
            TcCard {
                Row(
                    Modifier.fillMaxWidth(),
                    Arrangement.SpaceBetween,
                    Alignment.Bottom,
                ) {
                    Column {
                        Text("POOL UTILISATION", style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                        Text("66.0%", style = Tc.type.hero, color = Tc.colors.ink)
                    }
                    Text("Below kink — healthy", style = Tc.type.caption, color = Tc.colors.success)
                }
                TcGap(14.dp)
                TcUtilisationRail(
                    fraction = 0.66f,
                    markers = listOf(
                        RailMarker(0.70f, "KINK · 70%", Tc.colors.warning),
                        RailMarker(0.90f, "CAP · 90%", Tc.colors.danger),
                    ),
                )
                TcGap(10.dp)
                TcTripleStat(
                    listOf(
                        "Supplied" to PreviewData.Protocol.TVL,
                        "Borrowed" to PreviewData.Protocol.BORROWED,
                        "Available" to PreviewData.Protocol.AVAILABLE,
                    ),
                )
            }

            // ── Volume ───────────────────────────────────────────────────────
            TcCard {
                TcCardHeader("Borrow vs repay volume") {
                    TcSegmentedControl(
                        options = listOf("7D", "30D", "90D"),
                        selectedIndex = volumeRange,
                        onSelect = { volumeRange = it },
                        modifier = Modifier.width(150.dp),
                        compact = true,
                    )
                }
                TcGap(14.dp)
                TcGroupedBars(PreviewScreens.volume, height = 120.dp)
                TcGap(8.dp)
                TcAxisLabels(PreviewScreens.volumeAxis)
                TcGap(12.dp)
                TcLegend(listOf("Borrow" to Tc.colors.brand, "Repay" to Tc.colors.success))
            }

            // ── At-risk positions ────────────────────────────────────────────
            TcCard {
                TcCardHeader("At-risk positions") {
                    TcSegmentedControl(
                        options = listOf("At-risk", "Recent"),
                        selectedIndex = atRiskTab,
                        onSelect = { atRiskTab = it },
                        modifier = Modifier.width(140.dp),
                        compact = true,
                    )
                }
                Text(
                    "Health factor below 1.15",
                    style = Tc.type.numericMicro,
                    color = Tc.colors.inkTertiary,
                )
                TcGap(14.dp)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PreviewScreens.atRisk.forEach { position ->
                        AtRiskRow(position)
                    }
                }
            }

            // ── Live activity ────────────────────────────────────────────────
            TcCard {
                TcCardHeader("Live activity") { TcLiveBadge() }
                TcGap(14.dp)
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    PreviewScreens.liveActivity.forEach { item ->
                        TcIconRow(
                            title = "${item.action} ${item.amount}",
                            subtitle = "${item.tier.label} · ${item.address}",
                            icon = item.icon,
                            tone = item.tone,
                            trailingTertiary = item.ago,
                        )
                    }
                }
                TcGap(12.dp)
                // Markets holds the protocol-wide borrow and liquidation lists.
                TcSectionLink("View all activity") { nav.toOverflow(OverflowDestination.MARKETS) }
            }

            // ── Borrowers by tier ────────────────────────────────────────────
            TcCard {
                TcCardHeader("Borrowers by tier", note = "${PreviewData.Protocol.ACTIVE_BORROWERS} active")
                TcGap(14.dp)
                TcStackedBar(
                    PreviewData.Protocol.byTier.map { (tier, count) ->
                        count.toFloat() to Tc.colors.tier(tier).dot
                    },
                )
                TcGap(14.dp)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PreviewData.Protocol.byTier.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            pair.forEach { (tier, count) ->
                                Row(
                                    Modifier.weight(1f),
                                    Arrangement.spacedBy(7.dp),
                                    Alignment.CenterVertically,
                                ) {
                                    Box(Modifier.size(6.dp).clip(CircleShape).background(Tc.colors.tier(tier).dot))
                                    Text(tier.label, style = Tc.type.caption, color = Tc.colors.ink, modifier = Modifier.weight(1f))
                                    Text(count.toString(), style = Tc.type.numericCaption, color = Tc.colors.ink)
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // ── Protocol health, collapsed by default ────────────────────────
            TcCard {
                TcDisclosureHeader(
                    title = "All systems operational",
                    expanded = healthExpanded,
                    onToggle = { healthExpanded = !healthExpanded },
                )
                if (healthExpanded) {
                    TcGap(14.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        PreviewScreens.protocolHealth.forEach { (service, ok) ->
                            Row(
                                Modifier.fillMaxWidth(),
                                Arrangement.spacedBy(9.dp),
                                Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier.size(6.dp).clip(CircleShape)
                                        .background(if (ok) Tc.colors.success else Tc.colors.danger),
                                )
                                Text(service, style = Tc.type.body, color = Tc.colors.ink, modifier = Modifier.weight(1f))
                                Text(
                                    if (ok) "Operational" else "Degraded",
                                    style = Tc.type.numericMicro,
                                    color = if (ok) Tc.colors.success else Tc.colors.danger,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

/**
 * One at-risk position as two lines.
 *
 * This is the table-to-card conversion the port hinges on: five columns cannot fit at 390pt, and a
 * horizontally scrolling table is a failure state rather than a port. Address and tier lead;
 * debt, LTV and health follow, with health right-aligned and colour-coded because it is the number
 * that decides whether anyone needs to act.
 */
@Composable
private fun AtRiskRow(position: PreviewScreens.AtRisk) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(position.address, style = Tc.type.numericBody, color = Tc.colors.ink)
            TcTierChip(position.tier, compact = true)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(position.debt, style = Tc.type.numericMicro, color = Tc.colors.inkSecondary)
            Spacer(Modifier.width(8.dp))
            Text(position.ltv, style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
            Spacer(Modifier.weight(1f))
            Text(
                position.health,
                style = Tc.type.numericBody,
                color = if (position.critical) Tc.colors.danger else Tc.colors.warning,
            )
        }
    }
}
