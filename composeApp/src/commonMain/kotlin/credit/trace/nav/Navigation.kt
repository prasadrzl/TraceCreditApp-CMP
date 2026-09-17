package credit.trace.nav

import credit.trace.resources.*
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource

/**
 * The route table, mirroring the web app's Next.js routes.
 *
 * Five bottom tabs; Markets, History, Liquidations and Score history sit behind the app-bar
 * overflow — the same "More" pattern the web navbar already uses, with Markets demoted so
 * Reputation keeps a tab.
 */
sealed interface Route {

    // ── Tabs ──────────────────────────────────────────────────────────────────
    @Serializable data object Home : Route

    // web: /
    @Serializable data object Borrow : Route

    // web: /borrow
    @Serializable data object Lend : Route

    // web: /lend
    @Serializable data object Reputation : Route

    // web: /reputation
    @Serializable data object Portfolio : Route // web: /portfolio

    // ── Overflow ──────────────────────────────────────────────────────────────
    @Serializable data object Markets : Route

    // web: /markets
    @Serializable data object History : Route

    // web: /history
    @Serializable data object Liquidations : Route

    // web: /liquidations
    @Serializable data object ScoreHistory : Route

    // web: /score-history
    @Serializable data object Gallery : Route

    // ── Pushed ────────────────────────────────────────────────────────────────
    @Serializable data class LoanDetail(val loanId: String) : Route // web: /history/[id]

    // ── Flow ──────────────────────────────────────────────────────────────────
    @Serializable data object Onboarding : Route // web: /onboarding
}

/** The five bottom-bar destinations, in order. */
enum class TopLevelTab(val route: Route, val label: StringResource) {
    HOME(Route.Home, Res.string.tab_home),
    BORROW(Route.Borrow, Res.string.label_borrow),
    LEND(Route.Lend, Res.string.lend_title),
    REPUTATION(Route.Reputation, Res.string.reputation_title),
    PORTFOLIO(Route.Portfolio, Res.string.portfolio_title),
}

/** Overflow sheet entries. */
enum class OverflowDestination(val route: Route, val label: StringResource, val subtitle: StringResource) {
    MARKETS(Route.Markets, Res.string.markets_title, Res.string.more_markets_subtitle),
    HISTORY(Route.History, Res.string.history_title, Res.string.history_subtitle),
    LIQUIDATIONS(Route.Liquidations, Res.string.liquidations_title, Res.string.liquidations_subtitle),
    SCORE_HISTORY(Route.ScoreHistory, Res.string.reputation_score_history, Res.string.scorelog_subtitle),

    /**
     * Settings has no artboard in the design set, so it is not built. The gallery takes the slot:
     * it is the only way to reach the states that are gated on data the app does not have yet.
     */
    GALLERY(Route.Gallery, Res.string.gallery_title, Res.string.more_gallery_subtitle),
}

/** Screens that need a connected wallet; Home and Markets deliberately do not. */
fun Route.requiresWallet(): Boolean = when (this) {
    Route.Borrow, Route.Lend, Route.Portfolio, Route.Reputation,
    Route.History, Route.ScoreHistory, is Route.LoanDetail,
    -> true
    else -> false
}
