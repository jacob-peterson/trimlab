package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.DesignProblem.Side
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ValidationTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val white = Rgb(0xFFFFFF)

    private fun layer(
        id: String,
        spec: TrimSpec,
    ) = TrimLayer(LayerId(id), spec, white)

    private fun design(
        vararg layers: TrimLayer,
        wall: Wall = this.wall,
    ) = WallDesign(wall, layers.toList(), UnitSystem.IMPERIAL)

    @Test
    fun aSoundDesignHasNoProblems() {
        val design =
            design(
                layer("base", Baseboard(Length.inches(5, 1, 4))),
                layer("rail", ChairRail.forWall(wall, Length.inches(3))),
            )

        assertEquals(emptyList(), design.validate())
    }

    @Test
    fun aDesignWithNoLayersHasNoProblems() {
        assertEquals(emptyList(), design().validate())
    }

    @Test
    fun wallWithNoSizeIsReportedWithoutThrowing() {
        val flat = Wall(width = Length.Zero, height = -Length.inches(1))

        assertEquals(listOf(DesignProblem.WallSizeNotPositive(flat)), design(wall = flat).validate())
    }

    @Test
    fun baseboardTallerThanTheWallIsReported() {
        val design = design(layer("base", Baseboard(Length.feetAndInches(9))))

        assertEquals(
            listOf(DesignProblem.LayerOutOfBounds(LayerId("base"), Side.TOP, Length.feetAndInches(1))),
            design.validate(),
        )
    }

    @Test
    fun baseboardExactlyAsTallAsTheWallIsAllowed() {
        assertEquals(emptyList(), design(layer("base", Baseboard(wall.height))).validate())
    }

    @Test
    fun nonPositiveBaseboardHeightIsReportedOnce() {
        val design = design(layer("base", Baseboard(Length.Zero)))

        assertEquals(
            listOf(DesignProblem.MeasurementNotPositive(LayerId("base"), Measurement.BASEBOARD_HEIGHT)),
            design.validate(),
        )
    }

    @Test
    fun railAboveTheWallIsReported() {
        val rail = ChairRail(centerHeight = Length.feetAndInches(8), railHeight = Length.inches(4))
        val problems = design(layer("rail", rail)).validate()

        assertEquals(
            listOf(DesignProblem.LayerOutOfBounds(LayerId("rail"), Side.TOP, Length.inches(2))),
            problems,
        )
    }

    @Test
    fun railTouchingTheTopOfTheWallIsAllowed() {
        val rail = ChairRail(centerHeight = wall.height - Length.inches(2), railHeight = Length.inches(4))

        assertEquals(emptyList(), design(layer("rail", rail)).validate())
    }

    @Test
    fun railBelowTheFloorIsReported() {
        val rail = ChairRail(centerHeight = Length.inches(1), railHeight = Length.inches(4))
        val problems = design(layer("rail", rail)).validate()

        assertEquals(listOf(DesignProblem.LayerOutOfBounds(LayerId("rail"), Side.BOTTOM, Length.inches(1))), problems)
    }

    @Test
    fun nonPositiveRailMeasurementsAreReportedWithoutDerivedNoise() {
        val rail = ChairRail(centerHeight = Length.Zero, railHeight = -Length.inches(3))
        val problems = design(layer("rail", rail)).validate()

        assertEquals(
            listOf(
                DesignProblem.MeasurementNotPositive(LayerId("rail"), Measurement.RAIL_CENTER_HEIGHT),
                DesignProblem.MeasurementNotPositive(LayerId("rail"), Measurement.RAIL_HEIGHT),
            ),
            problems,
        )
    }

    @Test
    fun duplicateIdsAreReportedOncePerId() {
        val design =
            design(
                layer("a", Baseboard(Length.inches(5))),
                layer("a", Baseboard(Length.inches(6))),
                layer("a", Baseboard(Length.inches(7))),
                layer("b", Baseboard(Length.inches(5))),
            )

        assertEquals(listOf(DesignProblem.DuplicateLayerId(LayerId("a"))), design.validate())
    }

    @Test
    fun everyProblemIsReportedNotJustTheFirst() {
        val design =
            design(
                layer("base", Baseboard(Length.feetAndInches(9))),
                layer("rail", ChairRail(centerHeight = Length.feetAndInches(10), railHeight = Length.inches(3))),
            )

        val problems = design.validate()

        assertEquals(2, problems.size)
        assertEquals(listOf(LayerId("base"), LayerId("rail")), problems.map { it.layerId })
    }

    @Test
    fun wallProblemsHaveNoLayer() {
        val problems = design(wall = Wall(Length.Zero, Length.Zero)).validate()

        assertTrue(problems.all { it.layerId == null })
    }

    @Test
    fun railDippingIntoTheBaseboardIsReported() {
        val rail = ChairRail(centerHeight = Length.inches(6), railHeight = Length.inches(4))
        val design = design(layer("base", Baseboard(Length.inches(5))), layer("rail", rail))

        assertEquals(
            listOf(
                DesignProblem.RailOverlapsBaseboard(
                    LayerId("rail"),
                    LayerId("base"),
                    railBottom = Length.inches(4),
                    baseboardHeight = Length.inches(5),
                ),
            ),
            design.validate(),
        )
    }

    @Test
    fun railSittingExactlyOnTheBaseboardIsAllowed() {
        val rail = ChairRail(centerHeight = Length.inches(7), railHeight = Length.inches(4))
        val design = design(layer("base", Baseboard(Length.inches(5))), layer("rail", rail))

        assertEquals(emptyList(), design.validate())
    }

    @Test
    fun overlapIsReportedForEachBaseboardTheRailDipsInto() {
        val rail = ChairRail(centerHeight = Length.inches(6), railHeight = Length.inches(4))
        val design =
            design(
                layer("base1", Baseboard(Length.inches(5))),
                layer("base2", Baseboard(Length.inches(6))),
                layer("rail", rail),
            )

        assertEquals(
            listOf(LayerId("base1"), LayerId("base2")),
            design.validate().map {
                (it as DesignProblem.RailOverlapsBaseboard).baseboardId
            },
        )
    }

    @Test
    fun overlapIsNotReportedForUnusableMeasurements() {
        val design =
            design(
                layer("base", Baseboard(Length.Zero)),
                layer("rail", ChairRail(centerHeight = Length.inches(2), railHeight = Length.Zero)),
            )

        assertTrue(design.validate().none { it is DesignProblem.RailOverlapsBaseboard })
    }

    @Test
    fun aCrownOverARailOnAShortWallIsReported() {
        val design =
            design(
                layer("rail", ChairRail(Length.inches(32), Length.inches(3))),
                layer("crown", Crown(Length.inches(3, 5, 8))),
                wall = wall.copy(height = Length.inches(36)),
            )

        assertEquals(
            listOf<DesignProblem>(DesignProblem.CrownOverlaps(LayerId("crown"), LayerId("rail"))),
            design.validate(),
        )
    }

    @Test
    fun aCrownClearOfTheTrimBelowIsAllowed() {
        val design =
            design(
                layer("base", Baseboard(Length.inches(5, 1, 4))),
                layer("rail", ChairRail.forWall(wall, Length.inches(3))),
                layer("crown", Crown(Length.inches(7, 1, 4))),
            )

        assertEquals(emptyList(), design.validate())
    }

    @Test
    fun pictureFramesThatLeaveNoOpeningInsideTheMoldingAreReported() {
        val roomy = PictureFrame.forWall(wall)
        val crowded = roomy.copy(boxCount = 30)
        val squat = roomy.copy(topMargin = Length.inches(44), bottomMargin = Length.inches(50))

        assertEquals(emptyList(), design(layer("frames", roomy)).validate())
        assertEquals(
            listOf(DesignProblem.BoxTooSmall(LayerId("frames"), roomy.moldingWidth)),
            design(layer("frames", crowded)).validate(),
        )
        assertEquals(
            listOf(DesignProblem.BoxTooSmall(LayerId("frames"), roomy.moldingWidth)),
            design(layer("frames", squat)).validate(),
        )
    }

    @Test
    fun anUpperRowTooShortForItsMoldingIsReported() {
        val stacked = PictureFrame.forWall(wall).copy(upperRowHeights = listOf(Length.inches(2)))

        assertEquals(
            listOf(DesignProblem.BoxTooSmall(LayerId("frames"), stacked.moldingWidth)),
            design(layer("frames", stacked)).validate(),
        )
        assertEquals(
            emptyList(),
            design(layer("frames", stacked.copy(upperRowHeights = listOf(Length.inches(6))))).validate(),
        )
    }

    @Test
    fun pictureFramesAreNeverOutOfBoundsOrUnderTheCrown() {
        val design =
            design(
                layer("frames", PictureFrame.forWall(wall).copy(region = Region.FULL_HEIGHT)),
                layer("crown", Crown(Length.inches(4))),
            )

        assertEquals(emptyList(), design.validate())
    }

    @Test
    fun boardAndBattenWithNoRoomForABattenAtEachEndIsReported() {
        val narrow = Wall(width = Length.inches(4), height = Length.feetAndInches(8))

        assertEquals(emptyList(), design(layer("battens", BoardAndBatten.forWall(wall))).validate())
        assertEquals(
            listOf(DesignProblem.BattensDoNotFit(LayerId("battens"))),
            design(layer("battens", BoardAndBatten.forWall(narrow)), wall = narrow).validate(),
        )
    }
}
