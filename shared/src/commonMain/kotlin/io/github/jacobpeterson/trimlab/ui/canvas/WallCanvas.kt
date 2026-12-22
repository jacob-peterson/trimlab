package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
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
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Floor
import io.github.jacobpeterson.trimlab.scene.SceneElement.Light
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line
import io.github.jacobpeterson.trimlab.scene.SceneElement.Shadow
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.view.ScreenPoint
import io.github.jacobpeterson.trimlab.scene.view.Viewport
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.color.toColor
import io.github.jacobpeterson.trimlab.ui.theme.OnWallColors
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import io.github.jacobpeterson.tapeline.UnitSystem as TapelineUnits

@Composable
fun WallCanvas(
    design: WallDesign,
    modifier: Modifier = Modifier,
) {
    val scene = remember(design) { SceneBuilder().build(design) }
    WallCanvas(scene, design.units, modifier)
}

@Composable
fun WallCanvas(
    scene: Scene,
    units: UnitSystem,
    modifier: Modifier = Modifier,
    frame: Rect = scene.bounds,
    guided: List<Handle> = emptyList(),
    selection: LayerId? = null,
    warnings: Set<LayerId> = emptySet(),
    outline: Dp = OutlineStroke,
) {
    val format = remember(units) { MeasurementFormat(system = units.toTapeline()) }
    val accent = OnWallColors.accent
    val description = remember(scene, format) { scene.spokenSize(format) }

    Canvas(modifier.clipToBounds(), contentDescription = description) {
        val viewport = wallViewport(frame, size.width, size.height) ?: return@Canvas
        scene.elements.forEach { element ->
            when (element) {
                is Fill -> {
                    drawWallRect(viewport, element.rect, element.color)
                }

                is Shadow -> {
                    drawFade(
                        viewport,
                        element.rect,
                        listOf(Color.Black.copy(alpha = element.opacity), Color.Transparent),
                    )
                }

                is Light -> {
                    drawFade(
                        viewport,
                        element.rect,
                        listOf(
                            Color.White.copy(alpha = element.brighten),
                            Color.Transparent,
                            Color.Black.copy(alpha = element.darken),
                        ),
                    )
                }

                is Floor -> {
                    drawFloor(viewport, element)
                }

                is Line -> {
                    drawLine(
                        element.color.toColor(),
                        viewport.toScreen(element.start).toOffset(),
                        viewport.toScreen(element.end).toOffset(),
                        RevealStroke.toPx(),
                    )
                }
            }
        }
        scene.pieces.filter { it.layer in warnings }.forEach {
            drawOutline(viewport, it.rect, OnWallColors.warning, outline, dashed = true)
        }
        val selected = scene.pieces.filter { it.layer == selection }
        selected.forEach { drawOutline(viewport, it.rect, OnWallColors.surface, outline + HaloStroke) }
        selected.forEach { drawOutline(viewport, it.rect, accent, outline) }
        guided.forEach { drawGuide(viewport, scene.bounds, it, accent) }
    }
}

internal fun Scene.spokenSize(format: MeasurementFormat): String =
    "Wall ${bounds.width.spoken(format)} wide by ${bounds.height.spoken(format)} tall"

internal fun Density.wallViewport(
    bounds: Rect,
    width: Float,
    height: Float,
): Viewport? = Viewport.fitting(bounds, width, height, WallPadding.toPx())

private fun DrawScope.drawWallRect(
    viewport: Viewport,
    rect: Rect,
    color: Rgb,
) {
    val screen = viewport.toScreen(rect)
    drawRect(color.toColor(), Offset(screen.left, screen.top), Size(screen.width, screen.height))
}

private fun DrawScope.drawFade(
    viewport: Viewport,
    rect: Rect,
    colors: List<Color>,
) {
    val screen = viewport.toScreen(rect)
    drawRect(
        Brush.verticalGradient(colors, startY = screen.top, endY = screen.bottom),
        Offset(screen.left, screen.top),
        Size(screen.width, screen.height),
    )
}

private fun DrawScope.drawOutline(
    viewport: Viewport,
    rect: Rect,
    color: Color,
    width: Dp,
    dashed: Boolean = false,
) {
    val screen = viewport.toScreen(rect)
    val stroke = width.toPx()
    drawRect(
        color,
        Offset(screen.left - stroke / 2, screen.top - stroke / 2),
        Size(screen.width + stroke, screen.height + stroke),
        style =
            Stroke(
                stroke,
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(stroke * 2, stroke * 2)) else null,
            ),
    )
}

private fun DrawScope.drawGuide(
    viewport: Viewport,
    wall: Rect,
    handle: Handle,
    color: Color,
) {
    val (from, to) =
        when (handle.axis) {
            Axis.VERTICAL -> Point(wall.left, handle.at.y) to Point(wall.right, handle.at.y)
            Axis.HORIZONTAL -> Point(handle.at.x, wall.bottom) to Point(handle.at.x, wall.top)
        }
    val start = viewport.toScreen(from).toOffset()
    val end = viewport.toScreen(to).toOffset()
    val dash = GuideDash.toPx()
    drawLine(color, start, end, GuideStroke.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
}

internal fun ScreenPoint.toOffset() = Offset(x, y)

internal fun UnitSystem.toTapeline(): TapelineUnits =
    when (this) {
        UnitSystem.IMPERIAL -> TapelineUnits.Imperial
        UnitSystem.METRIC -> TapelineUnits.Metric
    }

internal val WallPadding = 12.dp
private val GuideStroke = 1.5.dp
private val GuideDash = 6.dp
private val OutlineStroke = 2.dp
private val HaloStroke = 1.dp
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
private fun WallCanvasPreview(design: WallDesign) =
    TrimLabPreview {
        WallCanvas(design, Modifier.fillMaxSize())
    }
