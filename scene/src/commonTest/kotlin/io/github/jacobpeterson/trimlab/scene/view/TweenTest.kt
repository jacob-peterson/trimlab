package io.github.jacobpeterson.trimlab.scene.view

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.SceneElement
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.handles.SnapRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TweenTest {
    private val wall = Rect(Length.Zero, Length.Zero, Length.inches(100), Length.inches(100))

    private fun fill(
        top: Long,
        color: Int,
    ) = SceneElement.Fill(Rect(Length.Zero, Length.Zero, Length.inches(100), Length.inches(top)), Rgb(color))

    @Test
    fun halfwayMovesEdgesAndColoursHalfway() {
        val from = Scene(wall, listOf(fill(10, 0x000000)))
        val to = Scene(wall, listOf(fill(30, 0x204060)))

        assertEquals(Scene(wall, listOf(fill(20, 0x102030))), from.between(to, 0.5f))
    }

    @Test
    fun theEndsAreTheScenesThemselves() {
        val from = Scene(wall, listOf(fill(10, 0x112233)))
        val to = Scene(wall, listOf(fill(30, 0x445566)))

        assertEquals(from, from.between(to, 0f)?.copy(handles = from.handles))
        assertEquals(to, from.between(to, 1f))
    }

    @Test
    fun aSceneWithMoreOrDifferentElementsHasNoInBetween() {
        val from = Scene(wall, listOf(fill(10, 0)))
        val line = SceneElement.Line(Point(Length.Zero, Length.Zero), Point(Length.inches(1), Length.Zero), Rgb(0))

        assertNull(from.between(Scene(wall, listOf(fill(10, 0), fill(20, 0))), 0.5f))
        assertNull(from.between(Scene(wall, listOf(line)), 0.5f))
    }

    @Test
    fun handlesSlideAlongWithTheTrimTheyBelongTo() {
        val layer = LayerId("rail")

        fun rail(at: Long) =
            Handle(
                HandleId.Of(layer, Measurement.RAIL_CENTER_HEIGHT),
                Axis.VERTICAL,
                Point(Length.inches(50), Length.inches(at)),
                Length.inches(at),
                Length.Zero..Length.inches(100),
                SnapRules(Precision.Sixteenth),
            )
        val from = Scene(wall, emptyList(), handles = listOf(rail(30)))
        val to = Scene(wall, emptyList(), handles = listOf(rail(40)))

        assertEquals(
            Point(Length.inches(50), Length.inches(35)),
            from
                .between(to, 0.5f)
                ?.handles
                ?.single()
                ?.at,
        )
        assertEquals(
            Length.inches(40),
            from
                .between(to, 0.5f)
                ?.handles
                ?.single()
                ?.value,
        )
    }

    @Test
    fun shadowsAndLightFadeAlongWithTheTrim() {
        val half = Rect(Length.Zero, Length.Zero, Length.inches(100), Length.inches(50))
        val from = Scene(wall, listOf(SceneElement.Light(wall, 0.2f, 0f), SceneElement.Shadow(wall, 0f)))
        val to = Scene(wall, listOf(SceneElement.Light(wall, 0f, 0.2f), SceneElement.Shadow(half, 0.4f)))

        assertEquals(
            listOf(
                SceneElement.Light(wall, 0.1f, 0.1f),
                SceneElement.Shadow(Rect(Length.Zero, Length.Zero, Length.inches(100), Length.inches(75)), 0.2f),
            ),
            from.between(to, 0.5f)?.elements,
        )
    }

    @Test
    fun framesMoveEachEdgeInStep() {
        val zoomed = Rect(Length.inches(10), Length.inches(20), Length.inches(30), Length.inches(40))

        assertEquals(
            Rect(Length.inches(5), Length.inches(10), Length.inches(65), Length.inches(70)),
            wall.between(zoomed, 0.5f),
        )
    }
}
