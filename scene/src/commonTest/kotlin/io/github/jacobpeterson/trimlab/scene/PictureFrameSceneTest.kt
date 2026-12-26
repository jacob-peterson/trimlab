package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.model.trim.WideColumn
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line
import io.github.jacobpeterson.trimlab.scene.SceneElement.Shadow
import io.github.jacobpeterson.trimlab.scene.handles.Geometry
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.handles.SnapRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PictureFrameSceneTest {
    private val wall = Wall(width = Length.inches(40), height = Length.inches(30))
    private val trim = Rgb(0x808080)
    private val shade = trim.toward(Black, SceneBuilder.DARK_PERCENT)
    private val frame =
        PictureFrame(
            boxCount = 1,
            sideMargin = Length.inches(4),
            gap = Length.inches(4),
            topMargin = Length.inches(5),
            bottomMargin = Length.inches(5),
            moldingWidth = Length.inches(2),
        )

    private fun scene(spec: TrimSpec) =
        SceneBuilder().build(WallDesign(wall, listOf(TrimLayer(LayerId("frames"), spec, trim)), UnitSystem.IMPERIAL))

    private fun rect(
        left: Long,
        bottom: Long,
        right: Long,
        top: Long,
    ) = Rect(Length.inches(left), Length.inches(bottom), Length.inches(right), Length.inches(top))

    private fun outline(
        left: Long,
        bottom: Long,
        right: Long,
        top: Long,
    ): List<Line> {
        fun at(
            x: Long,
            y: Long,
        ) = Point(Length.inches(x), Length.inches(y))
        return listOf(
            Line(at(left, bottom), at(right, bottom), shade),
            Line(at(right, bottom), at(right, top), shade),
            Line(at(right, top), at(left, top), shade),
            Line(at(left, top), at(left, bottom), shade),
        )
    }

    @Test
    fun aBoxIsFourStripsOfMoldingWithRevealsInsideAndOut() {
        assertEquals(
            listOf(
                Fill(rect(4, 23, 36, 25), trim),
                Fill(rect(4, 5, 36, 7), trim),
                Fill(rect(4, 7, 6, 23), trim),
                Fill(rect(34, 7, 36, 23), trim),
            ) + outline(4, 5, 36, 25) + outline(6, 7, 34, 23) +
                Shadow(
                    Rect(Length.inches(6), Length.inches(22, 1, 2), Length.inches(34), Length.inches(23)),
                    SceneBuilder.BOX_SHADOW_OPACITY,
                ),
            scene(frame).overTheWall,
        )
    }

    @Test
    fun aBoxTooSmallForItsMoldingIsSolid() {
        val elements = scene(frame.copy(moldingWidth = Length.inches(11))).overTheWall

        assertEquals(listOf(Fill(rect(4, 5, 36, 25), trim)) + outline(4, 5, 36, 25), elements)
    }

    @Test
    fun eachBoxCanBeTappedToSelectTheLayer() {
        val scene = scene(frame.copy(boxCount = 2, gap = Length.inches(4)))

        assertEquals(listOf(rect(4, 5, 18, 25), rect(22, 5, 36, 25)), scene.pieces.map { it.rect })
        assertEquals(LayerId("frames"), scene.layerAt(Point(Length.inches(10), Length.inches(6))))
        assertEquals(null, scene.layerAt(Point(Length.inches(20), Length.inches(15))))
    }

    @Test
    fun theBoxCountHandleSitsOnTheRightEdgeOfTheFirstBox() {
        val handle = scene(frame.copy(boxCount = 2)).layerHandles.single { it.id is HandleId.BoxCount }

        assertEquals(
            Handle(
                id = HandleId.BoxCount(LayerId("frames")),
                axis = Axis.HORIZONTAL,
                at = Point(Length.inches(18), Length.inches(15)),
                value = Length.inches(18),
                range = Length.Zero..wall.width,
                rules = SnapRules(Precision.Sixteenth),
                span = Length.inches(5)..Length.inches(25),
            ),
            handle,
        )
    }

    @Test
    fun theSideMarginHandleSitsOnTheLeftEdgeOfTheFirstBoxWithTheGapAsAMagnet() {
        val handle =
            scene(frame.copy(boxCount = 2, gap = Length.inches(3))).layerHandles.single {
                it.id.measurement == Measurement.SIDE_MARGIN
            }

        assertEquals(
            Handle(
                id = HandleId.Of(LayerId("frames"), Measurement.SIDE_MARGIN),
                axis = Axis.HORIZONTAL,
                at = Point(Length.inches(4), Length.inches(15)),
                value = Length.inches(4),
                range = Length.inches(0, 1, 16)..Length.inches(12, 1, 2),
                rules =
                    SnapRules(
                        Precision.Sixteenth,
                        listOf(Guide.FromGeometry(Geometry.EQUAL_MARGIN_AND_GAP, Length.inches(3))),
                    ),
                span = Length.inches(5)..Length.inches(25),
            ),
            handle,
        )
    }

    @Test
    fun theGapHandleSitsOnTheLeftEdgeOfTheLastBoxWithTheMarginAsAMagnet() {
        val scene = scene(frame.copy(boxCount = 3, gap = Length.inches(3)))
        val handle = scene.layerHandles.single { it.id.measurement == Measurement.BOX_GAP }

        assertEquals(
            scene.pieces
                .last()
                .rect.left,
            handle.at.x,
        )
        assertEquals(Length.inches(3), handle.value)
        assertEquals(Length.inches(0, 1, 16)..Length.inches(7), handle.range)
        assertEquals(listOf(Guide.FromGeometry(Geometry.EQUAL_MARGIN_AND_GAP, Length.inches(4))), handle.rules.magnets)
    }

    @Test
    fun theSideMarginCatchesEveryStudMarkItCanReach() {
        val wide =
            SceneBuilder().build(
                WallDesign(
                    Wall(Length.inches(120), wall.height),
                    listOf(TrimLayer(LayerId("frames"), frame.copy(boxCount = 2), trim)),
                    UnitSystem.IMPERIAL,
                ),
            )
        val margin = wide.handles.single { it.id.measurement == Measurement.SIDE_MARGIN }

        assertEquals(
            listOf(Length.inches(16), Length.inches(32), Length.inches(48)),
            margin.rules.magnets
                .filter { (it as? Guide.FromGeometry)?.geometry == Geometry.STUD_MARK }
                .map { it.at },
        )
    }

    @Test
    fun theRowSplitSitsUnderTheUpperBoxAndCatchesEqualRows() {
        val scene = scene(frame.copy(boxCount = 2, upperRowHeights = listOf(Length.inches(6))))

        assertEquals(
            Handle(
                id = HandleId.RowSplit(LayerId("frames"), 0),
                axis = Axis.VERTICAL,
                at = Point(Length.inches(11), Length.inches(19)),
                value = Length.inches(19),
                range = Length.inches(15)..Length.inches(19),
                rules =
                    SnapRules(
                        Precision.Sixteenth,
                        listOf(Guide.FromGeometry(Geometry.EQUAL_ROWS, Length.inches(17))),
                    ),
                span = Length.inches(4)..Length.inches(36),
            ),
            scene.layerHandles.single { it.id is HandleId.RowSplit },
        )
        assertEquals(
            Length.inches(22),
            scene.layerHandles
                .single { it.id.measurement == Measurement.BOX_GAP }
                .at.x,
        )
    }

    @Test
    fun eachPairOfRowsHasItsOwnSplitBetweenItsNeighbours() {
        val tall =
            SceneBuilder().build(
                WallDesign(
                    Wall(wall.width, Length.inches(60)),
                    listOf(
                        TrimLayer(
                            LayerId("frames"),
                            frame.copy(boxCount = 1, upperRowHeights = listOf(Length.inches(10), Length.inches(8))),
                            trim,
                        ),
                    ),
                    UnitSystem.IMPERIAL,
                ),
            )
        val splits = tall.handles.filter { it.id is HandleId.RowSplit }

        assertEquals(
            listOf(
                HandleId.RowSplit(LayerId("frames"), 0),
                HandleId.RowSplit(LayerId("frames"), 1),
            ),
            splits.map {
                it.id
            },
        )
        assertEquals(listOf(Length.inches(33), Length.inches(47)), splits.map { it.value })
        assertEquals(Length.inches(15)..Length.inches(37), splits[0].range)
        assertEquals(Length.inches(43)..Length.inches(49), splits[1].range)
        assertEquals(
            Length.inches(46),
            splits[1]
                .rules.magnets
                .single {
                    (it as Guide.FromGeometry).geometry ==
                        Geometry.EQUAL_ROWS
                }.at,
        )
    }

    @Test
    fun aSingleBoxHasNoGapHandle() {
        assertEquals(
            listOf(HandleId.Of(LayerId("frames"), Measurement.SIDE_MARGIN), HandleId.BoxCount(LayerId("frames"))),
            scene(
                frame,
            ).layerHandles.filter { it.gripped && it.crossing == null }.map { it.id }.filterNot {
                it is HandleId.TopMargin ||
                    it.measurement == Measurement.BOTTOM_MARGIN
            },
        )
    }

    @Test
    fun anEqualMarginOrGapOutOfReachIsNoMagnet() {
        val handle =
            scene(
                frame.copy(boxCount = 2, sideMargin = Length.inches(12), gap = Length.inches(2)),
            ).layerHandles.single {
                it.id.measurement == Measurement.BOX_GAP
            }

        assertEquals(emptyList(), handle.rules.magnets)
    }

    @Test
    fun aWideColumnsGripNeverSharesAGapWithAnother() {
        for (count in 2..5) {
            for (index in 0 until count) {
                val spec =
                    frame.copy(
                        boxCount = count,
                        gap = Length.inches(1),
                        sideMargin = Length.inches(1),
                        wideColumn = WideColumn(index, Length.inches(8)),
                    )
                val sideways =
                    scene(spec)
                        .layerHandles
                        .filter { it.gripped && it.crossing == null && it.axis == Axis.HORIZONTAL }
                        .map { it.at.x }
                        .sorted()

                assertTrue(sideways.zipWithNext().all { (left, right) -> right - left > spec.gap }, "$count, $index")
            }
        }
    }
}
