package credit.trace

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import credit.trace.design.TcTheme
import credit.trace.design.TcTone
import credit.trace.feature.borrow.BorrowScreen
import credit.trace.feature.home.HomeScreen
import credit.trace.feature.lend.LendScreen
import credit.trace.feature.portfolio.PortfolioScreen
import credit.trace.feature.reputation.ReputationScreen
import credit.trace.nav.TopLevelTab
import credit.trace.ui.TcBottomBar
import credit.trace.ui.TcScreenScaffold
import credit.trace.ui.TcStickyAction

/**
 * Root composable, shared by Android and iOS.
 *
 * Tab state is a `rememberSaveable` int rather than a `NavHost` for now — the five tabs have no
 * arguments and no back stack between them, so the typed `NavHost` only starts paying for itself
 * with Loan detail and the overflow destinations. Swapping this out is a contained change; the
 * route table in `nav/Navigation.kt` is already written for it.
 *
 * Screens render from `PreviewData` while the ViewModels are still to come, so this is the design
 * made real and reviewable rather than a data-complete app.
 */
@Composable
fun App() {
    TcTheme {
        var tab by rememberSaveable { mutableStateOf(TopLevelTab.HOME.ordinal) }
        val selected = TopLevelTab.entries[tab]

        TcScreenScaffold(
            bottomBar = { TcBottomBar(selected, onSelect = { tab = it.ordinal }) },
            stickyAction = {
                // Only the two money flows carry a sticky CTA, and the tone is what keeps
                // violet = borrowing / green = lending intact.
                when (selected) {
                    TopLevelTab.BORROW -> TcStickyAction(
                        label = "Borrow $500 USDC",
                        tone = TcTone.BRAND,
                        caption = "SBT verified · whitelist checked · rate limit checked",
                    )
                    TopLevelTab.LEND -> TcStickyAction(
                        label = "Deposit $1,000 USDC",
                        tone = TcTone.SUCCESS,
                        caption = "ERC-4626 vault · no lock-up · withdraw anytime",
                    )
                    else -> Unit
                }
            },
        ) {
            val screenModifier = Modifier.fillMaxSize()
            when (selected) {
                TopLevelTab.HOME -> HomeScreen(screenModifier)
                TopLevelTab.BORROW -> BorrowScreen(screenModifier)
                TopLevelTab.LEND -> LendScreen(screenModifier)
                TopLevelTab.REPUTATION -> ReputationScreen(screenModifier)
                TopLevelTab.PORTFOLIO -> PortfolioScreen(screenModifier)
            }
        }
    }
}
