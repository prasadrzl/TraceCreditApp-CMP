package credit.trace.nav

import kotlinx.serialization.Serializable

/**
 * The route table, mirroring the web app's Next.js routes.
 *
 * Five bottom tabs; Markets, History, Liquidations and Score history sit behind the app-bar
 * overflow — the same "More" pattern the web navbar already uses, with Markets demoted so
 * Reputation keeps a tab.
 */
sealed interface Route {

    // ── Tabs ──────────────────────────────────────────────────────────────────
    @Serializable data object Home : Route          // web: /
    @Serializable data object Borrow : Route        // web: /borrow
    @Serializable data object Lend : Route          // web: /lend
    @Serializable data object Reputation : Route    // web: /reputation
    @Serializable data object Portfolio : Route     // web: /portfolio

    // ── Overflow ──────────────────────────────────────────────────────────────
    @Serializable data object Markets : Route       // web: /markets
    @Serializable data object History : Route       // web: /history
    @Serializable data object Liquidations : Route  // web: /liquidations
    @Serializable data object ScoreHistory : Route  // web: /score-history
    @Serializable data object Gallery : Route

    // ── Pushed ────────────────────────────────────────────────────────────────
    @Serializable data class LoanDetail(val loanId: String) : Route  // web: /history/[id]

    // ── Flow ──────────────────────────────────────────────────────────────────
    @Serializable data object Onboarding : Route    // web: /onboarding
}

/** The five bottom-bar destinations, in order. */
enum class TopLevelTab(val route: Route, val label: String) {
    HOME(Route.Home, "Home"),
    BORROW(Route.Borrow, "Borrow"),
    LEND(Route.Lend, "Lend"),
    REPUTATION(Route.Reputation, "Reputation"),
    PORTFOLIO(Route.Portfolio, "Portfolio"),
}

/** Overflow sheet entries. */
enum class OverflowDestination(val route: Route, val label: String, val subtitle: String) {
    MARKETS(Route.Markets, "Markets", "Rates, depth, and distribution"),
    HISTORY(Route.History, "History", "Your complete loan record"),
    LIQUIDATIONS(Route.Liquidations, "Liquidations", "Keeper-driven default recovery"),
    SCORE_HISTORY(Route.ScoreHistory, "Score history", "Every on-chain reputation signal"),

    /**
     * Settings has no artboard in the design set, so it is not built. The gallery takes the slot:
     * it is the only way to reach the states that are gated on data the app does not have yet.
     */
    GALLERY(Route.Gallery, "Design gallery", "Every state from the design set"),
}

/** Screens that need a connected wallet; Home and Markets deliberately do not. */
fun Route.requiresWallet(): Boolean = when (this) {
    Route.Borrow, Route.Lend, Route.Portfolio, Route.Reputation,
    Route.History, Route.ScoreHistory, is Route.LoanDetail -> true
    else -> false
}
