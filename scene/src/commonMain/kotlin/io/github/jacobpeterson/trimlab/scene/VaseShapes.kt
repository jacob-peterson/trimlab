package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.trimlab.layout.Piece
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.trim.SectionPoint
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.VaseStems
import io.github.jacobpeterson.trimlab.model.trim.VaseStyle
import io.github.jacobpeterson.trimlab.scene.SceneElement.Inside
import io.github.jacobpeterson.trimlab.scene.SceneElement.Light
import io.github.jacobpeterson.trimlab.scene.SceneElement.Molding
import kotlin.math.sqrt

internal fun Piece.vase(paint: Rgb): List<SceneElement> {
    val vase = layer.spec as? Vase ?: return emptyList()
    val body = vase.bodyIn(uncut)
    val outline = body.silhouette(vase.style)
    val mouth = Point(body.left + body.width / 2, body.top)
    val stems =
        when (vase.stems) {
            VaseStems.NONE -> emptyList()
            VaseStems.BRANCHES -> branches(mouth, body.height)
            VaseStems.OLIVE -> olive(mouth, body.height)
            VaseStems.PAMPAS -> pampas(mouth, body.height)
        }
    val lip = Rect(body.left, body.top - body.height / LIP_SHARE, body.right, body.top)
    return stems +
        rounded(body, outline, paint) +
        Inside(outline, grain(body.corners(Edge.LEFT), Axis.VERTICAL, seed = uncut.hashCode())) +
        Inside(outline, listOf(Light(body, GLAZE_BRIGHTEN, GLAZE_DARKEN), Light(lip, LIP_BRIGHTEN, 0f)))
}

internal fun Piece.vaseCasters(): List<Caster> {
    val vase = layer.spec as? Vase ?: return emptyList()
    return listOf(vase.bodyIn(uncut).silhouette(vase.style).caster())
}

internal fun Piece.rounded(
    body: Rect,
    outline: List<Point>,
    paint: Rgb,
): Molding = Molding(body.corners(Edge.LEFT), Edge.LEFT, paint, layer.sheen, HalfRound, outline)

private fun Vase.bodyIn(rect: Rect): Rect {
    val left = rect.left + (rect.width - vaseWidth) / 2
    return Rect(left, rect.bottom, left + vaseWidth, rect.bottom + vaseHeight)
}

internal fun Rect.silhouette(style: VaseStyle): List<Point> {
    val side =
        when (style) {
            VaseStyle.ROUND -> RoundSide
            VaseStyle.URN -> UrnSide
            VaseStyle.BOTTLE -> BottleSide
            VaseStyle.CYLINDER -> CylinderSide
        }.map { (up, out) -> Spot(out / 2, up) }.smoothed()
    val middle = Spot(MIDDLE, 0.0)
    return at(side.map { middle + it } + side.asReversed().map { middle + it.mirrored })
}

internal val HalfRound =
    List(ROUND_STEPS + 1) { step ->
        val across = step.toDouble() / ROUND_STEPS
        val out = across * 2 - 1
        SectionPoint(across, sqrt(1 - out * out) * ROUNDNESS)
    }

private val RoundSide =
    listOf(
        0.0 to 0.44,
        0.07 to 0.6,
        0.24 to 0.9,
        0.46 to 1.0,
        0.68 to 0.92,
        0.84 to 0.64,
        0.92 to 0.4,
        0.96 to 0.36,
        1.0 to 0.41,
    )
private val UrnSide =
    listOf(
        0.0 to 0.5,
        0.06 to 0.49,
        0.3 to 0.69,
        0.56 to 0.94,
        0.7 to 1.0,
        0.82 to 0.86,
        0.9 to 0.55,
        0.95 to 0.47,
        1.0 to 0.56,
    )
private val BottleSide =
    listOf(
        0.0 to 0.64,
        0.07 to 0.8,
        0.26 to 1.0,
        0.43 to 0.88,
        0.57 to 0.5,
        0.7 to 0.29,
        0.88 to 0.23,
        0.96 to 0.26,
        1.0 to 0.34,
    )
private val CylinderSide =
    listOf(0.0 to 0.84, 0.03 to 0.92, 0.2 to 0.96, 0.6 to 1.0, 0.94 to 0.96, 1.0 to 0.93)
private const val MIDDLE = 0.5
private const val ROUND_STEPS = 24
private const val ROUNDNESS = 0.42
private const val LIP_SHARE = 28
internal const val GLAZE_BRIGHTEN = 0.1f
internal const val GLAZE_DARKEN = 0.22f
private const val LIP_BRIGHTEN = 0.35f
