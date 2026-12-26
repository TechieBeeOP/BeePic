package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Unified minimalist rounded-stroke vector icon set for BeePic.
 * All icons share a 24x24 grid, uniform 2.05dp stroke width (2.25dp for active states),
 * rounded line caps, and rounded line joins for crisp consistency on frosted glass.
 */
object BeePicIcons {
    private const val STROKE = 2.05f
    private const val STROKE_ACTIVE = 2.25f

    private fun strokeIcon(
        name: String,
        strokeWidth: Float = STROKE,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply { block() }.build()

    private fun ImageVector.Builder.strokePath(
        strokeWidth: Float = STROKE,
        fillAlpha: Float = 0f,
        pathData: PathBuilder.() -> Unit
    ) {
        path(
            fill = if (fillAlpha > 0f) SolidColor(Color.Black.copy(alpha = fillAlpha)) else null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero,
            pathBuilder = pathData
        )
    }

    private fun ImageVector.Builder.dotPath(cx: Float, cy: Float, r: Float = 1.25f) {
        path(
            fill = SolidColor(Color.Black),
            stroke = null,
            pathBuilder = {
                moveTo(cx + r, cy)
                arcTo(r, r, 0f, false, true, cx - r, cy)
                arcTo(r, r, 0f, false, true, cx + r, cy)
                close()
            }
        )
    }

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx + r, cy)
        arcTo(r, r, 0f, false, true, cx - r, cy)
        arcTo(r, r, 0f, false, true, cx + r, cy)
        close()
    }

    private fun PathBuilder.roundedRect(l: Float, t: Float, r: Float, b: Float, cr: Float) {
        moveTo(l + cr, t)
        lineTo(r - cr, t)
        quadTo(r, t, r, t + cr)
        lineTo(r, b - cr)
        quadTo(r, b, r - cr, b)
        lineTo(l + cr, b)
        quadTo(l, b, l, b - cr)
        lineTo(l, t + cr)
        quadTo(l, t, l + cr, t)
        close()
    }

    val Search: ImageVector by lazy {
        strokeIcon("BeePic.Search") {
            strokePath { circle(11f, 11f, 6.8f) }
            strokePath {
                moveTo(16.1f, 16.1f)
                lineTo(20.2f, 20.2f)
            }
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("BeePic.Close") {
            strokePath {
                moveTo(6.5f, 6.5f)
                lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f)
                lineTo(6.5f, 17.5f)
            }
        }
    }

    val Sort: ImageVector by lazy {
        strokeIcon("BeePic.Sort") {
            strokePath {
                moveTo(4f, 6.5f)
                lineTo(20f, 6.5f)
                moveTo(7f, 12f)
                lineTo(17f, 12f)
                moveTo(10f, 17.5f)
                lineTo(14f, 17.5f)
            }
        }
    }

    val MoreVert: ImageVector by lazy {
        strokeIcon("BeePic.MoreVert") {
            dotPath(12f, 5.5f, 1.35f)
            dotPath(12f, 12f, 1.35f)
            dotPath(12f, 18.5f, 1.35f)
        }
    }

    val Add: ImageVector by lazy {
        strokeIcon("BeePic.Add") {
            strokePath {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val ArrowBack: ImageVector by lazy {
        strokeIcon("BeePic.ArrowBack") {
            strokePath {
                moveTo(19f, 12f)
                lineTo(5f, 12f)
                moveTo(11.5f, 5.5f)
                lineTo(5f, 12f)
                lineTo(11.5f, 18.5f)
            }
        }
    }

    val Menu: ImageVector by lazy {
        strokeIcon("BeePic.Menu") {
            strokePath {
                moveTo(4.5f, 6.5f)
                lineTo(19.5f, 6.5f)
                moveTo(4.5f, 12f)
                lineTo(19.5f, 12f)
                moveTo(4.5f, 17.5f)
                lineTo(19.5f, 17.5f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("BeePic.ChevronRight") {
            strokePath {
                moveTo(9.5f, 6f)
                lineTo(15.5f, 12f)
                lineTo(9.5f, 18f)
            }
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("BeePic.Check") {
            strokePath(strokeWidth = 2.25f) {
                moveTo(5f, 12.5f)
                lineTo(9.6f, 17.2f)
                lineTo(19f, 7.2f)
            }
        }
    }

    val CheckCircle: ImageVector by lazy {
        strokeIcon("BeePic.CheckCircle") {
            strokePath { circle(12f, 12f, 8.8f) }
            strokePath {
                moveTo(8.5f, 12.3f)
                lineTo(10.9f, 14.8f)
                lineTo(15.8f, 9.6f)
            }
        }
    }

    val Folder: ImageVector by lazy {
        strokeIcon("BeePic.Folder") {
            strokePath {
                moveTo(3.5f, 7.5f)
                quadTo(3.5f, 5.2f, 5.8f, 5.2f)
                lineTo(9.4f, 5.2f)
                quadTo(10.2f, 5.2f, 10.8f, 6.0f)
                lineTo(12.2f, 7.8f)
                lineTo(18.2f, 7.8f)
                quadTo(20.5f, 7.8f, 20.5f, 10.1f)
                lineTo(20.5f, 16.5f)
                quadTo(20.5f, 18.8f, 18.2f, 18.8f)
                lineTo(5.8f, 18.8f)
                quadTo(3.5f, 18.8f, 3.5f, 16.5f)
                close()
            }
        }
    }

    val FolderActive: ImageVector by lazy {
        strokeIcon("BeePic.FolderActive", STROKE_ACTIVE) {
            strokePath(strokeWidth = STROKE_ACTIVE, fillAlpha = 0.22f) {
                moveTo(3.5f, 7.5f)
                quadTo(3.5f, 5.2f, 5.8f, 5.2f)
                lineTo(9.4f, 5.2f)
                quadTo(10.2f, 5.2f, 10.8f, 6.0f)
                lineTo(12.2f, 7.8f)
                lineTo(18.2f, 7.8f)
                quadTo(20.5f, 7.8f, 20.5f, 10.1f)
                lineTo(20.5f, 16.5f)
                quadTo(20.5f, 18.8f, 18.2f, 18.8f)
                lineTo(5.8f, 18.8f)
                quadTo(3.5f, 18.8f, 3.5f, 16.5f)
                close()
            }
        }
    }

    val FolderNew: ImageVector by lazy {
        strokeIcon("BeePic.FolderNew") {
            strokePath {
                moveTo(3.5f, 7.5f)
                quadTo(3.5f, 5.2f, 5.8f, 5.2f)
                lineTo(9.4f, 5.2f)
                quadTo(10.2f, 5.2f, 10.8f, 6.0f)
                lineTo(12.2f, 7.8f)
                lineTo(18.2f, 7.8f)
                quadTo(20.5f, 7.8f, 20.5f, 10.1f)
                lineTo(20.5f, 16.5f)
                quadTo(20.5f, 18.8f, 18.2f, 18.8f)
                lineTo(5.8f, 18.8f)
                quadTo(3.5f, 18.8f, 3.5f, 16.5f)
                close()
            }
            strokePath {
                moveTo(12f, 10.8f)
                lineTo(12f, 15.8f)
                moveTo(9.5f, 13.3f)
                lineTo(14.5f, 13.3f)
            }
        }
    }

    val FolderOpen: ImageVector by lazy {
        strokeIcon("BeePic.FolderOpen") {
            strokePath {
                moveTo(3.5f, 17.5f)
                lineTo(3.5f, 7.2f)
                quadTo(3.5f, 5.2f, 5.5f, 5.2f)
                lineTo(9.2f, 5.2f)
                lineTo(11.3f, 7.8f)
                lineTo(17.5f, 7.8f)
                quadTo(19.2f, 7.8f, 19.2f, 9.5f)
                lineTo(19.2f, 11f)
            }
            strokePath {
                moveTo(3.5f, 17.8f)
                quadTo(3.8f, 18.8f, 5.2f, 18.8f)
                lineTo(17.6f, 18.8f)
                quadTo(18.8f, 18.8f, 19.3f, 17.6f)
                lineTo(20.8f, 12.6f)
                quadTo(21.1f, 11.2f, 19.6f, 11.2f)
                lineTo(6.8f, 11.2f)
                quadTo(5.6f, 11.2f, 5.1f, 12.4f)
                close()
            }
        }
    }

    val FolderOff: ImageVector by lazy {
        strokeIcon("BeePic.FolderOff") {
            strokePath {
                moveTo(8.5f, 5.2f)
                lineTo(9.6f, 5.2f)
                lineTo(11.8f, 7.8f)
                lineTo(18.2f, 7.8f)
                quadTo(20.5f, 7.8f, 20.5f, 10.1f)
                lineTo(20.5f, 16.5f)
            }
            strokePath {
                moveTo(3.5f, 7.8f)
                lineTo(3.5f, 16.5f)
                quadTo(3.5f, 18.8f, 5.8f, 18.8f)
                lineTo(17.6f, 18.8f)
            }
            strokePath {
                moveTo(3.5f, 3.5f)
                lineTo(20.5f, 20.5f)
            }
        }
    }

    val Storage: ImageVector by lazy {
        strokeIcon("BeePic.Storage") {
            strokePath { circle(12f, 12f, 8.6f) }
            strokePath {
                moveTo(12f, 3.6f)
                lineTo(12f, 12f)
                lineTo(18.9f, 16.4f)
            }
        }
    }

    val StorageActive: ImageVector by lazy {
        strokeIcon("BeePic.StorageActive", STROKE_ACTIVE) {
            strokePath(strokeWidth = STROKE_ACTIVE, fillAlpha = 0.22f) { circle(12f, 12f, 8.6f) }
            strokePath(strokeWidth = STROKE_ACTIVE) {
                moveTo(12f, 3.6f)
                lineTo(12f, 12f)
                lineTo(18.9f, 16.4f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        strokeIcon("BeePic.Settings") {
            strokePath { circle(12f, 12f, 3.1f) }
            strokePath {
                moveTo(19.4f, 15f)
                lineTo(20.5f, 13.8f)
                lineTo(20.5f, 10.2f)
                lineTo(19.4f, 9f)
                lineTo(18.1f, 8.4f)
                lineTo(17.6f, 7.1f)
                lineTo(17.9f, 5.7f)
                lineTo(15.6f, 3.4f)
                lineTo(14.2f, 3.9f)
                lineTo(12.9f, 3.5f)
                lineTo(12.2f, 2.5f)
                lineTo(9.8f, 2.8f)
                lineTo(9.3f, 4.1f)
                lineTo(8.0f, 4.6f)
                lineTo(6.6f, 4.1f)
                lineTo(4.3f, 6.4f)
                lineTo(4.8f, 7.8f)
                lineTo(4.3f, 9.1f)
                lineTo(3.2f, 9.8f)
                lineTo(3.5f, 13.5f)
                lineTo(4.6f, 14.5f)
                lineTo(5.1f, 15.8f)
                lineTo(4.6f, 17.2f)
                lineTo(6.9f, 19.5f)
                lineTo(8.3f, 19.0f)
                lineTo(9.6f, 19.5f)
                lineTo(10.3f, 20.6f)
                lineTo(13.8f, 20.6f)
                lineTo(14.5f, 19.5f)
                lineTo(15.8f, 19.0f)
                lineTo(17.2f, 19.5f)
                lineTo(19.5f, 17.2f)
                lineTo(19.0f, 15.8f)
                close()
            }
        }
    }

    val SettingsActive: ImageVector by lazy {
        strokeIcon("BeePic.SettingsActive", STROKE_ACTIVE) {
            strokePath(strokeWidth = STROKE_ACTIVE, fillAlpha = 0.22f) {
                moveTo(19.4f, 15f)
                lineTo(20.5f, 13.8f)
                lineTo(20.5f, 10.2f)
                lineTo(19.4f, 9f)
                lineTo(18.1f, 8.4f)
                lineTo(17.6f, 7.1f)
                lineTo(17.9f, 5.7f)
                lineTo(15.6f, 3.4f)
                lineTo(14.2f, 3.9f)
                lineTo(12.9f, 3.5f)
                lineTo(12.2f, 2.5f)
                lineTo(9.8f, 2.8f)
                lineTo(9.3f, 4.1f)
                lineTo(8.0f, 4.6f)
                lineTo(6.6f, 4.1f)
                lineTo(4.3f, 6.4f)
                lineTo(4.8f, 7.8f)
                lineTo(4.3f, 9.1f)
                lineTo(3.2f, 9.8f)
                lineTo(3.5f, 13.5f)
                lineTo(4.6f, 14.5f)
                lineTo(5.1f, 15.8f)
                lineTo(4.6f, 17.2f)
                lineTo(6.9f, 19.5f)
                lineTo(8.3f, 19.0f)
                lineTo(9.6f, 19.5f)
                lineTo(10.3f, 20.6f)
                lineTo(13.8f, 20.6f)
                lineTo(14.5f, 19.5f)
                lineTo(15.8f, 19.0f)
                lineTo(17.2f, 19.5f)
                lineTo(19.5f, 17.2f)
                lineTo(19.0f, 15.8f)
                close()
            }
            strokePath(strokeWidth = STROKE_ACTIVE) { circle(12f, 12f, 3.0f) }
        }
    }

    val Photo: ImageVector by lazy {
        strokeIcon("BeePic.Photo") {
            strokePath { roundedRect(3.8f, 4.5f, 20.2f, 19.5f, 3.0f) }
            strokePath { circle(9.0f, 9.4f, 1.7f) }
            strokePath {
                moveTo(4.4f, 17.2f)
                lineTo(9.2f, 13.0f)
                lineTo(13.1f, 16.4f)
                lineTo(16.0f, 13.8f)
                lineTo(19.8f, 17.2f)
            }
        }
    }

    val PhotoLibrary: ImageVector by lazy {
        strokeIcon("BeePic.PhotoLibrary") {
            strokePath { roundedRect(6.5f, 3.8f, 20.2f, 17.2f, 2.8f) }
            strokePath { circle(11.0f, 8.2f, 1.4f) }
            strokePath {
                moveTo(7.1f, 15.2f)
                lineTo(11.2f, 11.4f)
                lineTo(14.4f, 14.3f)
                lineTo(16.9f, 12.2f)
                lineTo(19.8f, 15.0f)
            }
            strokePath {
                moveTo(3.8f, 7.6f)
                lineTo(3.8f, 18.2f)
                quadTo(3.8f, 20.4f, 6.0f, 20.4f)
                lineTo(16.8f, 20.4f)
            }
        }
    }

    val Video: ImageVector by lazy {
        strokeIcon("BeePic.Video") {
            strokePath { roundedRect(3.2f, 6.2f, 15.2f, 17.8f, 2.6f) }
            strokePath {
                moveTo(15.2f, 10.6f)
                lineTo(20.6f, 7.6f)
                lineTo(20.6f, 16.4f)
                lineTo(15.2f, 13.4f)
                close()
            }
        }
    }

    val VideocamOff: ImageVector by lazy {
        strokeIcon("BeePic.VideocamOff") {
            strokePath {
                moveTo(8.5f, 6.2f)
                lineTo(12.6f, 6.2f)
                quadTo(15.2f, 6.2f, 15.2f, 8.8f)
                lineTo(15.2f, 12f)
            }
            strokePath {
                moveTo(3.2f, 8.5f)
                lineTo(3.2f, 15.2f)
                quadTo(3.2f, 17.8f, 5.8f, 17.8f)
                lineTo(13.8f, 17.8f)
            }
            strokePath {
                moveTo(15.2f, 10.6f)
                lineTo(20.6f, 7.6f)
                lineTo(20.6f, 16.4f)
            }
            strokePath {
                moveTo(3.2f, 3.8f)
                lineTo(20.2f, 20.8f)
            }
        }
    }

    val Gif: ImageVector by lazy {
        strokeIcon("BeePic.Gif") {
            strokePath { roundedRect(3.2f, 5.8f, 20.8f, 18.2f, 3.0f) }
            strokePath {
                moveTo(9.4f, 9.8f)
                lineTo(7.4f, 9.8f)
                quadTo(6.2f, 9.8f, 6.2f, 11.0f)
                lineTo(6.2f, 13.0f)
                quadTo(6.2f, 14.2f, 7.4f, 14.2f)
                lineTo(9.4f, 14.2f)
                lineTo(9.4f, 12.2f)
                lineTo(8.1f, 12.2f)
                moveTo(12.2f, 9.8f)
                lineTo(12.2f, 14.2f)
                moveTo(15.0f, 14.2f)
                lineTo(15.0f, 9.8f)
                lineTo(18.0f, 9.8f)
                moveTo(15.0f, 12.0f)
                lineTo(17.2f, 12.0f)
            }
        }
    }

    val Visibility: ImageVector by lazy {
        strokeIcon("BeePic.Visibility") {
            strokePath {
                moveTo(2.8f, 12f)
                quadTo(7.2f, 5.8f, 12f, 5.8f)
                quadTo(16.8f, 5.8f, 21.2f, 12f)
                quadTo(16.8f, 18.2f, 12f, 18.2f)
                quadTo(7.2f, 18.2f, 2.8f, 12f)
                close()
            }
            strokePath { circle(12f, 12f, 2.8f) }
        }
    }

    val VisibilityOff: ImageVector by lazy {
        strokeIcon("BeePic.VisibilityOff") {
            strokePath {
                moveTo(4.2f, 13.8f)
                quadTo(3.4f, 12.9f, 2.8f, 12f)
                quadTo(5.8f, 7.6f, 9.6f, 6.2f)
            }
            strokePath {
                moveTo(13.6f, 6.0f)
                quadTo(17.6f, 6.8f, 21.2f, 12f)
                quadTo(19.6f, 14.3f, 17.6f, 16.0f)
            }
            strokePath {
                moveTo(6.4f, 15.8f)
                quadTo(9.0f, 18.0f, 12f, 18.0f)
                quadTo(13.4f, 18.0f, 14.7f, 17.5f)
            }
            strokePath {
                moveTo(3.5f, 3.5f)
                lineTo(20.5f, 20.5f)
            }
        }
    }

    val Delete: ImageVector by lazy {
        strokeIcon("BeePic.Delete") {
            strokePath {
                moveTo(4.5f, 7f)
                lineTo(19.5f, 7f)
                moveTo(9.2f, 7f)
                lineTo(9.2f, 5.1f)
                quadTo(9.2f, 3.8f, 10.5f, 3.8f)
                lineTo(13.5f, 3.8f)
                quadTo(14.8f, 3.8f, 14.8f, 5.1f)
                lineTo(14.8f, 7f)
            }
            strokePath {
                moveTo(6.5f, 7f)
                lineTo(7.4f, 18.6f)
                quadTo(7.5f, 20.2f, 9.2f, 20.2f)
                lineTo(14.8f, 20.2f)
                quadTo(16.5f, 20.2f, 16.6f, 18.6f)
                lineTo(17.5f, 7f)
            }
            strokePath {
                moveTo(10.2f, 11.2f)
                lineTo(10.4f, 16.4f)
                moveTo(13.8f, 11.2f)
                lineTo(13.6f, 16.4f)
            }
        }
    }

    val Share: ImageVector by lazy {
        strokeIcon("BeePic.Share") {
            strokePath { circle(17.5f, 6f, 2.5f) }
            strokePath { circle(6.5f, 12f, 2.5f) }
            strokePath { circle(17.5f, 18f, 2.5f) }
            strokePath {
                moveTo(8.8f, 10.8f)
                lineTo(15.2f, 7.2f)
                moveTo(8.8f, 13.2f)
                lineTo(15.2f, 16.8f)
            }
        }
    }

    val RotateRight: ImageVector by lazy {
        strokeIcon("BeePic.RotateRight") {
            strokePath {
                moveTo(18.6f, 10.5f)
                arcTo(7.6f, 7.6f, 0f, true, false, 18.8f, 15.2f)
            }
            strokePath {
                moveTo(19.2f, 5.2f)
                lineTo(19.0f, 10.5f)
                lineTo(13.8f, 10.0f)
            }
        }
    }

    val MoveTo: ImageVector by lazy {
        strokeIcon("BeePic.MoveTo") {
            strokePath {
                moveTo(3.5f, 7.5f)
                quadTo(3.5f, 5.2f, 5.8f, 5.2f)
                lineTo(9.4f, 5.2f)
                lineTo(12.0f, 7.8f)
                lineTo(18.2f, 7.8f)
                quadTo(20.5f, 7.8f, 20.5f, 10.1f)
                lineTo(20.5f, 16.5f)
                quadTo(20.5f, 18.8f, 18.2f, 18.8f)
                lineTo(5.8f, 18.8f)
                quadTo(3.5f, 18.8f, 3.5f, 16.5f)
                close()
            }
            strokePath {
                moveTo(9.0f, 13.3f)
                lineTo(15.2f, 13.3f)
                moveTo(12.8f, 10.8f)
                lineTo(15.3f, 13.3f)
                lineTo(12.8f, 15.8f)
            }
        }
    }

    val Copy: ImageVector by lazy {
        strokeIcon("BeePic.Copy") {
            strokePath { roundedRect(8.4f, 8.4f, 19.6f, 19.6f, 2.4f) }
            strokePath {
                moveTo(5.6f, 15.6f)
                lineTo(4.4f, 15.6f)
                quadTo(3.6f, 15.6f, 3.6f, 14.0f)
                lineTo(3.6f, 6.2f)
                quadTo(3.6f, 4.4f, 5.4f, 4.4f)
                lineTo(13.8f, 4.4f)
                quadTo(15.6f, 4.4f, 15.6f, 5.6f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        strokeIcon("BeePic.Edit") {
            strokePath {
                moveTo(4.6f, 19.4f)
                lineTo(5.6f, 15.2f)
                lineTo(15.8f, 5.0f)
                quadTo(17.1f, 3.7f, 18.5f, 5.1f)
                lineTo(18.9f, 5.5f)
                quadTo(20.3f, 6.9f, 19.0f, 8.2f)
                lineTo(8.8f, 18.4f)
                close()
            }
            strokePath {
                moveTo(13.8f, 7.0f)
                lineTo(17.0f, 10.2f)
            }
        }
    }

    val Rename: ImageVector by lazy {
        strokeIcon("BeePic.Rename") {
            strokePath {
                moveTo(4.5f, 18.8f)
                lineTo(19.5f, 18.8f)
            }
            strokePath {
                moveTo(6.2f, 15.0f)
                lineTo(14.5f, 6.7f)
                quadTo(15.8f, 5.4f, 17.1f, 6.7f)
                lineTo(17.3f, 6.9f)
                quadTo(18.6f, 8.2f, 17.3f, 9.5f)
                lineTo(9.0f, 17.8f)
                lineTo(5.6f, 18.4f)
                close()
            }
        }
    }

    val SelectAll: ImageVector by lazy {
        strokeIcon("BeePic.SelectAll") {
            strokePath { roundedRect(4.0f, 4.0f, 20.0f, 20.0f, 3.0f) }
            strokePath {
                moveTo(8.4f, 12.2f)
                lineTo(10.9f, 14.8f)
                lineTo(15.8f, 9.4f)
            }
        }
    }

    val Info: ImageVector by lazy {
        strokeIcon("BeePic.Info") {
            strokePath { circle(12f, 12f, 8.8f) }
            strokePath {
                moveTo(12f, 11.2f)
                lineTo(12f, 16.0f)
            }
            dotPath(12f, 8.1f, 1.15f)
        }
    }

    val Wallpaper: ImageVector by lazy {
        strokeIcon("BeePic.Wallpaper") {
            strokePath { roundedRect(3.8f, 4.2f, 20.2f, 19.8f, 2.8f) }
            strokePath {
                moveTo(4.4f, 16.8f)
                lineTo(9.0f, 12.2f)
                lineTo(12.6f, 15.6f)
                lineTo(15.8f, 12.6f)
                lineTo(19.6f, 16.4f)
            }
            strokePath { circle(15.6f, 8.6f, 1.45f) }
        }
    }

    val Slideshow: ImageVector by lazy {
        strokeIcon("BeePic.Slideshow") {
            strokePath { roundedRect(3.2f, 5.2f, 20.8f, 18.8f, 2.8f) }
            strokePath {
                moveTo(10.0f, 9.4f)
                lineTo(15.4f, 12.0f)
                lineTo(10.0f, 14.6f)
                close()
            }
        }
    }

    val LocationOn: ImageVector by lazy {
        strokeIcon("BeePic.LocationOn") {
            strokePath {
                moveTo(12f, 20.6f)
                quadTo(5.6f, 14.8f, 5.6f, 10.2f)
                arcTo(6.4f, 6.4f, 0f, true, true, 18.4f, 10.2f)
                quadTo(18.4f, 14.8f, 12f, 20.6f)
                close()
            }
            strokePath { circle(12f, 10.0f, 2.4f) }
        }
    }

    val Refresh: ImageVector by lazy {
        strokeIcon("BeePic.Refresh") {
            strokePath {
                moveTo(19.4f, 12.0f)
                arcTo(7.4f, 7.4f, 0f, true, true, 16.8f, 6.4f)
            }
            strokePath {
                moveTo(17.8f, 3.8f)
                lineTo(17.5f, 7.6f)
                lineTo(13.6f, 7.2f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        strokeIcon("BeePic.Lock") {
            strokePath { roundedRect(5.2f, 10.5f, 18.8f, 20.2f, 2.6f) }
            strokePath {
                moveTo(8.2f, 10.5f)
                lineTo(8.2f, 7.8f)
                arcTo(3.8f, 3.8f, 0f, true, true, 15.8f, 7.8f)
                lineTo(15.8f, 10.5f)
            }
            strokePath {
                moveTo(12f, 14.2f)
                lineTo(12f, 16.5f)
            }
        }
    }

    val Fingerprint: ImageVector by lazy {
        strokeIcon("BeePic.Fingerprint") {
            strokePath {
                moveTo(6.2f, 10.5f)
                arcTo(5.8f, 5.8f, 0f, true, true, 17.8f, 10.5f)
                moveTo(8.8f, 19.6f)
                quadTo(8.6f, 14.5f, 9.0f, 11.2f)
                arcTo(3.0f, 3.0f, 0f, true, true, 15.0f, 11.2f)
                quadTo(15.0f, 14.5f, 14.2f, 18.4f)
                moveTo(12.0f, 11.2f)
                quadTo(12.1f, 15.4f, 11.2f, 19.8f)
                moveTo(5.2f, 14.5f)
                quadTo(5.6f, 16.8f, 6.2f, 18.6f)
                moveTo(18.6f, 14.0f)
                quadTo(18.4f, 16.2f, 17.4f, 18.8f)
            }
        }
    }

    val Backspace: ImageVector by lazy {
        strokeIcon("BeePic.Backspace") {
            strokePath {
                moveTo(8.6f, 5.8f)
                lineTo(19.0f, 5.8f)
                quadTo(20.8f, 5.8f, 20.8f, 7.6f)
                lineTo(20.8f, 16.4f)
                quadTo(20.8f, 18.2f, 19.0f, 18.2f)
                lineTo(8.6f, 18.2f)
                lineTo(3.2f, 12.0f)
                close()
            }
            strokePath {
                moveTo(11.4f, 9.6f)
                lineTo(16.2f, 14.4f)
                moveTo(16.2f, 9.6f)
                lineTo(11.4f, 14.4f)
            }
        }
    }

    val GridView: ImageVector by lazy {
        strokeIcon("BeePic.GridView") {
            strokePath { roundedRect(4.0f, 4.0f, 10.2f, 10.2f, 2.0f) }
            strokePath { roundedRect(13.8f, 4.0f, 20.0f, 10.2f, 2.0f) }
            strokePath { roundedRect(4.0f, 13.8f, 10.2f, 20.0f, 2.0f) }
            strokePath { roundedRect(13.8f, 13.8f, 20.0f, 20.0f, 2.0f) }
        }
    }

    val Play: ImageVector by lazy {
        strokeIcon("BeePic.Play") {
            strokePath {
                moveTo(7.4f, 5.2f)
                lineTo(18.6f, 12.0f)
                lineTo(7.4f, 18.8f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        strokeIcon("BeePic.Pause") {
            strokePath { roundedRect(6.5f, 5.2f, 10.1f, 18.8f, 1.4f) }
            strokePath { roundedRect(13.9f, 5.2f, 17.5f, 18.8f, 1.4f) }
        }
    }

    val VolumeUp: ImageVector by lazy {
        strokeIcon("BeePic.VolumeUp") {
            strokePath {
                moveTo(4.2f, 9.5f)
                lineTo(8.0f, 9.5f)
                lineTo(12.8f, 5.5f)
                lineTo(12.8f, 18.5f)
                lineTo(8.0f, 14.5f)
                lineTo(4.2f, 14.5f)
                close()
            }
            strokePath {
                moveTo(16.2f, 9.2f)
                quadTo(18.4f, 12f, 16.2f, 14.8f)
                moveTo(18.8f, 6.8f)
                quadTo(22.2f, 12f, 18.8f, 17.2f)
            }
        }
    }

    val VolumeOff: ImageVector by lazy {
        strokeIcon("BeePic.VolumeOff") {
            strokePath {
                moveTo(4.2f, 9.5f)
                lineTo(8.0f, 9.5f)
                lineTo(12.8f, 5.5f)
                lineTo(12.8f, 18.5f)
                lineTo(8.0f, 14.5f)
                lineTo(4.2f, 14.5f)
                close()
            }
            strokePath {
                moveTo(16.0f, 9.4f)
                lineTo(20.6f, 14.6f)
                moveTo(20.6f, 9.4f)
                lineTo(16.0f, 14.6f)
            }
        }
    }

    val Crop: ImageVector by lazy {
        strokeIcon("BeePic.Crop") {
            strokePath {
                moveTo(7.2f, 3.6f)
                lineTo(7.2f, 15.2f)
                quadTo(7.2f, 16.8f, 8.8f, 16.8f)
                lineTo(20.4f, 16.8f)
            }
            strokePath {
                moveTo(3.6f, 7.2f)
                lineTo(15.2f, 7.2f)
                quadTo(16.8f, 7.2f, 16.8f, 8.8f)
                lineTo(16.8f, 20.4f)
            }
        }
    }

    val Restore: ImageVector by lazy {
        strokeIcon("BeePic.Restore") {
            strokePath {
                moveTo(4.8f, 12f)
                arcTo(7.2f, 7.2f, 0f, true, false, 7.6f, 6.2f)
            }
            strokePath {
                moveTo(4.4f, 5.0f)
                lineTo(4.8f, 8.8f)
                lineTo(8.6f, 8.2f)
            }
            strokePath {
                moveTo(12f, 8.8f)
                lineTo(12f, 15.2f)
                moveTo(8.8f, 12f)
                lineTo(15.2f, 12f)
            }
        }
    }

    val Smartphone: ImageVector by lazy {
        strokeIcon("BeePic.Smartphone") {
            strokePath { roundedRect(6.8f, 3.2f, 17.2f, 20.8f, 2.8f) }
            strokePath {
                moveTo(10.8f, 17.8f)
                lineTo(13.2f, 17.8f)
            }
        }
    }

    val PanoramaWide: ImageVector by lazy {
        strokeIcon("BeePic.PanoramaWide") {
            strokePath {
                moveTo(3.0f, 6.4f)
                quadTo(12f, 8.8f, 21.0f, 6.4f)
                lineTo(21.0f, 17.6f)
                quadTo(12f, 15.2f, 3.0f, 17.6f)
                close()
            }
        }
    }

    val OpenInNew: ImageVector by lazy {
        strokeIcon("BeePic.OpenInNew") {
            strokePath {
                moveTo(13.8f, 4.6f)
                lineTo(19.4f, 4.6f)
                lineTo(19.4f, 10.2f)
                moveTo(19.2f, 4.8f)
                lineTo(11.4f, 12.6f)
            }
            strokePath {
                moveTo(11.0f, 5.8f)
                lineTo(6.8f, 5.8f)
                quadTo(4.6f, 5.8f, 4.6f, 8.0f)
                lineTo(4.6f, 17.2f)
                quadTo(4.6f, 19.4f, 6.8f, 19.4f)
                lineTo(16.0f, 19.4f)
                quadTo(18.2f, 19.4f, 18.2f, 17.2f)
                lineTo(18.2f, 13.0f)
            }
        }
    }
}
