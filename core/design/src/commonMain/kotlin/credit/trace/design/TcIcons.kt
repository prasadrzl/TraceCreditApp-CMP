package credit.trace.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * The icon set, as real vectors.
 *
 * These replace the Unicode glyphs the bars used as scaffolding. Glyphs render at whatever weight
 * and baseline the platform font decides, which is why they sat slightly off-centre and looked
 * heavier on one platform than the other — a vector is identical on Android and iOS and tints
 * cleanly from a single [Color].
 *
 * Drawn as 24×24 strokes at 1.7px to match the design's line weight. Lucide is ISC-licensed and
 * these follow its geometry; only the ~10 icons actually used are here rather than a whole pack.
 */
object TcIcons {

    val Home: ImageVector by lazy {
        stroke("Home", "M4 10.5 L12 4 L20 10.5 V20 a1 1 0 0 1 -1 1 H5 a1 1 0 0 1 -1 -1 Z")
    }

    /** Arrow down into a tray — value coming to the borrower. */
    val Borrow: ImageVector by lazy {
        stroke("Borrow", "M12 3v10m0 0 4-4m-4 4-4-4M4 17v2a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-2")
    }

    /** Arrow up out of a tray — value going into the pool. The mirror of [Borrow], deliberately. */
    val Lend: ImageVector by lazy {
        stroke("Lend", "M12 21V11m0 0 4 4m-4-4-4 4M4 7V5a1 1 0 0 1 1-1h14a1 1 0 0 1 1 1v2")
    }

    val Reputation: ImageVector by lazy {
        stroke("Reputation", "M12 3.5l7 2.8v5.4c0 3.9-2.9 6.8-7 8.8-4.1-2-7-4.9-7-8.8V6.3z")
    }

    val Portfolio: ImageVector by lazy {
        stroke("Portfolio", "M4.5 20V11m5 9V4.5m5 15.5v-7m5 7V7.5")
    }

    val Back: ImageVector by lazy { stroke("Back", "M15 6l-6 6 6 6") }

    val Forward: ImageVector by lazy { stroke("Forward", "M9 6l6 6-6 6") }

    val ChevronUp: ImageVector by lazy { stroke("ChevronUp", "M6 15l6-6 6 6") }

    val ChevronDown: ImageVector by lazy { stroke("ChevronDown", "M6 9l6 6 6-6") }

    val Check: ImageVector by lazy { stroke("Check", "M5 12.5l4.5 4.5L19 7.5", width = 2.4f) }

    val Alert: ImageVector by lazy {
        stroke("Alert", "M12 3.5L21 19H3z M12 9v4.5 M12 16.4v.3")
    }

    val Refresh: ImageVector by lazy {
        stroke("Refresh", "M20.5 12a8.5 8.5 0 1 1-2.6-6.1 M20.5 4.5V10h-5")
    }

    /** Three dots. Filled rather than stroked, so it needs its own builder. */
    val Overflow: ImageVector by lazy {
        ImageVector.Builder(
            name = "Overflow",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = PathParser().parsePathString(
                    "M5 10.3a1.7 1.7 0 1 0 0 3.4 1.7 1.7 0 0 0 0-3.4z" +
                        "M12 10.3a1.7 1.7 0 1 0 0 3.4 1.7 1.7 0 0 0 0-3.4z" +
                        "M19 10.3a1.7 1.7 0 1 0 0 3.4 1.7 1.7 0 0 0 0-3.4z",
                ).toNodes(),
                fill = SolidColor(Color.Black),
            )
        }.build()
    }

    private fun stroke(name: String, pathData: String, width: Float = 1.7f): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = PathParser().parsePathString(pathData).toNodes(),
                // Black is a placeholder — every call site tints it, so the vector itself is
                // colour-agnostic and works on the dark bar and the light ground alike.
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()
}
