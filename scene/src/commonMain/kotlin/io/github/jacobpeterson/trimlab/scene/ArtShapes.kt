package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Piece
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.trim.ArtPicture
import io.github.jacobpeterson.trimlab.model.trim.Mirror
import io.github.jacobpeterson.trimlab.model.trim.MirrorShape
import io.github.jacobpeterson.trimlab.model.trim.WallArt
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Inside
import io.github.jacobpeterson.trimlab.scene.SceneElement.Light
import io.github.jacobpeterson.trimlab.scene.SceneElement.Molding
import io.github.jacobpeterson.trimlab.scene.SceneElement.Polygon

internal fun Piece.art(paint: Rgb): List<SceneElement> {
    val art = layer.spec as? WallArt ?: return (layer.spec as? Mirror)?.let { mirror(it.shape, paint) }.orEmpty()
    val inside = uncut.opening(frameWidth) ?: return listOf(Fill(uncut, paint))
    val mat = if (art.picture in Matted) shortSide / MAT_SHARE else Length.Zero
    val picture = inside.opening(mat) ?: inside
    val bevel = if (mat > Length.Zero) picture.grownBy(Bevel) else picture
    return framed(uncut, inside, paint) +
        Fill(inside, MatBoard) +
        Fill(bevel, MatEdge) +
        Inside(picture.corners(Edge.TOP), art.picture.paintedOn(picture, art.placeOf(uncut))) +
        shadowOf(Caster(inside.grownBy(frameWidth), inside), frameWidth / 2, within = inside)
}

internal fun Piece.artCasters(): List<Caster> {
    val mirror = layer.spec as? Mirror ?: return listOf(Caster(uncut))
    return listOf(mirror.shape.outlineIn(uncut).caster())
}

private fun WallArt.placeOf(frame: Rect): Int {
    val column = ((frame.left - left).ticks / (frameWidth + gap).ticks.coerceAtLeast(1)).toInt()
    val row = ((top - frame.top).ticks / (frameHeight + gap).ticks.coerceAtLeast(1)).toInt()
    return row * arrangement.columns + column
}

private fun Piece.mirror(
    shape: MirrorShape,
    paint: Rgb,
): List<SceneElement> {
    val inside = uncut.opening(frameWidth) ?: return listOf(Polygon(shape.outlineIn(uncut), paint))
    val glass = shape.outlineIn(inside)
    val reflections =
        Reflections.map { (from, to) ->
            Polygon(
                inside.at(
                    listOf(Spot(from + LEAN, 1.0), Spot(to + LEAN, 1.0), Spot(to - LEAN, 0.0), Spot(from - LEAN, 0.0)),
                ),
                GlassReflection,
            )
        }
    val frame =
        if (shape == MirrorShape.RECTANGLE) {
            framed(uncut, inside, paint)
        } else {
            listOf(
                Molding(uncut.corners(Edge.TOP), Edge.TOP, paint, layer.sheen, GentlyRound, shape.outlineIn(uncut)),
                Inside(shape.outlineIn(uncut), grain(uncut.corners(Edge.LEFT), Axis.VERTICAL, seed = uncut.hashCode())),
            )
        }
    return frame +
        listOf(
            Polygon(shape.outlineIn(inside.grownBy(Bevel)), paint.toward(Black, REBATE_PERCENT)),
            Inside(
                glass,
                listOf(Fill(inside, Glass)) + reflections + Light(inside, GLASS_BRIGHTEN, GLASS_DARKEN),
            ),
        )
}

private fun MirrorShape.outlineIn(rect: Rect): List<Point> =
    when (this) {
        MirrorShape.ARCHED -> rect.arch()
        MirrorShape.ROUND -> rect.ellipse()
        MirrorShape.RECTANGLE -> rect.corners(Edge.TOP)
    }

private val Piece.shortSide: Length get() = minOf(uncut.width, uncut.height)

private val Piece.frameWidth: Length get() = (shortSide / FRAME_SHARE).coerceIn(NarrowestFrame, WidestFrame)

private val GentlyRound = HalfRound.map { it.copy(depth = it.depth * GENTLY) }
private val Matted = setOf(ArtPicture.BOTANICAL, ArtPicture.LINES, ArtPicture.LANDSCAPE)
private val MatBoard = Rgb(0xF5F1E8)
private val MatEdge = Rgb(0xCFC8BA)
private val Bevel = Length.inches(0, 1, 8)
private val NarrowestFrame = Length.inches(0, 1, 2)
private val WidestFrame = Length.inches(1, 1, 4)
private val Glass = Rgb(0xB4BCBE)
private val GlassReflection = Rgb(0xC6CDCE)
private val Reflections = listOf(0.12 to 0.4, 0.48 to 0.56)
private const val GENTLY = 0.3
private const val LEAN = 0.16
private const val FRAME_SHARE = 30
private const val MAT_SHARE = 9
private const val REBATE_PERCENT = 45
private const val GLASS_BRIGHTEN = 0.38f
private const val GLASS_DARKEN = 0.16f
