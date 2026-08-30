package credit.trace.design

/**
 * The one place the canonical mock figures are defined.
 *
 * The design set carries a conflict its own index flags: Loan #42 reads `5d left` with
 * `25.0 / 30 days elapsed` on Loan detail, but `30d left` on Portfolio and History. The
 * self-consistent reading is **today = Jun 17, 2026** — opened May 23, 25 days elapsed, 5 left,
 * $23.04 accrued at $0.92/day — so that is what is fixed here.
 *
 * Every `@Preview` and every artboard-comparison test reads from this object, so the numbers can
 * only be stated once and cannot drift screen to screen the way they did in the mocks.
 */
object PreviewData {

    const val TODAY = "2026-06-17"

    // ── Protocol ──────────────────────────────────────────────────────────────
    object Protocol {
        const val TVL = "$12.42M"
        const val TVL_DELTA = "+2.4% last 24h"
        const val BORROWED = "$8.21M"
        const val BORROWED_DELTA = "+4.1% last 24h"
        const val AVAILABLE = "$4.21M"
        const val UTILISATION_BPS = 6600
        const val KINK_BPS = 7000
        const val CAP_BPS = 9000
        const val ACTIVE_BORROWERS = 1_247
        const val AVERAGE_SCORE = 687
        const val SHARE_PRICE = "$1.0417"
        const val GROSS_APY_BPS = 560
        const val RESERVE_FACTOR_BPS = 1500
        const val NET_LP_APY_BPS = 476
        const val RESERVE_FUND = "$1.24M"
        const val LAST_BLOCK = "21,418,302"

        /** Sums to ACTIVE_BORROWERS. */
        val byTier = mapOf(
            Tier.DIAMOND to 32,
            Tier.PLATINUM to 156,
            Tier.GOLD to 487,
            Tier.SILVER to 412,
            Tier.BRONZE to 160,
        )
    }

    // ── User 0x3f2a…4e5f ──────────────────────────────────────────────────────
    object User {
        const val ADDRESS = "0x3f2a000000000000000000000000000000004e5f"
        const val ADDRESS_SHORT = "0x3f2a…4e5f"

        const val SCORE = 590
        val TIER = Tier.GOLD
        const val POINTS_TO_NEXT = 11          // 601 − 590
        const val CHANGE_30D = 78
        const val PEAK_SCORE = 680
        const val SIGNAL_COUNT = 14
        const val NET_SIGNAL_POINTS = 338      // 310+48+14+8+5+5−50−2
        const val BASE_SCORE = 252             // 252 + 338 = 590

        const val CREDIT_LIMIT = "$5,000"
        const val CREDIT_USED = "$2,880"       // = 2400 + 480, the two live principals
        const val CREDIT_AVAILABLE = "$2,120"
        const val CREDIT_USED_BPS = 5760
        const val APR_BPS = 1400
        const val LIMIT_INCREASE_DAYS = 42

        const val RATE_LIMIT_USED = "$500"
        const val RATE_LIMIT_TOTAL = "$2,500"
        const val RATE_LIMIT_RESET = "18h 22m"

        const val WALLET_BALANCE = "3,847.21 USDC"

        const val SBT_TOKEN_ID = "#1,204"
        const val SBT_MINTED = "Mar 12, 2024"
        const val SBT_STAKE = "50 USDC"

        const val LOANS_TOTAL = 10
        const val LOANS_REPAID_ON_TIME = 8
        const val DEFAULTS = 0

        const val LP_VALUE = "$10,417.00"
        const val LP_SHARES = "10,000,000,000"
        const val LP_POOL_SHARE = "0.08%"
        const val LP_DAILY = "$1.36"
        const val LP_ANNUAL = "$495.85"
        const val LP_PENDING = "$23.04"
        const val LP_DEPOSITED = "$10,000.00"

        const val NET_POSITION = "$7,536"
        const val YIELD_EARNED = "+$416"
        const val OUTSTANDING_DEBT = "−$2,881"
    }

    // ── Loans ─────────────────────────────────────────────────────────────────
    enum class LoanState { ACTIVE, GRACE, REPAID, DEFAULTED, LIQUIDATED }

    data class Loan(
        val id: String,
        val state: LoanState,
        val principal: String,
        val interest: String,
        val totalDue: String,
        val meta: String,
        val trailing: String,
        val repaidBps: Int,
        val scoreDelta: Int? = null,
    )

    val loans = listOf(
        Loan(
            id = "#42", state = LoanState.ACTIVE,
            principal = "$2,400", interest = "$23.04", totalDue = "$2,423.04",
            meta = "Opened May 23 · 30d deadline · Gold tier",
            trailing = "5d left", repaidBps = 0,
        ),
        Loan(
            id = "#39", state = LoanState.GRACE,
            principal = "$480", interest = "$12.40", totalDue = "$492.40",
            meta = "Opened May 14 · deadline passed · −50 pts applied",
            trailing = "1d left", repaidBps = 0, scoreDelta = -50,
        ),
        Loan(
            id = "#38", state = LoanState.REPAID,
            principal = "$3,100", interest = "$0", totalDue = "$3,100",
            meta = "May 10 → May 21 · on time",
            trailing = "Closed", repaidBps = 10_000, scoreDelta = 22,
        ),
        Loan(
            id = "#31", state = LoanState.REPAID,
            principal = "$1,800", interest = "$0", totalDue = "$1,800",
            meta = "Apr 28 → May 12 · late",
            trailing = "Closed", repaidBps = 10_000, scoreDelta = -50,
        ),
    )

    /** Loan #42 accrual, consistent with TODAY. */
    object Accrual {
        const val DAYS_ELAPSED = "25.0 / 30 days elapsed"
        const val DAILY_RATE = "$0.92 / day"
        const val BLOCKS_ELAPSED = "1,080,000"
        const val PROJECTED_AT_DEADLINE = "$2,427.60"
        const val DEADLINE = "Jun 22, 2026"
    }

    // ── Signals ───────────────────────────────────────────────────────────────
    data class Signal(val label: String, val points: Int, val magnitudeBps: Int)

    val signalBreakdown = listOf(
        Signal("On-time repayments (×8)", 310, 10_000),
        Signal("Cross-protocol repay (×3)", 48, 1_550),
        Signal("Wallet age (14 mo)", 14, 450),
        Signal("DAO participation (×6)", 8, 260),
        Signal("Token holdings", 5, 180),
        Signal("SBT stake deposit", 5, 180),
        Signal("Late repayment (×1)", -50, 1_610),
        Signal("Inactivity decay", -2, 100),
    )
}
