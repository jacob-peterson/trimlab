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
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CasingSceneTest {
    private val trim = Rgb(0x808080)
    private val shade = trim.toward(Black, SceneBuilder.DARK_PERCENT)
    private val casing = TrimLayer(LayerId("casing"), Casing(Length.inches(3)), trim)

    private fun scene(kind: OpeningKind) =
        SceneBuilder().build(
            WallDesign(
                Wall(Length.feetAndInches(12), Length.feetAndInches(8)),
                listOf(casing),
                UnitSystem.IMPERIAL,
                openings = listOf(Opening(OpeningId("opening"), kind, Length.inches(24))),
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
            Line(Point(Length.inches(63), Length.inches(83)), Point(Length.inches(60), Length.inches(80)), shade) in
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
            Line(Point(Length.inches(63), Length.inches(33)), Point(Length.inches(60), Length.inches(36)), shade) in
                lines,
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
