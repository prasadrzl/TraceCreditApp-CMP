package credit.trace.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.design.RailMarker
import credit.trace.design.Tc
import credit.trace.design.TcAxisLabels
import credit.trace.design.TcCard
import credit.trace.design.TcCardHeader
import credit.trace.design.TcDisclosureHeader
import credit.trace.design.TcGap
import credit.trace.design.TcGroupedBars
import credit.trace.design.TcIconRow
import credit.trace.design.TcLegend
import credit.trace.design.TcLiveBadge
import credit.trace.design.TcSectionLink
import credit.trace.design.TcSegmentedControl
import credit.trace.design.TcStackedBar
import credit.trace.design.TcStatTile
import credit.trace.design.TcTierChip
import credit.trace.design.TcTone
import credit.trace.design.TcTripleStat
import credit.trace.design.TcUtilisationRail
import credit.trace.domain.model.AtRiskPosition
import credit.trace.domain.model.Tier
import credit.trace.feature.UiState
import credit.trace.feature.ago
import credit.trace.feature.axisTicks
import credit.trace.feature.bpsPercent
import credit.trace.feature.compact
import credit.trace.feature.glyph
import credit.trace.feature.headline
import credit.trace.feature.shortDate
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.feature.tone
import credit.trace.nav.OverflowDestination
import credit.trace.nav.ScreenNav
import credit.trace.resources.*
import credit.trace.ui.TcOverflowAction
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcStatusLine
import credit.trace.ui.TcTopBar
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Home — protocol overview, no wallet required.
 *
 * Two adaptations from the web dashboard carry the most weight here: the five-column at-risk table
 * becomes two-line rows, and the Refresh button becomes pull-to-refresh (the gesture is wired when
 * the repositories land; the button is deliberately absent rather than ported).
 */
/**
 * Route entry: the only place that knows a ViewModel exists.
 *
 * Splitting this from [HomeContent] is what makes the screen previewable and testable — the
 * content takes a plain [HomeUiState] and emits [HomeEvent]s, so it can be rendered from sample
 * data with no DI graph, no coroutines and no repositories.
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    nav: ScreenNav = ScreenNav(),
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val volumeRange by viewModel.volumeRange.collectAsStateWithLifecycle()
    val atRiskTab by viewModel.atRiskTab.collectAsStateWithLifecycle()
    val healthExpanded by viewModel.healthExpanded.collectAsStateWithLifecycle()

    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier) { viewModel.onEvent(HomeEvent.Refresh) }
        is UiState.Content<HomeUiState> -> HomeContent(
            state = s.data,
            stale = s.stale,
            refreshing = refreshing,
            volumeRange = volumeRange,
            atRiskTab = atRiskTab,
            healthExpanded = healthExpanded,
            onEvent = viewModel::onEvent,
            nav = nav,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: HomeUiState,
    stale: Boolean,
    refreshing: Boolean,
    volumeRange: Int,
    atRiskTab: Int,
    healthExpanded: Boolean,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
    nav: ScreenNav = ScreenNav(),
) {
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { onEvent(HomeEvent.Refresh) },
        modifier = modifier,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            TcTopBar(
                title = stringResource(Res.string.home_title),
                statusLine = {
                    TcStatusLine(
                        status = stringResource(Res.string.home_all_operational),
                        detail = state.stats.lastBlock?.let {
                            stringResource(Res.string.home_block_detail, it)
                        }.orEmpty(),
                    )
                },
                actions = { TcOverflowAction { nav.openMore() } },
            )

            TcScreenBody {
                // ── Stat tiles, 2×2 ──────────────────────────────────────────────
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TcStatTile(
                        stringResource(Res.string.home_tvl),
                        state.stats.tvl.compact(),
                        Modifier.weight(1f),
                        stringResource(Res.string.home_available_sub, state.stats.available.compact()),
                        deltaTone = TcTone.NEUTRAL,
                    )
                    TcStatTile(
                        stringResource(Res.string.home_total_borrowed),
                        state.stats.borrowed.compact(),
                        Modifier.weight(1f),
                        stringResource(Res.string.home_utilised_sub, state.stats.utilisationBps.bpsPercent()),
                        deltaTone = TcTone.NEUTRAL,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TcStatTile(
                        stringResource(Res.string.home_active_borrowers),
                        state.stats.activeBorrowers.toString(),
                        Modifier.weight(1f),
                        stringResource(Res.string.home_of_total, state.stats.knownTotalBorrowers),
                        deltaTone = TcTone.NEUTRAL,
                    )
                    TcStatTile(
                        stringResource(Res.string.home_average_score),
                        state.stats.averageScore.toString(),
                        Modifier.weight(1f),
                        stringResource(Res.string.home_tier_sub, Tier.of(state.stats.averageScore).protocolName),
                        deltaTone = TcTone.NEUTRAL,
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
                            Text(
                                stringResource(Res.string.home_pool_utilisation_caps),
                                style = Tc.type.microLabel,
                                color = Tc.colors.inkTertiary,
                            )
                            Text(state.stats.utilisationBps.bpsPercent(), style = Tc.type.hero, color = Tc.colors.ink)
                        }
                        Text(
                            if (state.stats.belowKink) {
                                stringResource(
                                    Res.string.home_below_kink,
                                )
                            } else {
                                stringResource(Res.string.home_above_kink)
                            },
                            style = Tc.type.caption,
                            color = if (state.stats.belowKink) Tc.colors.success else Tc.colors.warning,
                        )
                    }
                    TcGap(Tc.dimens.sectionGap)
                    TcUtilisationRail(
                        fraction = state.stats.utilisation,
                        markers = listOf(
                            RailMarker(
                                state.stats.kinkBps / 10_000f,
                                stringResource(Res.string.home_kink_marker, state.stats.kinkBps.bpsPercent(0)),
                                Tc.colors.warning,
                            ),
                            RailMarker(
                                state.stats.capBps / 10_000f,
                                stringResource(Res.string.home_cap_marker, state.stats.capBps.bpsPercent(0)),
                                Tc.colors.danger,
                            ),
                        ),
                    )
                    TcGap(10.dp)
                    TcTripleStat(
                        listOf(
                            stringResource(Res.string.label_supplied) to state.stats.tvl.compact(),
                            stringResource(Res.string.label_borrowed) to state.stats.borrowed.compact(),
                            stringResource(Res.string.label_available) to state.stats.available.compact(),
                        ),
                    )
                }

                // ── Volume ───────────────────────────────────────────────────────
                TcCard {
                    TcCardHeader(stringResource(Res.string.home_volume_title)) {
                        TcSegmentedControl(
                            options = listOf(
                                stringResource(Res.string.range_7d),
                                stringResource(Res.string.range_30d),
                                stringResource(Res.string.range_90d),
                            ),
                            selectedIndex = volumeRange,
                            onSelect = { onEvent(HomeEvent.SelectVolumeRange(it)) },
                            modifier = Modifier.width(150.dp),
                            compact = true,
                        )
                    }
                    TcGap(Tc.dimens.sectionGap)
                    TcGroupedBars(state.volume.map { it.borrow to it.repay }, height = 120.dp)
                    TcGap(8.dp)
                    TcAxisLabels(state.volume.map { it.date.shortDate() }.axisTicks())
                    TcGap(Tc.dimens.cardGap)
                    TcLegend(
                        listOf(
                            stringResource(Res.string.label_borrow) to Tc.colors.brand,
                            stringResource(Res.string.label_repay) to Tc.colors.success,
                        ),
                    )
                }

                // ── At-risk positions ────────────────────────────────────────────
                TcCard {
                    TcCardHeader(stringResource(Res.string.home_at_risk_title)) {
                        TcSegmentedControl(
                            options = listOf(
                                stringResource(Res.string.home_tab_at_risk),
                                stringResource(Res.string.home_tab_recent),
                            ),
                            selectedIndex = atRiskTab,
                            onSelect = { onEvent(HomeEvent.SelectAtRiskTab(it)) },
                            modifier = Modifier.width(140.dp),
                            compact = true,
                        )
                    }
                    Text(
                        stringResource(Res.string.home_at_risk_note),
                        style = Tc.type.numericMicro,
                        color = Tc.colors.inkTertiary,
                    )
                    TcGap(Tc.dimens.sectionGap)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        state.atRisk.forEach { position ->
                            AtRiskRow(position)
                        }
                    }
                }

                // ── Live activity ────────────────────────────────────────────────
                TcCard {
                    TcCardHeader(stringResource(Res.string.home_live_activity)) { TcLiveBadge() }
                    TcGap(Tc.dimens.sectionGap)
                    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        state.activity.forEach { item ->
                            TcIconRow(
                                title = item.headline(),
                                subtitle = listOfNotNull(
                                    item.tier?.protocolName,
                                    item.counterparty?.short(),
                                ).joinToString(" · "),
                                icon = item.kind.glyph(),
                                tone = item.kind.tone(),
                                trailingTertiary = item.occurredAt.ago(),
                            )
                        }
                    }
                    TcGap(Tc.dimens.cardGap)
                    // Markets holds the protocol-wide borrow and liquidation lists.
                    TcSectionLink(stringResource(Res.string.action_view_all_activity)) {
                        nav.toOverflow(OverflowDestination.MARKETS)
                    }
                }

                // ── Borrowers by tier ────────────────────────────────────────────
                TcCard {
                    TcCardHeader(
                        stringResource(Res.string.home_borrowers_by_tier),
                        note = stringResource(Res.string.home_active_count, state.stats.activeBorrowers),
                    )
                    TcGap(Tc.dimens.sectionGap)
                    TcStackedBar(
                        state.stats.borrowersByTier.map { (tier, count) ->
                            count.toFloat() to Tc.colors.tier(tier).dot
                        },
                    )
                    TcGap(Tc.dimens.sectionGap)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.stats.borrowersByTier.entries.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                pair.forEach { (tier, count) ->
                                    Row(
                                        Modifier.weight(1f),
                                        Arrangement.spacedBy(7.dp),
                                        Alignment.CenterVertically,
                                    ) {
                                        Box(Modifier.size(6.dp).clip(CircleShape).background(Tc.colors.tier(tier).dot))
                                        Text(
                                            tier.protocolName,
                                            style = Tc.type.caption,
                                            color = Tc.colors.ink,
                                            modifier = Modifier.weight(1f),
                                        )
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
                        title = stringResource(Res.string.home_all_operational),
                        expanded = healthExpanded,
                        onToggle = { onEvent(HomeEvent.ToggleHealth) },
                    )
                    if (healthExpanded) {
                        TcGap(Tc.dimens.sectionGap)
                        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                            protocolServices.forEach { (service, ok) ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    Arrangement.spacedBy(9.dp),
                                    Alignment.CenterVertically,
                                ) {
                                    Box(
                                        Modifier.size(6.dp).clip(CircleShape)
                                            .background(if (ok) Tc.colors.success else Tc.colors.danger),
                                    )
                                    Text(
                                        stringResource(service),
                                        style = Tc.type.body,
                                        color = Tc.colors.ink,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        if (ok) {
                                            stringResource(
                                                Res.string.health_operational,
                                            )
                                        } else {
                                            stringResource(Res.string.health_degraded)
                                        },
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
private fun AtRiskRow(position: AtRiskPosition) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(position.address.short(), style = Tc.type.numericBody, color = Tc.colors.ink)
            TcTierChip(position.tier, compact = true)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(position.debt.compact(), style = Tc.type.numericMicro, color = Tc.colors.inkSecondary)
            Spacer(Modifier.width(8.dp))
            Text(
                "${position.ltvBps.bpsPercent()} / ${position.thresholdBps.bpsPercent(0)}",
                style = Tc.type.numericMicro,
                color = Tc.colors.inkTertiary,
            )
            Spacer(Modifier.weight(1f))
            Text(
                position.healthFactor.toString(),
                style = Tc.type.numericBody,
                color = if (position.critical) Tc.colors.danger else Tc.colors.warning,
            )
        }
    }
}

// ── Display helpers ───────────────────────────────────────────────────────────
// Formatting lives at the UI edge, not in the domain: `Usdc` stays an exact 6-decimal integer all
// the way through, and only the last step turns it into "$12.42M".

private val protocolServices = listOf(
    Res.string.service_oracle to true,
    Res.string.service_liquidation_engine to true,
    Res.string.service_score_updates to true,
    Res.string.service_websocket to true,
)
