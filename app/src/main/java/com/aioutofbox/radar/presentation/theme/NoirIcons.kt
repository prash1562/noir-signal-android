package com.aioutofbox.radar.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Universal NOIR SIGNAL icon system inspired by Untitled UI Icons:
 * - Uniform 24×24dp viewport grid
 * - Smooth 2dp rounded stroke (`StrokeCap.Round`, `StrokeJoin.Round`)
 * - Consistent optical balance, open geometry, and optional duotone/solid active states
 *
 * Replaces all stock Material Icons across every screen and component in the app.
 */
object NoirIcons {

    private const val STROKE = 2f
    private val INK = SolidColor(Color.Black)

    private fun lineIcon(
        name: String,
        autoMirror: Boolean = false,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = "Noir.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror,
    ).apply(block).build()

    private fun ImageVector.Builder.stroke(
        width: Float = STROKE,
        alpha: Float = 1f,
        pathBuilder: PathBuilder.() -> Unit,
    ) = path(
        fill = null,
        stroke = INK,
        strokeLineWidth = width,
        strokeAlpha = alpha,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = pathBuilder,
    )

    private fun ImageVector.Builder.filled(
        alpha: Float = 1f,
        pathBuilder: PathBuilder.() -> Unit,
    ) = path(
        fill = INK,
        fillAlpha = alpha,
        stroke = null,
        pathBuilder = pathBuilder,
    )

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx + r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = false, cx - r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = false, cx + r, cy)
        close()
    }

    private fun PathBuilder.roundedRect(x: Float, y: Float, w: Float, h: Float, r: Float) {
        moveTo(x + r, y)
        lineTo(x + w - r, y)
        quadTo(x + w, y, x + w, y + r)
        lineTo(x + w, y + h - r)
        quadTo(x + w, y + h, x + w - r, y + h)
        lineTo(x + r, y + h)
        quadTo(x, y + h, x, y + h - r)
        lineTo(x, y + r)
        quadTo(x, y, x + r, y)
        close()
    }

    // --- Navigation & Shell ---

    val Menu: ImageVector by lazy {
        lineIcon("Menu") {
            stroke { moveTo(3f, 6.5f); lineTo(21f, 6.5f) }
            stroke { moveTo(3f, 12f); lineTo(21f, 12f) }
            stroke { moveTo(3f, 17.5f); lineTo(15f, 17.5f) }
        }
    }

    val ArrowBack: ImageVector by lazy {
        lineIcon("ArrowBack", autoMirror = true) {
            stroke { moveTo(19f, 12f); lineTo(5f, 12f) }
            stroke { moveTo(12f, 19f); lineTo(5f, 12f); lineTo(12f, 5f) }
        }
    }

    val ArrowForward: ImageVector by lazy {
        lineIcon("ArrowForward", autoMirror = true) {
            stroke { moveTo(5f, 12f); lineTo(19f, 12f) }
            stroke { moveTo(12f, 5f); lineTo(19f, 12f); lineTo(12f, 19f) }
        }
    }

    val ArrowUp: ImageVector by lazy {
        lineIcon("ArrowUp") {
            stroke { moveTo(12f, 19f); lineTo(12f, 5f) }
            stroke { moveTo(5f, 12f); lineTo(12f, 5f); lineTo(19f, 12f) }
        }
    }

    val ChevronDown: ImageVector by lazy {
        lineIcon("ChevronDown") {
            stroke { moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f) }
        }
    }

    val ChevronUp: ImageVector by lazy {
        lineIcon("ChevronUp") {
            stroke { moveTo(18f, 15f); lineTo(12f, 9f); lineTo(6f, 15f) }
        }
    }

    val Close: ImageVector by lazy {
        lineIcon("Close") {
            stroke { moveTo(18f, 6f); lineTo(6f, 18f) }
            stroke { moveTo(6f, 6f); lineTo(18f, 18f) }
        }
    }

    val ExternalLink: ImageVector by lazy {
        lineIcon("ExternalLink", autoMirror = true) {
            stroke {
                moveTo(15f, 4f); lineTo(20f, 4f); lineTo(20f, 9f)
            }
            stroke { moveTo(20f, 4f); lineTo(11f, 13f) }
            stroke {
                moveTo(18f, 13f); lineTo(18f, 18f)
                quadTo(18f, 20f, 16f, 20f)
                lineTo(6f, 20f)
                quadTo(4f, 20f, 4f, 18f)
                lineTo(4f, 8f)
                quadTo(4f, 6f, 6f, 6f)
                lineTo(11f, 6f)
            }
        }
    }

    val Home: ImageVector by lazy {
        lineIcon("Home") {
            stroke {
                moveTo(3.5f, 10.5f); lineTo(10.8f, 4.1f)
                quadTo(12f, 3.1f, 13.2f, 4.1f)
                lineTo(20.5f, 10.5f)
                quadTo(21.2f, 11.1f, 21.2f, 12.1f)
                lineTo(21.2f, 18f)
                quadTo(21.2f, 20.8f, 18.4f, 20.8f)
                lineTo(5.6f, 20.8f)
                quadTo(2.8f, 20.8f, 2.8f, 18f)
                lineTo(2.8f, 12.1f)
                quadTo(2.8f, 11.1f, 3.5f, 10.5f)
                close()
            }
            stroke {
                moveTo(9.4f, 20.8f); lineTo(9.4f, 15.8f)
                quadTo(9.4f, 13.6f, 12f, 13.6f)
                quadTo(14.6f, 13.6f, 14.6f, 15.8f)
                lineTo(14.6f, 20.8f)
            }
        }
    }

    val HomeActive: ImageVector by lazy { Home }

    val Live: ImageVector by lazy {
        lineIcon("Live") {
            stroke { roundedRect(3f, 3f, 18f, 18f, 5.5f) }
            filled { circle(8.2f, 9.2f, 1.35f) }
            stroke { moveTo(11.8f, 9.2f); lineTo(16.8f, 9.2f) }
            filled { circle(8.2f, 14.8f, 1.35f) }
            stroke { moveTo(11.8f, 14.8f); lineTo(16.8f, 14.8f) }
        }
    }

    val LiveActive: ImageVector by lazy { Live }

    val Ranking: ImageVector by lazy {
        lineIcon("Ranking") {
            stroke(2.2f) { moveTo(6f, 17.5f); lineTo(6f, 11f) }
            stroke(2.2f) { moveTo(12f, 17.5f); lineTo(12f, 5f) }
            stroke(2.2f) { moveTo(18f, 17.5f); lineTo(18f, 8.8f) }
            stroke(1.9f) { moveTo(3.5f, 20.2f); lineTo(20.5f, 20.2f) }
        }
    }

    val RankingActive: ImageVector by lazy { Ranking }

    val Bookmark: ImageVector by lazy {
        lineIcon("Bookmark") {
            stroke {
                moveTo(5.5f, 6.2f)
                quadTo(5.5f, 3.2f, 8.5f, 3.2f)
                lineTo(15.5f, 3.2f)
                quadTo(18.5f, 3.2f, 18.5f, 6.2f)
                lineTo(18.5f, 19.2f)
                quadTo(18.5f, 21f, 16.9f, 19.9f)
                lineTo(12f, 16.6f)
                lineTo(7.1f, 19.9f)
                quadTo(5.5f, 21f, 5.5f, 19.2f)
                close()
            }
        }
    }

    val BookmarkFilled: ImageVector by lazy {
        lineIcon("BookmarkFilled") {
            filled(alpha = 0.25f) {
                moveTo(5.5f, 6.2f)
                quadTo(5.5f, 3.2f, 8.5f, 3.2f)
                lineTo(15.5f, 3.2f)
                quadTo(18.5f, 3.2f, 18.5f, 6.2f)
                lineTo(18.5f, 19.2f)
                quadTo(18.5f, 21f, 16.9f, 19.9f)
                lineTo(12f, 16.6f)
                lineTo(7.1f, 19.9f)
                quadTo(5.5f, 21f, 5.5f, 19.2f)
                close()
            }
            stroke {
                moveTo(5.5f, 6.2f)
                quadTo(5.5f, 3.2f, 8.5f, 3.2f)
                lineTo(15.5f, 3.2f)
                quadTo(18.5f, 3.2f, 18.5f, 6.2f)
                lineTo(18.5f, 19.2f)
                quadTo(18.5f, 21f, 16.9f, 19.9f)
                lineTo(12f, 16.6f)
                lineTo(7.1f, 19.9f)
                quadTo(5.5f, 21f, 5.5f, 19.2f)
                close()
            }
        }
    }

    val BookmarkRemove: ImageVector by lazy {
        lineIcon("BookmarkRemove") {
            stroke {
                moveTo(5.5f, 6.2f)
                quadTo(5.5f, 3.2f, 8.5f, 3.2f)
                lineTo(15.5f, 3.2f)
                quadTo(18.5f, 3.2f, 18.5f, 6.2f)
                lineTo(18.5f, 19.2f)
                quadTo(18.5f, 21f, 16.9f, 19.9f)
                lineTo(12f, 16.6f)
                lineTo(7.1f, 19.9f)
                quadTo(5.5f, 21f, 5.5f, 19.2f)
                close()
            }
            stroke { moveTo(9.5f, 9.5f); lineTo(14.5f, 9.5f) }
        }
    }

    val Saved: ImageVector by lazy { Bookmark }
    val SavedActive: ImageVector by lazy { BookmarkFilled }

    // --- Actions & Controls ---

    val Search: ImageVector by lazy {
        lineIcon("Search") {
            stroke { circle(11f, 11f, 7f) }
            stroke { moveTo(20f, 20f); lineTo(16.2f, 16.2f) }
        }
    }

    val Refresh: ImageVector by lazy {
        lineIcon("Refresh") {
            stroke {
                moveTo(20.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 18f, 6f)
                lineTo(20.5f, 8.2f)
            }
            stroke { moveTo(20.5f, 3.8f); lineTo(20.5f, 8.2f); lineTo(16.1f, 8.2f) }
        }
    }

    val Plus: ImageVector by lazy {
        lineIcon("Plus") {
            stroke { moveTo(12f, 5f); lineTo(12f, 19f) }
            stroke { moveTo(5f, 12f); lineTo(19f, 12f) }
        }
    }

    val Share: ImageVector by lazy {
        lineIcon("Share") {
            stroke { circle(18f, 5.5f, 2.7f) }
            stroke { circle(6f, 12f, 2.7f) }
            stroke { circle(18f, 18.5f, 2.7f) }
            stroke { moveTo(8.4f, 13.4f); lineTo(15.6f, 17.1f) }
            stroke { moveTo(15.6f, 6.9f); lineTo(8.4f, 10.6f) }
        }
    }

    val Copy: ImageVector by lazy {
        lineIcon("Copy") {
            stroke { roundedRect(9f, 9f, 12f, 12f, 2.8f) }
            stroke {
                moveTo(5f, 15f)
                lineTo(4.5f, 15f)
                quadTo(3f, 15f, 3f, 13.5f)
                lineTo(3f, 5.5f)
                quadTo(3f, 3f, 5.5f, 3f)
                lineTo(13.5f, 3f)
                quadTo(15f, 3f, 15f, 4.5f)
                lineTo(15f, 5f)
            }
        }
    }

    val Check: ImageVector by lazy {
        lineIcon("Check") {
            stroke { moveTo(20f, 6.5f); lineTo(9.2f, 17.3f); lineTo(4f, 12.1f) }
        }
    }

    val CheckDouble: ImageVector by lazy {
        lineIcon("CheckDouble") {
            stroke { moveTo(16f, 7f); lineTo(7.2f, 15.8f); lineTo(3f, 11.6f) }
            stroke { moveTo(21f, 7f); lineTo(12.2f, 15.8f); lineTo(10.8f, 14.4f) }
        }
    }

    val Trash: ImageVector by lazy {
        lineIcon("Trash") {
            stroke { moveTo(3.5f, 6.5f); lineTo(20.5f, 6.5f) }
            stroke {
                moveTo(9f, 6.5f); lineTo(9f, 4.8f)
                quadTo(9f, 3.2f, 10.6f, 3.2f)
                lineTo(13.4f, 3.2f)
                quadTo(15f, 3.2f, 15f, 4.8f)
                lineTo(15f, 6.5f)
            }
            stroke {
                moveTo(5.8f, 6.5f); lineTo(6.6f, 18.6f)
                quadTo(6.8f, 20.8f, 9f, 20.8f)
                lineTo(15f, 20.8f)
                quadTo(17.2f, 20.8f, 17.4f, 18.6f)
                lineTo(18.2f, 6.5f)
            }
            stroke { moveTo(10f, 11f); lineTo(10f, 16.5f) }
            stroke { moveTo(14f, 11f); lineTo(14f, 16.5f) }
        }
    }

    val Download: ImageVector by lazy {
        lineIcon("Download") {
            stroke { moveTo(12f, 4f); lineTo(12f, 15f) }
            stroke { moveTo(7.5f, 10.5f); lineTo(12f, 15f); lineTo(16.5f, 10.5f) }
            stroke {
                moveTo(4f, 16.5f); lineTo(4f, 18f)
                quadTo(4f, 20f, 6f, 20f)
                lineTo(18f, 20f)
                quadTo(20f, 20f, 20f, 18f)
                lineTo(20f, 16.5f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        lineIcon("Settings") {
            stroke { circle(12f, 12f, 3.2f) }
            stroke {
                moveTo(19.4f, 14.5f)
                lineTo(20.6f, 15.5f)
                lineTo(18.6f, 18.9f)
                lineTo(17.1f, 18.3f)
                quadTo(16f, 19.1f, 14.7f, 19.5f)
                lineTo(14.4f, 21f)
                lineTo(9.6f, 21f)
                lineTo(9.3f, 19.5f)
                quadTo(8f, 19.1f, 6.9f, 18.3f)
                lineTo(5.4f, 18.9f)
                lineTo(3.4f, 15.5f)
                lineTo(4.6f, 14.5f)
                quadTo(4.4f, 13.3f, 4.4f, 12f)
                quadTo(4.4f, 10.7f, 4.6f, 9.5f)
                lineTo(3.4f, 8.5f)
                lineTo(5.4f, 5.1f)
                lineTo(6.9f, 5.7f)
                quadTo(8f, 4.9f, 9.3f, 4.5f)
                lineTo(9.6f, 3f)
                lineTo(14.4f, 3f)
                lineTo(14.7f, 4.5f)
                quadTo(16f, 4.9f, 17.1f, 5.7f)
                lineTo(18.6f, 5.1f)
                lineTo(20.6f, 8.5f)
                lineTo(19.4f, 9.5f)
                quadTo(19.6f, 10.7f, 19.6f, 12f)
                quadTo(19.6f, 13.3f, 19.4f, 14.5f)
                close()
            }
        }
    }

    // --- Status, Notifications & Metadata ---

    val Bell: ImageVector by lazy {
        lineIcon("Bell") {
            stroke {
                moveTo(18f, 9.5f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = false, isPositiveArc = false, 6f, 9.5f)
                curveTo(6f, 14.8f, 3.8f, 16.5f, 3.8f, 16.5f)
                lineTo(20.2f, 16.5f)
                curveTo(20.2f, 16.5f, 18f, 14.8f, 18f, 9.5f)
                close()
            }
            stroke {
                moveTo(9.8f, 19.5f)
                quadTo(12f, 21.5f, 14.2f, 19.5f)
            }
        }
    }

    val BellRing: ImageVector by lazy {
        lineIcon("BellRing") {
            stroke {
                moveTo(17.5f, 9.5f)
                arcTo(5.5f, 5.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 6.5f, 9.5f)
                curveTo(6.5f, 14.6f, 4.4f, 16.4f, 4.4f, 16.4f)
                lineTo(19.6f, 16.4f)
                curveTo(19.6f, 16.4f, 17.5f, 14.6f, 17.5f, 9.5f)
                close()
            }
            stroke { moveTo(9.9f, 19.5f); quadTo(12f, 21.4f, 14.1f, 19.5f) }
            stroke(1.8f) { moveTo(4.2f, 4.5f); quadTo(2.4f, 6.6f, 2.4f, 9.2f) }
            stroke(1.8f) { moveTo(19.8f, 4.5f); quadTo(21.6f, 6.6f, 21.6f, 9.2f) }
        }
    }

    val CheckCircle: ImageVector by lazy {
        lineIcon("CheckCircle") {
            filled(alpha = 0.16f) { circle(12f, 12f, 9f) }
            stroke { circle(12f, 12f, 9f) }
            stroke { moveTo(8.5f, 12.2f); lineTo(10.9f, 14.6f); lineTo(15.6f, 9.6f) }
        }
    }

    val AlertCircle: ImageVector by lazy {
        lineIcon("AlertCircle") {
            stroke { circle(12f, 12f, 9f) }
            stroke { moveTo(12f, 8f); lineTo(12f, 12.6f) }
            filled { circle(12f, 16f, 1.15f) }
        }
    }

    val PriorityHigh: ImageVector by lazy {
        lineIcon("PriorityHigh") {
            stroke(2.4f) { moveTo(12f, 5f); lineTo(12f, 14f) }
            filled { circle(12f, 18.2f, 1.4f) }
        }
    }

    val Verified: ImageVector by lazy {
        lineIcon("Verified") {
            filled(alpha = 0.22f) { circle(12f, 12f, 9.2f) }
            stroke { circle(12f, 12f, 9.2f) }
            stroke(2.1f) { moveTo(8.4f, 12.1f); lineTo(10.9f, 14.6f); lineTo(15.8f, 9.4f) }
        }
    }

    val Update: ImageVector by lazy {
        lineIcon("Update") {
            stroke {
                moveTo(20.2f, 12f)
                arcTo(8.2f, 8.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 17.8f, 6.2f)
                lineTo(20.2f, 8.5f)
            }
            stroke { moveTo(20.2f, 4.2f); lineTo(20.2f, 8.5f); lineTo(16f, 8.5f) }
            stroke { moveTo(12f, 8.2f); lineTo(12f, 12.2f); lineTo(14.6f, 13.8f) }
        }
    }

    val Clock: ImageVector by lazy {
        lineIcon("Clock") {
            stroke { circle(12f, 12f, 9f) }
            stroke { moveTo(12f, 7f); lineTo(12f, 12f); lineTo(15.5f, 14f) }
        }
    }

    val Tag: ImageVector by lazy {
        lineIcon("Tag") {
            stroke { moveTo(4f, 9f); lineTo(20f, 9f) }
            stroke { moveTo(4f, 15f); lineTo(20f, 15f) }
            stroke { moveTo(10f, 3.5f); lineTo(8f, 20.5f) }
            stroke { moveTo(16f, 3.5f); lineTo(14f, 20.5f) }
        }
    }

    val Code: ImageVector by lazy {
        lineIcon("Code") {
            stroke { moveTo(8.2f, 7.5f); lineTo(3.5f, 12f); lineTo(8.2f, 16.5f) }
            stroke { moveTo(15.8f, 7.5f); lineTo(20.5f, 12f); lineTo(15.8f, 16.5f) }
            stroke { moveTo(13.8f, 5f); lineTo(10.2f, 19f) }
        }
    }

    val GitBranch: ImageVector by lazy {
        lineIcon("GitBranch", autoMirror = true) {
            stroke { circle(6f, 6f, 2.5f) }
            stroke { circle(6f, 18f, 2.5f) }
            stroke { circle(18f, 8f, 2.5f) }
            stroke { moveTo(6f, 8.5f); lineTo(6f, 15.5f) }
            stroke { moveTo(15.5f, 8f); quadTo(6f, 8f, 6f, 14f) }
        }
    }

    val Flask: ImageVector by lazy {
        lineIcon("Flask") {
            stroke { moveTo(9.5f, 3.5f); lineTo(14.5f, 3.5f) }
            stroke {
                moveTo(10f, 3.5f); lineTo(10f, 9.2f)
                lineTo(5f, 17.6f)
                quadTo(3.9f, 19.6f, 6.2f, 20.2f)
                lineTo(17.8f, 20.2f)
                quadTo(20.1f, 19.6f, 19f, 17.6f)
                lineTo(14f, 9.2f); lineTo(14f, 3.5f)
            }
            stroke { moveTo(7.4f, 14.8f); lineTo(16.6f, 14.8f) }
        }
    }

    val Sparkles: ImageVector by lazy {
        lineIcon("Sparkles") {
            stroke {
                moveTo(12f, 3.2f)
                quadTo(12.8f, 9.2f, 18.8f, 10f)
                quadTo(12.8f, 10.8f, 12f, 16.8f)
                quadTo(11.2f, 10.8f, 5.2f, 10f)
                quadTo(11.2f, 9.2f, 12f, 3.2f)
                close()
            }
            stroke(1.7f) {
                moveTo(18.5f, 15.5f); lineTo(18.5f, 20.5f)
                moveTo(16f, 18f); lineTo(21f, 18f)
            }
        }
    }

    val TrendingUp: ImageVector by lazy {
        lineIcon("TrendingUp", autoMirror = true) {
            stroke { moveTo(21f, 7f); lineTo(13.2f, 14.8f); lineTo(8.8f, 10.4f); lineTo(3f, 16.2f) }
            stroke { moveTo(15.5f, 7f); lineTo(21f, 7f); lineTo(21f, 12.5f) }
        }
    }

    val MessageCircle: ImageVector by lazy {
        lineIcon("MessageCircle") {
            stroke {
                moveTo(20.5f, 11.8f)
                arcTo(8.2f, 8.2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 8.4f, 4.6f)
                arcTo(8.2f, 8.2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 4.5f, 15.6f)
                lineTo(3.5f, 20.2f)
                lineTo(8.3f, 19.1f)
                arcTo(8.2f, 8.2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 20.5f, 11.8f)
                close()
            }
            stroke(1.8f) { moveTo(8.5f, 10.2f); lineTo(15.5f, 10.2f) }
            stroke(1.8f) { moveTo(8.5f, 13.8f); lineTo(13f, 13.8f) }
        }
    }

    val Heart: ImageVector by lazy {
        lineIcon("Heart") {
            stroke {
                moveTo(12f, 20f)
                curveTo(12f, 20f, 3.8f, 14.8f, 3.8f, 8.8f)
                arcTo(4.5f, 4.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 6.2f)
                arcTo(4.5f, 4.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 20.2f, 8.8f)
                curveTo(20.2f, 14.8f, 12f, 20f, 12f, 20f)
                close()
            }
        }
    }

    val Star: ImageVector by lazy {
        lineIcon("Star") {
            stroke {
                moveTo(12f, 3.4f)
                lineTo(14.7f, 8.9f)
                lineTo(20.8f, 9.8f)
                lineTo(16.4f, 14.1f)
                lineTo(17.4f, 20.1f)
                lineTo(12f, 17.2f)
                lineTo(6.6f, 20.1f)
                lineTo(7.6f, 14.1f)
                lineTo(3.2f, 9.8f)
                lineTo(9.3f, 8.9f)
                close()
            }
        }
    }

    val StarFilled: ImageVector by lazy {
        lineIcon("StarFilled") {
            filled(alpha = 0.25f) {
                moveTo(12f, 3.4f)
                lineTo(14.7f, 8.9f)
                lineTo(20.8f, 9.8f)
                lineTo(16.4f, 14.1f)
                lineTo(17.4f, 20.1f)
                lineTo(12f, 17.2f)
                lineTo(6.6f, 20.1f)
                lineTo(7.6f, 14.1f)
                lineTo(3.2f, 9.8f)
                lineTo(9.3f, 8.9f)
                close()
            }
            stroke {
                moveTo(12f, 3.4f)
                lineTo(14.7f, 8.9f)
                lineTo(20.8f, 9.8f)
                lineTo(16.4f, 14.1f)
                lineTo(17.4f, 20.1f)
                lineTo(12f, 17.2f)
                lineTo(6.6f, 20.1f)
                lineTo(7.6f, 14.1f)
                lineTo(3.2f, 9.8f)
                lineTo(9.3f, 8.9f)
                close()
            }
        }
    }

    // --- Media & Studio ---

    val Play: ImageVector by lazy {
        lineIcon("Play") {
            filled(alpha = 0.22f) {
                moveTo(7f, 5.2f)
                lineTo(18.5f, 12f)
                lineTo(7f, 18.8f)
                close()
            }
            stroke {
                moveTo(7f, 5.2f)
                lineTo(18.5f, 12f)
                lineTo(7f, 18.8f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        lineIcon("Pause") {
            stroke { roundedRect(6f, 5f, 4f, 14f, 1.4f) }
            stroke { roundedRect(14f, 5f, 4f, 14f, 1.4f) }
        }
    }

    val SkipPrev: ImageVector by lazy {
        lineIcon("SkipPrev") {
            stroke { moveTo(6f, 6f); lineTo(6f, 18f) }
            stroke { moveTo(18.5f, 6f); lineTo(10f, 12f); lineTo(18.5f, 18f); close() }
        }
    }

    val SkipNext: ImageVector by lazy {
        lineIcon("SkipNext") {
            stroke { moveTo(18f, 6f); lineTo(18f, 18f) }
            stroke { moveTo(5.5f, 6f); lineTo(14f, 12f); lineTo(5.5f, 18f); close() }
        }
    }

    val AudioWave: ImageVector by lazy {
        lineIcon("AudioWave") {
            stroke { moveTo(4f, 10f); lineTo(4f, 14f) }
            stroke { moveTo(8f, 7f); lineTo(8f, 17f) }
            stroke { moveTo(12f, 4f); lineTo(12f, 20f) }
            stroke { moveTo(16f, 8f); lineTo(16f, 16f) }
            stroke { moveTo(20f, 10.5f); lineTo(20f, 13.5f) }
        }
    }

    val Video: ImageVector by lazy {
        lineIcon("Video") {
            stroke { roundedRect(3f, 6f, 13f, 12f, 3f) }
            stroke { moveTo(16f, 10f); lineTo(20.8f, 7.2f); lineTo(20.8f, 16.8f); lineTo(16f, 14f) }
        }
    }

    val Lock: ImageVector by lazy {
        lineIcon("Lock") {
            stroke { roundedRect(4.5f, 10.5f, 15f, 10f, 2.5f) }
            stroke {
                moveTo(8f, 10.5f)
                verticalLineTo(7.5f)
                curveTo(8f, 5.2f, 9.8f, 3.5f, 12f, 3.5f)
                curveTo(14.2f, 3.5f, 16f, 5.2f, 16f, 7.5f)
                verticalLineTo(10.5f)
            }
        }
    }

    val Unlock: ImageVector by lazy {
        lineIcon("Unlock") {
            stroke { roundedRect(4.5f, 10.5f, 15f, 10f, 2.5f) }
            stroke {
                moveTo(8f, 10.5f)
                verticalLineTo(7.5f)
                curveTo(8f, 5.2f, 9.8f, 3.5f, 12f, 3.5f)
                curveTo(14f, 3.5f, 15.6f, 4.9f, 15.9f, 6.8f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        lineIcon("Edit") {
            stroke {
                moveTo(12f, 20f)
                horizontalLineTo(20.5f)
            }
            stroke {
                moveTo(16.4f, 3.9f)
                curveTo(17.2f, 3.1f, 18.5f, 3.1f, 19.3f, 3.9f)
                lineTo(20.1f, 4.7f)
                curveTo(20.9f, 5.5f, 20.9f, 6.8f, 20.1f, 7.6f)
                lineTo(8.8f, 18.9f)
                lineTo(4f, 20f)
                lineTo(5.1f, 15.2f)
                close()
            }
        }
    }

    val Gemini: ImageVector by lazy {
        lineIcon("Gemini") {
            filled(1f) {
                moveTo(12f, 2f)
                curveTo(12.6f, 7.4f, 16.6f, 11.4f, 22f, 12f)
                curveTo(16.6f, 12.6f, 12.6f, 16.6f, 12f, 22f)
                curveTo(11.4f, 16.6f, 7.4f, 12.6f, 2f, 12f)
                curveTo(7.4f, 11.4f, 11.4f, 7.4f, 12f, 2f)
                close()
            }
        }
    }

    val Info: ImageVector by lazy {
        lineIcon("Info") {
            stroke { circle(12f, 12f, 9f) }
            stroke { moveTo(12f, 11.2f); lineTo(12f, 16.2f) }
            filled { circle(12f, 8f, 1.15f) }
        }
    }

    /** Full catalog list exposed for verification tests. */
    val allIcons: List<ImageVector> by lazy {
        listOf(
            Menu, ArrowBack, ArrowForward, ArrowUp, ChevronDown, ChevronUp, Close, ExternalLink,
            Home, Live, Ranking, Bookmark, BookmarkFilled, BookmarkRemove,
            Search, Refresh, Plus, Share, Copy, Check, CheckDouble, Trash, Download, Settings,
            Bell, BellRing, CheckCircle, AlertCircle, PriorityHigh, Verified, Update, Clock,
            Tag, Code, GitBranch, Flask, Sparkles, TrendingUp, MessageCircle, Heart, Star, StarFilled,
            Play, Pause, SkipPrev, SkipNext, AudioWave, Video,
            Lock, Unlock, Edit, Gemini, Info,
        )
    }
}
