package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.trim.ArtPicture
import io.github.jacobpeterson.trimlab.model.trim.VaseStyle
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Inside
import io.github.jacobpeterson.trimlab.scene.SceneElement.Light
import io.github.jacobpeterson.trimlab.scene.SceneElement.Molding
import io.github.jacobpeterson.trimlab.scene.SceneElement.Shapes
import kotlin.random.Random

internal fun Random.ornament(
    room: Room,
    turn: Int,
): Group =
    when (Turns[turn.mod(Turns.size)]) {
        Ornament.VASE -> alone(pot(VaseStyle.entries.random(this), minOf(VASE, room.height * MOST_HEIGHT)))
        Ornament.STACK -> topped(room)
        Ornament.PICTURE -> alone(picture(minOf(PICTURE, room.height * MOST_HEIGHT)))
        Ornament.PLANT -> alone(plant(minOf(PLANT, room.height * MOST_HEIGHT)))
        Ornament.GLOBE -> alone(globe(minOf(GLOBE, room.height * MOST_HEIGHT)))
    }

private enum class Ornament { VASE, STACK, PICTURE, PLANT, GLOBE }

private fun alone(thing: Thing): Group = Group(listOf(ROOM_BESIDE to thing), thing.width + ROOM_BESIDE * 2)

private fun Random.topped(room: Room): Group {
    val stack = stack(room, most = 3)
    val lift = stack.things.sumOf { (_, book) -> book.height }
    val headroom = room.height * MOST_HEIGHT - lift
    if (headroom < SMALLEST_POT) return stack
    val pot = pot(VaseStyle.ROUND, minOf(SMALL_POT, headroom), lift)
    return stack.copy(things = stack.things + ((stack.width - pot.width) / 2 to pot))
}

private fun Random.pot(
    style: VaseStyle,
    height: Double,
    lift: Double = 0.0,
): Thing {
    val glaze = Glazes.random(this)
    return Thing(height * style.slimness, height, lift, outline = { it.silhouette(style) }) {
        it.glazed(style, glaze)
    }
}

private fun Rect.glazed(
    style: VaseStyle,
    glaze: Rgb,
): List<SceneElement> {
    val outline = silhouette(style)
    return listOf(
        Molding(corners(Edge.LEFT), Edge.LEFT, glaze, Sheen.SATIN, HalfRound, outline),
        Inside(outline, listOf(Light(this, GLAZE_BRIGHTEN, GLAZE_DARKEN))),
    )
}

private fun Random.plant(height: Double): Thing {
    val glaze = Glazes.random(this)
    val potHeight = height * POT_SHARE
    return Thing(potHeight * PLANT_SPREAD, height, outline = { it.potBelow().silhouette(VaseStyle.ROUND) }) { area ->
        val pot = area.potBelow()
        olive(Point(pot.left + pot.width / 2, pot.top), pot.height) + pot.glazed(VaseStyle.ROUND, glaze)
    }
}

private fun Rect.potBelow(): Rect {
    val high = height.shareOf(POT_SHARE)
    val half = high.shareOf(VaseStyle.ROUND.slimness) / 2
    val centre = left + width / 2
    return Rect(centre - half, bottom, centre + half, bottom + high)
}

private fun Random.picture(height: Double): Thing {
    val shown = listOf(ArtPicture.LANDSCAPE, ArtPicture.BOTANICAL, ArtPicture.LINES).random(this)
    val place = nextInt(PICTURES)
    val frame = listOf(Brass, DarkWood).random(this)
    return Thing(height * PICTURE_SHAPE, height) { area ->
        val inside = area.grownBy(-PictureFrameWidth)
        val print = inside.grownBy(-PictureMat)
        area.strips(inside).map { (from, corners) -> Molding(corners, from, frame, Sheen.SATIN, HalfRound) } +
            Fill(inside, Mat) +
            Inside(print.corners(Edge.TOP), shown.paintedOn(print, place))
    }
}

private fun globe(height: Double): Thing =
    Thing(height * GLOBE_SHAPE, height, outline = { it.ball().ellipse() }) { area ->
        val ball = area.ball()
        val sphere = ball.ellipse()
        val foot = area.part(GlobeFoot)
        val stem = area.part(GlobeStem)
        listOf(
            Molding(stem.corners(Edge.LEFT), Edge.LEFT, Brass, Sheen.SEMI_GLOSS, HalfRound),
            Molding(foot.corners(Edge.TOP), Edge.TOP, Brass, Sheen.SEMI_GLOSS, HalfRound),
            Shapes(listOf(ball.grownBy(MeridianWidth).ellipse()), Brass),
            Molding(ball.corners(Edge.LEFT), Edge.LEFT, Sea, Sheen.SATIN, HalfRound, sphere),
            Inside(
                sphere,
                listOf(
                    Shapes(Lands.map { ball.at(it.smoothed(closed = true)) }, Land),
                    Light(ball, GLAZE_BRIGHTEN, GLAZE_DARKEN),
                ),
            ),
        )
    }

private fun Rect.ball(): Rect = part(GlobeBall)

private fun Rect.part(share: Pair<Spot, Spot>): Rect {
    val (from, to) = at(share.first) to at(share.second)
    return Rect(from.x, from.y, to.x, to.y)
}

private val Turns =
    listOf(
        Ornament.VASE,
        Ornament.STACK,
        Ornament.PICTURE,
        Ornament.PLANT,
        Ornament.VASE,
        Ornament.GLOBE,
        Ornament.STACK,
        Ornament.PICTURE,
        Ornament.VASE,
        Ornament.PLANT,
        Ornament.STACK,
    )
private val Glazes = listOf(0xEDE6D8, 0xC9BDA9, 0xB5714F, 0x5E6B4C, 0x4F6272, 0x2E3133).map(::Rgb)
private val Brass = Rgb(0xB08D57)
private val DarkWood = Rgb(0x4A3427)
private val Mat = Rgb(0xF5F1E8)
private val Sea = Rgb(0x6F8C93)
private val Land = Rgb(0xD2BC8C)
private val Lands =
    listOf(
        listOf(Spot(0.18, 0.86), Spot(0.42, 0.9), Spot(0.46, 0.68), Spot(0.34, 0.56), Spot(0.16, 0.66)),
        listOf(Spot(0.36, 0.5), Spot(0.52, 0.42), Spot(0.46, 0.24), Spot(0.38, 0.1), Spot(0.34, 0.32)),
        listOf(Spot(0.66, 0.84), Spot(0.92, 0.76), Spot(0.96, 0.5), Spot(0.8, 0.34), Spot(0.68, 0.56)),
    )
private val GlobeBall = Spot(0.05, 0.2) to Spot(0.95, 0.96)
private val GlobeStem = Spot(0.45, 0.06) to Spot(0.55, 0.22)
private val GlobeFoot = Spot(0.24, 0.0) to Spot(0.76, 0.08)
private val MeridianWidth = Length.inches(0, 1, 4)
private val PictureFrameWidth = Length.inches(0, 1, 2)
private val PictureMat = Length.inches(0, 3, 4)
private const val ROOM_BESIDE = 0.8
private const val MOST_HEIGHT = 0.82
private const val VASE = 9.0
private const val PICTURE = 9.5
private const val PLANT = 9.5
private const val GLOBE = 9.0
private const val SMALL_POT = 4.0
private const val SMALLEST_POT = 2.0
private const val POT_SHARE = 0.46
private const val PLANT_SPREAD = 1.5
private const val PICTURES = 3
private const val PICTURE_SHAPE = 0.78
private const val GLOBE_SHAPE = 0.84
