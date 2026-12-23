package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import kotlin.test.Test
import kotlin.test.assertEquals

class LayoutEngineTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val white = Rgb(0xFFFFFF)

    private fun layer(
        id: String,
        spec: TrimSpec,
    ) = TrimLayer(LayerId(id), spec, white)

    private fun design(
        vararg layers: TrimLayer,
        wall: Wall = this.wall,
        openings: List<Opening> = emptyList(),
    ) = WallDesign(wall, layers.toList(), UnitSystem.IMPERIAL, openings = openings)

    private fun opening(
        kind: OpeningKind,
        left: Length,
    ) = Opening(OpeningId(kind.name), kind, left)

    private fun run(
        bottom: Length,
        top: Length,
    ) = Rect(Length.Zero, bottom, wall.width, top)

    @Test
    fun anEmptyWallHasNoPieces() {
        val layout = design().layout()

        assertEquals(Layout(wall, emptyList()), layout)
        assertEquals(Rect(Length.Zero, Length.Zero, wall.width, wall.height), layout.bounds)
    }

    @Test
    fun baseboardRunsAlongTheFloor() {
        val base = layer("base", Baseboard(Length.inches(5, 1, 4)))

        assertEquals(
            listOf(Piece(base, run(Length.Zero, Length.inches(5, 1, 4)))),
            design(base).layout().pieces,
        )
    }

    @Test
    fun chairRailSitsAroundItsCentreHeight() {
        val rail = layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3)))

        assertEquals(
            listOf(Piece(rail, run(Length.inches(30, 1, 2), Length.inches(33, 1, 2)))),
            design(rail).layout().pieces,
        )
    }

    @Test
    fun piecesKeepTheLayerOrder() {
        val rail = layer("rail", ChairRail.forWall(wall, Length.inches(3)))
        val base = layer("base", Baseboard(Length.inches(5)))

        assertEquals(listOf(LayerId("rail"), LayerId("base")), design(rail, base).layout().pieces.map { it.layer.id })
    }

    @Test
    fun everyRunSpansTheWallWidthExactly() {
        val oddWall = Wall(width = Length(1_000_003), height = Length.feetAndInches(8))
        val design =
            design(
                layer("base", Baseboard(Length.inches(5))),
                layer("rail", ChairRail.forWall(oddWall, Length.inches(3))),
                wall = oddWall,
            )

        design.layout().pieces.forEach {
            assertEquals(Length.Zero, it.bounds.left)
            assertEquals(oddWall.width, it.bounds.width)
        }
    }

    @Test
    fun trimPastTheWallIsCutBackToIt() {
        val base = layer("base", Baseboard(Length.feetAndInches(9)))
        val rail = layer("rail", ChairRail(centerHeight = Length.feetAndInches(8), railHeight = Length.inches(4)))

        assertEquals(
            listOf(
                Piece(base, run(Length.Zero, wall.height)),
                Piece(rail, run(wall.height - Length.inches(2), wall.height)),
            ),
            design(base, rail).layout().pieces,
        )
    }

    @Test
    fun railDippingBelowTheFloorIsCutBackToIt() {
        val rail = layer("rail", ChairRail(centerHeight = Length.inches(1), railHeight = Length.inches(4)))

        assertEquals(listOf(Piece(rail, run(Length.Zero, Length.inches(3)))), design(rail).layout().pieces)
    }

    @Test
    fun trimWithNoAreaOnTheWallIsDropped() {
        val design =
            design(
                layer("flat", Baseboard(Length.Zero)),
                layer("thin", ChairRail(centerHeight = Length.inches(30), railHeight = Length.Zero)),
                layer("above", ChairRail(centerHeight = Length.feetAndInches(10), railHeight = Length.inches(3))),
                layer("below", ChairRail(centerHeight = -Length.inches(5), railHeight = Length.inches(3))),
            )

        assertEquals(emptyList(), design.layout().pieces)
    }

    @Test
    fun aWallWithNoSizeHasNoPiecesAndDoesNotThrow() {
        val flat = Wall(width = Length.Zero, height = Length.feetAndInches(8))

        assertEquals(emptyList(), design(layer("base", Baseboard(Length.inches(5))), wall = flat).layout().pieces)
    }

    @Test
    fun crownRunsAlongTheCeiling() {
        val crown = layer("crown", Crown(Length.inches(3, 5, 8)))

        assertEquals(
            listOf(Piece(crown, run(Length.inches(92, 3, 8), wall.height))),
            design(crown).layout().pieces,
        )
    }

    @Test
    fun crownFollowsTheCeilingWhenTheWallGrows() {
        val crown = layer("crown", Crown(Length.inches(3, 5, 8)))
        val tall = wall.copy(height = Length.feetAndInches(10))

        assertEquals(
            Rect(Length.Zero, Length.inches(116, 3, 8), wall.width, tall.height),
            design(crown, wall = tall)
                .layout()
                .pieces
                .single()
                .bounds,
        )
    }

    @Test
    fun baseboardStopsAtEachSideOfADoor() {
        val base = layer("base", Baseboard(Length.inches(5, 1, 4)))
        val door = opening(OpeningKind.DOOR, Length.inches(24))

        assertEquals(
            listOf(
                Piece(base, Rect(Length.Zero, Length.Zero, Length.inches(24), Length.inches(5, 1, 4))),
                Piece(base, Rect(Length.inches(60), Length.Zero, wall.width, Length.inches(5, 1, 4))),
            ),
            design(base, openings = listOf(door)).layout().pieces,
        )
    }

    @Test
    fun baseboardStartsPastADoorInTheCorner() {
        val base = layer("base", Baseboard(Length.inches(5, 1, 4)))
        val door = opening(OpeningKind.DOOR, Length.Zero)

        assertEquals(
            listOf(Piece(base, Rect(Length.inches(36), Length.Zero, wall.width, Length.inches(5, 1, 4)))),
            design(base, openings = listOf(door)).layout().pieces,
        )
    }

    @Test
    fun baseboardAndRailStopAtADoorway() {
        val base = layer("base", Baseboard(Length.inches(5)))
        val rail = layer("rail", ChairRail(Length.inches(32), Length.inches(3)))
        val doorway = opening(OpeningKind.DOORWAY, Length.inches(24))

        val pieces = design(base, rail, openings = listOf(doorway)).layout().pieces

        assertEquals(
            List(2) { listOf(Length.Zero to doorway.left, doorway.right to wall.width) }.flatten(),
            pieces.map { it.bounds.left to it.bounds.right },
        )
    }

    @Test
    fun baseboardRunsUnderWindowsAndPastOutlets() {
        val base = layer("base", Baseboard(Length.inches(5, 1, 4)))
        val openings =
            listOf(opening(OpeningKind.WINDOW, Length.inches(24)), opening(OpeningKind.OUTLET, Length.inches(90)))

        assertEquals(
            listOf(Piece(base, run(Length.Zero, Length.inches(5, 1, 4)))),
            design(base, openings = openings).layout().pieces,
        )
    }

    @Test
    fun chairRailStopsAtDoorsAndWindows() {
        val rail = layer("rail", ChairRail(centerHeight = Length.inches(36), railHeight = Length.inches(3)))
        val door = opening(OpeningKind.DOOR, Length.inches(6))
        val window = opening(OpeningKind.WINDOW, Length.inches(72))

        assertEquals(
            listOf(
                Piece(rail, Rect(Length.Zero, Length.inches(34, 1, 2), Length.inches(6), Length.inches(37, 1, 2))),
                Piece(
                    rail,
                    Rect(Length.inches(42), Length.inches(34, 1, 2), Length.inches(72), Length.inches(37, 1, 2)),
                ),
                Piece(rail, Rect(Length.inches(108), Length.inches(34, 1, 2), wall.width, Length.inches(37, 1, 2))),
            ),
            design(rail, openings = listOf(door, window)).layout().pieces,
        )
    }

    @Test
    fun chairRailRunsUnderAHighWindowAndPastOutlets() {
        val rail = layer("rail", ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3)))
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(24), bottom = Length.inches(40))
        val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(90), bottom = Length.inches(31))

        assertEquals(
            listOf(Piece(rail, run(Length.inches(30, 1, 2), Length.inches(33, 1, 2)))),
            design(rail, openings = listOf(window, outlet)).layout().pieces,
        )
    }

    @Test
    fun crownPassesOverADoorThatReachesIt() {
        val crown = layer("crown", Crown(Length.inches(3, 5, 8)))
        val door = Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(24), height = wall.height)

        assertEquals(
            listOf(Piece(crown, run(Length.inches(92, 3, 8), wall.height))),
            design(crown, openings = listOf(door)).layout().pieces,
        )
    }

    @Test
    fun casingGoesUpADoorAndAcrossItsHead() {
        val casing = layer("casing", Casing(Length.inches(2, 1, 2)))
        val door = opening(OpeningKind.DOOR, Length.inches(24))

        assertEquals(
            listOf(
                Piece(
                    casing,
                    Rect(Length.inches(21, 1, 2), Length.Zero, Length.inches(24), Length.inches(82, 1, 2)),
                    Part.CASING_LEG,
                ),
                Piece(
                    casing,
                    Rect(Length.inches(60), Length.Zero, Length.inches(62, 1, 2), Length.inches(82, 1, 2)),
                    Part.CASING_LEG,
                    mirrored = true,
                ),
                Piece(
                    casing,
                    Rect(Length.inches(21, 1, 2), Length.inches(80), Length.inches(62, 1, 2), Length.inches(82, 1, 2)),
                    Part.CASING_HEAD,
                ),
            ),
            design(casing, openings = listOf(door)).layout().pieces,
        )
    }

    @Test
    fun casingFramesAWindowOnAllFourSidesAndSkipsOutlets() {
        val casing = layer("casing", Casing(Length.inches(2)))
        val window = opening(OpeningKind.WINDOW, Length.inches(24))
        val outlet = opening(OpeningKind.OUTLET, Length.inches(90))
        val left = Length.inches(22)
        val right = Length.inches(62)

        assertEquals(
            listOf(
                Piece(casing, Rect(left, Length.inches(34), Length.inches(24), Length.inches(86)), Part.CASING_SIDE),
                Piece(
                    casing,
                    Rect(Length.inches(60), Length.inches(34), right, Length.inches(86)),
                    Part.CASING_SIDE,
                    mirrored = true,
                ),
                Piece(casing, Rect(left, Length.inches(84), right, Length.inches(86)), Part.CASING_HEAD),
                Piece(casing, Rect(left, Length.inches(34), right, Length.inches(36)), Part.CASING_SILL),
            ),
            design(casing, openings = listOf(window, outlet)).layout().pieces,
        )
    }

    @Test
    fun casingStopsAtTheEndOfTheWall() {
        val casing = layer("casing", Casing(Length.inches(2)))
        val door = opening(OpeningKind.DOOR, Length.Zero)

        assertEquals(
            listOf(
                Piece(
                    casing,
                    Rect(Length.inches(36), Length.Zero, Length.inches(38), Length.inches(82)),
                    Part.CASING_LEG,
                    mirrored = true,
                ),
                Piece(
                    casing,
                    Rect(Length.Zero, Length.inches(80), Length.inches(38), Length.inches(82)),
                    Part.CASING_HEAD,
                    uncut = Rect(-Length.inches(2), Length.inches(80), Length.inches(38), Length.inches(82)),
                ),
            ),
            design(casing, openings = listOf(door)).layout().pieces,
        )
    }

    @Test
    fun runsStopAtTheOutsideOfTheCasing() {
        val base = layer("base", Baseboard(Length.inches(4)))
        val rail = layer("rail", ChairRail(centerHeight = Length.inches(33), railHeight = Length.inches(2)))
        val casing = layer("casing", Casing(Length.inches(3)))
        val door = opening(OpeningKind.DOOR, Length.inches(12))
        val window = opening(OpeningKind.WINDOW, Length.inches(84))

        val pieces = design(base, rail, casing, openings = listOf(door, window)).layout().pieces

        assertEquals(
            listOf(
                Rect(Length.Zero, Length.Zero, Length.inches(9), Length.inches(4)),
                Rect(Length.inches(51), Length.Zero, wall.width, Length.inches(4)),
            ),
            pieces.filter { it.layer == base }.map { it.bounds },
        )
        assertEquals(
            listOf(
                Rect(Length.Zero, Length.inches(32), Length.inches(9), Length.inches(34)),
                Rect(Length.inches(51), Length.inches(32), Length.inches(81), Length.inches(34)),
                Rect(Length.inches(123), Length.inches(32), wall.width, Length.inches(34)),
            ),
            pieces.filter { it.layer == rail }.map { it.bounds },
        )
    }
}
