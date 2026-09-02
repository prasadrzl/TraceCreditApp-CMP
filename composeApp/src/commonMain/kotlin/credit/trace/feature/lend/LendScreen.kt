package credit.trace.feature.lend

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.nav.ScreenNav
import credit.trace.nav.TopLevelTab
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcTopBar

/**
 * Lend — money in, so every action colour is green.
 *
 * Violet appears only where it still means borrowing: the borrow-volume bars and the current
 * borrow APR. That split is load-bearing and easy to lose when components are shared with Borrow,
 * which is why [TcTone] is passed explicitly at every call site here rather than defaulted.
 */
@Composable
fun LendScreen(modifier: Modifier = Modifier, nav: ScreenNav = ScreenNav()) {
    var mode by remember { mutableIntStateOf(0) }        // 0 deposit, 1 withdraw
    val presetAmounts = listOf("500", "1000", "5000", "10000")
    var amount by remember { mutableStateOf("1000") }
    val preset = presetAmounts.indexOf(amount)
    val depositing = mode == 0

    Column(modifier.verticalScroll(rememberScrollState())) {
        TcTopBar(
            title = "Lend",
            subtitle = "Deposit USDC and earn yield from borrower interest",
            actions = {
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Tc.colors.successSubtle)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text("ERC-4626 · Base", style = Tc.type.chip, color = Tc.colors.success)
                }
            },
        )

        TcScreenBody {
            // ── LP position hero ─────────────────────────────────────────────
            TcCard {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
                    Column {
                        Text("YOUR LP POSITION", style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                        Text(PreviewData.User.LP_VALUE, style = Tc.type.heroPrimary, color = Tc.colors.ink)
                        Text(
                            "${PreviewData.User.LP_SHARES} LP shares",
                            style = Tc.type.numericMicro,
                            color = Tc.colors.inkTertiary,
                        )
                    }
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(Tc.colors.successSubtle)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text("4.76% net APY", style = Tc.type.numericCaption, color = Tc.colors.success)
                    }
                }
                TcGap(14.dp)
                TcProgressRail(0.34f, height = 6.dp, fill = Tc.colors.success)
                TcGap(7.dp)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("Your shares", style = Tc.type.micro, color = Tc.colors.inkSecondary)
                    Text(
                        "${PreviewData.User.LP_POOL_SHARE} of pool",
                        style = Tc.type.numericMicro,
                        color = Tc.colors.inkTertiary,
                    )
                }
                TcGap(14.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniTile("Est. daily", PreviewData.User.LP_DAILY, Modifier.weight(1f))
                    MiniTile("Est. annual", PreviewData.User.LP_ANNUAL, Modifier.weight(1f))
                    MiniTile("Pending", PreviewData.User.LP_PENDING, Modifier.weight(1f), TcTone.SUCCESS)
                }
            }

            // ── Deposit / Withdraw ───────────────────────────────────────────
            TcCard {
                TcSegmentedControl(
                    options = listOf("Deposit", "Withdraw"),
                    selectedIndex = mode,
                    onSelect = { mode = it },
                    tone = TcTone.SUCCESS,
                )
                TcGap(12.dp)
                Text("Amount", style = Tc.type.caption, color = Tc.colors.inkSecondary)
                TcGap(6.dp)
                if (depositing) {
                    TcAmountField(
                        value = amount,
                        onValueChange = { amount = it },
                        tone = TcTone.SUCCESS,
                    )
                    TcGap(12.dp)
                    TcPresetChips(
                        PreviewScreens.lendPresets,
                        selectedIndex = preset,
                        onSelect = { amount = presetAmounts[it] },
                        tone = TcTone.SUCCESS,
                    )
                    TcGap(12.dp)
                    TcInsetPanel {
                        TcKeyValueRow("USDC deposited", "$1,000.00")
                        TcKeyValueRow("LP shares received", "959,969,281")
                        TcKeyValueRow("Share price", PreviewData.Protocol.SHARE_PRICE)
                        TcKeyValueRow("New pool share", "0.09%")
                        TcKeyValueRow("Est. annual yield", "$47.60", valueColor = Tc.colors.success)
                    }
                } else {
                    TcAmountField(
                        value = PreviewData.User.LP_SHARES,
                        onValueChange = {},
                        unit = "shares",
                        tone = TcTone.SUCCESS,
                        trailing = { TcMaxChip(TcTone.SUCCESS) },
                    )
                    TcGap(12.dp)
                    TcInsetPanel {
                        TcKeyValueRow("Shares redeemed", PreviewData.User.LP_SHARES)
                        TcKeyValueRow("USDC received", PreviewData.User.LP_VALUE)
                        TcKeyValueRow("Pool share after", "0.00%")
                        TcKeyValueRow("Available liquidity", PreviewData.Protocol.AVAILABLE)
                    }
                    TcGap(12.dp)
                    TcInsetPanel {
                        Text(
                            "Withdrawing everything ends your yield. " +
                                "Pending ${PreviewData.User.LP_PENDING} is paid out with this redemption.",
                            style = Tc.type.caption,
                            color = Tc.colors.inkSecondary,
                        )
                    }
                }
            }

            // ── APY breakdown ────────────────────────────────────────────────
            TcCard {
                TcCardHeader("APY breakdown")
                TcGap(11.dp)
                TcKeyValueRow("Gross APY", "5.60%")
                TcKeyValueRow("Reserve cut (15%)", "−0.84%", valueColor = Tc.colors.danger)
                TcGap(11.dp)
                Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
                TcGap(11.dp)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("Net LP APY", style = Tc.type.emphasis, color = Tc.colors.ink)
                    Text("4.76%", style = Tc.type.tileValue, color = Tc.colors.success)
                }
            }

            // ── Pool utilisation ─────────────────────────────────────────────
            TcCard {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
                    Column {
                        Text("POOL UTILISATION", style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                        Text("66.0%", style = Tc.type.hero, color = Tc.colors.ink)
                    }
                    Text("below kink · healthy", style = Tc.type.caption, color = Tc.colors.success)
                }
                TcGap(14.dp)
                TcUtilisationRail(
                    fraction = 0.66f,
                    markers = listOf(
                        RailMarker(0.70f, "70% kink", Tc.colors.warning),
                        RailMarker(0.90f, "90% cap", Tc.colors.danger),
                    ),
                    fill = Tc.colors.success,
                )
                TcGap(6.dp)
                TcAxisLabels(listOf("0%", "50%", "100%"))
                TcGap(14.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Violet here on purpose: this is the borrow side of the pool.
                    MiniTile("Current borrow APR", "14.0%", Modifier.weight(1f), TcTone.BRAND, "Gold tier · below kink")
                    MiniTile("If util hits 80%", "~60%", Modifier.weight(1f), TcTone.WARNING, "jump multiplier fires")
                }
                TcGap(8.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniTile("Gross pool APY", "5.60%", Modifier.weight(1f), sub = "before reserve cut")
                    MiniTile("Reserve factor", "15%", Modifier.weight(1f), sub = "absorbs bad debt")
                }
                TcGap(8.dp)
                TcInsetPanel {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
                        Text(
                            "Reserve fund balance ${PreviewData.Protocol.RESERVE_FUND}",
                            style = Tc.type.caption,
                            color = Tc.colors.inkSecondary,
                        )
                        Text("10% of TVL", style = Tc.type.micro, color = Tc.colors.inkTertiary)
                    }
                }
            }

            // ── 7-day yield and volume ───────────────────────────────────────
            TcCard {
                TcCardHeader("7-day yield & volume")
                TcGap(14.dp)
                TcGroupedBars(
                    PreviewScreens.yieldSeries,
                    height = 110.dp,
                    firstColor = Tc.colors.success,
                    secondColor = Tc.colors.brand,
                )
                TcGap(8.dp)
                TcAxisLabels(PreviewScreens.yieldAxis)
                TcGap(12.dp)
                TcLegend(listOf("Daily yield" to Tc.colors.success, "Borrow volume" to Tc.colors.brand))
                TcGap(12.dp)
                Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
                TcGap(12.dp)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("7-day avg yield: $1.18/day", style = Tc.type.numericMicro, color = Tc.colors.inkSecondary)
                    Text("Annualised: $431/yr", style = Tc.type.numericMicro, color = Tc.colors.inkSecondary)
                }
            }

            // ── Transaction history ──────────────────────────────────────────
            TcCard {
                TcCardHeader("Transaction history")
                TcGap(14.dp)
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    PreviewScreens.lpTransactions.forEach { tx ->
                        TcIconRow(
                            title = tx.kind,
                            subtitle = tx.hash,
                            icon = if (tx.inbound) "↑" else "↓",
                            tone = if (tx.inbound) TcTone.SUCCESS else TcTone.NEUTRAL,
                            trailingPrimary = tx.amount,
                            trailingPrimaryTone = if (tx.inbound) TcTone.SUCCESS else TcTone.NEUTRAL,
                            trailingTertiary = tx.date,
                        )
                    }
                }
                TcGap(12.dp)
                TcSectionLink("View all transactions", tone = TcTone.SUCCESS) { nav.toTab(TopLevelTab.PORTFOLIO) }
            }
        }
    }
}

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
