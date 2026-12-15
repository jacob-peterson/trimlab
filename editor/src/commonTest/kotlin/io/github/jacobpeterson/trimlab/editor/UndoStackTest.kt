package io.github.jacobpeterson.trimlab.editor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class UndoStackTest {
    @Test
    fun startsWithNothingToUndoOrRedo() {
        val stack = UndoStack("a")

        assertEquals("a", stack.present)
        assertFalse(stack.canUndo)
        assertFalse(stack.canRedo)
    }

    @Test
    fun undoAndRedoWalkTheRecordedValues() {
        val stack = UndoStack("a").record("b").record("c")

        val undone = stack.undo().undo()
        assertEquals("a", undone.present)
        assertFalse(undone.canUndo)
        assertTrue(undone.canRedo)

        val redone = undone.redo()
        assertEquals("b", redone.present)
        assertTrue(redone.canUndo)
        assertTrue(redone.canRedo)
        assertEquals("c", redone.redo().present)
    }

    @Test
    fun recordingAfterUndoForgetsTheRedo() {
        val stack = UndoStack("a").record("b").undo().record("c")

        assertEquals("c", stack.present)
        assertFalse(stack.canRedo)
        assertEquals("a", stack.undo().present)
    }

    @Test
    fun recordingThePresentAddsNoEntry() {
        val stack = UndoStack("a").record("b")

        assertSame(stack, stack.record("b"))
    }

    @Test
    fun undoAtTheStartAndRedoAtTheEndChangeNothing() {
        val stack = UndoStack("a")

        assertSame(stack, stack.undo())
        assertSame(stack, stack.redo())
    }

    @Test
    fun theOldestEntriesFallOffPastTheLimit() {
        val stack = UndoStack(0, limit = 2).record(1).record(2).record(3)

        val oldest = stack.undo().undo()
        assertEquals(1, oldest.present)
        assertFalse(oldest.canUndo)
    }

    @Test
    fun limitMustBePositive() {
        assertFailsWith<IllegalArgumentException> { UndoStack("a", limit = 0) }
    }
}
