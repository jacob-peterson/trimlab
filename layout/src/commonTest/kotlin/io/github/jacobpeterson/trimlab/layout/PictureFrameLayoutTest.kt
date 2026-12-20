package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import kotlin.test.Test
import kotlin.test.assertEquals

class PictureFrameLayoutTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val frame = PictureFrame.forWall(wall)
    private val base = Baseboard(Length.inches(4))
    private val rail = ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))

    private fun design(
        vararg specs: TrimSpec,
        wall: Wall = this.wall,
    ) = WallDesign(
        wall,
        specs.mapIndexed { i, spec -> TrimLayer(LayerId("layer-$i"), spec, TrimLayer.DefaultColor) },
        UnitSystem.IMPERIAL,
    )

    private fun boxes(design: WallDesign) =
        design
            .layout()
            .pieces
            .filter { it.part == Part.BOX }
            .map { it.bounds }

    @Test
    fun boxesFillTheSpaceBelowTheRailInsideTheirMargins() {
        val boxes = boxes(design(base, rail, frame))

        assertEquals(
            listOf(4L, 39L, 74L, 109L).map { left ->
                Rect(Length.inches(left), Length.inches(8), Length.inches(left + 31), Length.inches(26, 1, 2))
            },
            boxes,
        )
    }

    @Test
    fun boxesAboveTheRailRunUpToTheCeiling() {
        val boxes = boxes(design(base, rail, frame.copy(region = Region.ABOVE_RAIL)))

        assertEquals(Length.inches(37, 1, 2), boxes.first().bottom)
        assertEquals(Length.inches(92), boxes.first().top)
    }

    @Test
    fun boxWidthsAddUpToTheRegionExactly() {
        for (width in listOf(1_000_003L, 1_170_431L, 1_219_200L, 777_777L)) {
            for (count in 1..7) {
                val oddWall = wall.copy(width = Length(width))
                val spec = frame.copy(boxCount = count, sideMargin = Length(32_513), gap = Length(30_001))
                val boxes = boxes(design(spec, wall = oddWall))

                assertEquals(count, boxes.size)
                assertEquals(spec.sideMargin, boxes.first().left)
                assertEquals(oddWall.width - spec.sideMargin, boxes.last().right)
                assertEquals(List(count - 1) { spec.gap }, boxes.zipWithNext { left, right -> right.left - left.right })
                assertEquals(
                    oddWall.width,
                    boxes.fold(spec.sideMargin * 2 + spec.gap * (count - 1)) { total, box -> total + box.width },
                )
            }
        }
    }

    @Test
    fun leftoverTicksWidenTheMiddleBoxesFirst() {
        val spec = frame.copy(boxCount = 3, sideMargin = Length.Zero, gap = Length.Zero)

        assertEquals(
            listOf(Length(100), Length(101), Length(100)),
            boxes(design(spec, wall = wall.copy(width = Length(301)))).map { it.width },
        )
    }

    @Test
    fun boxesThatWouldHaveNoWidthOrHeightAreLeftOut() {
        assertEquals(emptyList(), boxes(design(frame.copy(boxCount = 40))))
        assertEquals(
            emptyList(),
            boxes(design(frame.copy(topMargin = Length.feetAndInches(5), bottomMargin = Length.feetAndInches(5)))),
        )
    }

    @Test
    fun aRegionSqueezedShutHasNoBoxes() {
        val lowRail = ChairRail(centerHeight = Length.inches(3), railHeight = Length.inches(2))

        assertEquals(emptyList(), boxes(design(base, lowRail, frame)))
    }

    @Test
    fun panelsSitBehindRunsWhateverTheLayerOrder() {
        val parts = design(base, rail, frame).layout().pieces.map { it.part }

        assertEquals(List(4) { Part.BOX } + Part.RUN + Part.RUN, parts)
    }

    @Test
    fun aSecondRowStacksAShortBoxOverEachTallOneAcrossTheGap() {
        val boxes = boxes(design(base, rail, frame.copy(upperRowHeights = listOf(Length.inches(4, 1, 2)))))

        val lefts = listOf(4L, 39L, 74L, 109L)
        assertEquals(
            lefts.map { Rect(Length.inches(it), Length.inches(8), Length.inches(it + 31), Length.inches(18)) } +
                lefts.map {
                    Rect(
                        Length.inches(it),
                        Length.inches(22),
                        Length.inches(it + 31),
                        Length.inches(26, 1, 2),
                    )
                },
            boxes,
        )
    }

    @Test
    fun anUpperRowWithNoRoomLeftBelowItLeavesNoBoxes() {
        assertEquals(emptyList(), boxes(design(base, rail, frame.copy(upperRowHeights = listOf(Length.inches(16))))))
    }
}
