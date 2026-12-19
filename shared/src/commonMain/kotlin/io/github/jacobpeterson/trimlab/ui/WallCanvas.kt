package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.tapeline.spoken
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.Handle
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.scene.SceneElement.Bevel
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Label
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line
import io.github.jacobpeterson.trimlab.scene.ScreenPoint
import io.github.jacobpeterson.trimlab.scene.Viewport
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import io.github.jacobpeterson.tapeline.UnitSystem as TapelineUnits

@Composable
fun WallCanvas(design: WallDesign, modifier: Modifier = Modifier) {
    val scene = remember(design) { SceneBuilder().build(design) }
    WallCanvas(scene, design.units, modifier)
}

@Composable
fun WallCanvas(
    scene: Scene,
    units: UnitSystem,
    modifier: Modifier = Modifier,
    frame: Rect = scene.bounds,
    guided: Handle? = null,
    selection: LayerId? = null,
    warnings: Set<LayerId> = emptySet(),
) {
    val format = remember(units) { MeasurementFormat(system = units.toTapeline()) }
    val textMeasurer = rememberTextMeasurer()
    val dimensions = DimensionStyle(
        text = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
        line = MaterialTheme.colorScheme.outline,
    )
    val accent = MaterialTheme.colorScheme.primary
    val error = MaterialTheme.colorScheme.error
    val description = remember(scene, format) { scene.spokenDimensions(format) }

    Canvas(modifier, contentDescription = description) {
        val viewport = wallViewport(frame, size.width, size.height) ?: return@Canvas
        scene.elements.forEach { element ->
            when (element) {
                is Fill -> drawWallRect(viewport, element.rect, element.color)
                is Bevel -> {
                    drawWallRect(viewport, element.lightBand, element.light)
                    drawWallRect(viewport, element.midBand, element.mid)
                    drawWallRect(viewport, element.darkBand, element.dark)
                }
                is Line -> drawLine(
                    element.color.toColor(),
                    viewport.toScreen(element.start).toOffset(),
                    viewport.toScreen(element.end).toOffset(),
                    RevealStroke.toPx(),
                )
                is Label -> drawDimension(viewport, scene.bounds, element, element.value.format(format), textMeasurer, dimensions)
            }
        }
        scene.pieces.filter { it.layer in warnings }.forEach { drawOutline(viewport, it.rect, error, dashed = true) }
        scene.pieces.filter { it.layer == selection }.forEach { drawOutline(viewport, it.rect, accent) }
        guided?.let { drawGuide(viewport, scene.bounds, it, accent) }
    }
}

internal fun Scene.spokenDimensions(format: MeasurementFormat): String =
    elements.filterIsInstance<Label>().joinToString(". ") { "${it.dimension.displayName} ${it.value.spoken(format)}" }

internal fun Density.wallViewport(bounds: Rect, width: Float, height: Float): Viewport? =
    Viewport.fitting(bounds, width, height, WallPadding.toPx())

private class DimensionStyle(val text: TextStyle, val line: Color)

private fun DrawScope.drawWallRect(viewport: Viewport, rect: Rect, color: Rgb) {
    val screen = viewport.toScreen(rect)
    drawRect(color.toColor(), Offset(screen.left, screen.top), Size(screen.width, screen.height))
}

private fun DrawScope.drawDimension(
    viewport: Viewport,
    wall: Rect,
    label: Label,
    text: String,
    textMeasurer: TextMeasurer,
    style: DimensionStyle,
) {
    val (start, end, outward) = dimensionLine(viewport, wall, label)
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

internal data class DimensionLine(val start: Offset, val end: Offset, val outward: Offset)

internal fun Density.dimensionLine(viewport: Viewport, wall: Rect, label: Label): DimensionLine {
    val outward = when {
        label.axis == Axis.HORIZONTAL -> Offset(0f, 1f)
        label.start.x <= wall.left -> Offset(-1f, 0f)
        else -> Offset(1f, 0f)
    }
    val lineOffset = outward * DimensionGap.toPx()
    return DimensionLine(
        start = viewport.toScreen(label.start).toOffset() + lineOffset,
        end = viewport.toScreen(label.end).toOffset() + lineOffset,
        outward = outward,
    )
}

internal fun Density.dimensionAt(scene: Scene, viewport: Viewport, position: Offset): Dimension? {
    val wall = viewport.toScreen(scene.bounds)
    if (position.x in wall.left..wall.right && position.y in wall.top..wall.bottom) return null
    val reach = DimensionReach.toPx()
    return scene.elements.filterIsInstance<Label>()
        .map { label ->
            val (start, end, outward) = dimensionLine(viewport, scene.bounds, label)
            val shift = outward * LabelCenterGap.toPx()
            Triple(label, distanceToSegment(position, start + shift, end + shift), (position - ((start + end) / 2f + shift)).getDistance())
        }
        .filter { (_, toLine, _) -> toLine <= reach }
        .minByOrNull { (_, _, toText) -> toText }
        ?.first
        ?.dimension
}

private fun distanceToSegment(point: Offset, start: Offset, end: Offset): Float {
    val along = end - start
    val lengthSquared = along.x * along.x + along.y * along.y
    val t = if (lengthSquared == 0f) 0f else (((point - start).x * along.x + (point - start).y * along.y) / lengthSquared).coerceIn(0f, 1f)
    return (point - (start + along * t)).getDistance()
}

private fun DrawScope.drawOutline(viewport: Viewport, rect: Rect, color: Color, dashed: Boolean = false) {
    val screen = viewport.toScreen(rect)
    val stroke = OutlineStroke.toPx()
    drawRect(
        color,
        Offset(screen.left - stroke / 2, screen.top - stroke / 2),
        Size(screen.width + stroke, screen.height + stroke),
        style = Stroke(stroke, pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(stroke * 2, stroke * 2)) else null),
    )
}

private fun DrawScope.drawGuide(viewport: Viewport, wall: Rect, handle: Handle, color: Color) {
    val (from, to) = when (handle.axis) {
        Axis.VERTICAL -> Point(wall.left, handle.at.y) to Point(wall.right, handle.at.y)
        Axis.HORIZONTAL -> Point(handle.at.x, wall.bottom) to Point(handle.at.x, wall.top)
    }
    val start = viewport.toScreen(from).toOffset()
    val end = viewport.toScreen(to).toOffset()
    val dash = GuideDash.toPx()
    drawLine(color, start, end, GuideStroke.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
}

internal fun ScreenPoint.toOffset() = Offset(x, y)

internal fun UnitSystem.toTapeline(): TapelineUnits = when (this) {
    UnitSystem.IMPERIAL -> TapelineUnits.Imperial
    UnitSystem.METRIC -> TapelineUnits.Metric
}

private val WallPadding = 36.dp
private val DimensionGap = 10.dp
private val TickLength = 8.dp
private val LabelCenterGap = 10.dp
private val DimensionReach = 16.dp
private val TextGap = 3.dp
private val GuideStroke = 1.5.dp
private val GuideDash = 6.dp
private val OutlineStroke = 2.dp
private val RevealStroke = 1.dp

@Preview(widthDp = 400, heightDp = 300)
@Composable
private fun EmptyWallPreview() = WallCanvasPreview(SampleDesigns.emptyWall)

@Preview(widthDp = 400, heightDp = 300)
@Composable
private fun ChairRailWallPreview() = WallCanvasPreview(SampleDesigns.chairRailWall)

@Preview(widthDp = 400, heightDp = 300)
@Composable
private fun PictureFrameWallPreview() = WallCanvasPreview(SampleDesigns.pictureFrameWall)

@Preview(widthDp = 400, heightDp = 300)
@Composable
private fun StackedFrameWallPreview() = WallCanvasPreview(SampleDesigns.stackedFrameWall)

@Preview(widthDp = 400, heightDp = 300)
@Composable
private fun FullHeightFrameWallPreview() = WallCanvasPreview(SampleDesigns.fullHeightFrameWall)

@Preview(widthDp = 400, heightDp = 300)
@Composable
private fun BoardAndBattenWallPreview() = WallCanvasPreview(SampleDesigns.boardAndBattenWall)

@Preview(widthDp = 400, heightDp = 300)
@Composable
private fun ShiplapWallPreview() = WallCanvasPreview(SampleDesigns.shiplapWall)

@Preview(widthDp = 400, heightDp = 300)
@Composable
private fun BeadBoardWallPreview() = WallCanvasPreview(SampleDesigns.beadBoardWall)

@Composable
private fun WallCanvasPreview(design: WallDesign) = TrimLabPreview {
    WallCanvas(design, Modifier.fillMaxSize())
}
