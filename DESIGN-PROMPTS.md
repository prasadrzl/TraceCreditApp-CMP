# TraceCredit Mobile — Claude Design prompt pack

Prompts for generating the mobile design screens before the Compose Multiplatform build starts.

**How to use:** paste **Block A (design system)** + **Block B (canonical data)** + **one screen prompt**
into Claude Design as a single message. Repeat per screen. The two blocks are identical every time —
Claude Design starts cold and has no memory of TraceCredit between canvases.

If you'd rather do it in fewer passes, screens can be batched (e.g. prompts 1–3 in one message), but
one screen per canvas gives you cleaner artboards to iterate on.

---

## Block A — Design system (paste every time)

```
You are designing mobile app screens for TraceCredit, a reputation-weighted undercollateralised
lending protocol on Base. Users borrow USDC with no collateral; their borrowing limit and interest
rate come from an on-chain reputation score (0–1000) held in a non-transferable soulbound token.

ARTBOARDS
Every screen is 390 × 844 pt (iPhone logical points; also reads correctly at Android 360–412dp).
Design in light mode unless the prompt says otherwise. Scrolling screens: make the artboard taller
than 844 and draw a horizontal hairline at y=844 labelled "fold" so the above-fold cut is visible.

COLOR TOKENS — use these exact values, do not substitute
  Page ground      #F5F4F0      Card surface     #FFFFFF      Inset surface   #F1EFF9
  Hairline border  rgba(0,0,0,0.08)
  Text primary     #1A1917      Text secondary   #5F5E5A      Text tertiary   #8C8B87
  Brand (violet)   #534AB7      Brand pressed    #3C3489      Brand tint      #EEEDFE
  Success (green)  #1D9E75      Success tint     #E1F5EE
  Warning (amber)  #BA7517      Warning tint     #FEF3E2
  Danger (red)     #E24B4A      Danger tint      #FCEBEB
  TIER COLORS      Bronze #D85A30 · Silver #B4B2A9 · Gold #EF9F27 · Platinum #378ADD · Diamond #534AB7

TYPOGRAPHY
  Geist for UI text, Geist Mono for ALL numbers, addresses, transaction hashes, and small caps labels.
  Every currency figure, score, percentage and basis-point value is Geist Mono with tabular figures.
  Scale (sp): 11 micro-label · 12 caption · 13 body · 14 emphasis · 16 section title · 20 screen title
  · 28 hero metric · 34 primary hero metric.
  Uppercase micro-labels get 0.08em letter-spacing and Text-tertiary color.

FORM
  Cards: #FFFFFF, 12pt radius, 0.5pt hairline border, 16pt internal padding, NO drop shadows.
  Inset panels inside cards: #F1EFF9, 8pt radius.
  Screen gutters 16pt. Vertical gap between cards 12pt.
  Buttons: 12pt radius, 48pt tall, full-bleed within gutters.
  Chips/badges: pill radius, 11sp text, a 6pt colored dot before tier names.
  This is a precise, data-dense financial interface — hairlines and tight spacing, not soft rounded
  cards with big shadows. Think Linear or Stripe Dashboard, not a consumer neobank app.

CHROME
  Top app bar: 52pt, screen title 20sp left-aligned, actions right.
  Bottom tab bar: 5 tabs — Home, Borrow, Lend, Reputation, Portfolio. 56pt + safe area.
  Active tab uses Brand #534AB7; inactive uses Text-tertiary.
  Screens with a primary money action get a sticky bottom CTA sitting ABOVE the tab bar,
  on a #FFFFFF surface with a top hairline.

COLOR MEANING — this is load-bearing, keep it consistent
  Violet #534AB7 = borrowing actions. Green #1D9E75 = lending/deposit actions.
  Amber = grace period / expiring / at-risk. Red = defaulted / liquidated / negative score.
  Never use green for a borrow CTA or violet for a deposit CTA.
```

---

## Block B — Canonical data (paste every time)

```
CANONICAL DATA — use these exact figures on every screen so the set agrees with itself.

PROTOCOL (Base · USDC)
  TVL $12.42M (+2.4% 24h) · Total borrowed $8.21M (+4.1% 24h) · Available $4.21M
  Utilisation 66.0% · kink 70% · cap 90% · status "Below kink — healthy"
  Active borrowers 1,247 (+18 vs last week) · Average score 687 (−3)
  Share price $1.0417 (+4.17% since genesis) · Gross pool APY 5.60% · reserve factor 15%
  · Net LP APY 4.76% · Reserve fund $1.24M (10% of TVL, DAO-governed)
  Borrowers by tier: Diamond 32 · Platinum 156 · Gold 487 · Silver 412 · Bronze 160
  Last block #21,418,302 · 4s ago

USER — wallet 0x3f2a…4e5f
  SBT #1,204 · ERC-5192 non-transferable · minted Mar 12, 2024 · 50 USDC staked · Active · not frozen
  Score 590 / 1,000 · GOLD tier (401–600) · +11 pts to Platinum (601)
  30d change +78 pts · peak score 680 · 14 signals
  Credit limit $5,000 · used $2,880 · available $2,120 · 14.0% APR · limit increase in 42 days
  24h rate limit: $500 of $2,500 used · resets in 18h 22m
  Wallet balance 3,847.21 USDC
  Lifetime: 10 loans · 8 repaid on time · 0 defaults

  LOAN #42 — Active. Opened May 23 · Base · principal $2,400 · interest $23.04 · $2,423.04 due
    · 14.00% APR fixed · deadline Jun 22, 2026 · 30 days left · 0% repaid · open tx 0x8d41…b2e7
  LOAN #39 — Grace period. Opened May 14 · principal $480 · interest $12.40 · $492.40 due
    · expires May 24, 2026 (1 day 4h) · −50 pts already applied · 0% repaid
  LOAN #38 — Repaid. May 10 → May 21 · on time · +22 pts · $3,100 · 100% repaid
  LOAN #31 — Repaid. Apr 28 → May 12 · late · −50 pts · $1,800 · 100% repaid

  LP POSITION: $10,417.00 · 10,000,000,000 shares · 0.08% of pool · net APY 4.76%
    · $1.36/day · $495.85/yr · $23.04 pending · $10,000.00 deposited · redemption $10,417.00
  NET POSITION: $7,536 (+$416 yield earned) · LP $10,417 − debt $2,881

  SCORE SIGNALS: On-time repayments (×8) +310 · Cross-protocol repay (×3) +48 · Wallet age (14mo) +14
    · DAO participation (×6) +8 · Token holdings +5 · SBT stake +5 · Late repayment (×1) −50
    · Inactivity decay −2 · Net 338 pts

NOTE ON CONSISTENCY: I reconciled three conflicts from the web mocks — score is 590 (not 650, which
would be Platinum and contradicts the Gold tier badge); credit used is $2,880 (matching the two live
loan principals, not $3,250); pool TVL is $12.42M everywhere (the $50.00M on the Lend page was an
outlier), which makes the user's pool share 0.08% rather than 20.8%.
```

---

# Screen prompts

## 1 · Home (Dashboard)

```
Design the TraceCredit HOME screen (tab 1 of 5). Scrolling. Protocol overview, no wallet required.

Order top to bottom:
1. App bar "Dashboard", overflow ⋯ on the right. Beneath the title, a status line: green 6pt dot,
   "All systems operational", then in Geist Mono tertiary "· Last block #21,418,302 · 4s ago".
2. 2×2 grid of stat tiles: TOTAL VALUE LOCKED $12.42M (+2.4% last 24h, green) · TOTAL BORROWED
   $8.21M (+4.1%, green) · ACTIVE BORROWERS 1,247 (+18 vs last week, green) · AVERAGE SCORE 687
   (−3 across all tiers, red). Micro-label uppercase, value 20sp Geist Mono, delta 11sp.
3. Pool Utilisation card: "66.0%" at 28sp, "Below kink — healthy" right-aligned in green.
   A horizontal rail with the filled portion in violet to 66%, and two labelled tick markers on it —
   "KINK · 70%" and "CAP · 90%". Below the rail, three columns: SUPPLIED $12.42M · BORROWED $8.21M
   · AVAILABLE $4.21M.
4. Borrow vs Repay Volume card: grouped vertical bar chart, violet bars for Borrow and green for
   Repay, 30 days. A 3-segment control 7D / 30D / 90D at top right with 30D selected. Legend row.
   X-axis labels thinned to roughly every fifth day.
5. At-Risk Positions card, subtitle "Health factor below 1.15". A 2-segment toggle At-risk / Recent.
   THIS IS THE KEY ADAPTATION: the web version is a 5-column table; here each position is a two-line
   row instead. Line 1: address in Geist Mono + tier chip. Line 2: debt, LTV/threshold, and the
   health factor right-aligned and color-coded. Rows:
     0x9b21…b7d2 Platinum · $42,500 · 83.0%/85% · 1.03 amber
     0x4f1a…7f8a Gold · $18,200 · 79.8%/82% · 1.07 amber
     0x7c3d…1c2d Silver · $9,500 · 80.5%/80% · 0.99 red
     0xa1b2…a9b1 Gold · $31,000 · 77.9%/82% · 1.12 amber
     0xe5f6…e4f5 Bronze · $4,200 · 75.0%/75% · 0.97 red
6. Live Activity card with a pulsing green "real-time" chip. Six rows, each: circular tinted icon,
   action + amount in Geist Mono, tier chip + address beneath, relative time right-aligned.
     Repaid $21,402 · Platinum · 0xb397…e0d7 · just now
     Repaid $55,664 · Gold · 0x5929…7772 · just now
     Liquidated $38,926 · Platinum · 0x5e0a…ad40 · 1m ago (red icon)
     Borrowed $78,412 · Bronze · 0xf5c1…92bc · 2m ago
     Deposited $68,648 · Platinum · 0xd643…2935 · 4m ago
     Repaid $11,374 · Diamond · 0x1061…de79 · 6m ago
   Footer link "View all activity".
7. Borrowers by Tier card: a single horizontal stacked bar in the five tier colors, then a 2-column
   legend with counts — Diamond 32, Platinum 156, Gold 487, Silver 412, Bronze 160.
8. Protocol Health: COLLAPSED to one row — green dot, "All systems operational", "Updated 12s ago",
   chevron. Also produce a second small artboard showing it expanded with the four services
   (Oracle (Pyth), Liquidation engine, Score updates, WebSocket feed) each with a green dot.

Also produce: a pull-to-refresh state at the top of the scroll (the web Refresh button is replaced
by pull-to-refresh on mobile).
```

## 2 · Borrow

```
Design the TraceCredit BORROW screen (tab 2 of 5). This is the app's primary money-making flow —
give it the strongest hierarchy. Scrolling with a sticky bottom CTA.

Order top to bottom:
1. App bar "Borrow", subtitle 12sp "Your on-chain reputation unlocks your credit line".
2. CREDIT HEADLINE card, the hero. "$2,120" at 34sp Geist Mono with "available to borrow" beneath;
   right side "14.0% APR" 16sp with "Gold tier rate" beneath in tertiary. Below: a violet progress
   rail with "$2,880 used" left and "$5,000 limit" right. Then an inset #F1EFF9 panel: "24h rate
   limit" label, "$500 / $2,500" in Geist Mono, a short rail, and "resets in 18h 22m" right-aligned.
3. NEW BORROW card. "Amount" label. A large amount field showing "500" at 28sp Geist Mono, left
   aligned, with "USDC" tertiary on the right. Beneath it a row of four equal chips —
   $250 · $500 (selected, violet tint + violet border) · $1,000 · Max.
4. Inset summary panel, label/value rows in Geist Mono:
     Principal $500.00 · Interest (30 days · 14%) $5.75 · Total due $505.75
     Deadline Jun 22, 2026 · Grace period +7 days after deadline
5. Collapsible section headed "Why this limit?" — SHOW IT EXPANDED. Contains:
   - The reputation arc gauge: a 240° arc, sweep-gradient across the five tier colors, "590" at 34sp
     in the middle with "out of 1,000" beneath, and a "Gold tier" chip below that.
   - Five tier rows with colored dots and ranges: Bronze 0–200 · Silver 201–400 ·
     Gold 401–600 with a violet "← you are here" marker · Platinum 601–800 · Diamond 801–1000.
     Platinum and Diamond rows at 40% opacity (locked).
   - Caption: "Next tier unlocks $25,000 at 10% APR. Need +11 pts for Platinum."
   - "Recent Score Signals" list, last 30 days, each row an icon + label + sub-label + signed points
     right-aligned (green positive, red negative):
       On-time repayment · Loan #38 · 2d ago · +22 pts
       DAO vote · Snapshot · 5d ago · +2 pts
       Cross-protocol repay · EAS · Aave · 8d ago · +12 pts
       Late repayment · Loan #31 · 14d ago · −50 pts
6. A quiet link row "View your 2 active loans →" — do NOT duplicate the loan list here, Portfolio
   owns it.

STICKY BOTTOM BAR above the tab bar: a full-width violet #534AB7 button "Borrow $500 USDC" with a
lock-icon caption beneath in 11sp tertiary: "SBT verified · whitelist checked · rate limit checked".

Also produce these artboards:
  a) Over-limit error — amount 2500 entered, field border red, message "Exceeds available credit of
     $2,120", CTA disabled at 40% opacity.
  b) Empty amount — field showing placeholder "0.00", summary panel hidden, CTA disabled.
```

## 3 · Lend

```
Design the TraceCredit LEND screen (tab 3 of 5). Scrolling, sticky bottom CTA.
IMPORTANT: this screen's action color is GREEN #1D9E75, not violet. Lending is money-in.

Order top to bottom:
1. App bar "Lend", subtitle "Deposit USDC and earn yield from borrower interest", and a small
   right-side chip: green dot + "ERC-4626 vault · Base".
2. YOUR LP POSITION hero card: "$10,417.00" at 34sp Geist Mono, "10,000,000,000 LP shares" beneath
   in tertiary, and a "4.76% net APY" badge in green tint at top right. A thin green rail with
   "Your shares" left and "0.08% of pool" right. Then three inset tiles across:
   Est. daily yield $1.36 · Est. annual yield $495.85 · Pending yield $23.04.
3. Deposit / Withdraw as a 2-segment control, full width, Deposit selected. Beneath it:
   - Amount field "1000" at 28sp Geist Mono with "USDC" right.
   - Four chips: $500 · $1,000 (selected, green tint + green border) · $5,000 · $10,000.
   - Inset summary rows: USDC deposited $1,000.00 · LP shares received 959,969,281 ·
     Share price $1.0417 · New pool share 0.09% · Est. annual yield $47.60.
4. APY breakdown card, three label/value rows: Gross APY 5.60% · Reserve cut (15%) −0.84% in red ·
   Net LP APY 4.76% in green and bolder, separated by a hairline above it.
5. Pool Utilisation card: "66.0%" with "below kink · healthy" in green, a rail with the fill in green
   and two labelled markers "70% kink" and "90% cap", 0% / 50% / 100% axis beneath. Then a 2×2 grid
   of inset tiles: Current borrow APR 14.0% (Gold tier · below kink) · If util hits 80% ~60% (jump
   multiplier fires, amber) · Gross pool APY 5.60% (before reserve cut) · Reserve factor 15%
   (absorbs bad debt). Then a full-width inset row: Reserve fund balance $1.24M, with
   "10% of TVL · DAO-governed" right-aligned.
6. 7-Day Yield & Volume card: grouped bars, green for Daily yield and violet for Borrow volume,
   May 17–23. Footer: "7-day avg yield: $1.18/day" left, "Annualised: $431/yr" right.
7. Transaction History card, three rows with circular tinted icons:
   Deposit 0xabc1…44f2 +$5,000 May 10 · Deposit 0xde22…91bc +$5,000 Apr 28 ·
   Withdrawal 0x77f3…1a44 −$2,000 Apr 15. Footer link "View all transactions".

STICKY BOTTOM BAR: full-width GREEN #1D9E75 button "Deposit $1,000 USDC", caption beneath
"ERC-4626 vault · no lock-up · withdraw anytime".

Also produce: the Withdraw tab selected — amount in LP shares with a "Max" chip, summary rows
reading Shares redeemed / USDC received $10,417.00 / Pool share after 0.00% / Available liquidity
$4.21M, and the CTA reading "Withdraw $10,417.00 USDC".
```

## 4 · Reputation

```
Design the TraceCredit REPUTATION screen (tab 4 of 5). This is the longest screen in the app and the
product's central idea. It needs a STICKY SUB-TAB BAR under the app bar with four sections:
Score · Signals · Attestations · Decay. Produce one artboard per section.

ARTBOARD A — "Score" tab
1. The arc gauge as hero, ~260pt wide: a 240° arc with a sweep gradient running Bronze #D85A30 →
   Silver #B4B2A9 → Gold #EF9F27 → Platinum #378ADD → Diamond #534AB7, with a small circular
   indicator dot at the 590 position. "590" at 44sp Geist Mono centered, "out of 1,000" beneath,
   "Gold tier" chip below.
2. Five tier pips in a horizontal row beneath the gauge — small circles with the tier initial,
   labels and ranges under each. Bronze/Silver checked (passed), Gold highlighted as current,
   Platinum and Diamond dimmed.
3. "Progress to Platinum" rail: label "+11 pts needed" in violet at the right, a gradient rail, and
   three markers beneath — "Gold · 401" left, "You · 590" center, "Platinum · 601" right.
4. A 3-column inset strip: Unlocks at Platinum $25,000 · Rate at Platinum 10% APR · Limit lockup 30 days.
5. SOULBOUND TOKEN card: a violet-tinted rounded square badge showing "590 / SCORE", then
   "Soulbound Token", a "Non-transferable · ERC-5192" chip with a lock icon, and the address
   0x3f2a…4e5f in Geist Mono. Label/value rows: Token ID #1,204 · Minted Mar 12, 2024 ·
   Stake locked 50 USDC · Status Active (green) · Frozen No. Then a full-width danger-tinted
   secondary button "Request SBT freeze" in red text on #FCEBEB.
6. CREDIT SNAPSHOT card, label/value rows: Current tier Gold chip · Credit limit $5,000 ·
   Used $2,880 (amber) · Available $2,120 · Interest rate 14% APR · Limit increase In 42 days ·
   Active loans 2 · Loans repaid 8 on time (green) · Defaults 0 · Last activity 2d ago.
   Then a violet-tinted inset "SBT protection" panel: Guardian set 3-of-5 multisig ·
   Stake vault 50 USDC locked · Unlock delay 30 days.

ARTBOARD B — "Signals" tab
1. Score History card: a 30-day line chart in violet with small circular markers, y-axis 520–700,
   x-axis D-29 → Today, and one red marker at the late-repayment drop. Three inset tiles beneath:
   30d change +78 pts (green) · Peak score 680 · Signals 14.
2. Signal Breakdown card, header note "log₂ gain curve". Each row: circular tinted icon, label with
   a count in parentheses, a thin horizontal magnitude bar, and signed points right-aligned:
     On-time repayments (×8) +310 · Cross-protocol repay (×3) +48 · Wallet age (14 mo) +14 ·
     DAO participation (×6) +8 · Token holdings +5 · SBT stake deposit +5 ·
     Late repayment (×1) −50 (red) · Inactivity decay −2 (red)
   Footer above a hairline: "Net score = 338 pts", with "Base 252 + current tier bonus = 590 displayed"
   in 11sp tertiary.
3. Recent Events list — each row: icon, event title, sub-line in Geist Mono with the block number,
   and a right column stacking signed points / resulting score / relative time:
     On-time repayment · Loan #38 · block 19,512,004 · +22 pts → 590 · 2d ago
     DAO governance vote · Snapshot prop #47 · block 19,508,211 · +2 pts → 568 · 5d ago
     Cross-protocol repayment · EAS · Aave v3 · block 19,501,088 · +12 pts → 566 · 8d ago
     Late repayment penalty · Loan #31 grace · block 19,488,770 · −50 pts → 554 · 14d ago
   Footer link "View all ScoreUpdated events".

ARTBOARD C — "Attestations" tab
Attestation Sources card, header chip "Quorum: 3-of-5". Four rows, each an icon + name + last-signal
sub-line + a right-side status chip, with a 5-dot quorum indicator where relevant:
  Protocol internal · Last signal: 2d ago · Loan #38 · Active (green)
  EAS · Aave v3 · Last attestation: 8d ago · 3 signals · Active (green) · 3/5 attested
  Gitcoin Passport · Last attestation: 21d ago · Expiring soon (amber) · 2/5 attested
  ENS domain · No signals yet · Not attested (grey)

ARTBOARD D — "Decay" tab
Signal Decay Schedule, subtitle "Active penalties and expiries". The web version is a 4-column table;
here each entry is a CARD instead. Line 1: signal name + signed points right-aligned. Line 2 in
Geist Mono tertiary: "applied → expires · duration".
  Late repayment (Loan #31) · May 9, 2026 → May 9, 2027 · 12 mo · −50 pts (red)
  Cross-protocol repay · May 15, 2026 → May 15, 2027 · 12 mo · +48 pts (green)
  DAO participation · May 18, 2026 → Nov 18, 2026 · 6 mo · +8 pts (green)
  Gitcoin Passport · May 2, 2026 → Nov 2, 2026 · +6 pts · "at risk" amber chip, whole card on
    amber-tinted #FEF3E2 ground with an amber left edge.
```

## 5 · Portfolio

```
Design the TraceCredit PORTFOLIO screen (tab 5 of 5). Scrolling. The user's complete position.

Order top to bottom:
1. App bar "Portfolio", subtitle "Your position across borrowing, lending, and reputation".
   Right side: a small "Borrow" outline button and a green "Deposit" filled button.
2. NET PROTOCOL POSITION hero card: micro-label, then "$7,536" at 34sp Geist Mono, then
   "↗ +$416 yield earned" in green with "· LP value − outstanding debt" in tertiary after it.
   Beneath, a horizontally scrolling row of four inset chips (show the fourth partially cut off at
   the right edge to signal scrollability):
     LP POSITION $10,417 · 10B shares · 4.76% APY
     OUTSTANDING DEBT −$2,881 (red) · 2 active loans
     PENDING YIELD $23.04 · est. $1.31/day
     SBT STAKE LOCKED $50 · 30-day unlock delay
3. A second horizontally scrolling chip row of five stat tiles:
     Rep score 590 · Gold chip | Credit used 57.6% · $2,880 of $5,000 | Health Good (green) ·
     No defaults · 8 repaid | Urgent 1 loan (amber) · Grace · 1d left | Next limit up 42d ·
     Gold · 60-day lockup
4. GRACE PERIOD ALERT — the most important element on the screen. A full-width amber card on
   #FEF3E2 with a 3pt amber left edge and a warning icon: "Loan #39 is in grace period." in bold,
   then "Expires May 24 (1 day). Repay $492.40 to avoid −200 pts and a 12-month credit freeze."
   An amber "Repay now" button sits at the right.
   ALSO draw, as a separate small artboard, the iOS and Android LOCK SCREEN NOTIFICATION for this
   alert — title "Loan #39 expires tomorrow", body "Repay $492.40 to avoid a −200 pt score hit and a
   12-month credit freeze." This is the one thing the mobile app does that the web app can't.
5. Borrow Positions card, header "2 open · 8 historical". Each loan a card:
     Loan #42 · Active chip (green tint) · "Opened May 23 · 30d deadline · Gold tier" ·
       0% repaid rail · $2,400 with "+$23.04 interest" beneath · "30d left" right-aligned
     Loan #39 · Grace period chip (amber tint) · "Opened May 14 · deadline passed · −50 pts applied"
       · 0% repaid rail · $480 with "+$12.40 interest" · "1d left" in amber
   Then a "Historical Loans" subheading:
     Loan #38 · Repaid chip · "May 10 → May 21 · on time · +22 pts" · 100% rail · $3,100 · Closed
     Loan #31 · Repaid chip · "Apr 28 → May 12 · late · −50 pts" · 100% rail · $1,800 · Closed
   Footer link "View all 10 loans".
6. Net Position Over Time card, 30 days: a multi-series area chart — green line for LP value, red
   dashed for Debt, violet filled area for Net. Y-axis $5K–$11K, x-axis D-29 → Today. Legend row
   beneath. Include a drag-scrub readout callout at one point on the chart, since there is no hover
   on mobile.
7. LP Position card with a "Manage" link: vault row showing "USDC vault · ERC-4626" and
   "10B LP shares · 0.08% of pool" with "$10,416.66" right-aligned and "+$416.66 since deposit" in
   green beneath. Three inset tiles: Net APY 4.76% · Daily yield $1.31 · Pending $23.04.
   Two buttons: outline "Withdraw" and filled green "Deposit more".
8. Reputation Snapshot card: a compact arc gauge on the left with "590 / out of 1,000 / Gold tier",
   and on the right "To Platinum · +11 pts needed" with a gradient rail and "30d change +78 pts" in
   green. Beneath, four labelled magnitude bars: On-time repayments +310 (green) · Cross-protocol
   +48 (blue) · Late repayment −50 (red) · Other signals +32 (grey). Then a full-width violet button
   "View full reputation".
9. Recent Activity card, five rows with circular tinted icons, amount or score change right-aligned:
     Loan repaid · Loan #38 · +22 rep pts · block 19,512,004 · −$3,148 · 2d ago
     Borrow · Loan #42 opened · 14% APR · 30d term · +$2,400 · 2d ago
     EAS attestation · Aave v3 cross-protocol · +12 rep pts · Score +12 · 8d ago
     LP deposit · 5,000 USDC · 4.8B shares · +$5,000 · 13d ago
     Late penalty · Loan #31 grace period · −50 pts · Score −50 (red) · 14d ago
   Footer link "View all activity".
```

## 6 · Loan detail

```
Design the TraceCredit LOAN DETAIL screen. Pushed from History and Portfolio, so it has a back
arrow, not a tab. Scrolling with a sticky bottom action bar.

Order top to bottom:
1. App bar: back chevron, title "Loan #42", an "Active" chip in green tint, overflow ⋯ with
   "View on BaseScan" and "Refresh".
2. Metadata card: four label/value rows with small leading icons, values in Geist Mono —
   Borrower 0x3f2a…9c14 · Opened 2026-05-23 14:08 UTC · Network Base ·
   Deadline Jun 22, 2026 with "5d left" in amber.
3. LIFECYCLE stepper, HORIZONTAL, 5 nodes across the full width at 10sp labels — do not rotate it
   to vertical, the horizontal read is what makes the state legible:
     Requested (green filled, check icon, "May 23, 14:08")
     Active (violet filled, bolt icon, "Today · Jun 17")
     Grace period (grey outline, lock icon, "—")
     Defaulted (grey outline, lock, "—")
     Repaid (grey outline, lock, "—")
   Connector line green up to Active, grey after.
4. Interest Accrual card, header note "25.0 / 30 days elapsed". A 2×3 grid of cells divided by
   hairlines, each with a micro-label and a Geist Mono value:
     PRINCIPAL $2,400 USDC · ACCRUED INTEREST $23.04 USDC (amber)
     DAILY RATE $0.92 / day · APR 14.00% (violet)
     BLOCKS ELAPSED 1,080,000 · PROJECTED AT DEADLINE $2,427.60 USDC
   Beneath, a violet-tinted inset note: "Interest accrues per block. Quoted in USDC at current
   oracle price." with "$27.60 projected" right-aligned.
5. Loan Summary card, label/value rows: Principal $2,400 USDC · Outstanding $2,423.04 USDC (violet)
   · Interest rate 14.00% APR with a "fixed" chip · Deadline Jun 22, 2026 · Grace period 7d after
   deadline · Credit used $2,400 / $5,000 · 48% · Network Base · Open tx 0x8d41…b2e7.
6. Score Impact card, header note "on full repayment": a green-tinted inset panel with an icon,
   "On-time repayment" + "projection" chip, "Log-scaled · 9th repayment" beneath, and "+22 pts" at
   20sp green on the right. Below it a gradient rail with "Gold · 401" left and "Platinum · 601"
   right, and beneath "current: 590" and "−11 pts to Platinum".
7. Repayment History card — EMPTY STATE: a centered muted hourglass icon on a tinted circle,
   "No repayments yet", and "This loan was opened recently. Repayments — partial or full — will
   appear here once they post on-chain." Header note "0 payments".

STICKY BOTTOM BAR: a full-width GREEN button "Repay $2,423.04". Tapping it opens a sheet —
design that sheet as a second artboard: a bottom sheet with a grab handle, title "Repay now" with
"USDC · Base" on the right, a large amount field "2423.04" at 28sp with a "MAX" chip, rows for
"Wallet balance 3,847.21 USDC" and "You will pay 100.0% of outstanding", the green
"✓ Repay 2423.04 USDC" button, and the caption "Full repayment closes the loan and triggers the
score event."
```

## 7 · Markets

```
Design the TraceCredit MARKETS screen. Reached from the app-bar overflow, not a tab. Back arrow.

To keep this roughly one viewport deep, the four charts sit behind a 4-segment control:
Rates · Depth · Volume · Distribution. Produce one artboard per segment, each sharing the same
header and stat strip.

SHARED HEADER (on every artboard)
1. App bar "Markets", back chevron, right-side chip "USDC market · Base".
2. A horizontally scrolling stat chip row: TVL $12.42M · BORROWED $8.21M · UTILISATION 66.0% ·
   AVG SCORE 687 · BORROWERS 1,247.

ARTBOARD A — Rates: interest rate curve. X-axis utilisation 0–100%, y-axis APR. A violet curve that
is shallow to the kink then steep after it. Two labelled vertical dashed markers, "KINK 70%" in
amber and "CAP 90%" in red. A filled dot at the current 66% / 14.0% position. Include a DRAGGABLE
CROSSHAIR with a readout callout showing "66.0% util · 14.00% APR" — this replaces the desktop
hover tooltip, so make the crosshair and its touch handle clearly visible.

ARTBOARD B — Depth: pool depth chart, supplied vs borrowed as stacked areas, with the available
$4.21M band highlighted.

ARTBOARD C — Volume: 30-day grouped borrow/repay bars, violet and green, same styling as the Home
screen chart.

ARTBOARD D — Distribution: score distribution histogram, 0–1000 across the x-axis in 50-point
buckets, each bar tinted by the tier band it falls in, with the five tier ranges labelled along the
bottom and a marker at the 687 average.

BENEATH THE CHARTS on every artboard, two card lists (the web tables become cards):
  Recent Borrows — each row: address in Geist Mono + tier chip on line 1, amount + state + relative
  time on line 2. Six rows using the Live Activity data from Block B.
  Recent Liquidations — three rows: loan id, borrower, recovered / written-off amounts, time.
```

## 8 · History

```
Design the TraceCredit HISTORY screen. Overflow entry, back arrow. Scrolling list.

1. App bar "History", subtitle "Your complete loan record".
2. A horizontally scrolling stat chip row: TOTAL BORROWED $12,180 · TOTAL REPAID $9,300 ·
   ON-TIME 8 of 10 · AVG LOAN SIZE $1,218 · SCORE FROM LOANS +290.
3. A pinned filter chip row directly under the app bar that stays visible while scrolling:
   All (selected) · Active · Grace · Repaid · Defaulted.
4. A LazyList of loan cards, each tappable through to Loan detail. Card layout — line 1: "Loan #42"
   in Geist Mono + state chip, with the principal right-aligned. Line 2: date range and terms in
   tertiary, with a repaid-percentage rail. Line 3: score delta and a chevron.
     Loan #42 · Active · $2,400 · opened May 23 · 30d · Gold · 0% repaid · 30d left
     Loan #39 · Grace period (amber) · $480 · opened May 14 · deadline passed · 0% repaid · 1d left
     Loan #38 · Repaid · $3,100 · May 10 → May 21 · on time · 100% · +22 pts
     Loan #31 · Repaid · $1,800 · Apr 28 → May 12 · late · 100% · −50 pts
     Loan #27 · Repaid · $950 · Apr 2 → Apr 16 · on time · 100% · +18 pts
     Loan #24 · Repaid · $1,400 · Mar 14 → Mar 28 · on time · 100% · +20 pts
5. Show a loading skeleton row at the bottom of the list to indicate paging.

Also produce: the empty state for a filter with no results — a muted icon, "No defaulted loans",
"You've never defaulted on a loan. Keep it that way." and a "Clear filter" text button.
```

## 9 · Liquidations

```
Design the TraceCredit LIQUIDATIONS screen. Overflow entry, back arrow. Read-only, so a plain stack.

1. App bar "Liquidations", subtitle "Keeper-driven default recovery".
2. A 2×2 stat tile grid: TOTAL LIQUIDATIONS 47 · TOTAL RECOVERED $1.82M · WRITTEN OFF $214,300
   (red) · LAST 24H 3.
3. KEEPER BOT card — IMPORTANT: the keeper is currently disabled, so design an explicit OFFLINE
   state rather than an empty panel. A grey dot, "Keeper offline", and the explanation "The
   liquidation keeper is paused until contracts are deployed to Base Sepolia." Beneath, dimmed
   label/value rows: Last run —, Scanned —, Executed —. An amber-tinted note: "At-risk positions are
   still tracked. Liquidations will resume automatically when the keeper is re-enabled."
   Also produce the ONLINE variant as a second small artboard: green pulsing dot, "Keeper active",
   Last run 42s ago, Positions scanned 1,247, Executed today 3.
4. Reserve Fund card: "$1.24M" at 28sp, "10% of TVL · DAO-governed" beneath, a coverage rail, and
   inset rows for Bad debt absorbed $214,300 and Coverage ratio 5.8×.
5. Liquidation list — cards, not a table. Line 1: "Loan #18" + borrower address + a "Liquidated"
   red chip. Line 2: Recovered / Written off amounts in Geist Mono, green and red. Line 3: tx hash
   and relative time.
     Loan #18 · 0x5e0a…ad40 · recovered $38,926 · written off $4,120 · 0xa71c…39f2 · 1m ago
     Loan #12 · 0x9b21…b7d2 · recovered $21,400 · written off $0 · 0xbb08…7d41 · 3h ago
     Loan #09 · 0x7c3d…1c2d · recovered $8,900 · written off $1,850 · 0xc219…04ae · 1d ago
6. Recovery panel: a simple breakdown of where recovered funds go — Pool reimbursement 82% ·
   Reserve top-up 12% · Keeper incentive 6% — as a stacked bar plus a legend.
7. Activity feed: four compact rows of recent liquidation events with relative timestamps.
```

## 10 · Score history

```
Design the TraceCredit SCORE HISTORY screen. Overflow entry, back arrow.
Reuses the trend chart and breakdown components from Reputation — keep them visually identical.

1. App bar "Score history", subtitle "Every on-chain reputation signal".
2. Score header card: "590" at 34sp Geist Mono with a "Gold" chip, "30d change +78 pts" in green,
   and three inset tiles — Peak 680 · Signals 14 · Events 22.
3. Trend chart card: a 90-day line chart in violet, y-axis 480–700, with markers at each score event
   and a red marker at the late-repayment drop. A 3-segment control 30D / 90D / All at top right
   with 90D selected. Include a drag-scrub readout callout showing "May 9 · 554 · −50 pts".
4. Signal Breakdown card — identical component to Reputation's, same eight rows and same
   "Net 338 pts" footer.
5. Event list, a LazyList of two-line rows: line 1 is an icon + event title with signed points
   right-aligned in green or red; line 2 is a Geist Mono sub-line with the block number and the
   resulting score, plus relative time.
     On-time repayment · Loan #38 · block 19,512,004 · → 590 · 2d ago · +22 pts
     DAO governance vote · Snapshot prop #47 · block 19,508,211 · → 568 · 5d ago · +2 pts
     Cross-protocol repayment · EAS · Aave v3 · block 19,501,088 · → 566 · 8d ago · +12 pts
     Late repayment penalty · Loan #31 grace · block 19,488,770 · → 554 · 14d ago · −50 pts
     On-time repayment · Loan #31 partial · block 19,472,330 · → 604 · 22d ago · +18 pts
     Wallet age milestone · 12 months · block 19,455,102 · → 586 · 28d ago · +6 pts
6. A filter chip row pinned under the app bar: All · Repayments · Attestations · Penalties · Decay.
```

## 11 · Onboarding

```
Design the TraceCredit ONBOARDING flow — five full-screen pages in a horizontal pager, outside the
tab graph, so NO bottom tab bar on any of these. A 5-dot page indicator sits above the bottom button
on every page. Produce five artboards.

PAGE 1 — Landing
Full-bleed, generous vertical space. The TraceCredit wordmark in violet. A headline at 28sp:
"Borrow USDC with your reputation, not your collateral." A 16sp secondary line: "Your on-chain
history earns you a credit line. No over-collateralisation, no liquidation of your assets."
Three compact value rows with icons: "Up to $100,000 credit at Diamond tier" · "Rates from 7% APR"
· "Your score is a soulbound token you own". A violet "Get started" button and a quiet
"I already have an SBT" text link beneath.

PAGE 2 — Connect wallet
Headline "Connect your wallet". Body: "TraceCredit reads your on-chain history to calculate your
reputation score. We never take custody of your funds or keys."
A list of wallet options as tappable rows with logos: MetaMask · Rainbow · Coinbase Wallet ·
WalletConnect (as "All wallets"). A footnote with a shield icon: "You'll approve the connection in
your wallet app and return here automatically."
Also produce a CONNECTING state artboard: the selected wallet row with a spinner, "Waiting for
MetaMask…", and a "Cancel" text button — this is the state the user sees while the app is
backgrounded, so it must look deliberate rather than stuck.

PAGE 3 — What is an SBT
Headline "Your reputation lives in a soulbound token". A centered illustration of the SBT badge
(violet-tinted rounded square with a score in it, and a lock glyph). Three explanation rows:
"Non-transferable — it can't be sold, bought, or borrowed" · "ERC-5192 — permanently bound to your
wallet" · "Guardian-protected — a 3-of-5 multisig can freeze it if your wallet is compromised".
Button "Continue".

PAGE 4 — Stake and mint
Headline "Stake 50 USDC to mint your SBT". Body: "The stake is locked while your SBT is active and
returned in full when you unstake, after a 30-day delay. It exists to make reputation costly to
farm." An inset summary panel: Stake amount 50.00 USDC · Wallet balance 3,847.21 USDC ·
Unlock delay 30 days · Starting tier Bronze · Starting limit $0.
An amber note: "Bronze tier starts at $0 credit. Your first attestations will raise it."
Violet button "Stake 50 USDC & mint".

PAGE 5 — Success
A large green success check on a tinted circle. Headline "Your SBT is live". The SBT badge showing
"0 / SCORE" with "Token ID #1,205" beneath. Three next-step rows: "Connect an attestation source to
earn your first points" · "Bronze → Silver at 201 pts unlocks $500" · "Track your score any time
from the Reputation tab". A violet button "Go to dashboard" and a "Add attestation source" text link.
```

## 12 · Transaction sheets

```
Design the TraceCredit TRANSACTION SHEET set — seven states of one bottom sheet component. These
replace the web app's modal dialogs. Produce seven artboards, each showing the sheet over a dimmed
Portfolio screen behind it. Every sheet has a grab handle at the top.

1. BORROW CONFIRM — title "Confirm borrow". Hero "$500.00 USDC" at 28sp Geist Mono. Label/value
   rows: APR 14.0% · Term 30 days · Interest $5.75 · Total due $505.75 · Deadline Jun 22, 2026.
   A violet-tinted inset showing credit before/after: "$2,120 → $1,620 available". A row showing
   score impact: "Score unchanged until repayment · +22 pts on time". Violet button
   "Confirm & sign", text button "Cancel".
2. DEPOSIT CONFIRM — same skeleton but GREEN. "$1,000.00 USDC", rows for LP shares received
   959,969,281 · Share price $1.0417 · New pool share 0.09% · Est. annual yield $47.60.
   Green button "Confirm & sign".
3. REPAY CONFIRM — "$2,423.04 USDC", rows for Loan #42 · Principal $2,400 · Interest $23.04 ·
   Status On time. A green-tinted inset: "Score +22 pts · 590 → 612" and "Credit restored $2,400".
   Green button "Confirm & sign".
4. WITHDRAW CONFIRM — "$10,417.00 USDC", rows for Shares redeemed 10,000,000,000 · Pool share after
   0.00% · Available liquidity $4.21M · Utilisation impact +0.1%. Outline button "Confirm & sign".
5. PENDING — a centered animated spinner. Three vertical progress steps: Signing (done, green
   check) · Submitted (active, violet) · Confirming (pending, grey). Title matching the action, e.g.
   "Borrowing $500.00 USDC". The tx hash 0x8d41…b2e7 in Geist Mono with a copy icon.
   NOT DISMISSABLE — no close X, and show the sheet without the usual drag affordance to make that
   read. A caption: "Keep the app open. This usually takes 10–20 seconds."
6. SUCCESS — a large green check on a tinted circle. "Borrow complete". Sub-line "$500.00 USDC sent
   to your wallet". A score-change row where relevant: "+22 pts · 590 → 612" with a small gauge
   delta. Two buttons: violet "View in Portfolio" and a text "Done". A "View on BaseScan" link with
   the tx hash.
7. FAILED — a red warning icon on a tinted circle. "Transaction failed". The error in a red-tinted
   inset: "Insufficient gas. Your wallet needs a small amount of ETH on Base to pay for the
   transaction." Two buttons: violet "Try again" and text "Cancel". Include a
   "Learn about gas" link. Design the error text as PLAIN LANGUAGE, never a raw revert string.
```

## 13 · System states

```
Design the TraceCredit SYSTEM STATES — the screens between the happy paths. Produce six artboards.

1. WALLET NOT CONNECTED — what Borrow, Lend and Portfolio show before connecting. A centered muted
   wallet icon on a tinted circle, "Connect your wallet", "Connect to view your credit line and
   borrow." and a violet "Connect wallet" button. The tab bar is still visible and Home and Markets
   remain reachable — connecting is not a wall in front of the whole app.
2. LOADING SKELETON — the Portfolio screen with every card replaced by pulsing #F1EFF9 shapes in
   the exact geometry of the real content: a wide bar for the hero figure, chip-shaped blocks for
   the stat row, list-row shapes below. No spinners anywhere.
3. NO SBT YET — what Reputation shows for a connected wallet with no soulbound token. The SBT badge
   drawn as a dashed empty outline, "No reputation token yet", "Mint your SBT to start earning a
   credit line. It takes a 50 USDC stake." and a violet "Mint SBT" button.
4. NETWORK ERROR — a muted disconnected icon, "Can't reach TraceCredit", "Check your connection and
   try again." and an outline "Retry" button. Add a persistent thin amber bar under the app bar
   reading "Offline — showing last known data" for the partial-failure case.
5. WRONG NETWORK — an amber banner under the app bar: "You're on Ethereum. TraceCredit runs on
   Base." with a "Switch network" button on the right.
6. FROZEN SBT — a red-tinted banner state on Borrow: a lock icon, "Your SBT is frozen",
   "Borrowing is disabled while your token is frozen. Contact the guardian set to restore access."
   The credit headline card behind it is dimmed to 40% and the CTA is disabled.
```

---

## Suggested order

Run them in this order — it front-loads the components every later screen reuses:

1. **Reputation** (prompt 4) — defines the arc gauge, tier pips, signal rows, magnitude bars.
2. **Borrow** (2) — defines the amount field, chips, sticky CTA, credit rail.
3. **Portfolio** (5) — defines loan cards, chip rows, alert banner, activity rows.
4. **Home** (1) — defines stat tiles, utilisation rail, charts, the table-to-card pattern.
5. **Lend** (3) — reuses almost everything, in green.
6. **Transaction sheets** (12) and **System states** (13) — needed before any screen is called done.
7. **Loan detail** (6), **Markets** (7), **History** (8), **Liquidations** (9), **Score history** (10).
8. **Onboarding** (11) — last, since it's the most visually independent.

## When the screens come back

Send them over and I'll start Phase 1: the Gradle KMP scaffold, `TcColors`/`TcTypography` from the
tokens above, and the nine-composable component kit built to match whatever the designs land on.
