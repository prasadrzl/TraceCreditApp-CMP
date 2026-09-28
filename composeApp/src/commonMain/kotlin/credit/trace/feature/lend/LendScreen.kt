package credit.trace.feature.lend

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.chain.ChainEnv
import credit.trace.chain.TxHash
import credit.trace.design.*
import credit.trace.feature.UiState
import credit.trace.feature.axisTicks
import credit.trace.feature.bpsPercent
import credit.trace.feature.compact
import credit.trace.feature.money
import credit.trace.feature.percent
import credit.trace.feature.sharePrice
import credit.trace.feature.shortDate
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.feature.toDollars
import credit.trace.feature.whole
import credit.trace.nav.ScreenNav
import credit.trace.nav.TopLevelTab
import credit.trace.resources.*
import credit.trace.ui.TcBarChip
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcTopBar
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Lend — money in, so every action colour is green.
 *
 * Violet appears only where it still means borrowing: the borrow-volume bars and the current
 * borrow APR. That split is load-bearing and easy to lose when components are shared with Borrow,
 * which is why [TcTone] is passed explicitly at every call site here rather than defaulted.
 */
@Composable
fun LendScreen(
    modifier: Modifier = Modifier,
    nav: ScreenNav = ScreenNav(),
    viewModel: LendViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val amount by viewModel.amount.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()

    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier) { viewModel.onEvent(LendEvent.Refresh) }
        is UiState.Content<LendUiState> ->
            LendContent(s.data, amount, mode, viewModel::onEvent, nav, modifier)
    }
}

@Composable
fun LendContent(
    state: LendUiState,
    amount: String,
    mode: Int,
    onEvent: (LendEvent) -> Unit,
    nav: ScreenNav = ScreenNav(),
    modifier: Modifier = Modifier,
) {
    val preset = lendPresets.indexOf(amount)
    val depositing = mode == 0
    val amountValue = amount.toDoubleOrNull() ?: 0.0

    val chain = koinInject<ChainEnv>()
    Column(modifier.verticalScroll(rememberScrollState())) {
        TcTopBar(
            title = stringResource(Res.string.lend_title),
            subtitle = stringResource(Res.string.lend_subtitle),
            // Tinted for the dark band — successSubtle is a light-ground colour and vanishes here.
            actions = { TcBarChip(stringResource(Res.string.lend_vault_chip, chain.label)) },
        )

        TcScreenBody {
            // ── LP position hero ─────────────────────────────────────────────
            TcCard {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
                    Column {
                        Text(
                            stringResource(Res.string.lend_your_position_caps),
                            style = Tc.type.microLabel,
                            color = Tc.colors.inkTertiary,
                        )
                        Text(state.position.value.money(), style = Tc.type.heroPrimary, color = Tc.colors.ink)
                        Text(
                            stringResource(Res.string.lend_lp_shares, state.position.shares),
                            style = Tc.type.numericMicro,
                            color = Tc.colors.inkTertiary,
                        )
                    }
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(Tc.colors.successSubtle)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            stringResource(Res.string.lend_net_apy_chip, state.terms.netApyBps.bpsPercent(2)),
                            style = Tc.type.numericCaption,
                            color = Tc.colors.success,
                        )
                    }
                }
                TcGap(Tc.dimens.sectionGap)
                TcProgressRail(
                    state.position.deposited.toDollars().toFloat() /
                        state.position.value.toDollars().toFloat().coerceAtLeast(1f),
                    height = 6.dp,
                    fill = Tc.colors.success,
                )
                TcGap(7.dp)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text(
                        stringResource(Res.string.lend_your_shares),
                        style = Tc.type.micro,
                        color = Tc.colors.inkSecondary,
                    )
                    Text(
                        stringResource(Res.string.lend_of_pool, state.position.poolSharePercent.percent()),
                        style = Tc.type.numericMicro,
                        color = Tc.colors.inkTertiary,
                    )
                }
                TcGap(Tc.dimens.sectionGap)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniTile(
                        stringResource(Res.string.lend_est_daily),
                        state.position.dailyYield.money(),
                        Modifier.weight(1f),
                    )
                    MiniTile(
                        stringResource(Res.string.lend_est_annual),
                        state.position.annualYield.money(),
                        Modifier.weight(1f),
                    )
                    MiniTile(
                        stringResource(Res.string.label_pending),
                        state.position.pendingYield.money(),
                        Modifier.weight(1f),
                        TcTone.SUCCESS,
                    )
                }
            }

            // ── Deposit / Withdraw ───────────────────────────────────────────
            TcCard {
                TcSegmentedControl(
                    options = listOf(
                        stringResource(Res.string.label_deposit),
                        stringResource(Res.string.label_withdraw),
                    ),
                    selectedIndex = mode,
                    onSelect = { onEvent(LendEvent.SelectMode(it)) },
                    tone = TcTone.SUCCESS,
                )
                TcGap(Tc.dimens.cardGap)
                Text(stringResource(Res.string.label_amount), style = Tc.type.caption, color = Tc.colors.inkSecondary)
                TcGap(6.dp)
                if (depositing) {
                    TcAmountField(
                        value = amount,
                        onValueChange = { onEvent(LendEvent.AmountChanged(it)) },
                        tone = TcTone.SUCCESS,
                    )
                    TcGap(Tc.dimens.cardGap)
                    TcPresetChips(
                        lendPresets.map { "$" + it },
                        selectedIndex = preset,
                        onSelect = { onEvent(LendEvent.PresetSelected(it)) },
                        tone = TcTone.SUCCESS,
                    )
                    TcGap(Tc.dimens.cardGap)
                    TcInsetPanel {
                        TcKeyValueRow(stringResource(Res.string.lend_usdc_deposited), money(amountValue))
                        TcKeyValueRow(
                            stringResource(Res.string.lend_shares_received),
                            sharesFor(amountValue, state.terms.sharePrice),
                        )
                        TcKeyValueRow(stringResource(Res.string.label_share_price), state.terms.sharePrice.sharePrice())
                        TcKeyValueRow(
                            stringResource(Res.string.lend_new_pool_share),
                            poolShareAfter(state, amountValue),
                        )
                        TcKeyValueRow(
                            stringResource(Res.string.lend_est_annual_yield),
                            money(amountValue * state.terms.netApyBps / 10_000.0),
                            valueColor = Tc.colors.success,
                        )
                    }
                } else {
                    TcAmountField(
                        value = state.position.shares,
                        onValueChange = {},
                        unit = stringResource(Res.string.unit_shares),
                        tone = TcTone.SUCCESS,
                        trailing = { TcMaxChip(TcTone.SUCCESS) },
                    )
                    TcGap(Tc.dimens.cardGap)
                    TcInsetPanel {
                        TcKeyValueRow(stringResource(Res.string.lend_shares_redeemed), state.position.shares)
                        TcKeyValueRow(stringResource(Res.string.lend_usdc_received), state.position.value.money())
                        TcKeyValueRow(stringResource(Res.string.lend_pool_share_after), "0.00%")
                        TcKeyValueRow(
                            stringResource(Res.string.label_available_liquidity),
                            state.stats.available.compact(),
                        )
                    }
                    TcGap(Tc.dimens.cardGap)
                    TcInsetPanel {
                        Text(
                            stringResource(Res.string.lend_withdraw_all_note, state.position.pendingYield.money()),
                            style = Tc.type.caption,
                            color = Tc.colors.inkSecondary,
                        )
                    }
                }
            }

            // ── APY breakdown ────────────────────────────────────────────────
            TcCard {
                TcCardHeader(stringResource(Res.string.lend_apy_breakdown))
                TcGap(11.dp)
                TcKeyValueRow(stringResource(Res.string.lend_gross_apy), state.terms.grossApyBps.bpsPercent(2))
                TcKeyValueRow(
                    stringResource(Res.string.lend_reserve_cut, state.terms.reserveFactorBps.bpsPercent(0)),
                    "−" + (state.terms.grossApyBps - state.terms.netApyBps).bpsPercent(2),
                    valueColor = Tc.colors.danger,
                )
                TcGap(11.dp)
                Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
                TcGap(11.dp)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(stringResource(Res.string.lend_net_apy), style = Tc.type.emphasis, color = Tc.colors.ink)
                    Text(state.terms.netApyBps.bpsPercent(2), style = Tc.type.tileValue, color = Tc.colors.success)
                }
            }

            // ── Pool utilisation ─────────────────────────────────────────────
            TcCard {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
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
                                Res.string.lend_below_kink,
                            )
                        } else {
                            stringResource(Res.string.lend_above_kink)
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
                            stringResource(Res.string.lend_kink_marker, state.stats.kinkBps.bpsPercent(0)),
                            Tc.colors.warning,
                        ),
                        RailMarker(
                            state.stats.capBps / 10_000f,
                            stringResource(Res.string.lend_cap_marker, state.stats.capBps.bpsPercent(0)),
                            Tc.colors.danger,
                        ),
                    ),
                    fill = Tc.colors.success,
                )
                TcGap(6.dp)
                TcAxisLabels(listOf("0%", "50%", "100%"))
                TcGap(Tc.dimens.sectionGap)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Violet here on purpose: this is the borrow side of the pool.
                    MiniTile(
                        stringResource(Res.string.lend_borrow_apr),
                        state.borrowAprRange?.let { (lo, hi) ->
                            stringResource(Res.string.lend_apr_range, lo.bpsPercent(), hi.bpsPercent())
                        } ?: "\u2014",
                        Modifier.weight(1f),
                        TcTone.BRAND,
                        stringResource(Res.string.lend_by_tier),
                    )
                    MiniTile(
                        stringResource(Res.string.lend_max_utilisation),
                        state.stats.capBps.bpsPercent(0),
                        Modifier.weight(1f),
                        TcTone.WARNING,
                        stringResource(Res.string.lend_halts_above),
                    )
                }
                TcGap(8.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniTile(
                        stringResource(Res.string.lend_gross_pool_apy),
                        state.terms.grossApyBps.bpsPercent(2),
                        Modifier.weight(1f),
                        sub = stringResource(Res.string.lend_before_reserve_cut),
                    )
                    MiniTile(
                        stringResource(Res.string.lend_reserve_factor),
                        state.terms.reserveFactorBps.bpsPercent(0),
                        Modifier.weight(1f),
                        sub = stringResource(Res.string.lend_absorbs_bad_debt),
                    )
                }
                TcGap(8.dp)
                TcInsetPanel {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
                        Text(
                            stringResource(Res.string.lend_reserve_fund_balance, state.terms.reserveFund.compact()),
                            style = Tc.type.caption,
                            color = Tc.colors.inkSecondary,
                        )
                        Text(
                            stringResource(
                                Res.string.lend_reserve_share_of_tvl,
                                state.terms.reserveFactorBps.bpsPercent(0),
                            ),
                            style = Tc.type.micro,
                            color = Tc.colors.inkTertiary,
                        )
                    }
                }
            }

            // ── 7-day yield and volume ───────────────────────────────────────
            TcCard {
                TcCardHeader(stringResource(Res.string.lend_yield_title, state.yieldSeries.size))
                TcGap(Tc.dimens.sectionGap)
                TcGroupedBars(
                    state.yieldSeries.map { it.yieldShare to it.borrowShare },
                    height = 110.dp,
                    firstColor = Tc.colors.success,
                    secondColor = Tc.colors.brand,
                )
                TcGap(8.dp)
                TcAxisLabels(state.yieldSeries.map { it.date.shortDate() }.axisTicks(count = 7))
                TcGap(Tc.dimens.cardGap)
                TcLegend(
                    listOf(
                        stringResource(Res.string.lend_daily_yield) to Tc.colors.success,
                        stringResource(Res.string.lend_borrow_volume) to Tc.colors.brand,
                    ),
                )
                TcGap(Tc.dimens.cardGap)
                Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
                TcGap(Tc.dimens.cardGap)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text(
                        stringResource(
                            Res.string.lend_avg_apy,
                            state.yieldSeries.size,
                            state.averageApyBps.bpsPercent(2),
                        ),
                        style = Tc.type.numericMicro,
                        color = Tc.colors.inkSecondary,
                    )
                    Text(
                        stringResource(Res.string.lend_per_day, money(state.dailyYieldAtAverage)),
                        style = Tc.type.numericMicro,
                        color = Tc.colors.inkSecondary,
                    )
                }
            }

            // ── Transaction history ──────────────────────────────────────────
            TcCard {
                TcCardHeader(stringResource(Res.string.lend_transaction_history))
                TcGap(Tc.dimens.sectionGap)
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    state.transactions.forEach { tx ->
                        TcIconRow(
                            title = if (tx.inbound) {
                                stringResource(
                                    Res.string.label_deposit,
                                )
                            } else {
                                stringResource(Res.string.label_withdrawal)
                            },
                            subtitle = tx.txHash?.let { TxHash(it).short() } ?: "\u2014",
                            icon = if (tx.inbound) "↑" else "↓",
                            tone = if (tx.inbound) TcTone.SUCCESS else TcTone.NEUTRAL,
                            trailingPrimary = (if (tx.inbound) "+" else "−") + tx.amount.whole(),
                            trailingPrimaryTone = if (tx.inbound) TcTone.SUCCESS else TcTone.NEUTRAL,
                            trailingTertiary = tx.occurredAt.shortDate(),
                        )
                    }
                }
                TcGap(Tc.dimens.cardGap)
                TcSectionLink(stringResource(Res.string.lend_view_all_transactions), tone = TcTone.SUCCESS) {
                    nav.toTab(TopLevelTab.PORTFOLIO)
                }
            }
        }
    }
}

/** Shares a deposit buys at the current share price. */
private fun sharesFor(amount: Double, sharePrice: Double): String {
    val price = sharePrice.takeIf { it > 0.0 } ?: return "—"
    return (amount / price).toLong().toString().reversed().chunked(3).joinToString(",").reversed()
}

/** Pool share once this deposit lands. */
private fun poolShareAfter(state: LendUiState, amount: Double): String {
    val tvl = state.stats.tvl.toDollars() + amount
    if (tvl <= 0.0) return "—"
    val mine = state.position.value.toDollars() + amount
    // Via bpsPercent so a share under a tenth of a percent keeps its leading zero — splitting the
    // basis points by hand printed 8bps as "0.8%", overstating the depositor's share tenfold.
    return ((mine / tvl) * 10_000).toInt().bpsPercent(decimals = 2)
}

/** Quick-amount chips and axis ticks: UI copy, so they sit with the screen, not in the domain. */
private val lendPresets = listOf("500", "1000", "5000", "10000")

@Composable
private fun MiniTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    tone: TcTone = TcTone.NEUTRAL,
    sub: String? = null,
) {
    val emphasised = tone == TcTone.WARNING
    Column(
        modifier
            .clip(RoundedCornerShape(Tc.dimens.radiusInset))
            .background(if (emphasised) Tc.colors.warningSubtle else Tc.colors.surface)
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            label.uppercase(),
            style = Tc.type.microLabel,
            color = if (emphasised) Tc.colors.warning else Tc.colors.inkTertiary,
        )
        Text(
            value,
            style = Tc.type.tileValue,
            color = when (tone) {
                TcTone.NEUTRAL -> Tc.colors.ink
                TcTone.BRAND -> Tc.colors.brand
                TcTone.SUCCESS -> Tc.colors.success
                TcTone.WARNING -> Tc.colors.warning
                TcTone.DANGER -> Tc.colors.danger
            },
        )
        sub?.let {
            Text(
                it,
                style = Tc.type.micro,
                color = if (emphasised) Tc.colors.warning else Tc.colors.inkTertiary,
            )
        }
    }
}
