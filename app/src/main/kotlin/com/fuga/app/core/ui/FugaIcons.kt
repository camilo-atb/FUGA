package com.fuga.app.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * FUGA's own icons (steering section 7): 24 dp viewport, rounded outline, 1.75 stroke, round caps and joins, drawn in code
 * (no image, no dependency). The color is applied by the `Icon` tint; the paths are black.
 * The standard icons stay as fallback for concepts without an own glyph yet.
 */
object FugaIcons {
    private const val STROKE = 1.75f
    private val ink = SolidColor(Color.Black)

    /** Intention: two leaves on a short stem. Selected state is the filled variant. */
    val SproutOutlined: ImageVector by lazy { sprout("FugaSproutOutlined", filled = false) }
    val SproutFilled: ImageVector by lazy { sprout("FugaSproutFilled", filled = true) }

    /** Ridges: three soft waves. Motif of the empty states. */
    val Ridges: ImageVector by lazy {
        ImageVector.Builder("FugaRidges", 24.dp, 24.dp, 24f, 24f).apply {
            for (y in listOf(7f, 12f, 17f)) {
                path(
                    stroke = ink,
                    strokeLineWidth = STROKE,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                ) {
                    moveTo(3f, y + 1f)
                    curveTo(5.5f, y - 3f, 8.5f, y - 3f, 12f, y + 0.5f)
                    curveTo(15f, y + 3.5f, 18.5f, y + 3f, 21f, y - 1f)
                }
            }
        }.build()
    }

    /** Arrival: a ring with a dot in the center. */
    val ArrivalRing: ImageVector by lazy {
        ImageVector.Builder("FugaArrivalRing", 24.dp, 24.dp, 24f, 24f).apply {
            // Ring.
            path(stroke = ink, strokeLineWidth = STROKE, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(20f, 12f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 4f, 12f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 20f, 12f)
                close()
            }
            // Center dot: a very short stroke with round caps draws a dot.
            path(stroke = ink, strokeLineWidth = STROKE * 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 12f)
                lineTo(12.01f, 12f)
            }
        }.build()
    }

    private fun sprout(name: String, filled: Boolean): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            // Short stem.
            path(stroke = ink, strokeLineWidth = STROKE, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 21f)
                lineTo(12f, 12f)
            }
            // Left leaf, then right leaf (higher and larger).
            for (leaf in 0..1) {
                path(
                    fill = if (filled) ink else null,
                    stroke = ink,
                    strokeLineWidth = STROKE,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                ) {
                    if (leaf == 0) {
                        moveTo(12f, 14f)
                        curveTo(7f, 14f, 4.5f, 11.5f, 4.5f, 8f)
                        curveTo(8.5f, 8f, 12f, 10f, 12f, 14f)
                    } else {
                        moveTo(12f, 11.5f)
                        curveTo(12f, 6.5f, 14.5f, 3.5f, 19.5f, 3.5f)
                        curveTo(19.5f, 8f, 17f, 11.5f, 12f, 11.5f)
                    }
                    close()
                }
            }
        }.build()
}
