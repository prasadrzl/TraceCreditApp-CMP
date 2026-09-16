package credit.trace.domain.sample

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.domain.model.*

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

    val wallet = Address("0x3f2a000000000000000000000000000000004e5f")

    val creditLine = CreditLine(
        limit = Usdc.ofUnits("5000"),
        used = Usdc.ofUnits("2880"),
        available = Usdc.ofUnits("2120"),
        interestRateBps = 1400,
        tier = Tier.GOLD,
        limitIncreaseDays = 42,
        nextDeadlineLabel = "Jun 22, 2026",
    )

    val rateLimit = RateLimit(
        used = Usdc.ofUnits("500"),
        dailyLimit = Usdc.ofUnits("2500"),
        resetsInLabel = "18h 22m",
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
            mintedLabel = "Mar 12, 2024",
            stake = Usdc.ofUnits("50"),
        ),
        history = CreditHistory(
            loansTotal = 10,
            repaidOnTime = 8,
            defaults = 0,
            activeLoans = 2,
            lastActivityLabel = "2d ago",
        ),
    )

    val activeLoans = listOf(
        Loan(
            id = "#42", state = LoanState.ACTIVE,
            principal = Usdc.ofUnits("2400"), accruedInterest = Usdc.ofUnits("23.04"),
            repaid = Usdc.ZERO, tier = Tier.GOLD,
            openedLabel = "Opened May 23 · 30d deadline · Gold tier",
            deadlineLabel = "Jun 22, 2026", remainingLabel = "5d left",
            openTxHash = "0x8d41…b2e7", borrower = wallet,
            accrual = LoanAccrual(
                dailyRate = Usdc.ofUnits("0.92"),
                projectedTotal = Usdc.ofUnits("2427.60"),
                blocksElapsed = "1,080,000",
                elapsedLabel = "25.0 / 30 days elapsed",
                openedAtLabel = "2026-05-23 14:08 UTC",
                aprBps = 1400,
            ),
        ),
        Loan(
            id = "#39", state = LoanState.GRACE,
            principal = Usdc.ofUnits("480"), accruedInterest = Usdc.ofUnits("12.40"),
            repaid = Usdc.ZERO, tier = Tier.GOLD,
            openedLabel = "Opened May 14 · deadline passed · −50 pts applied",
            deadlineLabel = "Jun 13, 2026", remainingLabel = "1d left",
            scoreDelta = -50, openTxHash = "0x4b7e…a91c", borrower = wallet,
            accrual = LoanAccrual(
                dailyRate = Usdc.ofUnits("0.18"),
                projectedTotal = Usdc.ofUnits("492.40"),
                blocksElapsed = "1,468,800",
                elapsedLabel = "34.0 / 30 days elapsed",
                openedAtLabel = "2026-05-14 09:22 UTC",
                aprBps = 1400,
            ),
        ),
    )

    val historicalLoans = listOf(
        Loan(
            id = "#38", state = LoanState.REPAID,
            principal = Usdc.ofUnits("3100"), accruedInterest = Usdc.ZERO,
            repaid = Usdc.ofUnits("3100"), tier = Tier.GOLD,
            openedLabel = "May 10 → May 21 · on time", deadlineLabel = "May 21, 2026",
            remainingLabel = "Closed", scoreDelta = 22, openTxHash = "0x2c90…7fd3", borrower = wallet,
            accrual = LoanAccrual(
                dailyRate = Usdc.ZERO,
                projectedTotal = Usdc.ofUnits("3128.60"),
                blocksElapsed = "475,200",
                elapsedLabel = "11.0 / 30 days elapsed",
                openedAtLabel = "2026-05-10 11:04 UTC",
                aprBps = 1400,
            ),
        ),
        Loan(
            id = "#31", state = LoanState.REPAID,
            principal = Usdc.ofUnits("1800"), accruedInterest = Usdc.ZERO,
            repaid = Usdc.ofUnits("1800"), tier = Tier.SILVER,
            openedLabel = "Apr 28 → May 12 · late", deadlineLabel = "May 12, 2026",
            remainingLabel = "Closed", scoreDelta = -50,
        ),
        Loan(
            id = "#27", state = LoanState.REPAID,
            principal = Usdc.ofUnits("950"), accruedInterest = Usdc.ZERO,
            repaid = Usdc.ofUnits("950"), tier = Tier.SILVER,
            openedLabel = "Apr 2 → Apr 16 · on time", deadlineLabel = "Apr 16, 2026",
            remainingLabel = "Closed", scoreDelta = 18,
        ),
        Loan(
            id = "#24", state = LoanState.REPAID,
            principal = Usdc.ofUnits("1400"), accruedInterest = Usdc.ZERO,
            repaid = Usdc.ofUnits("1400"), tier = Tier.SILVER,
            openedLabel = "Mar 14 → Mar 28 · on time", deadlineLabel = "Mar 28, 2026",
            remainingLabel = "Closed", scoreDelta = 20,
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
        AtRiskPosition(addr("9b21", "b7d2"), Tier.PLATINUM, Usdc.ofUnits("42500"), "83.0% / 85%", 1.03),
        AtRiskPosition(addr("4f1a", "7f8a"), Tier.GOLD, Usdc.ofUnits("18200"), "79.8% / 82%", 1.07),
        AtRiskPosition(addr("7c3d", "1c2d"), Tier.SILVER, Usdc.ofUnits("9500"), "80.5% / 80%", 0.99),
        AtRiskPosition(addr("a1b2", "a9b1"), Tier.GOLD, Usdc.ofUnits("31000"), "77.9% / 82%", 1.12),
        AtRiskPosition(addr("e5f6", "e4f5"), Tier.BRONZE, Usdc.ofUnits("4200"), "75.0% / 75%", 0.97),
    )

    val liveActivity = listOf(
        ActivityItem(ActivityKind.REPAID, "Repaid $21,402", "0xb397…e0d7", "$21,402", "just now", Tier.PLATINUM),
        ActivityItem(ActivityKind.REPAID, "Repaid $55,664", "0x5929…7772", "$55,664", "just now", Tier.GOLD),
        ActivityItem(ActivityKind.LIQUIDATED, "Liquidated $38,926", "0x5e0a…ad40", "$38,926", "1m ago", Tier.PLATINUM),
        ActivityItem(ActivityKind.BORROWED, "Borrowed $78,412", "0xf5c1…92bc", "$78,412", "2m ago", Tier.BRONZE),
        ActivityItem(ActivityKind.DEPOSITED, "Deposited $68,648", "0xd643…2935", "$68,648", "4m ago", Tier.PLATINUM),
        ActivityItem(ActivityKind.REPAID, "Repaid $11,374", "0x1061…de79", "$11,374", "6m ago", Tier.DIAMOND),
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
        ActivityItem(
            ActivityKind.REPAID,
            "Loan repaid",
            "Loan #38 · +22 rep pts · block 19,512,004",
            "−$3,148",
            "2d ago",
        ),
        ActivityItem(ActivityKind.BORROWED, "Borrow", "Loan #42 opened · 14% APR · 30d term", "+$2,400", "2d ago"),
        ActivityItem(
            ActivityKind.ATTESTATION,
            "EAS attestation",
            "Aave v3 cross-protocol · +12 rep pts",
            "Score +12",
            "8d ago",
        ),
        ActivityItem(ActivityKind.DEPOSITED, "LP deposit", "5,000 USDC · 4.8B shares", "+$5,000", "13d ago"),
        ActivityItem(ActivityKind.PENALTY, "Late penalty", "Loan #31 grace period · −50 pts", "Score −50", "14d ago"),
    )

    /** 30 days of borrow/repay volume, normalised. */
    val volume: List<VolumeBar> = listOf(
        62, 48, 71, 55, 80, 44, 38, 66, 92, 58, 49, 74, 63, 41, 57,
        86, 70, 52, 45, 68, 77, 59, 36, 64, 88, 53, 47, 72, 60, 81,
    ).mapIndexed { i, b ->
        VolumeBar(
            dateLabel = "May ${(i % 30) + 1}",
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
    ).mapIndexed { i, (y, b) -> YieldBar("May ${17 + i}", y, b, (y * 476).toInt()) }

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
        ScoreEvent("On-time repayment", "Loan #38 · block 19,512,004", 22, 590, "2d ago", SignalKind.REPAYMENT),
        ScoreEvent(
            "DAO governance vote",
            "Snapshot prop #47 · block 19,508,211",
            2,
            568,
            "5d ago",
            SignalKind.GOVERNANCE,
        ),
        ScoreEvent(
            "Cross-protocol repayment",
            "EAS · Aave v3 · block 19,501,088",
            12,
            566,
            "8d ago",
            SignalKind.ATTESTATION,
        ),
        ScoreEvent(
            "Late repayment penalty",
            "Loan #31 grace · block 19,488,770",
            -50,
            554,
            "14d ago",
            SignalKind.PENALTY,
        ),
        ScoreEvent(
            "On-time repayment",
            "Loan #31 partial · block 19,472,330",
            18,
            604,
            "22d ago",
            SignalKind.REPAYMENT,
        ),
        ScoreEvent("Wallet age milestone", "12 months · block 19,455,102", 6, 586, "28d ago", SignalKind.WALLET_AGE),
    )

    val attestations = listOf(
        Attestation("Protocol internal", "Last signal: 2d ago · Loan #38", AttestationStatus.ACTIVE, null),
        Attestation("EAS · Aave v3", "Last attestation: 8d ago · 3 signals", AttestationStatus.ACTIVE, 3),
        Attestation("Gitcoin Passport", "Last attestation: 21d ago", AttestationStatus.EXPIRING, 2),
        Attestation("ENS domain", "No signals yet", AttestationStatus.ABSENT, 0),
    )

    val decaySchedule = listOf(
        DecayEntry("Late repayment (Loan #31)", "May 9, 2026 \u2192 May 9, 2027 \u00b7 12 mo", -50, 0.08f),
        DecayEntry("Cross-protocol repay", "May 15, 2026 \u2192 May 15, 2027 \u00b7 12 mo", 48, 0.06f),
        DecayEntry("DAO participation", "May 18, 2026 \u2192 Nov 18, 2026 \u00b7 6 mo", 8, 0.05f),
        DecayEntry(
            "Gitcoin Passport",
            "May 2, 2026 \u2192 Nov 2, 2026 \u00b7 6 mo",
            6,
            0.76f,
            atRisk = true,
            note = "Re-attest before Nov 2 to keep these points. Expiry removes +6 pts from your score.",
        ),
    )

    val lpTransactions = listOf(
        LpTransaction("Deposit", "0xabc1\u202644f2", Usdc.ofUnits("5000"), "May 10", inbound = true),
        LpTransaction("Deposit", "0xde22\u202691bc", Usdc.ofUnits("5000"), "Apr 28", inbound = true),
        LpTransaction("Withdrawal", "0x77f3\u20261a44", Usdc.ofUnits("2000"), "Apr 15", inbound = false),
    )

    val vaultTerms = VaultTerms(
        sharePrice = "$1.0417",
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
    )

    val liquidationStats = LiquidationStats(
        total = 47,
        recovered = Usdc.ofUnits("1820000"),
        writtenOff = Usdc.ofUnits("214300"),
        last24h = 3,
        recoverySplit = listOf(
            "Pool reimbursement" to 82,
            "Reserve top-up" to 12,
            "Keeper incentive" to 6,
        ),
    )

    val liquidations = listOf(
        Liquidation(
            "#18",
            addr("5e0a", "ad40"),
            Usdc.ofUnits("38926"),
            Usdc.ofUnits("4120"),
            "0xa71c\u202639f2",
            "1m ago",
        ),
        Liquidation("#12", addr("9b21", "b7d2"), Usdc.ofUnits("21400"), Usdc.ZERO, "0xbb08\u20267d41", "3h ago"),
        Liquidation(
            "#09",
            addr("7c3d", "1c2d"),
            Usdc.ofUnits("8900"),
            Usdc.ofUnits("1850"),
            "0xc219\u202604ae",
            "1d ago",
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
}
