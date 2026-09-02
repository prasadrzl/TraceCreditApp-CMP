package credit.trace

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import credit.trace.design.Tc
import credit.trace.design.LoanDetails
import credit.trace.design.TcCard
import credit.trace.design.TcTheme
import credit.trace.design.TcTone
import credit.trace.feature.borrow.BorrowScreen
import credit.trace.feature.gallery.GalleryScreen
import credit.trace.feature.history.HistoryScreen
import credit.trace.feature.home.HomeScreen
import credit.trace.feature.lend.LendScreen
import credit.trace.feature.liquidations.LiquidationsScreen
import credit.trace.feature.loandetail.LoanDetailScreen
import credit.trace.feature.markets.MarketsScreen
import credit.trace.feature.onboarding.OnboardingScreen
import credit.trace.feature.portfolio.PortfolioScreen
import credit.trace.feature.reputation.ReputationScreen
import credit.trace.feature.scorelog.ScoreHistoryScreen
import credit.trace.feature.tx.TxSheetHost
import credit.trace.feature.tx.TxSheetState
import credit.trace.feature.tx.rememberTxSheetState
import credit.trace.nav.OverflowDestination
import credit.trace.nav.ScreenNav
import credit.trace.nav.TopLevelTab
import credit.trace.ui.TcBottomBar
import credit.trace.ui.TcScreenScaffold
import credit.trace.ui.TcStickyAction

/**
 * Root composable, shared by Android and iOS.
 *
 * Navigation is a small sealed state rather than a `NavHost` while the graph is this shallow —
 * five tabs, four overflow destinations, one pushed detail. The typed route table in
 * `nav/Navigation.kt` is written and ready; moving to `NavHost` becomes worthwhile once
 * destinations start taking arguments beyond a loan id.
 *
 * Screens render from `PreviewData`, so this is the design made real and reviewable rather than a
 * data-complete app. Swapping in the repository flows is contained to each screen's top.
 */
@Composable
fun App() {
    TcTheme {
        var onboarded by rememberSaveable { mutableStateOf(true) }
        var tab by rememberSaveable { mutableStateOf(TopLevelTab.HOME.ordinal) }
        var overflow by rememberSaveable { mutableStateOf<String?>(null) }
        var openLoan by rememberSaveable { mutableStateOf<String?>(null) }
        var overflowSheet by rememberSaveable { mutableStateOf(false) }
        val txSheet = rememberTxSheetState()

        if (!onboarded) {
            OnboardingScreen(onDone = { onboarded = true })
            return@TcTheme
        }

        val selected = TopLevelTab.entries[tab]
        val pushed = openLoan != null || overflow != null

        // One navigation contract, handed to every screen. Every destination the design set links
        // to resolves here — a link with nowhere to go would show up as an unused field.
        val nav = ScreenNav(
            toTab = { openLoan = null; overflow = null; tab = it.ordinal },
            toOverflow = { openLoan = null; overflow = it.name },
            toLoan = { openLoan = it },
            openSheet = { txSheet.value = it },
            openMore = { overflowSheet = true },
        )

        Box(Modifier.fillMaxSize()) {
            TcScreenScaffold(
                bottomBar = {
                    // Pushed screens keep the tab bar so the user is never stranded.
                    TcBottomBar(selected, onSelect = { newTab ->
                        openLoan = null
                        overflow = null
                        tab = newTab.ordinal
                    })
                },
                stickyAction = {
                    // Only the two money flows carry a sticky CTA, and only when they're on top.
                    if (!pushed) {
                        when (selected) {
                            TopLevelTab.BORROW -> TcStickyAction(
                                label = "Borrow $500 USDC",
                                tone = TcTone.BRAND,
                                caption = "SBT verified · whitelist checked · rate limit checked",
                                onClick = {
                                    txSheet.value = TxSheetState.BorrowConfirm(
                                        amount = "$500.00 USDC",
                                        interest = "$5.75",
                                        total = "$505.75",
                                    )
                                },
                            )
                            TopLevelTab.LEND -> TcStickyAction(
                                label = "Deposit $1,000 USDC",
                                tone = TcTone.SUCCESS,
                                caption = "ERC-4626 vault · no lock-up · withdraw anytime",
                                onClick = {
                                    txSheet.value = TxSheetState.DepositConfirm(
                                        amount = "$1,000.00 USDC",
                                        shares = "959,969,281",
                                        annualYield = "$47.60",
                                    )
                                },
                            )
                            else -> Unit
                        }
                    } else if (openLoan != null) {
                        // A settled loan has nothing to repay, so it gets no action bar.
                        val loan = LoanDetails.of(openLoan!!)
                        if (loan.repayable) {
                            TcStickyAction(
                                label = "Repay ${loan.outstanding.removeSuffix(" USDC")}",
                                tone = TcTone.SUCCESS,
                                onClick = {
                                    txSheet.value = TxSheetState.RepayConfirm(
                                        amount = loan.outstanding,
                                        loanId = loan.id,
                                        scoreDelta = loan.scoreDelta,
                                    )
                                },
                            )
                        }
                    }
                },
            ) {
                val m = Modifier.fillMaxSize()
                when {
                    openLoan != null -> LoanDetailScreen(openLoan!!, m) { openLoan = null }

                    overflow != null -> when (overflow) {
                        OverflowDestination.MARKETS.name -> MarketsScreen(m) { overflow = null }
                        OverflowDestination.HISTORY.name -> HistoryScreen(
                            m,
                            onBack = { overflow = null },
                            onOpenLoan = { openLoan = it },
                        )
                        OverflowDestination.LIQUIDATIONS.name -> LiquidationsScreen(m) { overflow = null }
                        OverflowDestination.GALLERY.name -> GalleryScreen(m) { overflow = null }
                        else -> ScoreHistoryScreen(m) { overflow = null }
                    }

                    else -> when (selected) {
                        TopLevelTab.HOME -> HomeScreen(m, nav)
                        TopLevelTab.BORROW -> BorrowScreen(m, nav)
                        TopLevelTab.LEND -> LendScreen(m, nav)
                        TopLevelTab.REPUTATION -> ReputationScreen(m, nav)
                        TopLevelTab.PORTFOLIO -> PortfolioScreen(m, nav)
                    }
                }
            }

            // One host for every transaction sheet, as tx-modal-provider.tsx is on the web.
            TxSheetHost(txSheet)

            if (overflowSheet) {
                OverflowSheet(
                    onDismiss = { overflowSheet = false },
                    onSelect = {
                        overflowSheet = false
                        overflow = it.name
                    },
                )
            }
        }
    }
}

/**
 * The app-bar overflow — a direct port of the web navbar's "More" dropdown.
 *
 * Markets lives here rather than in the tab bar: it is the most browse-oriented screen and the
 * least tied to an action, so it loses its slot to Reputation, which is the product's thesis.
 */
@Composable
private fun OverflowSheet(onDismiss: () -> Unit, onSelect: (OverflowDestination) -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x80141311))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Tc.colors.card)
                .navigationBarsPadding()
                .padding(Tc.dimens.gutter),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("More", style = Tc.type.screenTitle, color = Tc.colors.ink)
            OverflowDestination.entries.forEach { dest ->
                TcCard(onClick = { onSelect(dest) }, padding = 14.dp) {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(dest.label, style = Tc.type.emphasis, color = Tc.colors.ink)
                            Text(dest.subtitle, style = Tc.type.micro, color = Tc.colors.inkTertiary)
                        }
                        Text("›", style = Tc.type.body, color = Tc.colors.inkTertiary)
                    }
                }
            }
        }
    }
}
