package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.layout.layout
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.LowerWall
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.SectionPoint
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.scene.SceneElement.Around
import io.github.jacobpeterson.trimlab.scene.SceneElement.CastShadow
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Floor
import io.github.jacobpeterson.trimlab.scene.SceneElement.Light
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line
import io.github.jacobpeterson.trimlab.scene.SceneElement.Molding
import io.github.jacobpeterson.trimlab.scene.SceneElement.Shadow
import io.github.jacobpeterson.trimlab.scene.handles.Geometry
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.handles.SnapRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SceneBuilderTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val wallBounds = Rect(Length.Zero, Length.Zero, wall.width, wall.height)
    private val paint = Rgb(0xD0D0D0)
    private val trim = Rgb(0x808080)
    private val builder = SceneBuilder()

    private fun layer(
        id: String,
        spec: TrimSpec,
    ) = TrimLayer(LayerId(id), spec, trim)

    private fun scene(
        vararg layers: TrimLayer,
        wall: Wall = this.wall,
    ) = builder.build(WallDesign(wall, layers.toList(), UnitSystem.IMPERIAL).layout(), wallColor = paint)

    private fun run(
        bottom: Length,
        top: Length,
    ) = Rect(Length.Zero, bottom, wall.width, top)

    private fun floorUnder(width: Length) =
        Floor(
            left = Length.Zero,
            right = width,
            level = Length.Zero,
            seams = (1..(width.ticks - 1) / SceneBuilder.FloorBoard.ticks).map { SceneBuilder.FloorBoard * it.toInt() },
            back = SceneBuilder.FloorColor.toward(Black, SceneBuilder.FLOOR_BACK_SHADE),
            front = SceneBuilder.FloorColor,
            seam = SceneBuilder.FloorColor.toward(Black, SceneBuilder.FLOOR_SEAM_SHADE),
        )

    @Test
    fun everythingGoesOverAPhotoUntilItIsSwitchedOff() {
        val base = layer("base", Baseboard(Length.inches(5)))
        val rail = layer("rail", ChairRail(Length.inches(32), Length.inches(3)))
        val door = Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(12))
        val design = WallDesign(wall, listOf(base, rail), UnitSystem.IMPERIAL, openings = listOf(door))

        fun overPhoto(design: WallDesign) = builder.build(design).overPhoto().elements

        val trimAlone =
            overPhoto(design.copy(wallOverPhoto = false, openings = listOf(door.copy(overPhoto = false))))
        assertEquals(4, trimAlone.count { it is Molding })
        assertTrue(trimAlone.none { it is Fill })
        val everything = overPhoto(design)
        assertEquals(Fill(wallBounds, WallDesign.DefaultWallColor.underRoomLight()), everything.first())
        assertEquals(4, everything.count { it is Molding })
        assertTrue(everything.containsAll(door.drawn()))
        assertEquals(
            emptyList(),
            overPhoto(
                design.copy(
                    layers = listOf(base.copy(overPhoto = false)),
                    openings = emptyList(),
                    wallOverPhoto = false,
                ),
            ),
        )
        assertEquals(
            design.copy(wallOverPhoto = false).let { builder.build(it).elements },
            builder.build(design).elements,
        )
    }

    @Test
    fun wallPaintOnAPhotoLeavesOutADoorway() {
        val doorway = Opening(OpeningId("doorway"), OpeningKind.DOORWAY, Length.inches(12))
        val design =
            WallDesign(wall, emptyList(), UnitSystem.IMPERIAL, openings = listOf(doorway))

        val painted = builder.build(design).overPhoto().elements

        val beyond = Rect(doorway.left, doorway.bottom, doorway.right, doorway.top)
        val wallPaint = Fill(wallBounds, WallDesign.DefaultWallColor.underRoomLight())
        assertEquals(listOf(Around(listOf(beyond), wallBounds, listOf(wallPaint))), painted)
    }

    @Test
    fun aFrameOnAPhotoIsMitredAndCastsAShadowAroundItsOpening() {
        val frame = PictureFrame.forWall(wall).copy(boxCount = 1, moldingWidth = Length.inches(2))

        val elements = scene(layer("frame", frame)).overPhoto().elements

        val strips = elements.filterIsInstance<Molding>()
        assertEquals(Edge.entries.toSet(), strips.map { it.from }.toSet())
        val top = strips.first { it.from == Edge.TOP }.corners
        assertEquals(Length.inches(2), top[1].x - top[0].x)
        assertEquals(Length.inches(2), top[0].y - top[1].y)
        val caster =
            elements
                .filterIsInstance<CastShadow>()
                .single()
                .casters
                .single()
        assertEquals(top[1], caster.hole?.let { Point(it.left, it.top) })
    }

    @Test
    fun theSideOfABattenTowardTheLightIsTheBrightOne() {
        val batten = Molding(emptyList(), Edge.LEFT, Rgb(0x808080), Sheen.SATIN, ridge)

        fun sides(light: LightDirection) = batten.stops(light).let { it.first().color.hex to it.last().color.hex }

        val (nearLeft, farRight) = sides(LightDirection.leaning(-1.0))
        assertTrue(nearLeft > farRight)
        assertEquals(farRight to nearLeft, sides(LightDirection.leaning(1.0)))
        assertEquals(sides(LightDirection.Above).first, sides(LightDirection.Above).second)
    }

    @Test
    fun shadeStopsRunInOrderAcrossEveryProfile() {
        for (profile in Profile.entries) {
            for (section in listOf(
                profile.crossSection,
                profile.baseboardSection,
                profile.crownSection,
                profile.casingSection,
            )) {
                val eased = section.withEasedEdges(Length.inches(2))
                val stops =
                    eased
                        .shadeStops(
                            Edge.TOP,
                            Rgb(0x808080),
                            Sheen.SATIN,
                            LightDirection.Above,
                        ).map { it.across }
                assertEquals(stops.sorted(), stops, "$profile")
                assertTrue(stops.all { it in 0f..1f }, "$profile")
            }
        }
    }

    @Test
    fun aThinDarkLineIsNeverLostWhenDrawnSmall() {
        val pale = Rgb(0xC8C8C8)
        val dark = Rgb(0x000000)
        val line =
            listOf(
                ShadeStop(0f, pale),
                ShadeStop(0.45f, pale),
                ShadeStop(0.45f, dark),
                ShadeStop(0.55f, dark),
                ShadeStop(0.55f, pale),
                ShadeStop(1f, pale),
            )

        for (pixels in listOf(1f, 2.5f, 4f, 7f)) {
            val drawn = line.averagedOver(pixels)
            assertTrue(drawn.any { it.color.hex < pale.hex }, "$pixels")
            assertEquals(0f to 1f, drawn.first().across to drawn.last().across)
        }
        assertEquals(line, line.averagedOver(400f))
    }

    private val ridge = listOf(SectionPoint(0.0, 0.0), SectionPoint(0.5, 0.5), SectionPoint(1.0, 0.0))

    private val room =
        listOf(
            floorUnder(wall.width),
            Line(
                Point(Length.Zero, wall.height),
                Point(wall.width, wall.height),
                paint.toward(Black, SceneBuilder.DARK_PERCENT),
            ),
        )

    @Test
    fun anEmptyWallIsPaintedAndLitFromAbove() {
        val scene = scene()

        assertEquals(wallBounds, scene.bounds)
        assertEquals(
            listOf(Fill(wallBounds, paint), Light(wallBounds, SceneBuilder.WALL_BRIGHTEN, SceneBuilder.WALL_DARKEN)) +
                room,
            scene.elements,
        )
    }

    @Test
    fun aFloorRunsUnderTheWallAndTheCeilingMeetsItAlongItsTopOverTheCrown() {
        val scene = scene(layer("crown", Crown(Length.inches(4))))
        val (floor, ceiling) = scene.elements.takeLast(2)

        assertEquals(floorUnder(wall.width), floor)
        assertIs<Line>(ceiling)
        assertEquals(wall.height, ceiling.start.y)
        assertEquals(wall.height, ceiling.end.y)
        assertEquals(wallBounds, scene.bounds)
    }

    @Test
    fun aLowerWallIsPaintedOverTheWallUpToItsTop() {
        val navy = Rgb(0x2C3A4F)
        val scene =
            builder.build(
                Layout(wall, emptyList()),
                wallColor = paint,
                lowerWall = LowerWall(Length.inches(30), navy),
            )

        assertEquals(
            listOf(
                Fill(wallBounds, paint),
                Fill(Rect(Length.Zero, Length.Zero, wall.width, Length.inches(30)), navy),
                Light(wallBounds, SceneBuilder.WALL_BRIGHTEN, SceneBuilder.WALL_DARKEN),
            ),
            scene.elements.take(3),
        )
    }

    @Test
    fun defaultWallColorIsUsedWhenNoneIsGiven() {
        val scene = SceneBuilder().build(Layout(wall, emptyList()))

        assertEquals(Fill(wallBounds, WallDesign.DefaultWallColor), scene.elements.first())
    }

    @Test
    fun flatTrimIsASingleFill() {
        val scene = scene(layer("base", Baseboard(Length.inches(5), Profile.FLAT)))

        assertEquals(Fill(run(Length.Zero, Length.inches(5)), trim), scene.overTheWall.first())
    }

    @Test
    fun shapedTrimIsBandedFromItsProfileOverASolidBase() {
        val scene = scene(layer("base", Baseboard(Length.inches(6), Profile.BEVELED)))

        val face = run(Length.Zero, Length.inches(6))
        val drawn = listOf(Fill(face, trim)) + Profile.BEVELED.baseboardSection.bands(face, Edge.TOP, trim)

        assertEquals(drawn, scene.overTheWall.take(drawn.size))
    }

    @Test
    fun trimTooThinToBandIsFilled() {
        val sliver = Wall(width = Length.inches(10), height = Length(2))
        val scene = scene(layer("base", Baseboard(Length(2), Profile.COLONIAL)), wall = sliver)

        val (base, bands) = scene.overTheWall.filterIsInstance<Fill>().let { it.first() to it.drop(1) }
        assertEquals(Length(2), base.rect.height)
        assertEquals(
            Length(2),
            bands
                .sumOf { it.rect.height.ticks }
                .let(::Length),
        )
    }

    @Test
    fun wallThenLightThenTrimInLayerOrderThenTheirShadows() {
        val scene =
            scene(
                layer("base", Baseboard(Length.inches(5), Profile.FLAT)),
                layer("rail", ChairRail(Length.inches(32), Length.inches(3), Profile.FLAT)),
            )

        assertEquals(
            listOf(
                Fill(wallBounds, paint),
                Light(wallBounds, SceneBuilder.WALL_BRIGHTEN, SceneBuilder.WALL_DARKEN),
                Fill(run(Length.Zero, Length.inches(5)), trim),
                Fill(run(Length.inches(30, 1, 2), Length.inches(33, 1, 2)), trim),
                Shadow(run(Length.inches(29, 3, 4), Length.inches(30, 1, 2)), SceneBuilder.RUN_SHADOW_OPACITY),
            ) + room,
            scene.elements,
        )
    }

    @Test
    fun eachPieceIsListedUnderItsLayerInLayerOrder() {
        val scene =
            scene(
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
    fun aChairRailHasAHeightHandleThatKeepsItBetweenTheBaseboardAndTheCeiling() {
        val scene =
            scene(
                layer("base", Baseboard(Length.inches(5))),
                layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))),
            )

        assertEquals(
            listOf(
                Handle(
                    id = HandleId.Of(LayerId("rail"), Measurement.RAIL_CENTER_HEIGHT),
                    axis = Axis.VERTICAL,
                    at = Point(Length.feetAndInches(6), Length.inches(32)),
                    value = Length.inches(32),
                    range = Length.inches(6, 1, 2)..Length.inches(94, 1, 2),
                    rules =
                        SnapRules(
                            Precision.Sixteenth,
                            listOf(
                                Guide.FromStandard(ChairRail.StandardCenterHeight, Length.inches(32)),
                                Guide.FromGeometry(Geometry.CENTRED, Length.inches(50, 1, 2)),
                            ),
                        ),
                ),
            ),
            scene.railHandles,
        )
    }

    @Test
    fun withNoBaseboardTheRailCanComeDownToTheFloor() {
        val scene = scene(layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))))

        assertEquals(
            Length.inches(1, 1, 2),
            scene.railHandles
                .single()
                .range.start,
        )
    }

    @Test
    fun theTallestBaseboardSetsTheRailsLowestHeight() {
        val scene =
            scene(
                layer("short", Baseboard(Length.inches(3))),
                layer("tall", Baseboard(Length.inches(7))),
                layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(4))),
            )

        assertEquals(
            Length.inches(9),
            scene.railHandles
                .single()
                .range.start,
        )
    }

    @Test
    fun theHandleSnapsToTheGridItIsBuiltFor() {
        val rail = layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3)))
        val layout = WallDesign(wall, listOf(rail), UnitSystem.METRIC).layout()

        assertEquals(
            Precision.Millimetre,
            builder
                .build(layout, Precision.Millimetre)
                .layerHandles
                .single()
                .rules.grid,
        )
    }

    @Test
    fun aDesignIsBuiltWithTheGridOfItsUnits() {
        val rail = layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3)))
        val design = WallDesign(wall, listOf(rail), UnitSystem.METRIC)

        assertEquals(builder.build(design.layout(), Precision.Millimetre), builder.build(design))
    }

    @Test
    fun oneThirdOfTheWallIsNoMagnetWhenTheRailCannotReachIt() {
        val scene =
            scene(
                layer("base", Baseboard(Length.inches(40))),
                layer("rail", ChairRail(centerHeight = Length.inches(48), railHeight = Length.inches(3))),
            )

        assertEquals(
            emptyList(),
            scene.railHandles
                .single()
                .rules.magnets
                .filterIsInstance<Guide.FromStandard>(),
        )
    }

    @Test
    fun theRailIsCentredBetweenTheBaseboardAndTheCrown() {
        val scene =
            scene(
                layer("base", Baseboard(Length.inches(4))),
                layer("crown", Crown(Length.inches(6))),
                layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))),
            )

        assertEquals(
            Guide.FromGeometry(Geometry.CENTRED, Length.inches(47)),
            scene.railHandles
                .single()
                .rules.magnets
                .filterIsInstance<Guide.FromGeometry>()
                .single(),
        )
    }

    @Test
    fun aRailWithNoRoomBetweenBaseboardAndCeilingHasNoHandle() {
        val scene =
            scene(
                layer("base", Baseboard(Length.inches(95))),
                layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))),
            )

        assertEquals(emptyList(), scene.railHandles)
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
    fun aCrownsOnlyHandleIsItsDrop() {
        val scene = scene(layer("crown", Crown(Length.inches(3, 5, 8))))

        assertEquals(listOf<HandleId>(HandleId.CrownDrop(LayerId("crown"))), scene.layerHandles.map { it.id })
    }

    @Test
    fun theCrownSetsTheRailsHighestHeight() {
        val scene =
            scene(
                layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))),
                layer("crown", Crown(Length.inches(7, 1, 4))),
            )

        assertEquals(
            Length.inches(87, 1, 4),
            scene.railHandles
                .single()
                .range.endInclusive,
        )
    }

    private val Scene.railHandles: List<Handle> get() =
        handles.filter {
            it.id.measurement ==
                Measurement.RAIL_CENTER_HEIGHT
        }

    @Test
    fun floorBoardsAreFiveInchesWideWithSeamsOnlyBetweenThem() {
        val floor = scene(wall = Wall(Length.inches(20), wall.height)).elements.filterIsInstance<Floor>().single()

        assertEquals(listOf(Length.inches(5), Length.inches(10), Length.inches(15)), floor.seams)
    }

    @Test
    fun theFloorIsShadedDarkerAtTheWallWithDarkerSeams() {
        val floor = scene().elements.filterIsInstance<Floor>().single()

        assertTrue(floor.back.level < floor.front.level)
        assertTrue(floor.seam.level < floor.back.level)
    }

    private val Rgb.level: Int get() = ((hex shr 16) and 0xFF) + ((hex shr 8) and 0xFF) + (hex and 0xFF)
}
