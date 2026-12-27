package io.github.jacobpeterson.trimlab.data

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.PhotoLight
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.trim.ArtArrangement
import io.github.jacobpeterson.trimlab.model.trim.ArtPicture
import io.github.jacobpeterson.trimlab.model.trim.Balance
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.FrameOffsets
import io.github.jacobpeterson.trimlab.model.trim.GridPanel
import io.github.jacobpeterson.trimlab.model.trim.Hanging
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.Mirror
import io.github.jacobpeterson.trimlab.model.trim.MirrorShape
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.SconceStyle
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.Slats
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.VaseStems
import io.github.jacobpeterson.trimlab.model.trim.VaseStyle
import io.github.jacobpeterson.trimlab.model.trim.WallArt
import io.github.jacobpeterson.trimlab.model.trim.WideColumn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesignDocumentTest {
    private val wall = Wall(Length.feetAndInches(12, 3), Length.feetAndInches(8, 1))
    private val navy = Rgb(0x2C3A4F)

    private val everything =
        WallDesign(
            wall = wall,
            layers =
                listOf(
                    Baseboard(Length.inches(5, 1, 4), Profile.ROUNDED),
                    ChairRail(Length.inches(34), Length.inches(3)),
                    Crown(Length.inches(4, 5, 8)),
                    Casing(Length.inches(2, 1, 2), Profile.BEVELED),
                    PictureFrame(
                        3,
                        Length.inches(4),
                        Length.inches(3),
                        Length.inches(5),
                        Length.inches(6),
                        Length.inches(1, 1, 4),
                        upperRowHeights = listOf(Length.inches(14)),
                        offsets = FrameOffsets(Length.inches(1), Length.inches(2), Length.inches(3), Length.inches(4)),
                        wideColumn = WideColumn(1, Length.inches(40)),
                        innerBoxGap = Length.inches(2),
                    ),
                    BoardAndBatten(
                        Length.inches(2, 1, 2),
                        Length.inches(16),
                        Length.inches(60),
                        Length.inches(1, 1, 2),
                        top = Length.inches(70),
                    ),
                    BeadBoard(
                        Length.inches(2),
                        Length.inches(4),
                        Length.inches(1, 1, 2),
                        Region.FULL_HEIGHT,
                        top = Length.inches(40),
                    ),
                    Slats(Length.inches(1), Length.inches(0, 1, 2), Region.ABOVE_RAIL, top = Length.inches(44)),
                    GridPanel(
                        Length.inches(3),
                        Length.inches(18),
                        Length.inches(24),
                        Region.BELOW_RAIL,
                        top = Length.inches(50),
                    ),
                    Shiplap(Length.inches(5, 1, 2), Length.inches(0, 1, 8), Balance.TOP, Region.ABOVE_RAIL),
                    Mantel.of(MantelStyle.BEAM, Profile.ROUNDED).copy(shelfDepth = Length.inches(9)),
                    Shelves(
                        count = 3,
                        left = Length.Zero,
                        bottom = Length.inches(40),
                        width = Length.inches(30),
                        gap = Length.inches(11),
                        thickness = Length.inches(2),
                        depth = Length.inches(8),
                    ),
                    BuiltIn(
                        style = BuiltInStyle.BOOKCASE,
                        left = Length.inches(3),
                        width = Length.inches(60),
                        height = Length.inches(90),
                        cabinetHeight = Length.inches(30),
                        bays = 3,
                        shelves = 4,
                        cabinetDepth = Length.inches(18),
                        shelfDepth = Length.inches(10),
                        contents = ShelfContents.BOOKS,
                    ),
                    Television(Length.inches(75), Length.inches(30), Length.inches(28)),
                    Speakers(
                        SpeakerStyle.TOWERS,
                        left = Length.inches(12),
                        bottom = Length.Zero,
                        speakerWidth = Length.inches(8),
                        height = Length.inches(38),
                        gap = Length.inches(90),
                    ),
                    WallArt(
                        ArtPicture.BOTANICAL,
                        Hanging(
                            ArtArrangement.TRIO,
                            left = Length.inches(20),
                            bottom = Length.inches(50),
                            frameWidth = Length.inches(16),
                            frameHeight = Length.inches(20),
                            gap = Length.inches(3),
                        ),
                    ),
                    Mirror.of(MirrorShape.ROUND, ArtArrangement.PAIR),
                    Sconces(
                        SconceStyle.GLOBE,
                        left = Length.inches(8),
                        bottom = Length.inches(55),
                        height = Length.inches(13),
                        gap = Length.inches(60),
                        isPair = false,
                    ),
                    Vase(
                        VaseStyle.BOTTLE,
                        VaseStems.PAMPAS,
                        left = Length.inches(70),
                        bottom = Length.inches(42),
                        vaseHeight = Length.inches(11),
                    ),
                ).mapIndexed { index, spec ->
                    TrimLayer(
                        LayerId("layer-$index"),
                        spec,
                        if (spec is Slats) Wood.WALNUT else Finish.Painted(navy, Sheen.SATIN),
                        overPhoto =
                            index > 0,
                    )
                },
            units = UnitSystem.METRIC,
            wallColor = Rgb(0x95978A),
            lowerWallColor = Rgb(0x54504A),
            wallSheen = Sheen.FLAT,
            openings =
                listOf(
                    Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(12), color = navy, overPhoto = true),
                    Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(80), height = Length.inches(40)),
                    Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(60), bottom = Length.inches(14)),
                ),
            wallOverPhoto = true,
            photoLight = PhotoLight.RIGHT,
            wallFinish = WallFinish.LIMEWASH,
            lowerWallFinish = WallFinish.TRELLIS,
        )

    @Test
    fun everyPartOfADesignComesBackAsItWent() {
        assertEquals(everything, designFromDocument(everything.toDocument()))
    }

    @Test
    fun aDesignSavedBeforeWoodFinishesIsStillPainted() {
        val before = everything.toDocument().replace(Regex(""","wood":(null|"[A-Z_]+")"""), "")
        assertFalse("wood" in before)

        val finishes = designFromDocument(before)!!.layers.map { it.finish }

        assertTrue(finishes.all { it is Finish.Painted })
        assertEquals(Finish.Painted(navy, Sheen.SATIN), finishes.first())
    }

    @Test
    fun aDesignSavedBeforeWallFinishesHasPaintedWalls() {
        val before = everything.toDocument().replace(Regex(""","(w|lowerW)allFinish":"[A-Z]+""""), "")
        assertFalse("allFinish" in before)

        val design = designFromDocument(before)!!

        assertEquals(WallFinish.PAINT, design.wallFinish)
        assertEquals(WallFinish.PAINT, design.lowerWallFinish)
    }

    @Test
    fun aMirrorSavedAsWallArtOpensAsAMirror() {
        val mirror = Mirror.of(MirrorShape.ARCHED)
        val design = everything.copy(layers = listOf(TrimLayer(LayerId("wall-art"), mirror, Wood.WALNUT)))
        val saved = design.toDocument()

        assertTrue("\"wall-art\"" in saved && "\"ARCHED_MIRROR\"" in saved)
        assertEquals(design, designFromDocument(saved))
    }

    @Test
    fun aFireplaceKeepsItsTileWidth() {
        val fireplace =
            Opening(
                OpeningId("fireplace"),
                OpeningKind.FIREPLACE,
                Length.inches(48),
                tileWidth = Length.inches(9),
                borderFinish = WallFinish.FIELDSTONE,
            )
        val design = everything.copy(openings = listOf(fireplace))

        assertEquals(design, designFromDocument(design.toDocument()))
    }

    @Test
    fun aBareWallComesBack() {
        val bare = WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)

        assertEquals(bare, designFromDocument(bare.toDocument()))
    }

    @Test
    fun aDesignSavedBeforeThePhotoSwitchesShowsOnlyItsTrim() {
        val saved =
            everything.toDocument().replace(
                Regex(",\"(overPhoto|wallOverPhoto|photoLight)\":(true|false|\"RIGHT\")"),
                "",
            )

        val design = assertNotNull(designFromDocument(saved))

        assertTrue(design.layers.all { it.overPhoto })
        assertTrue(design.openings.none { it.overPhoto })
        assertFalse(design.wallOverPhoto)
        assertEquals(PhotoLight.AUTO, design.photoLight)
    }

    @Test
    fun boardAndBattenSavedBeforeItHadAHeightFillsTheWall() {
        val design = assertNotNull(designFromDocument(everything.toDocument().replace(Regex(",\"top\":\\d+"), "")))

        assertNull(design.layers.firstNotNullOf { it.spec as? BoardAndBatten }.top)
    }

    @Test
    fun somethingThatIsNotADesignReadsAsNothing() {
        assertNull(designFromDocument("not json"))
        assertNull(designFromDocument("{}"))
        assertNull(designFromDocument(everything.toDocument().replace("\"baseboard\"", "\"wainscot\"")))
    }

    @Test
    fun aDesignFromANewerVersionReadsAsNothing() {
        assertNull(designFromDocument(everything.toDocument().replace("\"version\":1", "\"version\":2")))
    }
}
