package io.github.jacobpeterson.trimlab.editor

import app.cash.turbine.test
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.layout
import io.github.jacobpeterson.trimlab.model.DesignProblem
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WallEditorTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val empty = WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)
    private val baseboard = Baseboard(Length.inches(5))
    private val rail = ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))
    private val red = Rgb(0xAA0000)

    @Test
    fun startsFromTheGivenDesign() = runTest {
        val design = empty.copy(layers = listOf(TrimLayer(LayerId("base"), baseboard, red)))

        WallEditor(design).state.test {
            val state = awaitItem()
            assertEquals(design, state.design)
            assertEquals(SceneBuilder().build(design.layout()), state.scene)
            assertEquals(emptyList(), state.problems)
            assertNull(state.selection)
            assertFalse(state.canUndo)
            assertFalse(state.canRedo)
        }
    }

    @Test
    fun addedLayerGoesOnTopAndIsSelected() = runTest {
        val editor = WallEditor(empty)

        editor.state.test {
            skipItems(1)

            editor.addLayer(baseboard)
            editor.addLayer(rail, red)

            assertEquals(LayerId("baseboard"), awaitItem().selection)
            val state = awaitItem()
            assertEquals(
                listOf(
                    TrimLayer(LayerId("baseboard"), baseboard, WallEditor.TrimWhite),
                    TrimLayer(LayerId("chair-rail"), rail, red),
                ),
                state.design.layers,
            )
            assertEquals(LayerId("chair-rail"), state.selection)
        }
    }

    @Test
    fun aSecondLayerOfAKindGetsTheNextFreeId() = runTest {
        val editor = WallEditor(empty.copy(layers = listOf(TrimLayer(LayerId("chair-rail-2"), rail, red))))

        editor.addLayer(rail)
        editor.addLayer(rail)

        assertEquals(
            listOf("chair-rail-2", "chair-rail", "chair-rail-3"),
            editor.state.value.design.layers.map { it.id.value },
        )
    }

    @Test
    fun resizingTheWallRedrawsAndRevalidates() = runTest {
        val editor = WallEditor(empty)
        editor.addLayer(rail)

        editor.state.test {
            skipItems(1)

            editor.setWall(Length.feetAndInches(10), Length.inches(30))

            val state = awaitItem()
            assertEquals(Wall(Length.feetAndInches(10), Length.inches(30)), state.design.wall)
            assertEquals(Length.feetAndInches(10), state.scene.bounds.width)
            assertEquals(
                listOf(DesignProblem.LayerOutOfBounds(LayerId("chair-rail"), DesignProblem.Side.TOP, Length.inches(3, 1, 2))),
                state.problems,
            )
        }
    }

    @Test
    fun selectionFollowsSelectAndClears() = runTest {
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
    fun selectingALayerThatIsNotThereChangesNothing() = runTest {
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
    fun undoReturnsToTheDesignBeforeEachEditAndRedoReappliesIt() = runTest {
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
            assertEquals(SceneBuilder().build(edited.layout()), redone.scene)
            assertFalse(redone.canRedo)
        }
    }

    @Test
    fun undoingALayerClearsItsSelection() = runTest {
        val editor = WallEditor(empty)
        editor.addLayer(baseboard)

        editor.undo()

        assertNull(editor.state.value.selection)
    }

    @Test
    fun undoKeepsTheSelectionWhileItsLayerRemains() = runTest {
        val editor = WallEditor(empty)
        editor.addLayer(baseboard)
        editor.setWall(Length.feetAndInches(10), Length.feetAndInches(9))

        editor.undo()

        assertEquals(LayerId("baseboard"), editor.state.value.selection)
    }

    @Test
    fun selectingIsNotAnUndoEntry() = runTest {
        val editor = WallEditor(empty.copy(layers = listOf(TrimLayer(LayerId("base"), baseboard, red))))

        editor.select(LayerId("base"))

        assertFalse(editor.state.value.canUndo)
    }

    @Test
    fun anEditThatChangesNothingIsNotAnUndoEntry() = runTest {
        val editor = WallEditor(empty)

        editor.setWall(wall.width, wall.height)

        assertFalse(editor.state.value.canUndo)
    }

    @Test
    fun aNewEditAfterUndoClearsRedo() = runTest {
        val editor = WallEditor(empty)
        editor.addLayer(baseboard)
        editor.undo()

        editor.addLayer(rail)

        assertFalse(editor.state.value.canRedo)
        assertEquals(listOf(LayerId("chair-rail")), editor.state.value.design.layers.map { it.id })
    }

    @Test
    fun undoWithNothingToUndoEmitsNothing() = runTest {
        val editor = WallEditor(empty)

        editor.state.test {
            skipItems(1)

            editor.undo()
            editor.redo()

            expectNoEvents()
        }
    }
}
