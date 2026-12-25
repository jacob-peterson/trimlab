package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.DeviceSpec
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DeviceDragTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val editor =
        WallEditor(WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)).apply {
            addLayer(Television.forWall(wall))
            addLayer(Speakers.forWall(wall))
        }
    private val television = LayerId("television")
    private val speakers = LayerId("speakers")

    private fun device(layer: LayerId) =
        editor.state.value.design
            .layer(layer)!!
            .spec as DeviceSpec

    private fun handleIds() =
        editor.state.value.scene.handles
            .map { it.id }

    private fun drag(
        handle: HandleId,
        to: Length,
        across: Length? = null,
    ) {
        editor.beginDrag(handle)
        editor.dragTo(handle, to, Length.Zero, across)
        editor.endDrag()
    }

    @Test
    fun theScreenGoesAnywhereOnTheWallButNotOffIt() {
        drag(HandleId.DevicePosition(television), Length.inches(500), across = Length.inches(500))

        assertEquals(wall.width, device(television).right)
        assertEquals(wall.height, device(television).top)
    }

    @Test
    fun draggingTheSideOfTheScreenChangesItsSizeAroundItsCentre() {
        val before = device(television)
        drag(HandleId.DeviceWidth(television), before.right + Length.inches(9))

        val after = device(television) as Television
        assertEquals(before.centre, after.centre)
        assertTrue(after.screenSize > Length.inches(65))
        assertEquals(0, after.screenSize.ticks % Length.inches(1).ticks)
    }

    @Test
    fun aPairOfTowersStaysOnTheFloorAndSpreadsApart() {
        editor.setSpeakerStyle(speakers, SpeakerStyle.TOWERS)
        val before = device(speakers) as Speakers

        assertFalse(HandleId.DeviceHeight(speakers) in handleIds())
        drag(HandleId.DevicePosition(speakers), Length.inches(20))
        drag(HandleId.DeviceWidth(speakers), device(speakers).right - Length.inches(5))

        val after = device(speakers) as Speakers
        assertEquals(before.gap - Length.inches(10), after.gap)
        assertEquals(before.speakerWidth, after.speakerWidth)
        assertEquals(Length.Zero, after.bottom)
    }
}
