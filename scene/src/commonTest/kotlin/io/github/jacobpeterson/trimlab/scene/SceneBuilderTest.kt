package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.layout.layout
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.LowerWall
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.scene.SceneElement.Bevel
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Label
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SceneBuilderTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val wallBounds = Rect(Length.Zero, Length.Zero, wall.width, wall.height)
    private val paint = Rgb(0xD0D0D0)
    private val trim = Rgb(0x808080)
    private val builder = SceneBuilder()

    private fun layer(id: String, spec: TrimSpec) = TrimLayer(LayerId(id), spec, trim)

    private fun scene(vararg layers: TrimLayer, wall: Wall = this.wall) =
        builder.build(WallDesign(wall, layers.toList(), UnitSystem.IMPERIAL).layout(), wallColor = paint)

    private fun run(bottom: Length, top: Length) = Rect(Length.Zero, bottom, wall.width, top)

    private val wallLabels = listOf(
        Label(Point(Length.Zero, Length.Zero), Axis.HORIZONTAL, wall.width, Dimension.WallWidth),
        Label(Point(wall.width, Length.Zero), Axis.VERTICAL, wall.height, Dimension.WallHeight),
    )

    @Test
    fun anEmptyWallIsPaintedAndDimensioned() {
        val scene = scene()

        assertEquals(wallBounds, scene.bounds)
        assertEquals(listOf(Fill(wallBounds, paint)) + wallLabels, scene.elements)
    }

    @Test
    fun aLowerWallIsPaintedOverTheWallUpToItsTop() {
        val navy = Rgb(0x2C3A4F)
        val scene = builder.build(Layout(wall, emptyList()), wallColor = paint, lowerWall = LowerWall(Length.inches(30), navy))

        assertEquals(
            listOf(Fill(wallBounds, paint), Fill(Rect(Length.Zero, Length.Zero, wall.width, Length.inches(30)), navy)),
            scene.elements.take(2),
        )
    }

    @Test
    fun defaultWallColourIsUsedWhenNoneIsGiven() {
        val scene = SceneBuilder().build(Layout(wall, emptyList()))

        assertEquals(Fill(wallBounds, WallDesign.DefaultWallColor), scene.elements.first())
    }

    @Test
    fun flatTrimIsASingleFill() {
        val scene = scene(layer("base", Baseboard(Length.inches(5), Profile.FLAT)))

        assertEquals(Fill(run(Length.Zero, Length.inches(5)), trim), scene.elements[1])
    }

    @Test
    fun shapedTrimIsABevelInItsOwnColour() {
        val scene = scene(layer("base", Baseboard(Length.inches(6), Profile.BEVELED)))

        assertEquals(
            Bevel(
                run(Length.Zero, Length.inches(6)),
                edge = Length.inches(1, 1, 2),
                light = trim.toward(White, SceneBuilder.LIGHT_PERCENT),
                mid = trim,
                dark = trim.toward(Black, SceneBuilder.DARK_PERCENT),
            ),
            scene.elements[1],
        )
    }

    @Test
    fun profileSetsTheBevelDepth() {
        fun edgeFor(profile: Profile): Length {
            val element = scene(layer("base", Baseboard(Length.inches(6), profile))).elements[1]
            return assertIs<Bevel>(element).edge
        }

        assertEquals(Length.inches(1, 1, 2), edgeFor(Profile.BEVELED))
        assertEquals(Length.inches(2), edgeFor(Profile.ROUNDED))
        assertEquals(Length.inches(1), edgeFor(Profile.COLONIAL))
    }

    @Test
    fun trimTooThinToBevelIsFilled() {
        val sliver = Wall(width = Length.inches(10), height = Length(2))
        val scene = scene(layer("base", Baseboard(Length(2), Profile.BEVELED)), wall = sliver)

        assertIs<Fill>(scene.elements[1])
    }

    @Test
    fun wallThenTrimThenLabelsInLayerOrder() {
        val scene = scene(
            layer("base", Baseboard(Length.inches(5))),
            layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))),
        )

        assertEquals(
            listOf(
                Fill(wallBounds, paint),
                Fill(run(Length.Zero, Length.inches(5)), trim),
                Fill(run(Length.inches(30, 1, 2), Length.inches(33, 1, 2)), trim),
            ) + wallLabels + listOf(
                Label(Point(Length.Zero, Length.Zero), Axis.VERTICAL, Length.inches(5), Dimension.Of(LayerId("base"), Measurement.BASEBOARD_HEIGHT)),
                Label(Point(Length.Zero, Length.Zero), Axis.VERTICAL, Length.inches(32), Dimension.Of(LayerId("rail"), Measurement.RAIL_CENTER_HEIGHT)),
            ),
            scene.elements,
        )
    }

    @Test
    fun eachPieceIsListedUnderItsLayerInLayerOrder() {
        val scene = scene(
            layer("base", Baseboard(Length.inches(5))),
            layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))),
        )

        assertEquals(
            listOf(
                ScenePiece(LayerId("base"), run(Length.Zero, Length.inches(5))),
                ScenePiece(LayerId("rail"), run(Length.inches(30, 1, 2), Length.inches(33, 1, 2))),
            ),
            scene.pieces,
        )
    }

    @Test
    fun labelsMeasureOnlyWhatIsOnTheWall() {
        val scene = scene(
            layer("base", Baseboard(Length.feetAndInches(9))),
            layer("rail", ChairRail(centerHeight = Length.feetAndInches(8), railHeight = Length.inches(4))),
        )

        assertEquals(
            listOf(wall.height, wall.height),
            scene.elements.filterIsInstance<Label>().drop(wallLabels.size).map { it.value },
        )
    }

    @Test
    fun aChairRailHasAHeightHandleThatKeepsItBetweenTheBaseboardAndTheCeiling() {
        val scene = scene(
            layer("base", Baseboard(Length.inches(5))),
            layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))),
        )

        assertEquals(
            listOf(
                Handle(
                    id = HandleId.ChairRailHeight(LayerId("rail")),
                    axis = Axis.VERTICAL,
                    at = Point(Length.feetAndInches(6), Length.inches(32)),
                    value = Length.inches(32),
                    range = Length.inches(6, 1, 2)..Length.inches(94, 1, 2),
                    rules = SnapRules(
                        Precision.Sixteenth,
                        listOf(
                            Guide.FromStandard(ChairRail.StandardCenterHeight, Length.inches(32)),
                            Guide.FromGeometry(Geometry.CENTRED, Length.inches(50, 1, 2)),
                        ),
                    ),
                ),
            ),
            scene.layerHandles,
        )
    }

    @Test
    fun withNoBaseboardTheRailCanComeDownToTheFloor() {
        val scene = scene(layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))))

        assertEquals(Length.inches(1, 1, 2), scene.layerHandles.single().range.start)
    }

    @Test
    fun theTallestBaseboardSetsTheRailsLowestHeight() {
        val scene = scene(
            layer("short", Baseboard(Length.inches(3))),
            layer("tall", Baseboard(Length.inches(7))),
            layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(4))),
        )

        assertEquals(Length.inches(9), scene.layerHandles.single().range.start)
    }

    @Test
    fun theHandleSnapsToTheGridItIsBuiltFor() {
        val rail = layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3)))
        val layout = WallDesign(wall, listOf(rail), UnitSystem.METRIC).layout()

        assertEquals(Precision.Millimetre, builder.build(layout, Precision.Millimetre).layerHandles.single().rules.grid)
    }

    @Test
    fun aDesignIsBuiltWithTheGridOfItsUnits() {
        val rail = layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3)))
        val design = WallDesign(wall, listOf(rail), UnitSystem.METRIC)

        assertEquals(builder.build(design.layout(), Precision.Millimetre), builder.build(design))
    }

    @Test
    fun oneThirdOfTheWallIsNoMagnetWhenTheRailCannotReachIt() {
        val scene = scene(
            layer("base", Baseboard(Length.inches(40))),
            layer("rail", ChairRail(centerHeight = Length.inches(48), railHeight = Length.inches(3))),
        )

        assertEquals(emptyList(), scene.layerHandles.single().rules.magnets.filterIsInstance<Guide.FromStandard>())
    }

    @Test
    fun theRailIsCentredBetweenTheBaseboardAndTheCrown() {
        val scene = scene(
            layer("base", Baseboard(Length.inches(4))),
            layer("crown", Crown(Length.inches(6))),
            layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))),
        )

        assertEquals(
            Guide.FromGeometry(Geometry.CENTRED, Length.inches(47)),
            scene.layerHandles.single().rules.magnets.filterIsInstance<Guide.FromGeometry>().single(),
        )
    }

    @Test
    fun aRailWithNoRoomBetweenBaseboardAndCeilingHasNoHandle() {
        val scene = scene(
            layer("base", Baseboard(Length.inches(95))),
            layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))),
        )

        assertEquals(emptyList(), scene.layerHandles)
    }

    @Test
    fun aRailWithNoHeightHasNoHandle() {
        val scene = scene(layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.Zero)))

        assertEquals(emptyList(), scene.layerHandles)
    }

    @Test
    fun aWallWithNoAreaDrawsNothing() {
        val flat = Wall(width = Length.Zero, height = Length.feetAndInches(8))

        assertEquals(emptyList(), scene(layer("base", Baseboard(Length.inches(5))), wall = flat).elements)
    }

    @Test
    fun aCrownIsDimensionedDownFromTheCeiling() {
        val scene = scene(layer("crown", Crown(Length.inches(3, 5, 8))))

        assertEquals(
            Label(Point(Length.Zero, Length.inches(92, 3, 8)), Axis.VERTICAL, Length.inches(3, 5, 8), Dimension.Of(LayerId("crown"), Measurement.CROWN_DROP)),
            scene.elements.filterIsInstance<Label>().last(),
        )
        assertEquals(emptyList(), scene.layerHandles)
    }

    @Test
    fun theCrownSetsTheRailsHighestHeight() {
        val scene = scene(
            layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))),
            layer("crown", Crown(Length.inches(7, 1, 4))),
        )

        assertEquals(Length.inches(87, 1, 4), scene.layerHandles.single().range.endInclusive)
    }
}
