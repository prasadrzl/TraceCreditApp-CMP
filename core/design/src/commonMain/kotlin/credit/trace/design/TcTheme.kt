package credit.trace.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing, radii and border widths.
 *
 * The design set draws borders at 1px while the web app specifies 0.5px. [hairline] resolves
 * both intentions correctly: `Dp.Hairline` is exactly one physical pixel at any density, which
 * is what a sub-pixel CSS border is reaching for and what a literal 0.5.dp rounds inconsistently
 * at 2x and 3x.
 */
@Immutable
data class TcDimens(
    val hairline: Dp = Dp.Hairline,

    val radiusCard: Dp = 12.dp,
    val radiusInset: Dp = 8.dp,
    val radiusSheet: Dp = 20.dp,
    val radiusPill: Dp = 999.dp,

    val gutter: Dp = 16.dp,
    val cardPadding: Dp = 16.dp,
    val insetPadding: Dp = 12.dp,

    /**
     * The two rhythms the layouts actually use.
     *
     * [cardGap] separates rows inside a card; [sectionGap] separates a card's header from its
     * body and one block from the next. Between them they account for two thirds of the spacing
     * in the app, so naming them makes the rhythm adjustable in one edit instead of ninety-six.
     */
    val cardGap: Dp = 12.dp,
    val sectionGap: Dp = 14.dp,

    val buttonHeight: Dp = 48.dp,
    val chipHeight: Dp = 34.dp,
    val topBarHeight: Dp = 52.dp,
    val tabBarHeight: Dp = 56.dp,
    val rowIconSize: Dp = 28.dp,
)

val LocalTcDimens = staticCompositionLocalOf { TcDimens() }

/**
 * Wraps a derived [MaterialTheme] so that any stray M3 component still renders on-palette,
 * while first-party components read colour and type from [LocalTcColors] / [LocalTcTypography].
 */
@Composable
fun TcTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) TcDarkColors else TcLightColors

    // M3 exists here for behaviour only — ripple, sheets, text-field plumbing. Deriving its
    // scheme from TcColors means a stray Material component still renders on-palette instead of
    // punching a purple hole in the design.
    val scheme = (if (darkTheme) darkColorScheme() else lightColorScheme()).copy(
        primary = colors.brand,
        onPrimary = Color.White,
        primaryContainer = colors.brandSubtle,
        onPrimaryContainer = colors.brand,
        background = colors.ground,
        onBackground = colors.ink,
        surface = colors.card,
        onSurface = colors.ink,
        surfaceVariant = colors.surface,
        onSurfaceVariant = colors.inkSecondary,
        error = colors.danger,
        onError = Color.White,
        outline = colors.line,
        outlineVariant = colors.lineSoft,
    )

    CompositionLocalProvider(
        LocalTcColors provides colors,
        LocalTcTypography provides TcTypography(),
        LocalTcDimens provides TcDimens(),
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

/** Convenience accessors so screens read `Tc.colors.brand` rather than the locals directly. */
object Tc {
    val colors: TcColors
        @Composable get() = LocalTcColors.current
    val type: TcTypography
        @Composable get() = LocalTcTypography.current
    val dimens: TcDimens
        @Composable get() = LocalTcDimens.current
}
