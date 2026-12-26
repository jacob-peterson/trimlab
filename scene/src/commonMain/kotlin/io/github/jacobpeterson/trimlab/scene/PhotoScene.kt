package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.layout.Piece
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.SectionPoint
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.scene.SceneElement.Around
import io.github.jacobpeterson.trimlab.scene.SceneElement.CastShadow
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Molding

internal fun Layout.overPhoto(covering: List<SceneElement>): List<SceneElement> {
    val shown = pieces.filter { it.layer.overPhoto }
    val (furnishings, fixed) = shown.partition { it.part in FurnishingParts }
    val (boards, trim) = fixed.partition { it.part in BoardParts }
    val holes = openings.filterNot { it.coversPhoto }.map { it.rect }
    return covering.around(holes, bounds) +
        shown.filter { it.part == Part.BACKING }.withGrain { listOf(Fill(it.bounds, it.paint)) } +
        boards.shadows().around(holes, bounds) +
        boards.withGrain { it.modeled() } +
        openings.filter { it.coversPhoto }.flatMap { opening -> opening.drawn { it.underRoomLight() } } +
        trim.filter { it.part != Part.BACKING }.let { standing ->
            standing.shadows().around(holes, bounds) + standing.withGrain { it.modeled() }
        } +
        furnishings.shadows().around(holes, bounds) + furnishings.flatMap { it.modeled() }
}

internal fun List<SceneElement>.around(
    holes: List<Rect>,
    wall: Rect,
): List<SceneElement> = if (holes.isEmpty() || isEmpty()) this else listOf(Around(holes, wall, this))

internal val Opening.rect: Rect get() = Rect(left, bottom, right, top)

internal fun List<Piece>.shadows(): List<CastShadow> =
    filter { it.part != Part.BEAD }.groupBy { it.layer.id }.values.map { pieces ->
        CastShadow(
            pieces.flatMap { it.casters }.distinct(),
            pieces.maxOf { it.depth },
        )
    }

private val Piece.casters: List<Caster>
    get() {
        val freestanding =
            area?.takeIf { layer.spec is BuiltIn } ?: return bounds.without(notches).map { Caster(it, frameOpening) }
        return listOf(Caster(freestanding))
    }

private val Piece.frameOpening: Rect?
    get() = if (part == Part.BOX) bounds.opening((layer.spec as? PictureFrame)?.moldingWidth ?: Length.Zero) else null

private val Piece.depth: Length
    get() {
        if (part in FurnishingParts) return furnishingDepth
        (layer.spec as? Shelves)?.let { return it.depth / SHELF_SHADOW_SHARE }
        (layer.spec as? BuiltIn)?.let { return it.shelfDepth / SHELF_SHADOW_SHARE }
        val deepest = if (layer.spec.standsProud) CrownDepth else BoardDepth
        val share = layer.spec.section.maxOf { it.depth }
        return minOf(Length((width.ticks * share).toLong()), deepest)
    }

private val TrimSpec.standsProud: Boolean get() = this is Crown || this is Mantel

private val Piece.width: Length
    get() =
        when (part) {
            Part.BATTEN, Part.SLAT, Part.CASING_LEG, Part.CASING_SIDE, Part.MANTEL_LEG, Part.BEAD -> bounds.width
            Part.BOX -> (layer.spec as? PictureFrame)?.moldingWidth ?: Length.Zero
            else -> bounds.height
        }

private fun Piece.modeled(): List<SceneElement> =
    when (part) {
        Part.BOX -> frame()
        Part.BEAD -> listOf(molding(beadAndGrooves().corners(Edge.LEFT), Edge.LEFT, RoundedBead))
        Part.BATTEN, Part.SLAT -> listOf(molding(bounds.corners(Edge.LEFT), Edge.LEFT))
        Part.CASING_LEG, Part.CASING_SIDE, Part.MANTEL_LEG -> side().let { listOf(molding(bounds.corners(it), it)) }
        Part.CASING_HEAD -> listOf(molding(miteredCorners(Edge.TOP, bounds), Edge.TOP))
        Part.CASING_SILL -> listOf(molding(miteredCorners(Edge.BOTTOM, bounds), Edge.BOTTOM))
        Part.BEADED_BOARD -> (listOf(Fill(bounds, paint)) + joints()).around(notches, bounds)
        in CabinetParts -> cabinetry(paint)
        in FurnishingParts -> furnishing(paint)
        else -> listOf(molding(bounds.corners(Edge.TOP), Edge.TOP)).around(notches, bounds)
    }

private fun Piece.beadAndGrooves(): Rect {
    val spacing = (layer.spec as? BeadBoard)?.beadSpacing ?: bounds.width
    val reach = minOf(BeadAndGrooves, spacing / 2) / 2
    val centre = bounds.left + bounds.width / 2
    return bounds.copy(left = centre - reach, right = centre + reach)
}

private fun Piece.joints(): List<Molding> {
    val slope = minOf(JointSlope, bounds.width / FEWEST_SLOPES_ACROSS)
    return listOf(
        molding(bounds.copy(right = bounds.left + slope).corners(Edge.LEFT), Edge.LEFT, OutOfJoint),
        molding(bounds.copy(left = bounds.right - slope).corners(Edge.RIGHT), Edge.RIGHT, OutOfJoint),
    )
}

private fun Piece.side() = if (mirrored) Edge.RIGHT else Edge.LEFT

private fun Piece.molding(
    corners: List<Point>,
    from: Edge,
    section: List<SectionPoint> = layer.spec.section.withEasedEdges(width),
) = Molding(corners, from, paint, layer.sheen, section)

private fun Piece.frame(): List<SceneElement> {
    val inside = frameOpening ?: return listOf(Fill(bounds, paint))
    return listOf(Fill(bounds, paint)).around(listOf(inside), bounds) +
        bounds.strips(inside).map { (from, corners) -> molding(corners, from) }
}

internal fun Piece.frameStrips(): List<Pair<Edge, List<Point>>> =
    frameOpening?.let(bounds::strips) ?: listOf(Edge.TOP to bounds.corners(Edge.TOP))

internal fun Rect.strips(inside: Rect): List<Pair<Edge, List<Point>>> {
    val outer = corners(Edge.TOP)
    val inner = inside.corners(Edge.TOP)

    fun strip(
        from: Edge,
        start: Int,
        end: Int,
    ) = from to listOf(outer[start], inner[start], inner[end], outer[end])
    return listOf(
        strip(Edge.TOP, TOP_LEFT, TOP_RIGHT),
        strip(Edge.BOTTOM, BOTTOM_LEFT, BOTTOM_RIGHT),
        strip(Edge.LEFT, TOP_LEFT, BOTTOM_LEFT),
        strip(Edge.RIGHT, TOP_RIGHT, BOTTOM_RIGHT),
    )
}

internal fun Rect.corners(from: Edge): List<Point> {
    val topLeft = Point(left, top)
    val bottomLeft = Point(left, bottom)
    val bottomRight = Point(right, bottom)
    val topRight = Point(right, top)
    return when (from) {
        Edge.TOP -> listOf(topLeft, bottomLeft, bottomRight, topRight)
        Edge.BOTTOM -> listOf(bottomLeft, topLeft, topRight, bottomRight)
        Edge.LEFT -> listOf(topLeft, topRight, bottomRight, bottomLeft)
        Edge.RIGHT -> listOf(topRight, topLeft, bottomLeft, bottomRight)
    }
}

private val Piece.paint: Rgb get() = layer.color.underRoomLight()

internal fun Rgb.underRoomLight(): Rgb = toward(Black, ROOM_FOR_HIGHLIGHTS)

private const val SHELF_SHADOW_SHARE = 3
private const val TOP_LEFT = 0
private const val BOTTOM_LEFT = 1
private const val BOTTOM_RIGHT = 2
private const val TOP_RIGHT = 3
private const val FEWEST_SLOPES_ACROSS = 4
private const val ROOM_FOR_HIGHLIGHTS = 6
private val BoardParts = setOf(Part.BOARD, Part.BEADED_BOARD, Part.BEAD)
private val BoardDepth = Length.inches(0, 3, 4)
private val CrownDepth = Length.inches(1, 1, 2)
private val BeadAndGrooves = Length.inches(0, 1, 2)
private val JointSlope = Length.inches(0, 1, 8)
private val OutOfJoint = listOf(SectionPoint(0.0, -1.2), SectionPoint(1.0, 0.0))
internal val RoundedBead =
    listOf(
        SectionPoint(0.0, 0.0),
        SectionPoint(0.15, -0.3),
        SectionPoint(0.3, -0.05),
        SectionPoint(0.42, 0.0),
        SectionPoint(0.58, 0.0),
        SectionPoint(0.7, -0.05),
        SectionPoint(0.85, -0.3),
        SectionPoint(1.0, 0.0),
    )
