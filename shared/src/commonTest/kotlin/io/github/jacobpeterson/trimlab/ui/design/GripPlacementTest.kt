package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.editor.WallEditor
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.ArtArrangement
import io.github.jacobpeterson.trimlab.model.trim.ArtPicture
import io.github.jacobpeterson.trimlab.model.trim.Hanging
import io.github.jacobpeterson.trimlab.model.trim.WallArt
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.view.Viewport
import io.github.jacobpeterson.trimlab.ui.canvas.toOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GripPlacementTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val canvas = IntSize(360, 240)
    private val art = LayerId("wall-art")

    private fun gripsOf(bottom: Length): Triple<List<Pair<HandleId, Offset>>, Float, Float> {
        val picture =
            WallArt(
                ArtPicture.ABSTRACT,
                Hanging(
                    ArtArrangement.SINGLE,
                    left = Length.inches(70),
                    bottom = bottom,
                    frameWidth = Length.inches(4),
                    frameHeight = Length.inches(5),
                    gap = Length.Zero,
                ),
            )
        val editor = WallEditor(WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)).apply { addLayer(picture) }
        val scene = editor.state.value.scene
        val view = assertNotNull(Viewport.fitting(scene.bounds, canvas.width.toFloat(), canvas.height.toFloat()))
        val grips =
            scene.handles.filter { it.id.layer == art && it.gripped }.map {
                it.id to with(Density(1f)) { gripCentre(view, it, canvas) }
            }

        fun yOf(height: Length) = view.toScreen(Point(picture.left, height)).toOffset().y
        return Triple(grips, yOf(picture.top), yOf(picture.bottom))
    }

    @Test
    fun theGripsOfASmallPictureNeverOverlap() {
        val (grips) = gripsOf(bottom = Length.inches(50))

        assertEquals(5, grips.size)
        for ((id, centre) in grips) {
            assertTrue(grips.filter { it.first != id }.all { (it.second - centre).getDistance() >= 22f }, "$id")
        }
    }

    @Test
    fun theMoveGripIsUnderThePictureAndAboveItNearTheFloor() {
        val (high, _, underside) = gripsOf(bottom = Length.inches(50))
        val (low, top) = gripsOf(bottom = Length.Zero)

        assertTrue(high.single { it.first is HandleId.FurnishingPosition }.second.y - 14f > underside)
        assertTrue(low.single { it.first is HandleId.FurnishingPosition }.second.y + 14f < top)
    }
}
