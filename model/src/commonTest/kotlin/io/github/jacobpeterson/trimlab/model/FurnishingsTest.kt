package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.ArtArrangement
import io.github.jacobpeterson.trimlab.model.trim.ArtPicture
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.HungSpec
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.Mirror
import io.github.jacobpeterson.trimlab.model.trim.MirrorShape
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.VaseStems
import io.github.jacobpeterson.trimlab.model.trim.VaseStyle
import io.github.jacobpeterson.trimlab.model.trim.WallArt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FurnishingsTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val empty = WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)
    private val television = LayerId("television")
    private val fireplace = Opening(OpeningId("fireplace"), OpeningKind.FIREPLACE, Length.inches(48))

    private fun WallDesign.with(
        spec: TrimSpec,
        id: String = spec.kind.slug,
    ) = withTrim(TrimLayer(LayerId(id), spec, TrimLayer.DefaultColor))

    private val WallDesign.screen get() = layer(television)!!.spec as Television

    private fun WallDesign.speakers(id: String = "speakers") = layer(LayerId(id))!!.spec as Speakers

    @Test
    fun aSixtyFiveInchScreenIsAboutFiftySevenByThirtyTwo() {
        val screen = Television(Length.inches(65), Length.Zero, Length.Zero)

        assertEquals(Length.inches(57, 5, 8), screen.width)
        assertEquals(Length.inches(32, 7, 8), screen.height)
    }

    @Test
    fun onAnEmptyWallItHangsInTheMiddleAtEyeLevel() {
        val screen = empty.with(Television.forWall(wall)).screen

        assertEquals(Length.inches(65), screen.screenSize)
        assertEquals(wall.width / 2, screen.centre)
        assertEquals(Television.EyeLevel, screen.middle)
    }

    @Test
    fun itHangsAboveTheMantel() {
        val mantel = Mantel.of(MantelStyle.SURROUND)
        val design = empty.copy(openings = listOf(fireplace)).with(mantel).with(Television.forWall(wall))

        assertEquals(fireplace.left + fireplace.width / 2, design.screen.centre)
        assertTrue(design.screen.bottom > fireplace.top + mantel.height)
        assertTrue(design.screen.top <= wall.height)
        assertEquals(emptyList(), design.validate())
    }

    @Test
    fun itHangsAboveLowCabinets() {
        val cabinets = BuiltIn.forWall(wall).withStyle(BuiltInStyle.CABINETS)
        val design = empty.with(cabinets).with(Television.forWall(wall))

        assertTrue(design.screen.bottom > cabinets.top)
    }

    private val hearth = empty.copy(openings = listOf(fireplace)).with(Mantel.of(MantelStyle.SURROUND))
    private val shelf = fireplace.top + Mantel.of(MantelStyle.SURROUND).height

    private inline fun <reified T> WallDesign.only(): T = layers.firstNotNullOf { it.spec as? T }

    @Test
    fun artHangsAtGalleryHeightOnAnEmptyWallAndJustAboveAMantel() {
        val open = empty.with(WallArt.forWall(wall)).only<WallArt>()
        val above = hearth.with(WallArt.forWall(wall)).only<WallArt>()

        assertEquals(wall.width / 2, open.centre)
        assertEquals(HungSpec.GalleryHeight, open.middle)
        assertTrue(above.bottom > shelf && above.top <= wall.height)
        assertEquals(fireplace.left + fireplace.width / 2, above.centre)
    }

    @Test
    fun aMirrorRestsOnTheMantel() {
        val mirror = hearth.with(Mirror.of(MirrorShape.ARCHED)).only<Mirror>()

        assertEquals(shelf, mirror.bottom)
    }

    @Test
    fun sconcesFlankTheArtAtItsMiddle() {
        val design = empty.with(WallArt.forWall(wall)).with(Sconces.forWall(wall))
        val (art, sconces) = design.only<WallArt>() to design.only<Sconces>()
        val (first, second) = sconces.lefts

        assertTrue(first + sconces.fixtureWidth < art.left && art.right < second)
        assertEquals(art.centre, sconces.centre)
        assertTrue(sconces.bottom < art.middle && art.middle < sconces.top)
    }

    @Test
    fun aVaseStandsOnTheMantelWithItsStemsClearOfTheSconces() {
        val vase = Vase.of(VaseStyle.URN, VaseStems.BRANCHES)
        val alone = hearth.with(vase).only<Vase>()
        val beside = hearth.with(Sconces.forWall(wall)).with(vase)
        val (sconces, moved) = beside.only<Sconces>() to beside.only<Vase>()

        assertEquals(shelf, alone.bottom)
        assertTrue(
            sconces.lefts.none { left ->
                moved.left < left + sconces.fixtureWidth && left < moved.right &&
                    moved.bottom < sconces.top && sconces.bottom < moved.top
            },
        )
    }

    @Test
    fun anotherLookStaysWhereTheLastOneWas() {
        val design = hearth.with(WallArt.forWall(wall)).with(Vase.forWall(wall))
        val (art, vase) = design.only<WallArt>() to design.only<Vase>()

        assertEquals(art.centre, design.inPlaceOf(art, art.withArrangement(ArtArrangement.TRIO)).centre)
        assertEquals(vase.bottom, design.inPlaceOf(vase, vase.withStyle(VaseStyle.ROUND)).bottom)
    }

    @Test
    fun speakersGatherAroundTheScreen() {
        val design =
            empty
                .with(Television.forWall(wall))
                .with(Speakers.forWall(wall), "soundbar")
                .with(Speakers.forWall(wall, SpeakerStyle.BOOKSHELF), "bookshelf")
                .with(Speakers.forWall(wall, SpeakerStyle.TOWERS), "towers")
        val screen = design.screen

        assertTrue(design.speakers("soundbar").top < screen.bottom)
        assertEquals(screen.middle, design.speakers("bookshelf").middle)
        assertEquals(Length.Zero, design.speakers("towers").bottom)
        for (id in listOf("bookshelf", "towers")) {
            val (first, second) = design.speakers(id).lefts
            assertTrue(first + design.speakers(id).speakerWidth < screen.left, id)
            assertTrue(second > screen.right, id)
        }
        assertEquals(emptyList(), design.validate())
    }

    @Test
    fun towersStandClearOfTheFireplace() {
        val design =
            empty
                .copy(openings = listOf(fireplace))
                .with(Mantel.of(MantelStyle.SURROUND))
                .with(Television.forWall(wall))
                .with(Speakers.forWall(wall, SpeakerStyle.TOWERS))

        assertEquals(emptyList(), design.validate())
    }

    @Test
    fun anOutletBehindTheScreenIsFineButAWindowIsNot() {
        val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(70), bottom = Length.inches(40))
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(54))
        val hung = empty.with(Television.forWall(wall))

        assertEquals(emptyList(), hung.copy(openings = listOf(outlet)).validate())
        assertEquals(
            listOf(DesignProblem.LayerCrossesOpening(television, window.id)),
            hung.copy(openings = listOf(window)).validate(),
        )
    }

    @Test
    fun aBiggerScreenKeepsItsCentreAndHasToFitTheWall() {
        val design = empty.with(Television.forWall(wall))

        assertEquals(design.screen.centre, design.screen.withScreen(Length.inches(75)).centre)
        assertTrue(design.allows(television, Measurement.SCREEN_SIZE, Length.inches(98)))
        assertFalse(design.allows(television, Measurement.SCREEN_SIZE, Length.inches(170)))
    }

    @Test
    fun onANarrowWallTheScreenIsSmaller() {
        val narrow = Wall(Length.feetAndInches(4), Length.feetAndInches(8))
        val screen = WallDesign(narrow, emptyList(), UnitSystem.IMPERIAL).with(Television.forWall(narrow)).screen

        assertTrue(screen.left >= Length.Zero && screen.right <= narrow.width)
    }
}
