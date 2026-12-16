package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.layout.layout
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Guide
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.scene.SceneElement.Bevel
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Label
import io.github.jacobpeterson.trimlab.scene.ScreenPoint
import io.github.jacobpeterson.trimlab.scene.Viewport
import io.github.jacobpeterson.tapeline.UnitSystem as TapelineUnits

/** Draws [design]'s wall, its trim and the dimensions, as [WallCanvas] does for its scene. */
@Composable
fun WallCanvas(design: WallDesign, modifier: Modifier = Modifier) {
    val scene = remember(design) { SceneBuilder().build(design.layout()) }
    WallCanvas(scene, design.units, modifier)
}

/**
 * Draws [scene], fitted inside the canvas with room around the wall for the
 * dimensions, which are written in [units]. A [guide] is drawn as a dashed
 * line across the wall. A canvas too small to hold the wall inside that room
 * draws nothing.
 */
@Composable
fun WallCanvas(scene: Scene, units: UnitSystem, modifier: Modifier = Modifier, guide: Guide? = null) {
    val format = remember(units) { MeasurementFormat(system = units.toTapeline()) }
    val textMeasurer = rememberTextMeasurer()
    val dimensions = DimensionStyle(
        text = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
        line = MaterialTheme.colorScheme.outline,
    )
    val guideColor = MaterialTheme.colorScheme.primary

    Canvas(modifier) {
        val viewport = fitViewport(scene.bounds, size.width, size.height, WallPadding.toPx()) ?: return@Canvas
        scene.elements.forEach { element ->
            when (element) {
                is Fill -> drawWallRect(viewport, element.rect, element.color)
                is Bevel -> {
                    drawWallRect(viewport, element.lightBand, element.light)
                    drawWallRect(viewport, element.midBand, element.mid)
                    drawWallRect(viewport, element.darkBand, element.dark)
                }
                is Label -> drawDimension(viewport, scene.bounds, element, element.value.format(format), textMeasurer, dimensions)
            }
        }
        guide?.let { drawGuide(viewport, scene.bounds, it, guideColor) }
    }
}

/** The viewport that fits [bounds] inside a [width] by [height] canvas, or null while the canvas is too small for [padding]. */
internal fun fitViewport(bounds: Rect, width: Float, height: Float, padding: Float): Viewport? =
    if (bounds.isEmpty || width <= 2 * padding || height <= 2 * padding) {
        null
    } else {
        Viewport(bounds, width, height, padding)
    }

private class DimensionStyle(val text: TextStyle, val line: Color)

private fun DrawScope.drawWallRect(viewport: Viewport, rect: Rect, color: Rgb) {
    val screen = viewport.toScreen(rect)
    drawRect(color.toColor(), Offset(screen.left, screen.top), Size(screen.width, screen.height))
}

/**
 * Draws [label] as a dimension line set out from the wall, with end ticks and
 * [text] beside it. Widths sit below the wall; heights sit off whichever side
 * of the wall they start on, with the text turned to read upwards.
 */
private fun DrawScope.drawDimension(
    viewport: Viewport,
    wall: Rect,
    label: Label,
    text: String,
    textMeasurer: TextMeasurer,
    style: DimensionStyle,
) {
    val outward = when {
        label.axis == Axis.HORIZONTAL -> Offset(0f, 1f)
        label.start.x <= wall.left -> Offset(-1f, 0f)
        else -> Offset(1f, 0f)
    }
    val lineOffset = outward * DimensionGap.toPx()
    val start = viewport.toScreen(label.start).toOffset() + lineOffset
    val end = viewport.toScreen(label.end).toOffset() + lineOffset
    val tick = outward * (TickLength.toPx() / 2)
    val stroke = 1.dp.toPx()

    drawLine(style.line, start, end, stroke)
    drawLine(style.line, start - tick, start + tick, stroke)
    drawLine(style.line, end - tick, end + tick, stroke)

    val layout = textMeasurer.measure(text, style.text)
    val textCenter = (start + end) / 2f + outward * (TextGap.toPx() + layout.size.height / 2f)
    val topLeft = textCenter - Offset(layout.size.width / 2f, layout.size.height / 2f)
    if (label.axis == Axis.HORIZONTAL) {
        drawText(layout, topLeft = topLeft)
    } else {
        rotate(-90f, pivot = textCenter) { drawText(layout, topLeft = topLeft) }
    }
}

private fun DrawScope.drawGuide(viewport: Viewport, wall: Rect, guide: Guide, color: Color) {
    val start = viewport.toScreen(Point(wall.left, guide.at)).toOffset()
    val end = viewport.toScreen(Point(wall.right, guide.at)).toOffset()
    val dash = GuideDash.toPx()
    drawLine(color, start, end, GuideStroke.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
}

private fun ScreenPoint.toOffset() = Offset(x, y)

private fun UnitSystem.toTapeline(): TapelineUnits = when (this) {
    UnitSystem.IMPERIAL -> TapelineUnits.Imperial
    UnitSystem.METRIC -> TapelineUnits.Metric
}

internal val WallPadding = 36.dp
private val DimensionGap = 10.dp
private val TickLength = 8.dp
private val TextGap = 3.dp
private val GuideStroke = 1.5.dp
private val GuideDash = 6.dp
