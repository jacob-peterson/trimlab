package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line
import io.github.jacobpeterson.trimlab.scene.SceneElement.Polygon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CasingSceneTest {
    private val trim = Rgb(0x808080)
    private val shade = trim.toward(Black, SceneBuilder.DARK_PERCENT)
    private val casing = TrimLayer(LayerId("casing"), Casing(Length.inches(3)), trim)

    private fun scene(
        kind: OpeningKind,
        left: Length = Length.inches(24),
    ) = SceneBuilder().build(
        WallDesign(
            Wall(Length.feetAndInches(12), Length.feetAndInches(8)),
            listOf(casing),
            UnitSystem.IMPERIAL,
            openings = listOf(Opening(OpeningId("opening"), kind, left)),
        ),
    )

    @Test
    fun theHeadIsMiteredFromItsOuterCornersDownToTheOpening() {
        val lines = scene(OpeningKind.DOOR).elements.filterIsInstance<Line>()

        assertTrue(
            Line(Point(Length.inches(21), Length.inches(83)), Point(Length.inches(24), Length.inches(80)), shade) in
                lines,
        )
        assertTrue(
            Line(Point(Length.inches(60), Length.inches(80)), Point(Length.inches(63), Length.inches(83)), shade) in
                lines,
        )
    }

    @Test
    fun aWindowSillIsMiteredUpToTheOpening() {
        val lines = scene(OpeningKind.WINDOW).elements.filterIsInstance<Line>()

        assertTrue(
            Line(Point(Length.inches(21), Length.inches(33)), Point(Length.inches(24), Length.inches(36)), shade) in
                lines,
        )
        assertTrue(
            Line(Point(Length.inches(60), Length.inches(36)), Point(Length.inches(63), Length.inches(33)), shade) in
                lines,
        )
    }

    @Test
    fun theHeadLeavesTheLegsShowingOutsideItsMiters() {
        val head = scene(OpeningKind.DOOR).elements.filterIsInstance<Polygon>().flatMap { it.corners }

        assertTrue(head.isNotEmpty())
        head.forEach {
            val down = Length.inches(83) - it.y
            assertTrue(it.x == Length.inches(21) + down || it.x == Length.inches(63) - down)
        }
    }

    @Test
    fun aHeadCutOffByTheEndOfTheWallRunsSquareIntoIt() {
        val head = scene(OpeningKind.DOOR, left = Length.Zero).elements.filterIsInstance<Polygon>()

        assertTrue(head.isNotEmpty())
        head.forEach { band -> assertEquals(2, band.corners.count { it.x == Length.Zero }) }
    }

    @Test
    fun noLineCrossesTheCorners() {
        val lines = scene(OpeningKind.DOOR).elements.filterIsInstance<Line>()
        val underHead = lines.filter { it.start.y == Length.inches(80) && it.end.y == Length.inches(80) }

        assertTrue(underHead.isNotEmpty())
        underHead.forEach {
            assertEquals(Length.inches(24), minOf(it.start.x, it.end.x))
            assertEquals(Length.inches(60), maxOf(it.start.x, it.end.x))
        }
    }

    @Test
    fun theLegsMirrorEachOther() {
        val legs = scene(OpeningKind.DOOR).elements.filterIsInstance<Fill>().filter { it.rect.top == Length.inches(83) }
        val (left, right) = legs.partition { it.rect.right <= Length.inches(24) }

        assertTrue(left.size > 1)
        assertEquals(
            left.map { Length.inches(84) - it.rect.right to it.color },
            right.map { it.rect.left to it.color },
        )
    }

    @Test
    fun eachCasingPieceSelectsTheCasing() {
        val pieces = scene(OpeningKind.WINDOW).pieces

        assertEquals(4, pieces.size)
        assertEquals(LayerId("casing"), scene(OpeningKind.WINDOW).layerAt(Point(Length.inches(22), Length.inches(60))))
        assertEquals(
            Rect(Length.inches(21), Length.inches(33), Length.inches(63), Length.inches(36)),
            pieces.last().rect,
        )
    }
}
