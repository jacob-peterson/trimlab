package io.github.jacobpeterson.trimlab.cutlist

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import kotlin.test.Test
import kotlin.test.assertEquals

class OpeningCutsTest {
    private val door = Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(12))
    private val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(84))
    private val casing = Material(LayerId("casing"), Part.CASING_SIDE, Length.inches(2, 1, 2))

    private fun cuts(
        vararg layers: Pair<String, TrimSpec>,
        openings: List<Opening> = listOf(door, window),
    ) = WallDesign(
        Wall(Length.feetAndInches(12), Length.feetAndInches(8)),
        layers.map { (id, spec) -> TrimLayer(LayerId(id), spec, TrimLayer.DefaultColor) },
        UnitSystem.IMPERIAL,
        openings = openings,
    ).cutList().cuts

    @Test
    fun aRunSplitByADoorIsCutAsTwoSquarePiecesThatButtIntoTheCasing() {
        val base = Material(LayerId("base"), Part.RUN, Length.inches(4))

        assertEquals(
            listOf(
                Cut(base, Length.inches(9, 1, 2), 1, EndCut.SQUARE),
                Cut(base, Length.inches(93, 1, 2), 1, EndCut.SQUARE),
            ),
            cuts("base" to Baseboard(Length.inches(4)), "casing" to Casing(Length.inches(2, 1, 2)))
                .filter { it.material == base },
        )
    }

    @Test
    fun doorLegsRunFromTheFloorToTheLongPointOfTheHeadMiter() {
        assertEquals(
            listOf(
                Cut(casing, Length.inches(82, 1, 2), 2, EndCut.MITER_AND_SQUARE),
                Cut(casing, Length.inches(41), 1, EndCut.MITER),
            ),
            cuts("casing" to Casing(Length.inches(2, 1, 2)), openings = listOf(door)),
        )
    }

    @Test
    fun aDoorPartlyOffTheWallIsStillCasedWhole() {
        val base = Material(LayerId("base"), Part.RUN, Length.inches(4))
        val trim = arrayOf("base" to Baseboard(Length.inches(4)), "casing" to Casing(Length.inches(2, 1, 2)))
        val whole = cuts(*trim, openings = listOf(door)).filter { it.material == casing }

        listOf(-Length.inches(20), Length.inches(128)).forEach { left ->
            val cutOff = cuts(*trim, openings = listOf(door.copy(left = left)))

            assertEquals(whole, cutOff.filter { it.material == casing })
            assertEquals(
                listOf(Length.inches(144 - 16) - Length.inches(2, 1, 2)),
                cutOff.filter { it.material == base }.map { it.length },
            )
        }
    }

    @Test
    fun aWindowIsFourMiteredPiecesFromTheSameStock() {
        assertEquals(
            listOf(
                Cut(casing, Length.inches(53), 2, EndCut.MITER),
                Cut(casing, Length.inches(41), 2, EndCut.MITER),
            ),
            cuts("casing" to Casing(Length.inches(2, 1, 2)), openings = listOf(window)),
        )
    }

    @Test
    fun aShiplapBoardAcrossAWindowSillCarriesItsNotch() {
        val board = Material(LayerId("shiplap"), Part.BOARD, Length.inches(8))

        val notched = cuts("shiplap" to Shiplap(Length.inches(8), Length.Zero)).filter { it.notches.isNotEmpty() }

        assertEquals(
            listOf(
                Cut(
                    board,
                    Length.inches(96),
                    1,
                    EndCut.SQUARE,
                    listOf(Notch(Length.inches(36), Length.inches(36), Length.inches(4))),
                ),
                Cut(
                    board,
                    Length.inches(144),
                    1,
                    EndCut.SQUARE,
                    listOf(Notch(Length.inches(84), Length.inches(36), Length.inches(4))),
                ),
            ),
            notched,
        )
    }

    @Test
    fun aBeadBoardBesideAWindowCarriesItsNotchMeasuredFromTheFloor() {
        val spec = BeadBoard(Length.inches(2), Length.inches(8), Length.inches(1), Region.FULL_HEIGHT)
        val board = Material(LayerId("bead"), Part.BEADED_BOARD, Length.inches(8))

        assertEquals(
            listOf(
                Cut(
                    board,
                    Length.inches(95),
                    1,
                    EndCut.SQUARE,
                    listOf(Notch(Length.inches(36), Length.inches(48), Length.inches(4))),
                ),
            ),
            cuts("bead" to spec, openings = listOf(window)).filter { it.notches.isNotEmpty() },
        )
    }
}
