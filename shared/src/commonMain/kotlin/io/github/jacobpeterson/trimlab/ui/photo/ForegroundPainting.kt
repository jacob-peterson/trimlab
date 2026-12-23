package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.drawscope.Stroke as Outline

internal enum class Brush(
    val label: String,
) {
    PAINT("Paint"),
    ERASE("Erase"),
}

internal sealed interface PaintingStep {
    data class StartOver(
        val found: ImageBitmap? = null,
    ) : PaintingStep

    data class Stroke(
        val brush: Brush,
        val width: Float,
        val points: List<Offset>,
    ) : PaintingStep
}

internal fun ImageBitmap?.paintedOver(
    photo: ImageBitmap,
    steps: List<PaintingStep>,
): ImageBitmap {
    val shrink = (FOREGROUND_SIDE / maxOf(photo.width, photo.height)).coerceAtMost(1f)
    val painted =
        ImageBitmap(
            (photo.width * shrink).roundToInt().coerceAtLeast(1),
            (photo.height * shrink).roundToInt().coerceAtLeast(1),
        )
    val size = Size(painted.width.toFloat(), painted.height.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(painted), size) {
        val area = size.toRect()
        val restart = steps.indexOfLast { it is PaintingStep.StartOver }
        val base = if (restart < 0) this@paintedOver else (steps[restart] as PaintingStep.StartOver).found
        if (base != null) drawFilling(area, base)
        steps.drop(restart + 1).filterIsInstance<PaintingStep.Stroke>().forEach { stroke ->
            val blendMode = if (stroke.brush == Brush.ERASE) BlendMode.Clear else BlendMode.SrcOver
            drawStroke(stroke, area, Color.Black, blendMode)
        }
    }
    return painted
}

internal fun ImageBitmap.shrunk(): ImageBitmap = paintedOver(photo = this, steps = emptyList())

internal fun DrawScope.drawStroke(
    stroke: PaintingStep.Stroke,
    photo: Rect,
    color: Color,
    blendMode: BlendMode = BlendMode.SrcOver,
) {
    val points = stroke.points.map { Offset(photo.left + it.x * photo.width, photo.top + it.y * photo.height) }
    val width = stroke.width * photo.width
    if (points.size == 1) {
        drawCircle(color, width / 2, points.single(), blendMode = blendMode)
        return
    }
    val path =
        Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
    drawPath(path, color, style = Outline(width, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = blendMode)
}

internal const val FOREGROUND_SIDE = 1536f
