package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ScaleFactor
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
import io.github.jacobpeterson.trimlab.scene.Edge
import io.github.jacobpeterson.trimlab.scene.LightDirection
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.scene.SceneElement
import io.github.jacobpeterson.trimlab.scene.SceneElement.Around
import io.github.jacobpeterson.trimlab.scene.SceneElement.CastShadow
import io.github.jacobpeterson.trimlab.scene.SceneElement.Cloud
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Floor
import io.github.jacobpeterson.trimlab.scene.SceneElement.Glow
import io.github.jacobpeterson.trimlab.scene.SceneElement.Grain
import io.github.jacobpeterson.trimlab.scene.SceneElement.Inside
import io.github.jacobpeterson.trimlab.scene.SceneElement.Light
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line
import io.github.jacobpeterson.trimlab.scene.SceneElement.Masonry
import io.github.jacobpeterson.trimlab.scene.SceneElement.Molding
import io.github.jacobpeterson.trimlab.scene.SceneElement.Polygon
import io.github.jacobpeterson.trimlab.scene.SceneElement.Print
import io.github.jacobpeterson.trimlab.scene.SceneElement.Shadow
import io.github.jacobpeterson.trimlab.scene.SceneElement.Shapes
import io.github.jacobpeterson.trimlab.scene.SceneElement.Texture
import io.github.jacobpeterson.trimlab.scene.ScenePiece
import io.github.jacobpeterson.trimlab.scene.ShadeStop
import io.github.jacobpeterson.trimlab.scene.averagedOver
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.view.ScreenPoint
import io.github.jacobpeterson.trimlab.scene.view.ScreenRect
import io.github.jacobpeterson.trimlab.scene.view.Viewport
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.color.toColor
import io.github.jacobpeterson.trimlab.ui.theme.OnWallColors
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlin.math.abs
import androidx.compose.ui.geometry.Rect as ComposeRect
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
    strokeScale: Float = 1f,
) {
    val format = remember(units) { MeasurementFormat(system = units.toTapeline()) }
    val description = remember(scene, format) { scene.spokenSize(format) }

    Canvas(modifier.clipToBounds(), contentDescription = description) {
        val viewport = wallViewport(frame, size.width, size.height) ?: return@Canvas
        drawScene(scene, viewport, strokeScale)
        drawMarks(scene, viewport, WallMarks(guided, selection, warnings), strokeScale)
    }
}

internal class WallMarks(
    val guided: List<Handle>,
    val selection: LayerId?,
    val warnings: Set<LayerId>,
)

internal fun DrawScope.drawMarks(
    scene: Scene,
    viewport: Viewport,
    marks: WallMarks,
    strokeScale: Float,
) {
    val outline = OutlineStroke.toPx() * strokeScale
    scene.pieces.filter { it.layer in marks.warnings }.groupBy { it.layer }.values.forEach {
        drawPath(viewport.silhouette(it, outline / 2), OnWallColors.warning, style = dashed(outline))
    }
    val selected = scene.pieces.filter { it.layer == marks.selection }
    if (selected.isNotEmpty()) drawOutline(viewport.silhouette(selected, outline / 2), strokeScale)
    marks.guided.forEach { drawGuide(viewport, scene.bounds, it, OnWallColors.accent, strokeScale) }
}

internal fun DrawScope.drawOutline(
    path: Path,
    strokeScale: Float,
) {
    val outline = OutlineStroke.toPx() * strokeScale
    val halo = HaloStroke.toPx() * strokeScale
    drawPath(path, OnWallColors.surface, style = Stroke(outline + halo * 2))
    drawPath(path, OnWallColors.accent, style = Stroke(outline))
}

internal fun Scene.spokenSize(format: MeasurementFormat): String =
    "Wall ${bounds.width.spoken(format)} wide by ${bounds.height.spoken(format)} tall"

internal fun Density.wallViewport(
    bounds: Rect,
    width: Float,
    height: Float,
): Viewport? = Viewport.fitting(bounds, width, height, WallPadding.toPx())

internal fun DrawScope.drawScene(
    scene: Scene,
    viewport: Viewport,
    strokeScale: Float = 1f,
    light: LightDirection = LightDirection.Above,
    shrunk: ScaleFactor = ScaleFactor(1f, 1f),
) = drawElements(scene.elements, viewport, strokeScale, light, shrunk)

internal fun DrawScope.drawElements(
    elements: List<SceneElement>,
    viewport: Viewport,
    strokeScale: Float = 1f,
    light: LightDirection = LightDirection.Above,
    shrunk: ScaleFactor = ScaleFactor(1f, 1f),
) {
    elements.forEach { element ->
        when (element) {
            is Fill -> {
                drawWallRect(viewport, element.rect, element.color)
            }

            is Polygon -> {
                drawPath(viewport.outlineThrough(element.corners), element.color.toColor())
            }

            is Shapes -> {
                drawPath(viewport.outlineThroughAll(element.outlines), element.color.toColor())
            }

            is Inside -> {
                clipPath(viewport.outlineThrough(element.outline)) {
                    drawElements(element.paint, viewport, strokeScale, light, shrunk)
                }
            }

            is Shadow -> {
                drawFade(viewport, element.rect, listOf(Color.Black.copy(alpha = element.opacity), Color.Transparent))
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

            is Around -> {
                val outline = viewport.outlineOf(element.within) - viewport.outlineOf(element.holes)
                clipPath(outline) { drawElements(element.paint, viewport, strokeScale, light, shrunk) }
            }

            is Molding -> {
                drawMolding(viewport, element, light, shrunk)
            }

            is Texture -> {
                drawTexture(viewport, element, shrunk)
            }

            is CastShadow -> {
                drawCastShadow(viewport, element, light)
            }

            is Floor -> {
                drawFloor(viewport, element)
            }

            is Line -> {
                drawLine(
                    element.color.toColor(),
                    viewport.toScreen(element.start).toOffset(),
                    viewport.toScreen(element.end).toOffset(),
                    RevealStroke.toPx() * strokeScale,
                )
            }
        }
    }
}

private fun DrawScope.drawTexture(
    viewport: Viewport,
    texture: Texture,
    shrunk: ScaleFactor,
) = when (texture) {
    is Grain -> drawGrain(viewport, texture)
    is Cloud -> drawCloud(viewport, texture)
    is Glow -> drawGlow(viewport, texture)
    is Print -> drawPrint(viewport, texture)
    is Masonry -> drawMasonry(viewport, texture, shrunk)
}

private fun DrawScope.drawWallRect(
    viewport: Viewport,
    rect: Rect,
    color: Rgb,
) {
    val screen = viewport.toScreen(rect)
    drawRect(color.toColor(), Offset(screen.left, screen.top), Size(screen.width, screen.height))
}

private fun Viewport.outlineThroughAll(shapes: List<List<Point>>): Path =
    Path().apply {
        shapes.forEach { shape ->
            addLine(shape.map(::toScreen))
            close()
        }
    }

private fun DrawScope.drawPrint(
    viewport: Viewport,
    print: Print,
) = clipPath(viewport.outlineOf(print.within)) {
    drawPath(viewport.outlineThroughAll(print.shapes), print.ink.toColor())
}

private fun DrawScope.drawGlow(
    viewport: Viewport,
    glow: Glow,
) {
    val center = viewport.toScreen(glow.centre).toOffset()
    val radius = viewport.toScreen(glow.reach)
    if (radius <= 0f) return
    val color = glow.color.toColor()
    val fade = GlowFalloff.map { color.copy(alpha = glow.strength * it) }
    drawCircle(Brush.radialGradient(fade, center = center, radius = radius), radius, center)
}

private fun DrawScope.drawCloud(
    viewport: Viewport,
    cloud: Cloud,
) = clipPath(viewport.outlineOf(cloud.within)) {
    cloud.patches.forEach { patch ->
        val center = viewport.toScreen(patch.center).toOffset()
        val radius = viewport.toScreen(patch.length)
        val tint = if (patch.tone < 0) Color.Black else Color.White
        val fade = listOf(tint.copy(alpha = abs(patch.tone)), tint.copy(alpha = 0f))
        withTransform({
            rotate(patch.degrees, center)
            scale(1f, patch.breadth.ticks.toFloat() / patch.length.ticks, center)
        }) {
            drawCircle(Brush.radialGradient(fade, center, radius), radius, center)
        }
    }
}

private fun Viewport.outlineThrough(corners: List<Point>): Path =
    Path().apply {
        addLine(corners.map(::toScreen))
        close()
    }

private fun DrawScope.drawMolding(
    viewport: Viewport,
    molding: Molding,
    light: LightDirection,
    shrunk: ScaleFactor,
) {
    val outer = viewport.toScreen(molding.corners[0])
    val inner = viewport.toScreen(molding.corners[1])
    val pixels =
        when (molding.from) {
            Edge.TOP, Edge.BOTTOM -> abs(outer.y - inner.y) * shrunk.scaleY
            Edge.LEFT, Edge.RIGHT -> abs(outer.x - inner.x) * shrunk.scaleX
        }
    val stops = molding.stops(light).averagedOver(pixels)
    val brush =
        when (molding.from) {
            Edge.TOP, Edge.BOTTOM -> stops.gradient(Offset(0f, outer.y), Offset(0f, inner.y))
            Edge.LEFT, Edge.RIGHT -> stops.gradient(Offset(outer.x, 0f), Offset(inner.x, 0f))
        }
    drawPath(viewport.outlineThrough(molding.outline), brush)
}

private fun DrawScope.drawGrain(
    viewport: Viewport,
    grain: Grain,
) {
    val board = viewport.outlineThrough(grain.corners)
    val tint = if (grain.tone < 0) Color.Black else Color.White
    drawPath(board, tint.copy(alpha = abs(grain.tone)))
    clipPath(board) {
        grain.streaks.groupBy({ it.width }, { it.points }).forEach { (width, streaks) ->
            val lines = Path()
            streaks.forEach { lines.addLine(it.map(viewport::toScreen)) }
            drawPath(
                lines,
                grain.color.toColor().copy(alpha = GRAIN_ALPHA),
                style = Stroke(viewport.toScreen(width)),
            )
        }
    }
}

private fun Path.addLine(points: List<ScreenPoint>) =
    points.forEachIndexed { index, point ->
        if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
    }

private fun List<ShadeStop>.gradient(
    from: Offset,
    to: Offset,
) = ShaderBrush(LinearGradientShader(from, to, map { it.color.toColor() }, map { it.across }))

private fun DrawScope.drawCastShadow(
    viewport: Viewport,
    shadow: CastShadow,
    light: LightDirection,
) {
    val depth = viewport.toScreen(shadow.depth)
    val away = Offset(-light.fromRight.toFloat(), light.fromAbove.toFloat()) * depth
    repeat(SHADOW_STEPS) { step ->
        val reach = (step + 1f) / SHADOW_STEPS
        val spread = depth * SHADOW_SPREAD * reach
        val shape = Path()
        shadow.casters.mapNotNull { it.shape }.forEach { outline ->
            val cast = viewport.outlineThrough(outline).apply { translate(away * reach) }
            drawPath(cast, Color.Black.copy(alpha = SHADOW_STEP_ALPHA))
            drawPath(cast, Color.Black.copy(alpha = SHADOW_STEP_ALPHA), style = Stroke(spread, join = StrokeJoin.Round))
        }
        shadow.casters.filter { it.shape == null }.forEach { caster ->
            val outline =
                viewport
                    .toScreen(caster.outline)
                    .toComposeRect()
                    .translate(away * reach)
                    .inflate(spread)
            shape.addRoundRect(RoundRect(outline, CornerRadius(spread)))
            val hole =
                caster.hole?.let {
                    viewport
                        .toScreen(
                            it,
                        ).toComposeRect()
                        .translate(away * reach)
                        .deflate(spread)
                }
            if (hole != null && hole.width > 0 && hole.height > 0) {
                shape.addRoundRect(RoundRect(hole, CornerRadius(spread)), Path.Direction.Clockwise)
            }
        }
        drawPath(shape, Color.Black.copy(alpha = SHADOW_STEP_ALPHA))
    }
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

internal fun Viewport.outlineOf(rect: Rect): Path = Path().apply { addRect(toScreen(rect).toComposeRect()) }

private fun Viewport.outlineOf(rects: List<Rect>): Path =
    rects.fold(Path()) { joined, rect -> joined + outlineOf(rect) }

private fun Viewport.silhouette(
    pieces: List<ScenePiece>,
    margin: Float,
): Path =
    pieces
        .flatMap { it.outlined }
        .distinct()
        .map { toScreen(it).toComposeRect().inflate(margin) }
        .fold(Path()) { joined, rect -> joined + Path().apply { addRect(rect) } }

internal fun ScreenRect.toComposeRect() = ComposeRect(left, top, right, bottom)

private fun dashed(width: Float) =
    Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(width * 2, width * 2)))

private fun DrawScope.drawGuide(
    viewport: Viewport,
    wall: Rect,
    handle: Handle,
    color: Color,
    strokeScale: Float,
) {
    val (from, to) =
        when (handle.axis) {
            Axis.VERTICAL -> Point(wall.left, handle.at.y) to Point(wall.right, handle.at.y)
            Axis.HORIZONTAL -> Point(handle.at.x, wall.bottom) to Point(handle.at.x, wall.top)
        }
    val start = viewport.toScreen(from).toOffset()
    val end = viewport.toScreen(to).toOffset()
    val dash = GuideDash.toPx() * strokeScale
    drawLine(
        color,
        start,
        end,
        GuideStroke.toPx() * strokeScale,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
    )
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
private val GlowFalloff = listOf(1f, 0.66f, 0.35f, 0.15f, 0.05f, 0f)
private const val GRAIN_ALPHA = 0.45f
private const val SHADOW_STEPS = 12
private const val SHADOW_SPREAD = 0.4f
private const val SHADOW_STEP_ALPHA = 0.036f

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

@Preview(widthDp = 400, heightDp = 300)
@Composable
private fun SlatsWallPreview() = WallCanvasPreview(SampleDesigns.slatsWall)

@Preview(widthDp = 400, heightDp = 300)
@Composable
private fun GridPanelWallPreview() = WallCanvasPreview(SampleDesigns.gridPanelWall)

@Composable
private fun WallCanvasPreview(design: WallDesign) =
    TrimLabPreview {
        WallCanvas(design, Modifier.fillMaxSize())
    }
