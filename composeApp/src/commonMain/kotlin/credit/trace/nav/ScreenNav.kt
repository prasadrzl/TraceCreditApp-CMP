package credit.trace.nav

import credit.trace.feature.tx.TxSheetState

/**
 * What a screen can navigate to.
 *
 * Screens take this rather than individual callbacks so a new destination is one field, not a
 * signature change everywhere — and so a dead link is visible as an unused field rather than an
 * empty lambda that silently does nothing.
 *
 * Defaults are no-ops purely so previews and the gallery can render a screen standalone.
 */
data class ScreenNav(
    val toTab: (TopLevelTab) -> Unit = {},
    val toOverflow: (OverflowDestination) -> Unit = {},
    val toLoan: (String) -> Unit = {},
    val openSheet: (TxSheetState) -> Unit = {},
    val openMore: () -> Unit = {},
)
