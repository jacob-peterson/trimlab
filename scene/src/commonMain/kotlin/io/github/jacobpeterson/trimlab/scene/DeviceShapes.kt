package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.layout.Piece
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.scene.SceneElement.Around
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Grain
import io.github.jacobpeterson.trimlab.scene.SceneElement.Light
import io.github.jacobpeterson.trimlab.scene.SceneElement.Molding
import io.github.jacobpeterson.trimlab.scene.SceneElement.Polygon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin

internal val FurnishingParts = setOf(Part.TELEVISION, Part.SPEAKER, Part.SOUNDBAR)

internal fun Piece.furnishing(paint: Rgb): List<SceneElement> {
    val shapes =
        when (part) {
            Part.TELEVISION -> television(paint)
            Part.SOUNDBAR -> soundbar(paint)
            else -> speaker(paint)
        }
    return if (uncut == bounds) shapes else listOf(Around(emptyList(), bounds, shapes))
}

internal val Piece.furnishingDepth: Length
    get() =
        when (part) {
            Part.TELEVISION -> TelevisionDepth
            Part.SOUNDBAR -> SoundbarDepth
            else -> SpeakerDepth
        }

private fun Piece.television(paint: Rgb): List<SceneElement> {
    val screen = uncut.opening(Television.Bezel) ?: return listOf(Fill(uncut, paint))
    val frame =
        uncut.strips(screen).flatMapIndexed { side, (from, corners) ->
            listOf(face(corners, from, paint, Television.Bezel)) + grain(corners, from.runsAlong, side)
        }
    return listOf(Fill(uncut, paint)) + frame + Fill(screen, Glass) + screen.reflections() +
        Light(screen, SCREEN_BRIGHTEN, SCREEN_DARKEN)
}

private fun Rect.reflections(): List<Polygon> =
    Reflections.map { (start, end, color) ->
        val lean = width / REFLECTION_LEAN
        Polygon(
            listOf(
                Point(left + width * start / WHOLE + lean, top),
                Point(left + width * end / WHOLE + lean, top),
                Point(left + width * end / WHOLE, bottom),
                Point(left + width * start / WHOLE, bottom),
            ),
            color,
        )
    }

private fun Piece.soundbar(paint: Rgb): List<SceneElement> {
    val cap = minOf(SoundbarCap, uncut.width / CAP_SHARE)
    val lip = uncut.height / LIP_SHARE
    val fabric = Rect(uncut.left + cap, uncut.bottom + lip, uncut.right - cap, uncut.top - lip)
    val light =
        fabric.middle.let {
            Rect(
                it.x - LightWidth / 2,
                it.y - LightWidth / LIGHT_FLATNESS,
                it.x + LightWidth / 2,
                it.y,
            )
        }
    return cabinet(paint, Edge.TOP) +
        listOf(
            Fill(fabric, paint.toward(Black, FABRIC_PERCENT)),
            Light(fabric, FABRIC_BRIGHTEN, FABRIC_DARKEN),
            Fill(light, StandbyLight),
        )
}

private fun Piece.speaker(paint: Rgb): List<SceneElement> {
    val spec = layer.spec as? Speakers ?: return emptyList()
    val foot = if (spec.standsOnFloor) minOf(FootHeight, uncut.height / LIP_SHARE) else Length.Zero
    val baffle = uncut.copy(bottom = uncut.bottom + foot)
    val drivers =
        if (spec.standsOnFloor) {
            baffle.drivers(TowerDrivers)
        } else {
            baffle.drivers(BookshelfDrivers)
        }
    val plinth = Fill(uncut.copy(top = baffle.bottom), paint.toward(Black, FOOT_PERCENT))
    return cabinet(paint, Edge.LEFT) + listOf(plinth).filterNot { it.rect.isEmpty } + drivers
}

private fun Piece.cabinet(
    paint: Rgb,
    from: Edge,
): List<SceneElement> {
    val across = if (from == Edge.LEFT) uncut.width else uncut.height
    val corners = uncut.corners(from)
    return listOf(face(corners, from, paint, across)) + grain(corners, from.runsAlong, seed = uncut.hashCode())
}

private fun Piece.face(
    corners: List<Point>,
    from: Edge,
    paint: Rgb,
    across: Length,
) = Molding(corners, from, paint, layer.sheen, layer.spec.section.withEasedEdges(across))

private fun Piece.grain(
    corners: List<Point>,
    along: Axis,
    seed: Int,
): List<Grain> = listOfNotNull((layer.finish as? Wood)?.let { Grain(corners, along, it.grain, seed) })

private data class Driver(
    val up: Int,
    val across: Int,
    val isTweeter: Boolean = false,
)

private fun Rect.drivers(drivers: List<Driver>): List<Polygon> =
    drivers.flatMap { driver ->
        val slot = height * driver.across / PERCENT
        val radius = minOf(slot, width * WIDEST_DRIVER_PERCENT / PERCENT) / 2
        val centre = Point(left + width / 2, bottom + height * driver.up / PERCENT)
        (if (driver.isTweeter) TweeterRings else WooferRings).map { (share, color) ->
            centre.disc(radius * share / PERCENT, color)
        }
    }

private fun Point.disc(
    radius: Length,
    color: Rgb,
): Polygon =
    Polygon(
        List(CORNERS_OF_A_DISC) { corner ->
            val angle = 2 * PI * corner / CORNERS_OF_A_DISC
            Point(
                x + Length((radius.ticks * cos(angle)).roundToLong()),
                y + Length((radius.ticks * sin(angle)).roundToLong()),
            )
        },
        color,
    )

private val Rect.middle: Point get() = Point(left + width / 2, bottom + height / 2)

private val BookshelfDrivers =
    listOf(Driver(up = 78, across = 24, isTweeter = true), Driver(up = 35, across = 52))
private val TowerDrivers =
    listOf(
        Driver(up = 92, across = 8, isTweeter = true),
        Driver(up = 77, across = 16),
        Driver(up = 58, across = 18),
        Driver(up = 39, across = 18),
    )
private val WooferRings =
    listOf(
        100 to Rgb(0x55565A),
        94 to Rgb(0x141416),
        80 to Rgb(0x2B2C2F),
        66 to Rgb(0x323337),
        52 to Rgb(0x2A2B2E),
        38 to Rgb(0x222326),
        28 to Rgb(0x4A4B50),
        20 to Rgb(0x5A5B60),
    )
private val TweeterRings =
    listOf(
        100 to Rgb(0x55565A),
        90 to Rgb(0x1A1A1C),
        52 to Rgb(0x6A6B70),
        38 to Rgb(0x85868C),
    )
private val Reflections =
    listOf(
        Triple(8, 46, Rgb(0x15181D)),
        Triple(16, 38, Rgb(0x1A1E24)),
        Triple(54, 61, Rgb(0x15181D)),
    )
private val Glass = Rgb(0x101216)
private val StandbyLight = Rgb(0x8E959C)
private val TelevisionDepth = Length.inches(2)
private val SoundbarDepth = Length.inches(3)
private val SpeakerDepth = Length.inches(4)
private val SoundbarCap = Length.inches(0, 3, 4)
private val LightWidth = Length.inches(1)
private val FootHeight = Length.inches(1)
private const val WHOLE = 100
private const val CAP_SHARE = 4
private const val LIP_SHARE = 8
private const val LIGHT_FLATNESS = 12
private const val PERCENT = 100
private const val REFLECTION_LEAN = 5
private const val WIDEST_DRIVER_PERCENT = 82
private const val CORNERS_OF_A_DISC = 40
private const val FABRIC_PERCENT = 22
private const val FOOT_PERCENT = 45
private const val SCREEN_BRIGHTEN = 0.08f
private const val SCREEN_DARKEN = 0.2f
private const val FABRIC_BRIGHTEN = 0.08f
private const val FABRIC_DARKEN = 0.2f
