package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.ArtPicture
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.VaseStyle
import io.github.jacobpeterson.trimlab.model.trim.WallArt
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FurnishingDragTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val editor =
        WallEditor(WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)).apply {
            addLayer(Television.forWall(wall))
            addLayer(Speakers.forWall(wall))
        }
    private val television = LayerId("television")
    private val speakers = LayerId("speakers")

    private fun furnishing(layer: LayerId) =
        editor.state.value.design
            .layer(layer)!!
            .spec as FurnishingSpec

    private fun handleIds() =
        editor.state.value.scene.handles
            .map { it.id }

    private fun drag(
        handle: HandleId,
        to: Length,
        across: Length? = null,
        pull: Length = Length.Zero,
    ) {
        editor.beginDrag(handle)
        editor.dragTo(handle, to, pull, across)
        editor.endDrag()
    }

    @Test
    fun theScreenGoesAnywhereOnTheWallButNotOffIt() {
        drag(HandleId.FurnishingPosition(television), Length.inches(500), across = Length.inches(500))

        assertEquals(wall.width, furnishing(television).right)
        assertEquals(wall.height, furnishing(television).top)
    }

    @Test
    fun draggingTheSideOfTheScreenChangesItsSizeAroundItsCentre() {
        val before = furnishing(television)
        drag(HandleId.FurnishingWidth(television), before.right + Length.inches(9))

        val after = furnishing(television) as Television
        assertEquals(before.centre, after.centre)
        assertTrue(after.screenSize > Length.inches(65))
        assertEquals(0, after.screenSize.ticks % Length.inches(1).ticks)
    }

    @Test
    fun aDraggedVaseSettlesOnTheMantel() {
        editor.addOpening(OpeningKind.FIREPLACE)
        editor.addLayer(Mantel.of(MantelStyle.SURROUND))
        editor.addLayer(Vase.of(VaseStyle.ROUND))
        val vase = LayerId("vase")
        val design = editor.state.value.design
        val shelf = design.openings.single().top + Mantel.of(MantelStyle.SURROUND).height
        drag(HandleId.FurnishingHeight(vase), Length.inches(5))
        assertEquals(Length.inches(5), furnishing(vase).bottom)

        drag(HandleId.FurnishingHeight(vase), shelf + Length.inches(0, 1, 2), pull = Length.inches(1))

        assertEquals(shelf, furnishing(vase).bottom)
    }

    @Test
    fun aNewLookKeepsThePlaceAndUndoesInOneStep() {
        editor.addLayer(WallArt.forWall(wall))
        val layer = LayerId("wall-art")
        val before = furnishing(layer) as WallArt
        editor.setSpec(layer, before.withPicture(ArtPicture.ROUND_MIRROR))

        val after = furnishing(layer) as WallArt
        assertEquals(ArtPicture.ROUND_MIRROR, after.picture)
        assertEquals(before.centre, after.centre)
        editor.undo()
        assertEquals(before, furnishing(layer))
    }

    @Test
    fun aPairOfTowersStaysOnTheFloorAndSpreadsApart() {
        editor.setSpec(speakers, (furnishing(speakers) as Speakers).copy(style = SpeakerStyle.TOWERS))
        val before = furnishing(speakers) as Speakers

        assertFalse(HandleId.FurnishingHeight(speakers) in handleIds())
        drag(HandleId.FurnishingPosition(speakers), Length.inches(20))
        drag(HandleId.FurnishingWidth(speakers), furnishing(speakers).right - Length.inches(5))

        val after = furnishing(speakers) as Speakers
        assertEquals(before.gap - Length.inches(10), after.gap)
        assertEquals(before.speakerWidth, after.speakerWidth)
        assertEquals(Length.Zero, after.bottom)
    }
}
