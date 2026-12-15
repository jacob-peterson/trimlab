package io.github.jacobpeterson.trimlab.editor

/**
 * The [present] value with the values before it that undo returns to and the
 * ones after it that redo reapplies. Immutable: every change returns a new stack.
 * Past the [limit] the oldest entries are dropped.
 */
class UndoStack<T> private constructor(
    val present: T,
    private val past: List<T>,
    private val future: List<T>,
    private val limit: Int,
) {
    constructor(present: T, limit: Int = DEFAULT_LIMIT) : this(present, emptyList(), emptyList(), limit) {
        require(limit > 0) { "limit must be positive: $limit" }
    }

    val canUndo: Boolean get() = past.isNotEmpty()

    val canRedo: Boolean get() = future.isNotEmpty()

    /** Makes [next] the present as one undoable entry and forgets anything to redo. Recording the present again changes nothing. */
    fun record(next: T): UndoStack<T> =
        if (next == present) this else UndoStack(next, (past + present).takeLast(limit), emptyList(), limit)

    fun undo(): UndoStack<T> =
        if (canUndo) UndoStack(past.last(), past.dropLast(1), listOf(present) + future, limit) else this

    fun redo(): UndoStack<T> =
        if (canRedo) UndoStack(future.first(), past + present, future.drop(1), limit) else this

    companion object {
        const val DEFAULT_LIMIT = 100
    }
}
