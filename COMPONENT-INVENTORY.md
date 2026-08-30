# TraceCredit Mobile — `:core:design` component inventory

Derived from the 45 artboards in `TraceCredit Mobile/Mobile lending app design system/`.
This is the Phase 1 build list. Every screen is assembled from these; nothing here is
feature-specific, which is why it's a module rather than a package.

Usage counts are artboard occurrences, not instances.

---

## Foundation

| Component | Notes |
|---|---|
| `TcTheme` | `TcColors` + `TcTypography` via `staticCompositionLocalOf`. Wraps a derived `MaterialTheme` so stray M3 components stay on-palette. |
| `TcColors` | Ported from `web/styles/globals.css`. **Two tokens missing from the original spec** — see Findings. |
| `TcTypography` | Geist + Geist Mono. Every figure, address and hash is Mono with `tabular-nums`. |

## Containers

| Component | Spec | Used |
|---|---|---|
| `TcCard` | `#FFF`, 12dp radius, hairline border, 16dp padding, no shadow | ~60 |
| `TcInsetPanel` | `#F1EFF9`, 8dp radius, 12dp padding | ~25 |
| `TcSheet` | 20dp top radius, grab handle, over `TcScrim` | 9 |
| `TcScrim` | `rgba(20,19,17,0.5)` — their `TcDimBehind` | 9 |

## Chrome

| Component | Spec | Used |
|---|---|---|
| `TcBottomBar` | 5 tabs, 56dp + navigation-bar inset, active `#534AB7` | all tab screens |
| `TcTopBar` | 52dp, 20sp title, optional subtitle / back chevron / overflow | all |
| `TcStickyAction` | `#FFF` surface, top hairline, 48dp button, optional caption | Borrow, Lend, Loan detail |
| ~~`TcStatusBar`~~ | **Do not build.** It's the OS bar — the designs draw it for realism only. Use `WindowInsets.statusBars`. | — |

## Chips & badges

| Component | Spec | Used |
|---|---|---|
| `TcTierChip` | 5dp dot + label on tinted pill. Needs a `dot`/`onSubtle`/`subtle` triple per tier — see Findings. | ~30 |
| `TcStateChip` | Active · Grace period · Repaid · Liquidated · Expiring soon · Not attested · at risk | ~25 |
| `TcStatChip` | Pill in a horizontally scrolling row: mono micro-label + value + optional sub | Markets, History, Portfolio, Score history |
| `TcFilterChipRow` | Pinned under the top bar; selected is brand-filled | History, Score history |

## Data display

| Component | Spec | Used |
|---|---|---|
| `TcStatTile` | Uppercase mono micro-label + 20sp mono value + optional signed delta | Home (2×2), Liquidations (2×2) |
| `TcKeyValueRow` | Label left, mono value right, optional trailing chip | ~80 |
| `TcIconRow` | **The workhorse.** 28dp tinted circle + title + mono sub-line + right column (value / score / relative time). | Live activity, score signals, recent events, transaction history, recent activity, events, next-steps — 8+ |
| `TcSignalBar` | Icon + label + magnitude bar + signed points, fixed 52dp value column | Reputation, Score history, Portfolio |
| `TcLoanCard` | Id + state chip + amount · meta line · repaid rail · footer. Amber variant for grace. | Portfolio, History |
| `TcLifecycleStepper` | 5 horizontal nodes, connector colored to progress. **Keep horizontal.** | Loan detail |
| `TcAccrualGrid` | 2×3 hairline-divided cells, micro-label + mono value | Loan detail |
| `TcQuorumDots` | 5 dots, n filled | Reputation · Attestations |

## Rails & gauges

| Component | Spec | Used |
|---|---|---|
| `TcProgressRail` | Track + fill. Heights in use: 4 / 5 / 6 / 8 / 10 dp — parameterize. | ~30 |
| `TcUtilisationRail` | Rail + N labelled tick markers (KINK 70% amber, CAP 90% red) | Home, Lend |
| `TcGradientRail` | Tier gradient fill + position marker + three labels | Reputation, Portfolio, Loan detail |
| `TcStackedBar` | N segments, tier or semantic colors | Borrowers by tier, recovery split |
| `TcArcGauge` | 240° arc, 4-segment tier gradient, indicator dot, center label. **Three sizes in use:** 260×190 hero, 104×78 snapshot, 56×42 in the success sheet. | Reputation, Borrow, Portfolio, tx success |

## Input

| Component | Spec | Used |
|---|---|---|
| `TcAmountField` | 28sp mono value + unit label or MAX chip. Error state = red border + message. | Borrow, Lend, repay sheet |
| `TcPresetChips` | 4-up equal pills; selected = tinted fill + colored border | Borrow, Lend |
| `TcSegmentedControl` | `#F1EFF9` track, white selected pill. 2-seg (Lend), 3-seg (Home, Score history), 4-seg (Markets). | 4 |
| `TcSubTabBar` | Underline style, 4 tabs, sticky | Reputation |
| `TcButton` | filled (violet / green / amber) · outline · text · disabled at 0.4α. 48dp, 12dp radius. | everywhere |

## Messaging

| Component | Spec | Used |
|---|---|---|
| `TcAlertBanner` | Tinted ground + 3dp left edge + icon + title + body + optional action. Amber / red / violet. | Portfolio grace, Decay at-risk, Frozen SBT |
| `TcInlineNote` | Tinted 8dp panel + icon + wrapped text | ~10 |
| `TcSystemBar` | Full-bleed strip under the top bar: offline, wrong network | System states |
| `TcEmptyState` | 56–72dp tinted circle icon + title + body + optional action | Loan detail, History, No-SBT, network error, no wallet |
| `TcSkeleton` | Geometry-matched pulsing blocks, 1.4s. **Never a spinner.** | Portfolio, History paging |

## Charts — all Compose `Canvas`

| Component | Spec | Used |
|---|---|---|
| `TcGroupedBars` | Two series, violet/green, thinned x-labels | Home, Lend, Markets |
| `TcLineChart` | Polyline + event markers (hollow = normal, filled red = penalty, filled violet = latest) | Reputation, Score history |
| `TcMultiSeriesArea` | Solid line + dashed line + filled area | Portfolio |
| `TcAreaStack` | Two stacked translucent areas with boundary lines | Markets · Depth |
| `TcHistogram` | 20 buckets tinted by tier band + average marker | Markets · Distribution |
| `TcRateCurve` | Bézier curve + kink/cap dashed markers | Markets · Rates |
| `TcScrubOverlay` | Vertical dashed line + dot + dark rounded callout. **Replaces every hover tooltip.** | Portfolio, Markets, Score history |

The Portfolio artboard's `<script>` block already computes real lp / debt / net series with
interpolation — port that logic directly rather than re-deriving it.

---

## Findings that change the token spec

**1 · Tier colors need three values, not one.** The designs use a different hue for the dot
and the label so text stays legible on the tint:

| Tier | dot | onSubtle (text) | subtle (ground) |
|---|---|---|---|
| Bronze | `#D85A30` | `#D85A30` | `#FBEDE7` |
| Silver | `#B4B2A9` | `#5F5E5A` | `#F1EFF9` |
| Gold | `#EF9F27` | `#BA7517` | `#FEF3E2` |
| Platinum | `#378ADD` | `#378ADD` | `#E9F1FB` |
| Diamond | `#534AB7` | `#534AB7` | `#EEEDFE` |

So `TcColors.tier(tier)` returns a `TierColors(dot, onSubtle, subtle)` triple. Getting this
wrong gives you unreadable Gold and Silver chips.

**2 · Two tokens are missing from the original palette.** `#E9F1FB` (platinum-subtle) and
`#FBEDE7` (bronze-subtle) appear throughout but weren't in the spec. Add them.

**3 · Borders are 1px in the designs, 0.5px in the web app.** Use `Dp.Hairline` — one physical
pixel at any density. It matches the web's intent and renders correctly at 2x and 3x, where a
literal `0.5.dp` rounds inconsistently.

**4 · No dark artboards exist.** All 45 are light. Build `TcColors` with both sets from day one
using the web's `.dark` block — shipping light-only means a palette rewrite later, not a palette
swap. Follow the system setting, get dark artboards reviewed before launch.

**5 · Freeze the mock data in code, not in the designs.** The screen index already flags the
Loan #42 conflict: metadata says `5d left` and accrual says `25.0 / 30 days`, while Portfolio
and History say `30d left`. The self-consistent reading is **today = Jun 17, 2026** — opened
May 23, 25 days elapsed, 5 left, $23.04 accrued at $0.92/day. Rather than editing six HTML
files, put the canonical set in `PreviewData.kt` in `:core:design` so every `@Preview` and every
artboard-matching test draws from one object. The designs stay as they are; the code can only
say it once.

**6 · `sc-for` / `sc-if` / `dc-import` are Claude Design templating** — not part of the port.
The `dc-import` boundaries are still useful signal: they mark exactly what the designer found
worth extracting, and three of the four (`TcTabBar`, `TcMarketLists`, `TcDimBehind`) map
straight onto components above.
