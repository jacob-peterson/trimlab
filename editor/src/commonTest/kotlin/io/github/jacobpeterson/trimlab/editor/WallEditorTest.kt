package io.github.jacobpeterson.trimlab.editor

import app.cash.turbine.test
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.cutlist.cutList
import io.github.jacobpeterson.trimlab.model.DesignProblem
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.lowerWall
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.Slats
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.scene.SceneElement
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class WallEditorTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val empty = WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)
    private val baseboard = Baseboard(Length.inches(5))
    private val rail = ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))
    private val red = Rgb(0xAA0000)
    private val railed = empty.copy(layers = listOf(TrimLayer(LayerId("rail"), rail, red)))
    private val railHandle = HandleId.Of(LayerId("rail"), Measurement.RAIL_CENTER_HEIGHT)
    private val pull = Length.inches(1)
    private val oneThird = Guide.FromStandard(ChairRail.StandardCenterHeight, Length.inches(32))

    private val EditorState.railCenter: Length
        get() = (design.layers.single { it.id == LayerId("rail") }.spec as ChairRail).centerHeight

    @Test
    fun startsFromTheGivenDesign() =
        runTest {
            val design = empty.copy(layers = listOf(TrimLayer(LayerId("base"), baseboard, red)))

            WallEditor(design).state.test {
                val state = awaitItem()
                assertEquals(design, state.design)
                assertEquals(SceneBuilder().build(design), state.scene)
                assertEquals(emptyList(), state.problems)
                assertNull(state.selection)
                assertNull(state.activeGuide)
                assertFalse(state.canUndo)
                assertFalse(state.canRedo)
            }
        }

    @Test
    fun aWallCoveringIsNotRedrawnWhileTrimMovesOverIt() {
        val editor = WallEditor(railed.copy(wallFinish = WallFinish.GRASSCLOTH))
        val cloth = editor.cloth()

        editor.beginDrag(railHandle)
        editor.dragTo(railHandle, Length.inches(40), pull)

        assertEquals(Length.inches(40), editor.state.value.railCenter)
        assertTrue(cloth.isNotEmpty())
        cloth.zip(editor.cloth()).forEach { (before, after) -> assertSame(before, after) }
    }

    private fun WallEditor.cloth() =
        state.value.scene.elements
            .filterIsInstance<SceneElement.Grain>()

    @Test
    fun openingAnotherDesignLeavesTheOldHistoryAndSelectionBehind() {
        val editor = WallEditor(railed)
        editor.setWall(Length.feetAndInches(10), wall.height)
        editor.select(LayerId("rail"))
        editor.beginDrag(railHandle)

        editor.open(empty)
        editor.undo()

        val state = editor.state.value
        assertEquals(empty, state.design)
        assertNull(state.selection)
        assertNull(state.dragging)
        assertFalse(state.canUndo)
        assertFalse(state.canRedo)
    }

    @Test
    fun clearingKeepsTheWallSizeAndUnitsAndIsOneUndo() {
        val furnished =
            railed.copy(wall = Wall(Length.feetAndInches(10), wall.height), units = UnitSystem.METRIC, wallColor = red)
        val editor = WallEditor(furnished)
        editor.addOpening(OpeningKind.DOOR)
        editor.setColor(Surface.LowerWall, red)
        val before = editor.state.value.design

        editor.clear()

        assertEquals(WallDesign(furnished.wall, emptyList(), UnitSystem.METRIC), editor.state.value.design)
        assertNull(editor.state.value.selectedOpening)

        editor.undo()

        assertEquals(before, editor.state.value.design)
    }

    @Test
    fun clearingAClearDesignLeavesNothingToUndo() {
        val editor = WallEditor(empty)

        editor.clear()

        assertFalse(editor.state.value.canUndo)
    }

    @Test
    fun aBlankWallIsClearedWhenAsked() {
        val editor = WallEditor(empty)

        editor.clear(evenIfBlank = true)
        assertEquals(1, editor.state.value.photoVersion)

        editor.undo()
        assertEquals(0, editor.state.value.photoVersion)
        assertEquals(empty, editor.state.value.design)
    }

    @Test
    fun changingThePhotoIsAStepOfItsOwn() {
        val editor = WallEditor(railed)

        editor.changePhoto()
        editor.addLayer(baseboard)
        assertEquals(1, editor.state.value.photoVersion)

        editor.undo()
        assertEquals(1, editor.state.value.photoVersion)
        editor.undo()
        assertEquals(0, editor.state.value.photoVersion)
        assertEquals(railed, editor.state.value.design)

        editor.changePhoto()
        assertEquals(2, editor.state.value.photoVersion)
    }

    @Test
    fun aPhotoIsOutOfReachOnceItsStepCanNoLongerBeRedone() {
        val editor = WallEditor(railed)
        editor.changePhoto()
        editor.undo()
        assertEquals(setOf(0, 1), editor.reachablePhotos)

        editor.addLayer(baseboard)

        assertEquals(setOf(0), editor.reachablePhotos)
    }

    @Test
    fun theCutListFollowsTheDesign() {
        val editor = WallEditor(railed)

        editor.setWall(Length.feetAndInches(10), wall.height)

        assertEquals(
            editor.state.value.design
                .cutList(),
            editor.state.value.cutList,
        )
        assertEquals(
            Length.feetAndInches(10),
            editor.state.value.cutList.cuts
                .single()
                .length,
        )
    }

    @Test
    fun addedLayerGoesOnTopAndIsSelected() =
        runTest {
            val editor = WallEditor(empty)

            editor.state.test {
                skipItems(1)

                editor.addLayer(baseboard)
                editor.addLayer(rail, Finish.Painted(red))

                assertEquals(LayerId("baseboard"), awaitItem().selection)
                val state = awaitItem()
                assertEquals(
                    listOf(
                        TrimLayer(LayerId("baseboard"), baseboard, TrimLayer.DefaultColor),
                        TrimLayer(LayerId("chair-rail"), rail, red),
                    ),
                    state.design.layers,
                )
                assertEquals(LayerId("chair-rail"), state.selection)
            }
        }

    @Test
    fun aSecondLayerOfAKindGetsTheNextFreeId() =
        runTest {
            val editor = WallEditor(empty.copy(layers = listOf(TrimLayer(LayerId("chair-rail-2"), rail, red))))

            editor.addLayer(rail)
            editor.addLayer(rail)

            assertEquals(
                listOf("chair-rail-2", "chair-rail", "chair-rail-3"),
                editor.state.value.design.layers
                    .map { it.id.value },
            )
        }

    @Test
    fun resizingTheWallRedrawsAndRevalidates() =
        runTest {
            val editor = WallEditor(empty)
            editor.addLayer(rail)

            editor.state.test {
                skipItems(1)

                editor.setWall(Length.feetAndInches(10), Length.inches(30))

                val state = awaitItem()
                assertEquals(Wall(Length.feetAndInches(10), Length.inches(30)), state.design.wall)
                assertEquals(Length.feetAndInches(10), state.scene.bounds.width)
                assertEquals(
                    listOf(
                        DesignProblem.LayerOutOfBounds(
                            LayerId("chair-rail"),
                            DesignProblem.Side.TOP,
                            Length.inches(3, 1, 2),
                        ),
                    ),
                    state.problems,
                )
            }
        }

    @Test
    fun selectionFollowsSelectAndClears() =
        runTest {
            val editor = WallEditor(empty)
            editor.addLayer(baseboard)
            editor.addLayer(rail)

            editor.state.test {
                assertEquals(LayerId("chair-rail"), awaitItem().selection)

                editor.select(LayerId("baseboard"))
                assertEquals(LayerId("baseboard"), awaitItem().selection)

                editor.select(null)
                assertNull(awaitItem().selection)
            }
        }

    @Test
    fun selectingALayerThatIsNotThereChangesNothing() =
        runTest {
            val editor = WallEditor(empty)
            editor.addLayer(baseboard)

            editor.state.test {
                skipItems(1)

                editor.select(LayerId("crown"))

                expectNoEvents()
                assertEquals(LayerId("baseboard"), editor.state.value.selection)
            }
        }

    @Test
    fun undoReturnsToTheDesignBeforeEachEditAndRedoReappliesIt() =
        runTest {
            val editor = WallEditor(empty)
            editor.addLayer(baseboard)
            editor.setWall(Length.feetAndInches(10), Length.feetAndInches(9))
            val edited = editor.state.value.design

            editor.state.test {
                skipItems(1)

                editor.undo()
                val resized = awaitItem()
                assertEquals(wall, resized.design.wall)
                assertTrue(resized.canUndo)
                assertTrue(resized.canRedo)

                editor.undo()
                val start = awaitItem()
                assertEquals(empty, start.design)
                assertFalse(start.canUndo)

                editor.redo()
                editor.redo()
                skipItems(1)
                val redone = awaitItem()
                assertEquals(edited, redone.design)
                assertEquals(SceneBuilder().build(edited), redone.scene)
                assertFalse(redone.canRedo)
            }
        }

    @Test
    fun draggingTheTopEdgeRaisesTheWallOntoANineFootCeilingWithRoomToGrow() {
        val editor = WallEditor(railed)

        editor.beginDrag(HandleId.WallHeight)
        assertEquals(Length.feetAndInches(12), editor.state.value.frame.top)
        editor.dragTo(HandleId.WallHeight, Length.inches(107), pull)
        assertEquals(Length.feetAndInches(9), editor.state.value.design.wall.height)
        assertEquals(Length.feetAndInches(12), editor.state.value.frame.top)
        editor.endDrag()

        assertEquals(Length.feetAndInches(9), editor.state.value.frame.top)
        editor.undo()
        assertEquals(wall, editor.state.value.design.wall)
    }

    @Test
    fun draggingTheRightEdgeWidensTheWallToAWholeInch() {
        val editor = WallEditor(railed)

        editor.beginDrag(HandleId.WallWidth)
        editor.dragTo(HandleId.WallWidth, Length.inches(160, 3, 8), Length.Zero)
        editor.endDrag()

        assertEquals(Length.inches(160), editor.state.value.design.wall.width)
    }

    @Test
    fun switchingUnitsKeepsEveryLengthAndSnapsToMillimetres() {
        val editor = WallEditor(railed)

        editor.setUnits(UnitSystem.METRIC)

        assertEquals(railed.copy(units = UnitSystem.METRIC), editor.state.value.design)
        assertTrue(editor.state.value.canUndo)
    }

    @Test
    fun paintingBelowTheRailLeavesTheWallAboveIt() {
        val editor = WallEditor(railed)
        val navy = Rgb(0x2C3A4F)

        editor.setColor(Surface.LowerWall, navy)

        val design = editor.state.value.design
        assertEquals(navy, design.lowerWallColor)
        assertEquals(WallDesign.DefaultWallColor, design.wallColor)
        assertEquals(SceneBuilder().build(design), editor.state.value.scene)
        editor.undo()
        assertEquals(null, editor.state.value.design.lowerWallColor)
    }

    @Test
    fun paintingTheWallRepaintsTheSceneInOneUndoEntry() {
        val editor = WallEditor(railed)
        val sage = Rgb(0xB7C4A8)

        editor.setColor(Surface.Wall, sage)

        assertEquals(sage, editor.state.value.design.wallColor)
        assertEquals(SceneBuilder().build(editor.state.value.design), editor.state.value.scene)
        editor.undo()
        assertEquals(WallDesign.DefaultWallColor, editor.state.value.design.wallColor)
        assertFalse(editor.state.value.canUndo)
    }

    @Test
    fun paintingALayerChangesOnlyThatLayer() {
        val editor = WallEditor(railed.copy(layers = railed.layers + TrimLayer(LayerId("base"), baseboard, red)))
        val navy = Rgb(0x2C3A4F)

        editor.setColor(Surface.Layer(LayerId("rail")), navy)
        editor.setColor(Surface.Layer(LayerId("missing")), navy)

        assertEquals(
            listOf(navy, red),
            editor.state.value.design.layers
                .map { it.color },
        )
        editor.undo()
        assertEquals(
            listOf(red, red),
            editor.state.value.design.layers
                .map { it.color },
        )
    }

    @Test
    fun changingARunsProfileReshadesItInOneUndoEntry() {
        val frames = TrimLayer(LayerId("frames"), PictureFrame.forWall(wall), red)
        val editor = WallEditor(railed.copy(layers = railed.layers + frames))
        val before = editor.state.value

        val rail = before.design.layer(LayerId("rail"))?.spec as ChairRail
        editor.setSpec(LayerId("rail"), rail.withProfile(Profile.BEVELED))
        editor.setSpec(LayerId("missing"), rail.withProfile(Profile.BEVELED))

        val after = editor.state.value
        assertEquals(
            Profile.BEVELED,
            after.design
                .layer(LayerId("rail"))
                ?.spec
                ?.profile,
        )
        assertEquals(frames, after.design.layer(LayerId("frames")))
        assertTrue(after.scene.elements != before.scene.elements)
        editor.undo()
        assertEquals(before.design, editor.state.value.design)
        assertFalse(editor.state.value.canUndo)
    }

    @Test
    fun deletingALayerRemovesItInOneUndoEntry() =
        runTest {
            val editor = WallEditor(empty)
            editor.addLayer(baseboard)
            editor.addLayer(rail, Finish.Painted(red))
            val before = editor.state.value.design

            editor.deleteLayer(LayerId("baseboard"))

            assertEquals(
                listOf(LayerId("chair-rail")),
                editor.state.value.design.layers
                    .map { it.id },
            )
            assertEquals(SceneBuilder().build(editor.state.value.design), editor.state.value.scene)

            editor.undo()

            assertEquals(before, editor.state.value.design)
        }

    @Test
    fun deletingAnOpeningRemovesItInOneUndoEntry() {
        val editor = WallEditor(empty)
        editor.addOpening(OpeningKind.DOOR)
        editor.addOpening(OpeningKind.WINDOW)
        val before = editor.state.value.design

        editor.deleteOpening(OpeningId("door"))

        assertEquals(
            listOf(OpeningId("window")),
            editor.state.value.design.openings
                .map { it.id },
        )
        editor.undo()
        assertEquals(before, editor.state.value.design)
    }

    @Test
    fun addingAnOpeningSelectsItInPlaceOfTheLayer() {
        val editor = WallEditor(empty)
        editor.addLayer(baseboard)

        editor.addOpening(OpeningKind.WINDOW)

        assertNull(editor.state.value.selection)
        assertEquals(OpeningId("window"), editor.state.value.selectedOpening)
        editor.select(LayerId("baseboard"))
        assertNull(editor.state.value.selectedOpening)
        editor.selectOpening(OpeningId("window"))
        assertNull(editor.state.value.selection)
    }

    @Test
    fun anOpeningTakesANewColorInOneUndoEntry() {
        val editor = WallEditor(empty)
        editor.addOpening(OpeningKind.DOOR)
        val green = Rgb(0x2E5E4E)

        editor.setColor(Surface.Opening(OpeningId("door")), green)

        assertEquals(
            green,
            editor.state.value.design.openings
                .single()
                .color,
        )
        editor.undo()
        assertEquals(
            OpeningKind.DOOR.defaultColor,
            editor.state.value.design.openings
                .single()
                .color,
        )
    }

    @Test
    fun settingAnOpeningsHandleKeepsItOnTheWall() {
        val editor = WallEditor(empty)
        editor.addOpening(OpeningKind.WINDOW)

        editor.setHandle(HandleId.OpeningSill(OpeningId("window")), Length.feetAndInches(20))

        val window =
            editor.state.value.design.openings
                .single()
        assertEquals(empty.wall.height, window.top)
    }

    @Test
    fun undoingAnAddedOpeningClearsItsSelection() {
        val editor = WallEditor(empty)
        editor.addOpening(OpeningKind.DOOR)

        editor.undo()

        assertNull(editor.state.value.selectedOpening)
    }

    @Test
    fun deletingAnOpeningThatIsNotThereChangesNothing() {
        val editor = WallEditor(empty)

        editor.deleteOpening(OpeningId("door"))

        assertFalse(editor.state.value.canUndo)
    }

    @Test
    fun deletingTheSelectedLayerClearsTheSelection() =
        runTest {
            val editor = WallEditor(empty)
            editor.addLayer(baseboard)

            editor.deleteLayer(LayerId("baseboard"))

            assertNull(editor.state.value.selection)
        }

    @Test
    fun deletingAnotherLayerKeepsTheSelection() =
        runTest {
            val editor = WallEditor(empty)
            editor.addLayer(baseboard)
            editor.addLayer(rail)

            editor.deleteLayer(LayerId("baseboard"))

            assertEquals(LayerId("chair-rail"), editor.state.value.selection)
        }

    @Test
    fun deletingALayerThatIsNotThereChangesNothing() =
        runTest {
            val editor = WallEditor(railed)

            editor.state.test {
                skipItems(1)

                editor.deleteLayer(LayerId("crown"))

                expectNoEvents()
                assertEquals(railed, editor.state.value.design)
                assertFalse(editor.state.value.canUndo)
            }
        }

    @Test
    fun deletingALayerMidDragKeepsTheDragAsItsOwnUndoEntry() =
        runTest {
            val editor = WallEditor(railed)
            editor.beginDrag(railHandle)
            editor.dragTo(railHandle, Length.inches(40), pull)

            editor.deleteLayer(LayerId("rail"))
            assertEquals(emptyList(), editor.state.value.design.layers)

            editor.undo()
            assertEquals(Length.inches(40), editor.state.value.railCenter)
        }

    @Test
    fun settingAMeasurementChangesItInOneUndoEntry() =
        runTest {
            val editor = WallEditor(railed)

            editor.setMeasurement(LayerId("rail"), Measurement.RAIL_CENTER_HEIGHT, Length.inches(36))

            assertEquals(Length.inches(36), editor.state.value.railCenter)
            assertEquals(SceneBuilder().build(editor.state.value.design), editor.state.value.scene)

            editor.undo()

            assertEquals(railed, editor.state.value.design)
            assertFalse(editor.state.value.canUndo)
        }

    @Test
    fun anyMeasurementOfAnyLayerCanBeSet() =
        runTest {
            val editor = WallEditor(empty)
            editor.addLayer(baseboard)
            editor.addLayer(rail)

            editor.setMeasurement(LayerId("baseboard"), Measurement.BASEBOARD_HEIGHT, Length.inches(7, 1, 4))
            editor.setMeasurement(LayerId("chair-rail"), Measurement.RAIL_HEIGHT, Length.inches(2, 1, 2))
            editor.setMeasurement(LayerId("chair-rail"), Measurement.RAIL_CENTER_HEIGHT, Length.inches(34))

            assertEquals(
                listOf(
                    Baseboard(Length.inches(7, 1, 4)),
                    ChairRail(centerHeight = Length.inches(34), railHeight = Length.inches(2, 1, 2)),
                ),
                editor.state.value.design.layers
                    .map { it.spec },
            )
        }

    @Test
    fun aMeasurementTheLayerDoesNotHaveChangesNothing() =
        runTest {
            val editor = WallEditor(railed)

            editor.state.test {
                skipItems(1)

                editor.setMeasurement(LayerId("rail"), Measurement.BASEBOARD_HEIGHT, Length.inches(4))
                editor.setMeasurement(LayerId("crown"), Measurement.RAIL_HEIGHT, Length.inches(4))

                expectNoEvents()
                assertEquals(railed, editor.state.value.design)
                assertFalse(editor.state.value.canUndo)
            }
        }

    @Test
    fun aBaseboardCannotReachPastTheRailOrTheWall() =
        runTest {
            val editor = WallEditor(railed)
            editor.addLayer(baseboard)
            val before = editor.state.value.design

            editor.setMeasurement(LayerId("baseboard"), Measurement.BASEBOARD_HEIGHT, Length.inches(31))
            editor.setMeasurement(LayerId("baseboard"), Measurement.BASEBOARD_HEIGHT, Length.feetAndInches(9))

            assertEquals(before, editor.state.value.design)
        }

    @Test
    fun settingAMeasurementToItsValueIsNotAnUndoEntry() =
        runTest {
            val editor = WallEditor(railed)

            editor.setMeasurement(LayerId("rail"), Measurement.RAIL_CENTER_HEIGHT, rail.centerHeight)

            assertFalse(editor.state.value.canUndo)
        }

    @Test
    fun settingAMeasurementMidDragKeepsTheDragAsItsOwnUndoEntry() =
        runTest {
            val editor = WallEditor(railed)
            editor.beginDrag(railHandle)
            editor.dragTo(railHandle, Length.inches(40), pull)

            editor.setMeasurement(LayerId("rail"), Measurement.RAIL_HEIGHT, Length.inches(4))

            editor.undo()
            assertEquals(Length.inches(40), editor.state.value.railCenter)
            assertEquals(
                rail.railHeight,
                (
                    editor.state.value.design.layers
                        .single()
                        .spec as ChairRail
                ).railHeight,
            )
        }

    @Test
    fun undoingALayerClearsItsSelection() =
        runTest {
            val editor = WallEditor(empty)
            editor.addLayer(baseboard)

            editor.undo()

            assertNull(editor.state.value.selection)
        }

    @Test
    fun undoKeepsTheSelectionWhileItsLayerRemains() =
        runTest {
            val editor = WallEditor(empty)
            editor.addLayer(baseboard)
            editor.setWall(Length.feetAndInches(10), Length.feetAndInches(9))

            editor.undo()

            assertEquals(LayerId("baseboard"), editor.state.value.selection)
        }

    @Test
    fun selectingIsNotAnUndoEntry() =
        runTest {
            val editor = WallEditor(empty.copy(layers = listOf(TrimLayer(LayerId("base"), baseboard, red))))

            editor.select(LayerId("base"))

            assertFalse(editor.state.value.canUndo)
        }

    @Test
    fun anEditThatChangesNothingIsNotAnUndoEntry() =
        runTest {
            val editor = WallEditor(empty)

            editor.setWall(wall.width, wall.height)

            assertFalse(editor.state.value.canUndo)
        }

    @Test
    fun aNewEditAfterUndoClearsRedo() =
        runTest {
            val editor = WallEditor(empty)
            editor.addLayer(baseboard)
            editor.undo()

            editor.addLayer(rail)

            assertFalse(editor.state.value.canRedo)
            assertEquals(
                listOf(LayerId("chair-rail")),
                editor.state.value.design.layers
                    .map { it.id },
            )
        }

    @Test
    fun undoWithNothingToUndoEmitsNothing() =
        runTest {
            val editor = WallEditor(empty)

            editor.state.test {
                skipItems(1)

                editor.undo()
                editor.redo()

                expectNoEvents()
            }
        }

    @Test
    fun theSceneOffersAHandleForTheChairRail() =
        runTest {
            WallEditor(railed).state.test {
                assertEquals(listOf(railHandle), awaitItem().scene.layerHandles.map { it.id })
            }
        }

    @Test
    fun aDragMovesTheRailEveryFrameAndUndoesInOneStep() =
        runTest {
            val editor = WallEditor(railed)

            editor.state.test {
                skipItems(1)

                editor.beginDrag(railHandle)
                editor.dragTo(railHandle, Length.inches(34), pull)
                val first = awaitItem()
                assertEquals(Length.inches(34), first.railCenter)
                assertEquals(
                    Length.inches(34),
                    first.scene.layerHandles
                        .single()
                        .value,
                )
                assertFalse(first.canUndo)

                editor.dragTo(railHandle, Length.inches(36), pull)
                assertEquals(Length.inches(36), awaitItem().railCenter)

                editor.endDrag()
                val ended = awaitItem()
                assertEquals(Length.inches(36), ended.railCenter)
                assertTrue(ended.canUndo)

                editor.undo()
                val undone = awaitItem()
                assertEquals(Length.inches(32), undone.railCenter)
                assertFalse(undone.canUndo)

                editor.redo()
                assertEquals(Length.inches(36), awaitItem().railCenter)
            }
        }

    @Test
    fun aDragIsHeldWithinTheHandlesRange() =
        runTest {
            val editor = WallEditor(railed)

            editor.beginDrag(railHandle)
            editor.dragTo(railHandle, Length.Zero, pull)
            assertEquals(Length.inches(1, 1, 2), editor.state.value.railCenter)

            editor.dragTo(railHandle, Length.feetAndInches(9), pull)
            assertEquals(Length.inches(94, 1, 2), editor.state.value.railCenter)
            assertEquals(emptyList(), editor.state.value.problems)
        }

    @Test
    fun draggingWithoutBeginDragChangesNothing() =
        runTest {
            val editor = WallEditor(railed)

            editor.state.test {
                skipItems(1)

                editor.dragTo(railHandle, Length.inches(40), pull)
                editor.endDrag()

                expectNoEvents()
            }
        }

    @Test
    fun aHandleTheSceneDoesNotHaveCannotBeDragged() =
        runTest {
            val editor = WallEditor(railed)
            val missing = HandleId.Of(LayerId("crown"), Measurement.RAIL_CENTER_HEIGHT)

            editor.state.test {
                skipItems(1)

                editor.beginDrag(missing)
                editor.dragTo(missing, Length.inches(40), pull)
                editor.dragTo(railHandle, Length.inches(40), pull)

                expectNoEvents()
            }
        }

    @Test
    fun aDragThatEndsWhereItStartedIsNotAnUndoEntry() =
        runTest {
            val editor = WallEditor(railed)

            editor.beginDrag(railHandle)
            editor.dragTo(railHandle, Length.inches(40), pull)
            editor.dragTo(railHandle, Length.inches(32), pull)
            editor.endDrag()

            assertFalse(editor.state.value.canUndo)
        }

    @Test
    fun aCancelledDragPutsTheRailBackAndIsNotAnUndoEntry() =
        runTest {
            val editor = WallEditor(railed)
            editor.beginDrag(railHandle)
            editor.dragTo(railHandle, Length.inches(31), pull)

            editor.cancelDrag()

            assertEquals(Length.inches(32), editor.state.value.railCenter)
            assertNull(editor.state.value.activeGuide)
            assertFalse(editor.state.value.canUndo)
            editor.dragTo(railHandle, Length.inches(40), pull)
            assertEquals(Length.inches(32), editor.state.value.railCenter)
        }

    @Test
    fun anEditDuringADragKeepsTheDragAsItsOwnUndoEntry() =
        runTest {
            val editor = WallEditor(railed)
            editor.beginDrag(railHandle)
            editor.dragTo(railHandle, Length.inches(40), pull)

            editor.setWall(Length.feetAndInches(10), Length.feetAndInches(9))
            editor.dragTo(railHandle, Length.inches(50), pull)

            editor.state.test {
                val edited = awaitItem()
                assertEquals(Length.inches(40), edited.railCenter)
                assertEquals(Length.feetAndInches(9), edited.design.wall.height)

                editor.undo()
                val beforeResize = awaitItem()
                assertEquals(wall, beforeResize.design.wall)
                assertEquals(Length.inches(40), beforeResize.railCenter)

                editor.undo()
                assertEquals(Length.inches(32), awaitItem().railCenter)
            }
        }

    @Test
    fun undoDuringADragRecordsTheDragThenStepsBackOverIt() =
        runTest {
            val editor = WallEditor(railed)
            editor.beginDrag(railHandle)
            editor.dragTo(railHandle, Length.inches(40), pull)

            editor.undo()

            assertEquals(Length.inches(32), editor.state.value.railCenter)
            assertTrue(editor.state.value.canRedo)
            editor.redo()
            assertEquals(Length.inches(40), editor.state.value.railCenter)
        }

    @Test
    fun aDragNearOneThirdOfTheWallSnapsThereAndNamesTheGuideUntilItEnds() =
        runTest {
            val editor = WallEditor(railed)

            editor.state.test {
                skipItems(1)

                editor.beginDrag(railHandle)
                editor.dragTo(railHandle, Length.inches(36), pull)
                assertNull(awaitItem().activeGuide)

                editor.dragTo(railHandle, Length.inches(32, 3, 4), pull)
                val caught = awaitItem()
                assertEquals(Length.inches(32), caught.railCenter)
                assertEquals(oneThird, caught.activeGuide)

                editor.dragTo(railHandle, Length.inches(33, 1, 2), pull)
                val released = awaitItem()
                assertEquals(Length.inches(33, 1, 2), released.railCenter)
                assertNull(released.activeGuide)

                editor.dragTo(railHandle, Length.inches(31, 1, 4), pull)
                assertEquals(oneThird, awaitItem().activeGuide)

                editor.endDrag()
                val ended = awaitItem()
                assertEquals(Length.inches(32), ended.railCenter)
                assertNull(ended.activeGuide)
            }
        }

    @Test
    fun theDraggedHandleIsNamedFromItsFirstMoveUntilTheDragEnds() =
        runTest {
            val editor = WallEditor(railed)

            editor.state.test {
                assertNull(awaitItem().dragging)

                editor.beginDrag(railHandle)
                editor.dragTo(railHandle, Length.inches(36), pull)
                assertEquals(railHandle, awaitItem().dragging)

                editor.endDrag()
                assertNull(awaitItem().dragging)
            }
        }

    @Test
    fun aCancelledDragNamesNoHandle() =
        runTest {
            val editor = WallEditor(railed)

            editor.beginDrag(railHandle)
            editor.dragTo(railHandle, Length.inches(36), pull)
            editor.cancelDrag()

            assertNull(editor.state.value.dragging)
        }

    @Test
    fun aDragOffTheGridLandsOnTheNearestSixteenth() =
        runTest {
            val editor = WallEditor(railed)

            editor.beginDrag(railHandle)
            editor.dragTo(railHandle, Length.inches(40) + Length(300), pull)

            assertEquals(Length.inches(40, 1, 16), editor.state.value.railCenter)
        }

    @Test
    fun aMetricDesignSnapsToWholeMillimetres() =
        runTest {
            val editor = WallEditor(railed.copy(units = UnitSystem.METRIC))

            editor.beginDrag(railHandle)
            editor.dragTo(railHandle, Length.millimetres(1000) + Length(170), Length.Zero)

            assertEquals(Length.millimetres(1001), editor.state.value.railCenter)
        }

    @Test
    fun newSlatsAreOakAndOtherTrimIsPainted() {
        val editor = WallEditor(empty)

        editor.addLayer(Slats.forWall(empty.wall))
        editor.addLayer(baseboard)

        assertEquals(
            listOf(Wood.NATURAL_OAK, Finish.Painted(TrimLayer.DefaultColor)),
            editor.state.value.design.layers
                .map { it.finish },
        )
    }

    @Test
    fun paintingOverWoodAndGoingBackAreOneUndoEntryEach() {
        val editor = WallEditor(empty)
        editor.addLayer(baseboard)
        val layer = LayerId("baseboard")

        fun finish() =
            editor.state.value.design
                .layer(layer)
                ?.finish

        editor.setFinish(layer, Wood.WALNUT)
        assertEquals(Wood.WALNUT, finish())

        editor.setColor(Surface.Layer(layer), red)
        assertEquals(Finish.Painted(red), finish())

        editor.undo()
        assertEquals(Wood.WALNUT, finish())
        editor.undo()
        assertEquals(Finish.Painted(TrimLayer.DefaultColor), finish())
    }

    @Test
    fun theLowerWallFollowsTheUpperUntilItIsChanged() {
        val editor = WallEditor(empty)
        editor.addLayer(rail)
        editor.setWallFinish(WallFinish.LEAVES)
        assertEquals(
            null,
            editor.state.value.design
                .lowerWall(),
        )

        editor.setLowerWallFinish(WallFinish.PAINT)
        editor.setWallFinish(WallFinish.LIMEWASH)

        val design = editor.state.value.design
        assertEquals(WallFinish.LIMEWASH, design.wallFinish)
        assertEquals(WallFinish.PAINT, design.lowerWall()?.finish)
        assertEquals(design.wallColor, design.lowerWall()?.color)
    }

    @Test
    fun aNewLowerWallColorKeepsTheWallpaperItHad() {
        val editor = WallEditor(empty)
        editor.addLayer(rail)
        editor.setWallFinish(WallFinish.LEAVES)

        editor.setColor(Surface.LowerWall, red)

        assertEquals(WallFinish.LEAVES, editor.state.value.design.lowerWallFinish)
        editor.undo()
        assertEquals(null, editor.state.value.design.lowerWallColor)
    }

    @Test
    fun addingAMantelAndItsFireplaceIsOneStep() {
        val editor = WallEditor(empty)
        editor.addLayer(Mantel.of(MantelStyle.SURROUND))
        assertEquals(1, editor.state.value.design.openings.size)

        editor.undo()

        assertEquals(empty, editor.state.value.design)
    }

    @Test
    fun aMantelChangesStyleAndKeepsItsProfile() {
        val editor = WallEditor(empty)
        editor.addLayer(Mantel.of(MantelStyle.SURROUND, Profile.ROUNDED))
        val mantel =
            editor.state.value.design.layers
                .single()
                .id

        editor.setSpec(mantel, Mantel.of(MantelStyle.SURROUND, Profile.ROUNDED).withStyle(MantelStyle.BEAM))

        assertEquals(
            Mantel.of(MantelStyle.BEAM, Profile.ROUNDED),
            editor.state.value.design.layers
                .single()
                .spec,
        )
    }
}
