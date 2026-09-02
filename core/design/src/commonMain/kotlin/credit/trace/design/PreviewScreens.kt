package credit.trace.design

/**
 * Screen-level fixtures, extending [PreviewData] with the lists the five tabs render.
 *
 * Kept beside the canonical figures so every screen, preview and future artboard-comparison test
 * draws from one place — the cross-screen drift in the original web mocks came from exactly the
 * habit of restating numbers per page.
 */
object PreviewScreens {

    // ── Home ──────────────────────────────────────────────────────────────────

    data class AtRisk(
        val address: String,
        val tier: Tier,
        val debt: String,
        val ltv: String,
        val health: String,
        val critical: Boolean,
    )

    val atRisk = listOf(
        AtRisk("0x9b21…b7d2", Tier.PLATINUM, "$42,500", "83.0% / 85%", "1.03", critical = false),
        AtRisk("0x4f1a…7f8a", Tier.GOLD, "$18,200", "79.8% / 82%", "1.07", critical = false),
        AtRisk("0x7c3d…1c2d", Tier.SILVER, "$9,500", "80.5% / 80%", "0.99", critical = true),
        AtRisk("0xa1b2…a9b1", Tier.GOLD, "$31,000", "77.9% / 82%", "1.12", critical = false),
        AtRisk("0xe5f6…e4f5", Tier.BRONZE, "$4,200", "75.0% / 75%", "0.97", critical = true),
    )

    data class Activity(
        val action: String,
        val amount: String,
        val tier: Tier,
        val address: String,
        val ago: String,
        val tone: TcTone,
        val icon: String,
    )

    val liveActivity = listOf(
        Activity("Repaid", "$21,402", Tier.PLATINUM, "0xb397…e0d7", "just now", TcTone.SUCCESS, "✓"),
        Activity("Repaid", "$55,664", Tier.GOLD, "0x5929…7772", "just now", TcTone.SUCCESS, "✓"),
        Activity("Liquidated", "$38,926", Tier.PLATINUM, "0x5e0a…ad40", "1m ago", TcTone.DANGER, "!"),
        Activity("Borrowed", "$78,412", Tier.BRONZE, "0xf5c1…92bc", "2m ago", TcTone.BRAND, "↓"),
        Activity("Deposited", "$68,648", Tier.PLATINUM, "0xd643…2935", "4m ago", TcTone.SUCCESS, "↑"),
        Activity("Repaid", "$11,374", Tier.DIAMOND, "0x1061…de79", "6m ago", TcTone.SUCCESS, "✓"),
    )

    val protocolHealth = listOf(
        "Oracle (Pyth)" to true,
        "Liquidation engine" to true,
        "Score updates" to true,
        "WebSocket feed" to true,
    )

    /** 30 days of borrow/repay volume, normalised 0..1. */
    val volume: List<Pair<Float, Float>> = listOf(
        62, 48, 71, 55, 80, 44, 38, 66, 92, 58, 49, 74, 63, 41, 57,
        86, 70, 52, 45, 68, 77, 59, 36, 64, 88, 53, 47, 72, 60, 81,
    ).mapIndexed { i, b ->
        val repay = ((b * (0.55f + ((i * 37) % 60) / 100f)).coerceIn(14f, 96f))
        b / 100f to repay / 100f
    }

    val volumeAxis = listOf("Apr 24", "Apr 29", "May 4", "May 9", "May 14", "May 19")

    // ── Borrow ────────────────────────────────────────────────────────────────

    val borrowPresets = listOf("$250", "$500", "$1,000", "Max")

    data class ScoreSignal(val label: String, val sub: String, val points: Int, val tone: TcTone, val icon: String)

    val recentSignals = listOf(
        ScoreSignal("On-time repayment", "Loan #38 · 2d ago", 22, TcTone.SUCCESS, "✓"),
        ScoreSignal("DAO vote", "Snapshot · 5d ago", 2, TcTone.BRAND, "▮"),
        ScoreSignal("Cross-protocol repay", "EAS · Aave · 8d ago", 12, TcTone.BRAND, "⇄"),
        ScoreSignal("Late repayment", "Loan #31 · 14d ago", -50, TcTone.DANGER, "!"),
    )

    // ── Lend ──────────────────────────────────────────────────────────────────

    val lendPresets = listOf("$500", "$1,000", "$5,000", "$10,000")

    /** 7 days of daily yield vs borrow volume, normalised. */
    val yieldSeries: List<Pair<Float, Float>> = listOf(
        0.52f to 0.74f, 0.44f to 0.58f, 0.63f to 0.88f, 0.38f to 0.46f,
        0.71f to 0.66f, 0.57f to 0.80f, 0.66f to 0.93f,
    )

    val yieldAxis = listOf("May 17", "18", "19", "20", "21", "22", "23")

    data class LpTransaction(val kind: String, val hash: String, val amount: String, val date: String, val inbound: Boolean)

    val lpTransactions = listOf(
        LpTransaction("Deposit", "0xabc1…44f2", "+$5,000", "May 10", inbound = true),
        LpTransaction("Deposit", "0xde22…91bc", "+$5,000", "Apr 28", inbound = true),
        LpTransaction("Withdrawal", "0x77f3…1a44", "−$2,000", "Apr 15", inbound = false),
    )

    // ── Reputation ────────────────────────────────────────────────────────────

    val reputationTabs = listOf("Score", "Signals", "Attestations", "Decay")

    /** 30-day score history, ending at the canonical 590. */
    val scoreHistory: List<ChartPoint> = listOf(
        512f, 516f, 520f, 526f, 532f, 539f, 548f, 568f, 567f, 566f,
        566f, 565f, 564f, 564f, 563f, 554f, 554f, 553f, 553f, 552f,
        552f, 562f, 562f, 562f, 564f, 564f, 564f, 580f, 580f, 590f,
    ).mapIndexed { i, v ->
        ChartPoint(
            value = v,
            marker = when (i) {
                7 -> MarkerStyle.HOLLOW
                15 -> MarkerStyle.DANGER
                21, 24 -> MarkerStyle.HOLLOW
                29 -> MarkerStyle.CURRENT
                else -> MarkerStyle.NONE
            },
        )
    }

    data class ScoreEvent(
        val title: String,
        val sub: String,
        val points: Int,
        val resulting: Int,
        val ago: String,
        val tone: TcTone,
        val icon: String,
    )

    val scoreEvents = listOf(
        ScoreEvent("On-time repayment", "Loan #38 · block 19,512,004", 22, 590, "2d ago", TcTone.SUCCESS, "✓"),
        ScoreEvent("DAO governance vote", "Snapshot prop #47 · block 19,508,211", 2, 568, "5d ago", TcTone.BRAND, "▮"),
        ScoreEvent("Cross-protocol repayment", "EAS · Aave v3 · block 19,501,088", 12, 566, "8d ago", TcTone.BRAND, "⇄"),
        ScoreEvent("Late repayment penalty", "Loan #31 grace · block 19,488,770", -50, 554, "14d ago", TcTone.DANGER, "!"),
    )

    data class Attestation(
        val name: String,
        val sub: String,
        val status: String,
        val tone: TcTone,
        val attested: Int?,
        val quorum: Int = 5,
    )

    val attestations = listOf(
        Attestation("Protocol internal", "Last signal: 2d ago · Loan #38", "Active", TcTone.SUCCESS, null),
        Attestation("EAS · Aave v3", "Last attestation: 8d ago · 3 signals", "Active", TcTone.SUCCESS, 3),
        Attestation("Gitcoin Passport", "Last attestation: 21d ago", "Expiring soon", TcTone.WARNING, 2),
        Attestation("ENS domain", "No signals yet", "Not attested", TcTone.NEUTRAL, 0),
    )

    data class DecayItem(
        val signal: String,
        val window: String,
        val points: Int,
        val elapsed: Float,
        val atRisk: Boolean = false,
        val note: String? = null,
    )

    val decaySchedule = listOf(
        DecayItem("Late repayment (Loan #31)", "May 9, 2026 → May 9, 2027 · 12 mo", -50, 0.08f),
        DecayItem("Cross-protocol repay", "May 15, 2026 → May 15, 2027 · 12 mo", 48, 0.06f),
        DecayItem("DAO participation", "May 18, 2026 → Nov 18, 2026 · 6 mo", 8, 0.05f),
        DecayItem(
            "Gitcoin Passport", "May 2, 2026 → Nov 2, 2026 · 6 mo", 6, 0.76f, atRisk = true,
            note = "Re-attest before Nov 2 to keep these points. Expiry removes +6 pts from your score.",
        ),
    )

    // ── Portfolio ─────────────────────────────────────────────────────────────

    /** 30 days of LP value, debt and the resulting net position. */
    private val lpSeries = List(30) { i ->
        if (i < 17) 5300f + i * 7f else if (i == 17) 10400f else 10400f + (i - 17) * 1.35f
    }
    private val debtSeries = List(30) { i ->
        when {
            i < 6 -> 1800f
            i < 12 -> 2280f
            i < 17 -> 3580f
            i < 22 -> 3281f
            else -> 2881f
        }
    }
    val netSeries = lpSeries.zip(debtSeries) { lp, debt -> lp - debt }
    val lpValueSeries = lpSeries
    val debtValueSeries = debtSeries

    data class PortfolioActivity(
        val title: String,
        val sub: String,
        val amount: String,
        val ago: String,
        val tone: TcTone,
        val icon: String,
    )

    val portfolioActivity = listOf(
        PortfolioActivity("Loan repaid", "Loan #38 · +22 rep pts · block 19,512,004", "−$3,148", "2d ago", TcTone.SUCCESS, "✓"),
        PortfolioActivity("Borrow", "Loan #42 opened · 14% APR · 30d term", "+$2,400", "2d ago", TcTone.BRAND, "↓"),
        PortfolioActivity("EAS attestation", "Aave v3 cross-protocol · +12 rep pts", "Score +12", "8d ago", TcTone.SUCCESS, "⇄"),
        PortfolioActivity("LP deposit", "5,000 USDC · 4.8B shares", "+$5,000", "13d ago", TcTone.SUCCESS, "↑"),
        PortfolioActivity("Late penalty", "Loan #31 grace period · −50 pts", "Score −50", "14d ago", TcTone.DANGER, "!"),
    )

    val reputationSnapshotBars = listOf(
        Triple("On-time repayments", 310, 1.0f),
        Triple("Cross-protocol", 48, 0.155f),
        Triple("Late repayment", -50, 0.161f),
        Triple("Other signals", 32, 0.103f),
    )
}

/**
 * Fixtures for the pushed and overflow screens.
 *
 * Same discipline as [PreviewScreens] — one definition per figure, so Loan detail's accrual and
 * History's loan list cannot drift from each other the way the web mocks did.
 */
object PreviewDetail {

    // ── Markets ───────────────────────────────────────────────────────────────

    val marketTabs = listOf("Rates", "Depth", "Volume", "Distribution")

    val marketStats = listOf(
        "TVL" to PreviewData.Protocol.TVL,
        "Borrowed" to PreviewData.Protocol.BORROWED,
        "Utilisation" to "66.0%",
        "Avg score" to PreviewData.Protocol.AVERAGE_SCORE.toString(),
        "Borrowers" to "1,247",
    )

    /** Score distribution in 50-point buckets, normalised against the tallest. */
    val distribution: List<Float> = listOf(
        3, 4, 5, 6, 8, 10, 13, 16, 22, 30, 38, 46, 62, 80, 95, 88, 60, 38, 20, 9,
    ).map { it / 95f }

    val depthSupplied = List(20) { 11.4f + it * 0.055f }
    val depthBorrowed = List(20) { 7.6f + it * 0.032f }

    // ── History ───────────────────────────────────────────────────────────────

    val historyFilters = listOf("All", "Active", "Grace", "Repaid", "Defaulted")

    val historyStats = listOf(
        "Total borrowed" to "$12,180",
        "Total repaid" to "$9,300",
        "On-time" to "8 of 10",
        "Avg loan" to "$1,218",
        "Score from loans" to "+290",
    )

    /** The four canonical loans plus two older ones, for a list that reads as a real record. */
    val historyLoans = PreviewData.loans + listOf(
        PreviewData.Loan(
            id = "#27", state = PreviewData.LoanState.REPAID,
            principal = "$950", interest = "$0", totalDue = "$950",
            meta = "Apr 2 → Apr 16 · on time", trailing = "Closed",
            repaidBps = 10_000, scoreDelta = 18,
        ),
        PreviewData.Loan(
            id = "#24", state = PreviewData.LoanState.REPAID,
            principal = "$1,400", interest = "$0", totalDue = "$1,400",
            meta = "Mar 14 → Mar 28 · on time", trailing = "Closed",
            repaidBps = 10_000, scoreDelta = 20,
        ),
    )

    // ── Liquidations ──────────────────────────────────────────────────────────

    val liquidationStats = listOf(
        Triple("Total liquidations", "47", TcTone.NEUTRAL),
        Triple("Total recovered", "$1.82M", TcTone.SUCCESS),
        Triple("Written off", "$214,300", TcTone.DANGER),
        Triple("Last 24h", "3", TcTone.NEUTRAL),
    )

    data class Liquidation(
        val loanId: String,
        val borrower: String,
        val recovered: String,
        val writtenOff: String,
        val txHash: String,
        val ago: String,
    )

    val liquidations = listOf(
        Liquidation("#18", "0x5e0a…ad40", "$38,926", "$4,120", "0xa71c…39f2", "1m ago"),
        Liquidation("#12", "0x9b21…b7d2", "$21,400", "$0", "0xbb08…7d41", "3h ago"),
        Liquidation("#09", "0x7c3d…1c2d", "$8,900", "$1,850", "0xc219…04ae", "1d ago"),
    )

    val recoverySplit = listOf(
        Triple("Pool reimbursement", 82, TcTone.SUCCESS),
        Triple("Reserve top-up", 12, TcTone.BRAND),
        Triple("Keeper incentive", 6, TcTone.WARNING),
    )

    // ── Score history ─────────────────────────────────────────────────────────

    val scoreFilters = listOf("All", "Repayments", "Attestations", "Penalties", "Decay")

    /** 90 days, ending at the canonical 590. */
    val trend90d: List<ChartPoint> = List(90) { i ->
        val base = when {
            i < 20 -> 486f + i * 1.1f
            i < 40 -> 508f + (i - 20) * 0.9f
            i < 60 -> 526f + (i - 40) * 1.4f
            i < 68 -> 554f + (i - 60) * 1.2f
            i < 75 -> 604f
            i < 82 -> 554f + (i - 75) * 0.4f
            else -> 566f + (i - 82) * 3f
        }
        ChartPoint(
            value = base,
            marker = when (i) {
                67 -> MarkerStyle.HOLLOW
                75 -> MarkerStyle.DANGER
                82, 86 -> MarkerStyle.HOLLOW
                89 -> MarkerStyle.CURRENT
                else -> MarkerStyle.NONE
            },
        )
    }

    /** Reuses Reputation's events, plus one older milestone. */
    val scoreLogEvents = PreviewScreens.scoreEvents + listOf(
        PreviewScreens.ScoreEvent(
            "On-time repayment", "Loan #31 partial · block 19,472,330",
            18, 604, "22d ago", TcTone.SUCCESS, "✓",
        ),
        PreviewScreens.ScoreEvent(
            "Wallet age milestone", "12 months · block 19,455,102",
            6, 586, "28d ago", TcTone.NEUTRAL, "◷",
        ),
    )

    // ── Loan detail (#42) ─────────────────────────────────────────────────────

    val lifecycle = listOf(
        LifecycleStep("Requested", "May 23\n14:08", StepState.DONE),
        LifecycleStep("Active", "Today\nJun 17", StepState.CURRENT),
        LifecycleStep("Grace", state = StepState.PENDING),
        LifecycleStep("Defaulted", state = StepState.PENDING),
        LifecycleStep("Repaid", state = StepState.PENDING),
    )

    // ── Onboarding ────────────────────────────────────────────────────────────

    val wallets = listOf(
        "MetaMask" to TcTone.WARNING,
        "Rainbow" to TcTone.BRAND,
        "Coinbase Wallet" to TcTone.BRAND,
        "All wallets" to TcTone.NEUTRAL,
    )

    val landingPoints = listOf(
        Triple("Up to $100,000 credit at Diamond tier", "▮", TcTone.BRAND),
        Triple("Rates from 7% APR", "%", TcTone.SUCCESS),
        Triple("Your score is a soulbound token you own", "◈", TcTone.BRAND),
    )

    val sbtPoints = listOf(
        "Non-transferable" to "it can't be sold, bought, or borrowed",
        "ERC-5192" to "permanently bound to your wallet",
        "Guardian-protected" to "a 3-of-5 multisig can freeze it if your wallet is compromised",
    )

    val successNextSteps = listOf(
        "Connect an attestation source to earn your first points",
        "Bronze → Silver at 201 pts unlocks $500",
        "Track your score any time from the Reputation tab",
    )
}

/**
 * Per-loan detail, so Loan detail renders the loan it was actually given.
 *
 * The screen previously hard-coded #42's figures regardless of which loan opened it — the title
 * said #39 while the principal said $2,400. Keyed lookup makes that class of mistake structural
 * rather than a matter of remembering.
 */
data class LoanDetailData(
    val id: String,
    val state: PreviewData.LoanState,
    val stateLabel: String,
    val stateTone: TcTone,
    val opened: String,
    val deadline: String,
    val remaining: String,
    val principal: String,
    val accruedInterest: String,
    val outstanding: String,
    val dailyRate: String,
    val elapsed: String,
    val blocks: String,
    val projected: String,
    val creditUsed: String,
    val openTx: String,
    val lifecycle: List<LifecycleStep>,
    val scoreDelta: Int,
    val scoreNote: String,
    val repayable: Boolean,
)

object LoanDetails {

    private val active = listOf(
        LifecycleStep("Requested", "May 23\n14:08", StepState.DONE),
        LifecycleStep("Active", "Today\nJun 17", StepState.CURRENT),
        LifecycleStep("Grace", state = StepState.PENDING),
        LifecycleStep("Defaulted", state = StepState.PENDING),
        LifecycleStep("Repaid", state = StepState.PENDING),
    )

    private val grace = listOf(
        LifecycleStep("Requested", "May 14\n09:22", StepState.DONE),
        LifecycleStep("Active", "May 14\nJun 13", StepState.DONE),
        LifecycleStep("Grace", "Now\nexpires May 24", StepState.CURRENT),
        LifecycleStep("Defaulted", state = StepState.PENDING),
        LifecycleStep("Repaid", state = StepState.PENDING),
    )

    private val repaid = listOf(
        LifecycleStep("Requested", "May 10", StepState.DONE),
        LifecycleStep("Active", "May 10\nMay 21", StepState.DONE),
        LifecycleStep("Grace", state = StepState.PENDING),
        LifecycleStep("Defaulted", state = StepState.PENDING),
        LifecycleStep("Repaid", "May 21\non time", StepState.DONE),
    )

    private val all = listOf(
        LoanDetailData(
            id = "#42", state = PreviewData.LoanState.ACTIVE,
            stateLabel = "Active", stateTone = TcTone.SUCCESS,
            opened = "2026-05-23 14:08 UTC", deadline = "Jun 22, 2026", remaining = "5d left",
            principal = "$2,400 USDC", accruedInterest = "$23.04 USDC", outstanding = "$2,423.04 USDC",
            dailyRate = "$0.92 / day", elapsed = "25.0 / 30 days elapsed",
            blocks = "1,080,000", projected = "$2,427.60",
            creditUsed = "$2,400 / $5,000 · 48%", openTx = "0x8d41…b2e7",
            lifecycle = active, scoreDelta = 22,
            scoreNote = "Log-scaled · 9th repayment", repayable = true,
        ),
        LoanDetailData(
            id = "#39", state = PreviewData.LoanState.GRACE,
            stateLabel = "Grace period", stateTone = TcTone.WARNING,
            opened = "2026-05-14 09:22 UTC", deadline = "Jun 13, 2026", remaining = "1d 4h left",
            principal = "$480 USDC", accruedInterest = "$12.40 USDC", outstanding = "$492.40 USDC",
            dailyRate = "$0.18 / day", elapsed = "34.0 / 30 days elapsed",
            blocks = "1,468,800", projected = "$492.40",
            creditUsed = "$480 / $5,000 · 10%", openTx = "0x4b7e…a91c",
            lifecycle = grace, scoreDelta = -200,
            scoreNote = "Default penalty · 12-month credit freeze", repayable = true,
        ),
        LoanDetailData(
            id = "#38", state = PreviewData.LoanState.REPAID,
            stateLabel = "Repaid", stateTone = TcTone.NEUTRAL,
            opened = "2026-05-10 11:04 UTC", deadline = "May 21, 2026", remaining = "Closed",
            principal = "$3,100 USDC", accruedInterest = "$28.60 USDC", outstanding = "$0.00 USDC",
            dailyRate = "—", elapsed = "11.0 / 30 days elapsed",
            blocks = "475,200", projected = "$3,128.60",
            creditUsed = "$0 / $5,000 · 0%", openTx = "0x2c90…7fd3",
            lifecycle = repaid, scoreDelta = 22,
            scoreNote = "Awarded on repayment · 8th repayment", repayable = false,
        ),
    )

    /** Falls back to #42 so an unknown id renders something coherent rather than crashing. */
    fun of(id: String): LoanDetailData = all.firstOrNull { it.id == id } ?: all.first()
}
