package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line
import io.github.jacobpeterson.trimlab.scene.SceneElement.Molding
import io.github.jacobpeterson.trimlab.scene.handles.Geometry
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.handles.SnapRules
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class BeadBoardSceneTest {
    private val wall = Wall(width = Length.inches(24), height = Length.inches(30))
    private val trim = Rgb(0x808080)
    private val shade = trim.toward(Black, SceneBuilder.DARK_PERCENT)
    private val layer = LayerId("bead-board")
    private val beadBoard = BeadBoard(Length.inches(2), Length.inches(6), Length.inches(1), Region.FULL_HEIGHT)

    private fun scene(
        spec: BeadBoard = beadBoard,
        wall: Wall = this.wall,
    ) = SceneBuilder().build(WallDesign(wall, listOf(TrimLayer(layer, spec, trim)), UnitSystem.IMPERIAL))

    private val Scene.spacingHandles: List<Handle> get() =
        layerHandles.filter {
            it.id.measurement ==
                Measurement.BEAD_SPACING
        }

    @Test
    fun eachBeadIsAShadedLineDownItsBoard() {
        val beads =
            scene().elements.filterIsInstance<Line>().filter {
                it.start.x == it.end.x &&
                    it.start.x.ticks % Length.inches(6).ticks != 0L
            }

        assertEquals(listOf(2L, 4, 8, 10, 14, 16, 20, 22).map { Length.inches(it) }, beads.map { it.start.x })
        assertEquals(setOf(shade), beads.map { it.color }.toSet())
    }

    @Test
    fun onAPhotoEveryBeadIsAsWideAsItsGroovesAndEveryBoardSlopesIntoItsJoints() {
        val moldings = scene().overPhoto().elements.filterIsInstance<Molding>()
        val spans = moldings.map { part -> part.corners.minOf { it.x } to part.corners.maxOf { it.x } }

        for (bead in listOf(2L, 4, 8, 10, 14, 16, 20, 22).map { Length.inches(it) }) {
            assertContains(spans, bead - Length.inches(0, 1, 4) to bead + Length.inches(0, 1, 4))
        }
        for (joint in listOf(6L, 12, 18).map { Length.inches(it) }) {
            assertContains(spans, joint - Length.inches(0, 1, 8) to joint)
            assertContains(spans, joint to joint + Length.inches(0, 1, 8))
        }
    }

    @Test
    fun beadsAreNotPiecesToTap() {
        assertEquals(4 + 1, scene().pieces.size)
    }

    @Test
    fun theSpacingHandleSitsOnTheFirstBeadOfTheFirstFullBoard() {
        assertEquals(
            listOf(
                Handle(
                    id = HandleId.Of(layer, Measurement.BEAD_SPACING),
                    axis = Axis.HORIZONTAL,
                    at = Point(Length.inches(2), Length.inches(14, 1, 2)),
                    value = Length.inches(2),
                    range = Length.inches(0, 1, 16)..Length.inches(5, 15, 16),
                    rules =
                        SnapRules(
                            Precision.Sixteenth,
                            listOf(Guide.FromGeometry(Geometry.CENTRE_BEAD, Length.inches(3))),
                        ),
                    span = Length.Zero..Length.inches(29),
                ),
            ),
            scene().spacingHandles,
        )
    }

    @Test
    fun aRippedFirstBoardPutsTheHandleOnTheSecondBoard() {
        val handle = scene(wall = wall.copy(width = Length.inches(26))).spacingHandles.single()

        assertEquals(Length.inches(6), handle.at.x)
    }

    @Test
    fun aBoardNotchedByAWindowHasNoEdgeDrawnThroughTheRestOfTheBoard() {
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(39))
        val design =
            WallDesign(
                Wall(Length.feetAndInches(12), Length.feetAndInches(8)),
                listOf(TrimLayer(layer, beadBoard, trim)),
                UnitSystem.IMPERIAL,
                openings = listOf(window),
            )

        val seams =
            SceneBuilder().build(design).elements.filterIsInstance<Line>().filter {
                it.color == shade && it.start.x == it.end.x
            }

        assertEquals(emptyList(), seams.filter { it.start.x == window.left || it.start.x == window.right })
    }

    @Test
    fun withNoBeadThereIsNoSpacingHandle() {
        assertEquals(emptyList(), scene(beadBoard.copy(beadSpacing = Length.inches(7))).spacingHandles)
    }
}
