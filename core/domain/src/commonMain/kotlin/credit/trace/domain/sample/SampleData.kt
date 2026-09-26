package credit.trace.domain.sample

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.domain.model.*
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The canonical dataset, as domain models.
 *
 * Previously this lived in `:core:design` as `PreviewData` — 635 lines of loans, scores and pool
 * figures inside a UI kit, which meant the design system could not be reused anywhere and every
 * screen reached into a global singleton instead of being given its data.
 *
 * It sits in domain because it is shaped like the protocol, and it backs both the fake
 * repositories and every `@Preview`. One definition, so the cross-screen drift that plagued the
 * original web mocks cannot recur.
 *
 * Figures are the reconciled set: score 590 / Gold (not 650, which contradicts its own tier
 * badge), credit used $2,880 matching the two live principals, pool TVL $12.42M throughout.
 */
object SampleData {

    /** Dates are relative to now, so "5d left" stays 5d left however long the fixture lives. */
    private val now: Instant = Clock.System.now()

    val wallet = Address("0x3f2a000000000000000000000000000000004e5f")

    val creditLine = CreditLine(
        limit = Usdc.ofUnits("5000"),
        used = Usdc.ofUnits("2880"),
        available = Usdc.ofUnits("2120"),
        interestRateBps = 1400,
        tier = Tier.GOLD,
        limitIncreaseDays = 42,
        nextDeadline = now + 30.days,
    )

    val rateLimit = RateLimit(
        used = Usdc.ofUnits("500"),
        dailyLimit = Usdc.ofUnits("2500"),
        resetsAt = now + 18.hours + 22.minutes,
    )

    val signals = listOf(
        ScoreSignal("On-time repayments (×8)", "8 repayments", 310, 1.00f, SignalKind.REPAYMENT),
        ScoreSignal("Cross-protocol repay (×3)", "EAS · Aave v3", 48, 0.155f, SignalKind.ATTESTATION),
        ScoreSignal("Wallet age (14 mo)", "First activity Mar 2025", 14, 0.045f, SignalKind.WALLET_AGE),
        ScoreSignal("DAO participation (×6)", "Snapshot", 8, 0.026f, SignalKind.GOVERNANCE),
        ScoreSignal("Token holdings", "Sustained balance", 5, 0.018f, SignalKind.HOLDINGS),
        ScoreSignal("SBT stake deposit", "50 USDC locked", 5, 0.018f, SignalKind.STAKE),
        ScoreSignal("Late repayment (×1)", "Loan #31 grace", -50, 0.161f, SignalKind.PENALTY),
        ScoreSignal("Inactivity decay", "Applied monthly", -2, 0.010f, SignalKind.DECAY),
    )

    val reputation = Reputation(
        wallet = wallet,
        score = 590,
        tier = Tier.GOLD,
        change30d = 78,
        peakScore = 680,
        signalCount = 14,
        baseScore = 252,
        signals = signals,
        sbt = SbtToken(
            tokenId = "#1,204",
            mintedAt = now - 460.days,
            stake = Usdc.ofUnits("50"),
        ),
        history = CreditHistory(
            loansTotal = 10,
            repaidOnTime = 8,
            defaults = 0,
            activeLoans = 2,
            lastActivityAt = now - 2.days,
        ),
    )

    val activeLoans = listOf(
        Loan(
            id = "#42", state = LoanState.ACTIVE,
            principal = Usdc.ofUnits("2400"), accruedInterest = Usdc.ofUnits("23.04"),
            repaid = Usdc.ZERO, tier = Tier.GOLD, interestRateBps = 1400,
            openedAt = now - 25.days, deadline = now + 5.days,
            openTxHash = "0x8d41…b2e7", borrower = wallet,
            accrual = LoanAccrual(
                dailyRate = Usdc.ofUnits("0.92"),
                projectedTotal = Usdc.ofUnits("2427.60"),
                blocksElapsed = 1_080_000,
                aprBps = 1400,
            ),
        ),
        Loan(
            id = "#39", state = LoanState.GRACE,
            principal = Usdc.ofUnits("480"), accruedInterest = Usdc.ofUnits("12.40"),
            repaid = Usdc.ZERO, tier = Tier.GOLD, interestRateBps = 1400,
            openedAt = now - 34.days, deadline = now + 1.days,
            scoreDelta = -50, openTxHash = "0x4b7e…a91c", borrower = wallet,
            accrual = LoanAccrual(
                dailyRate = Usdc.ofUnits("0.18"),
                projectedTotal = Usdc.ofUnits("492.40"),
                blocksElapsed = 1_468_800,
                aprBps = 1400,
            ),
        ),
    )

    val historicalLoans = listOf(
        Loan(
            id = "#38", state = LoanState.REPAID,
            principal = Usdc.ofUnits("3100"), accruedInterest = Usdc.ZERO,
            repaid = Usdc.ofUnits("3100"), tier = Tier.GOLD, interestRateBps = 1400,
            openedAt = now - 38.days, deadline = now - 27.days,
            scoreDelta = 22, openTxHash = "0x2c90…7fd3", borrower = wallet,
            accrual = LoanAccrual(
                dailyRate = Usdc.ZERO,
                projectedTotal = Usdc.ofUnits("3128.60"),
                blocksElapsed = 475_200,
                aprBps = 1400,
            ),
        ),
        Loan(
            id = "#31", state = LoanState.REPAID,
            principal = Usdc.ofUnits("1800"), accruedInterest = Usdc.ZERO,
            repaid = Usdc.ofUnits("1800"), tier = Tier.SILVER, interestRateBps = 1800,
            openedAt = now - 50.days, deadline = now - 36.days, scoreDelta = -50,
        ),
        Loan(
            id = "#27", state = LoanState.REPAID,
            principal = Usdc.ofUnits("950"), accruedInterest = Usdc.ZERO,
            repaid = Usdc.ofUnits("950"), tier = Tier.SILVER, interestRateBps = 1800,
            openedAt = now - 76.days, deadline = now - 62.days, scoreDelta = 18,
        ),
        Loan(
            id = "#24", state = LoanState.REPAID,
            principal = Usdc.ofUnits("1400"), accruedInterest = Usdc.ZERO,
            repaid = Usdc.ofUnits("1400"), tier = Tier.SILVER, interestRateBps = 1800,
            openedAt = now - 95.days, deadline = now - 81.days, scoreDelta = 20,
        ),
    )

    val allLoans = activeLoans + historicalLoans

    val poolStats = PoolStats(
        tvl = Usdc.ofUnits("12420000"),
        borrowed = Usdc.ofUnits("8210000"),
        available = Usdc.ofUnits("4210000"),
        utilisationBps = 6600,
        kinkBps = 7000,
        capBps = 9000,
        activeBorrowers = 1247,
        totalBorrowers = 1893,
        averageScore = 687,
        borrowersByTier = mapOf(
            Tier.DIAMOND to 32,
            Tier.PLATINUM to 156,
            Tier.GOLD to 487,
            Tier.SILVER to 412,
            Tier.BRONZE to 160,
        ),
        lastBlock = "21,418,302",
    )

    val atRisk = listOf(
        AtRiskPosition(addr("9b21", "b7d2"), Tier.PLATINUM, Usdc.ofUnits("42500"), 8300, 8500, 1.03),
        AtRiskPosition(addr("4f1a", "7f8a"), Tier.GOLD, Usdc.ofUnits("18200"), 7980, 8200, 1.07),
        AtRiskPosition(addr("7c3d", "1c2d"), Tier.SILVER, Usdc.ofUnits("9500"), 8050, 8000, 0.99),
        AtRiskPosition(addr("a1b2", "a9b1"), Tier.GOLD, Usdc.ofUnits("31000"), 7790, 8200, 1.12),
        AtRiskPosition(addr("e5f6", "e4f5"), Tier.BRONZE, Usdc.ofUnits("4200"), 7500, 7500, 0.97),
    )

    val liveActivity = listOf(
        live(ActivityKind.REPAID, "21402", addr("b397", "e0d7"), 10.seconds, Tier.PLATINUM),
        live(ActivityKind.REPAID, "55664", addr("5929", "7772"), 40.seconds, Tier.GOLD),
        live(ActivityKind.LIQUIDATED, "38926", addr("5e0a", "ad40"), 1.minutes, Tier.PLATINUM),
        live(ActivityKind.BORROWED, "78412", addr("f5c1", "92bc"), 2.minutes, Tier.BRONZE),
        live(ActivityKind.DEPOSITED, "68648", addr("d643", "2935"), 4.minutes, Tier.PLATINUM),
        live(ActivityKind.REPAID, "11374", addr("1061", "de79"), 6.minutes, Tier.DIAMOND),
    )

    val lpPosition = LpPosition(
        value = Usdc.ofUnits("10417"),
        shares = "10,000,000,000",
        poolSharePercent = 0.08,
        netApyBps = 476,
        dailyYield = Usdc.ofUnits("1.36"),
        annualYield = Usdc.ofUnits("495.85"),
        pendingYield = Usdc.ofUnits("23.04"),
        deposited = Usdc.ofUnits("10000"),
    )

    val netPosition = NetPosition(
        net = Usdc.ofUnits("7536"),
        lpValue = Usdc.ofUnits("10417"),
        debt = Usdc.ofUnits("2881"),
        yieldEarned = Usdc.ofUnits("416"),
    )

    val portfolioActivity = listOf(
        ActivityItem(ActivityKind.REPAID, now - 2.days, Usdc.ofUnits("3148"), scoreDelta = 22, reference = "#38"),
        ActivityItem(ActivityKind.BORROWED, now - 2.days - 3.hours, Usdc.ofUnits("2400"), reference = "#42"),
        ActivityItem(ActivityKind.ATTESTATION, now - 8.days, scoreDelta = 12, reference = "Aave v3"),
        ActivityItem(ActivityKind.DEPOSITED, now - 13.days, Usdc.ofUnits("5000")),
        ActivityItem(ActivityKind.PENALTY, now - 14.days, scoreDelta = -50, reference = "#31"),
    )

    /** 30 days of borrow/repay volume, normalised. */
    val volume: List<VolumeBar> = listOf(
        62, 48, 71, 55, 80, 44, 38, 66, 92, 58, 49, 74, 63, 41, 57,
        86, 70, 52, 45, 68, 77, 59, 36, 64, 88, 53, 47, 72, 60, 81,
    ).mapIndexed { i, b ->
        VolumeBar(
            date = now - (29 - i).days,
            borrow = b / 100f,
            repay = ((b * (0.55f + ((i * 37) % 60) / 100f)).coerceIn(14f, 96f)) / 100f,
        )
    }

    val tierTerms = listOf(
        TierTerms(Tier.BRONZE, Usdc.ofUnits("500"), 2400),
        TierTerms(Tier.SILVER, Usdc.ofUnits("2000"), 1800),
        TierTerms(Tier.GOLD, Usdc.ofUnits("5000"), 1400),
        TierTerms(Tier.PLATINUM, Usdc.ofUnits("25000"), 1000),
        TierTerms(Tier.DIAMOND, Usdc.ofUnits("100000"), 700),
    )

    val yieldSeries: List<YieldBar> = listOf(
        0.52f to 0.74f,
        0.44f to 0.58f,
        0.63f to 0.88f,
        0.38f to 0.46f,
        0.71f to 0.66f,
        0.57f to 0.80f,
        0.66f to 0.93f,
    ).mapIndexed { i, (y, b) -> YieldBar(now - (6 - i).days, y, b, (y * 476).toInt()) }

    val scoreHistory: List<SeriesPoint> = listOf(
        512f, 516f, 520f, 526f, 532f, 539f, 548f, 568f, 567f, 566f,
        566f, 565f, 564f, 564f, 563f, 554f, 554f, 553f, 553f, 552f,
        552f, 562f, 562f, 562f, 564f, 564f, 564f, 580f, 580f, 590f,
    ).mapIndexed { i, v ->
        SeriesPoint(
            v,
            when (i) {
                7, 21, 24 -> PointEmphasis.EVENT
                15 -> PointEmphasis.PENALTY
                29 -> PointEmphasis.CURRENT
                else -> PointEmphasis.NONE
            },
        )
    }

    val lpSeries: List<Float> = List(30) { i ->
        if (i < 17) {
            5300f + i * 7f
        } else if (i == 17) {
            10400f
        } else {
            10400f + (i - 17) * 1.35f
        }
    }
    val debtSeries: List<Float> = List(30) { i ->
        when {
            i < 6 -> 1800f
            i < 12 -> 2280f
            i < 17 -> 3580f
            i < 22 -> 3281f
            else -> 2881f
        }
    }
    val netSeries: List<Float> = lpSeries.zip(debtSeries) { lp, debt -> lp - debt }

    val scoreEvents = listOf(
        ScoreEvent("On-time repayment", "Loan #38 · block 19,512,004", 22, 590, now - 2.days, SignalKind.REPAYMENT),
        ScoreEvent(
            "DAO governance vote",
            "Snapshot prop #47 · block 19,508,211",
            2,
            568,
            now - 5.days,
            SignalKind.GOVERNANCE,
        ),
        ScoreEvent(
            "Cross-protocol repayment",
            "EAS · Aave v3 · block 19,501,088",
            12,
            566,
            now - 8.days,
            SignalKind.ATTESTATION,
        ),
        ScoreEvent(
            "Late repayment penalty",
            "Loan #31 grace · block 19,488,770",
            -50,
            554,
            now - 14.days,
            SignalKind.PENALTY,
        ),
        ScoreEvent(
            "On-time repayment",
            "Loan #31 partial · block 19,472,330",
            18,
            604,
            now - 22.days,
            SignalKind.REPAYMENT,
        ),
        ScoreEvent(
            "Wallet age milestone",
            "12 months · block 19,455,102",
            6,
            586,
            now - 28.days,
            SignalKind.WALLET_AGE,
        ),
    )

    val attestations = listOf(
        Attestation("Protocol internal", now - 2.days, AttestationStatus.ACTIVE, null),
        Attestation("EAS · Aave v3", now - 8.days, AttestationStatus.ACTIVE, 3),
        Attestation("Gitcoin Passport", now - 21.days, AttestationStatus.EXPIRING, 2),
        Attestation("ENS domain", null, AttestationStatus.ABSENT, 0),
    )

    val decaySchedule = listOf(
        decay("Late repayment (Loan #31)", 14.days, 365.days, -50),
        decay("Cross-protocol repay", 8.days, 365.days, 48),
        decay("DAO participation", 5.days, 180.days, 8),
        decay("Gitcoin Passport", 137.days, 180.days, 6, atRisk = true),
    )

    val lpTransactions = listOf(
        LpTransaction("0xabc1\u202644f2", Usdc.ofUnits("5000"), now - 17.days, inbound = true),
        LpTransaction("0xde22\u202691bc", Usdc.ofUnits("5000"), now - 29.days, inbound = true),
        LpTransaction("0x77f3\u20261a44", Usdc.ofUnits("2000"), now - 42.days, inbound = false),
    )

    val vaultTerms = VaultTerms(
        sharePrice = 1.0417,
        grossApyBps = 560,
        reserveFactorBps = 1500,
        netApyBps = 476,
        reserveFund = Usdc.ofUnits("1240000"),
    )

    val marketDepth = MarketDepth(
        distribution = listOf(
            3, 4, 5, 6, 8, 10, 13, 16, 22, 30, 38, 46, 62, 80, 95, 88, 60, 38, 20, 9,
        ).map { it / 95f },
        supplied = List(20) { 11.4f + it * 0.055f },
        borrowed = List(20) { 7.6f + it * 0.032f },
        dates = List(20) { now - (19 - it).days },
    )

    val liquidationStats = LiquidationStats(
        total = 47,
        recovered = Usdc.ofUnits("1820000"),
        writtenOff = Usdc.ofUnits("214300"),
        last24h = 3,
        recoverySplit = listOf(
            RecoveryShare(RecoveryDestination.POOL, 82),
            RecoveryShare(RecoveryDestination.RESERVE, 12),
            RecoveryShare(RecoveryDestination.KEEPER, 6),
        ),
    )

    val liquidations = listOf(
        Liquidation(
            "#18",
            addr("5e0a", "ad40"),
            Usdc.ofUnits("38926"),
            Usdc.ofUnits("4120"),
            "0xa71c\u202639f2",
            now - 1.minutes,
        ),
        Liquidation("#12", addr("9b21", "b7d2"), Usdc.ofUnits("21400"), Usdc.ZERO, "0xbb08\u20267d41", now - 3.hours),
        Liquidation(
            "#09",
            addr("7c3d", "1c2d"),
            Usdc.ofUnits("8900"),
            Usdc.ofUnits("1850"),
            "0xc219\u202604ae",
            now - 1.days,
        ),
    )

    /** 90 days, ending at the canonical 590 — the score log's longer window. */
    val scoreHistory90d: List<SeriesPoint> = List(90) { i ->
        val base = when {
            i < 20 -> 486f + i * 1.1f
            i < 40 -> 508f + (i - 20) * 0.9f
            i < 60 -> 526f + (i - 40) * 1.4f
            i < 68 -> 554f + (i - 60) * 1.2f
            i < 75 -> 604f
            i < 82 -> 554f + (i - 75) * 0.4f
            else -> 566f + (i - 82) * 3f
        }
        SeriesPoint(
            base,
            when (i) {
                67, 82, 86 -> PointEmphasis.EVENT
                75 -> PointEmphasis.PENALTY
                89 -> PointEmphasis.CURRENT
                else -> PointEmphasis.NONE
            },
        )
    }

    private fun addr(head: String, tail: String) = Address("0x" + head + "0".repeat(32) + tail)

    private fun live(kind: ActivityKind, units: String, who: Address, ago: Duration, tier: Tier) =
        ActivityItem(kind, now - ago, Usdc.ofUnits(units), counterparty = who, tier = tier)

    private fun decay(signal: String, elapsed: Duration, window: Duration, points: Int, atRisk: Boolean = false) =
        DecayEntry(signal, now - elapsed, now - elapsed + window, points, (elapsed / window).toFloat(), atRisk)
}
