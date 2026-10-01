package credit.trace

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.data.ConnectionMonitor
import credit.trace.design.Tc
import credit.trace.design.TcCard
import credit.trace.design.TcSegmentedControl
import credit.trace.design.TcTheme
import credit.trace.domain.model.ThemeMode
import credit.trace.feature.BorrowStickyAction
import credit.trace.feature.LendStickyAction
import credit.trace.feature.RepayStickyAction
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
import credit.trace.feature.settings.ThemeViewModel
import credit.trace.feature.states.OfflineBar
import credit.trace.feature.tx.TxSheetHost
import credit.trace.feature.tx.TxViewModel
import credit.trace.nav.NavigationViewModel
import credit.trace.nav.OverflowDestination
import credit.trace.nav.Route
import credit.trace.nav.ScreenNav
import credit.trace.nav.TopLevelTab
import credit.trace.resources.*
import credit.trace.ui.TcBottomBar
import credit.trace.ui.TcScreenScaffold
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Root composable, shared by Android and iOS.
 *
 * Navigation is a small sealed state rather than a `NavHost` while the graph is this shallow —
 * five tabs, four overflow destinations, one pushed detail. The typed route table in
 * `nav/Navigation.kt` is written and ready; moving to `NavHost` becomes worthwhile once
 * destinations start taking arguments beyond a loan id.
 *
 * Screens render from their ViewModels, so this is the design made real and reviewable rather than a
 * data-complete app. Swapping in the repository flows is contained to each screen's top.
 */
@Composable
fun App() {
    val theme: ThemeViewModel = koinViewModel()
    val mode by theme.mode.collectAsStateWithLifecycle()
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    TcTheme(darkTheme = dark) {
        val navigation: NavigationViewModel = koinViewModel()
        val txViewModel: TxViewModel = koinViewModel()
        val connection = koinInject<ConnectionMonitor>()
        val offline by connection.degraded.collectAsStateWithLifecycle(initialValue = false)
        val state by navigation.state.collectAsStateWithLifecycle()

        // Neither screen until the session has been checked, or onboarding would flash.
        val onboarded = state.onboarded ?: return@TcTheme
        if (!onboarded) {
            OnboardingScreen(onDone = navigation::completeOnboarding)
            return@TcTheme
        }

        // One navigation contract, handed to every screen. Every destination the design set links
        // to resolves here — a link with nowhere to go would show up as an unused field.
        val nav = ScreenNav(
            toTab = navigation::selectTab,
            toOverflow = { navigation.push(it.route) },
            toLoan = navigation::openLoan,
            openSheet = txViewModel::open,
            openMore = navigation::openMore,
        )

        Box(Modifier.fillMaxSize()) {
            TcScreenScaffold(
                // Raised whenever a poller is serving cached data, so stale figures are never
                // presented as live. The data keeps showing behind it rather than blanking.
                banner = { if (offline) OfflineBar() },
                // Pushed screens keep the tab bar so the user is never stranded.
                bottomBar = { TcBottomBar(state.tab, onSelect = navigation::selectTab) },
                stickyAction = {
                    // Only the two money flows carry a sticky CTA, and only when they're on top.
                    // Each reads the same ViewModel as the screen above it, so the button always
                    // quotes the amount actually in the field.
                    when {
                        state.openLoanId != null -> RepayStickyAction(
                            state.openLoanId!!,
                            onOpenSheet = txViewModel::open,
                        )
                        state.isPushed -> Unit
                        state.tab == TopLevelTab.BORROW -> BorrowStickyAction(onOpenSheet = txViewModel::open)
                        state.tab == TopLevelTab.LEND -> LendStickyAction(onOpenSheet = txViewModel::open)
                    }
                },
            ) {
                val modifier = Modifier.fillMaxSize()
                when (val route = state.pushed ?: state.tab.route) {
                    is Route.LoanDetail -> LoanDetailScreen(route.loanId, modifier, onBack = navigation::back)
                    Route.Markets -> MarketsScreen(modifier, onBack = navigation::back)
                    Route.History -> HistoryScreen(
                        modifier,
                        onBack = navigation::back,
                        onOpenLoan = navigation::openLoan,
                    )
                    Route.Liquidations -> LiquidationsScreen(modifier, onBack = navigation::back)
                    Route.ScoreHistory -> ScoreHistoryScreen(modifier, onBack = navigation::back)
                    Route.Gallery -> GalleryScreen(modifier) { navigation.back() }
                    Route.Home -> HomeScreen(modifier, nav)
                    Route.Borrow -> BorrowScreen(modifier, nav)
                    Route.Lend -> LendScreen(modifier, nav)
                    Route.Reputation -> ReputationScreen(modifier, nav)
                    Route.Portfolio -> PortfolioScreen(modifier, nav)
                    Route.Onboarding -> Unit
                }
            }

            // One host for every transaction sheet, as tx-modal-provider.tsx is on the web.
            TxSheetHost(txViewModel)

            if (state.moreOpen) {
                OverflowSheet(
                    themeMode = mode,
                    onThemeMode = theme::setMode,
                    onDismiss = navigation::closeMore,
                    onSelect = { navigation.push(it.route) },
                )
            }
        }
    }
}

/**
 * The app-bar overflow — a direct port of the web navbar's stringResource(Res.string.more_title) dropdown.
 *
 * Markets lives here rather than in the tab bar: it is the most browse-oriented screen and the
 * least tied to an action, so it loses its slot to Reputation, which is the product's thesis.
 */
@Composable
private fun OverflowSheet(
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
    onSelect: (OverflowDestination) -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Tc.colors.scrim)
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
            Text(stringResource(Res.string.more_title), style = Tc.type.screenTitle, color = Tc.colors.ink)
            OverflowDestination.entries.forEach { dest ->
                TcCard(onClick = { onSelect(dest) }, padding = 14.dp) {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(dest.label), style = Tc.type.emphasis, color = Tc.colors.ink)
                            Text(stringResource(dest.subtitle), style = Tc.type.micro, color = Tc.colors.inkTertiary)
                        }
                        Text("›", style = Tc.type.body, color = Tc.colors.inkTertiary)
                    }
                }
            }
            TcCard(padding = 14.dp) {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(Res.string.more_appearance),
                            style = Tc.type.emphasis,
                            color = Tc.colors.ink,
                        )
                        Text(
                            stringResource(Res.string.more_appearance_subtitle),
                            style = Tc.type.micro,
                            color = Tc.colors.inkTertiary,
                        )
                    }
                    TcSegmentedControl(
                        options = ThemeMode.entries.map { stringResource(it.label()) },
                        selectedIndex = themeMode.ordinal,
                        onSelect = { onThemeMode(ThemeMode.entries[it]) },
                        modifier = Modifier.width(170.dp),
                        compact = true,
                    )
                }
            }
        }
    }
}

private fun ThemeMode.label(): StringResource = when (this) {
    ThemeMode.SYSTEM -> Res.string.theme_auto
    ThemeMode.LIGHT -> Res.string.theme_light
    ThemeMode.DARK -> Res.string.theme_dark
}
