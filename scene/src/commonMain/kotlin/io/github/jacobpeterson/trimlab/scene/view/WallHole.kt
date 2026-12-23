package io.github.jacobpeterson.trimlab.scene.view

data class WallHole(
    val left: Double,
    val bottom: Double,
    val right: Double,
    val top: Double,
) {
    val reachesFloor: Boolean get() = bottom == 0.0
}

internal class WallGrid(
    private val isHole: (across: Double, down: Double) -> Boolean,
) {
    fun holes(): List<WallHole> {
        val open = BooleanArray(COLUMNS * ROWS) { isHole(it.column.middleOf(COLUMNS), it.row.middleOf(ROWS)) }
        return open.indices.mapNotNull { if (open[it]) open.takeAllFrom(it).asHole() else null }
    }

    private fun BooleanArray.takeAllFrom(start: Int): List<Int> {
        val taken = mutableListOf(start)
        this[start] = false
        var next = 0
        while (next < taken.size) {
            val cell = taken[next++]
            val beside =
                listOfNotNull(
                    (cell - 1).takeIf { cell.column > 0 },
                    (cell + 1).takeIf { cell.column < COLUMNS - 1 },
                    (cell - COLUMNS).takeIf { cell.row > 0 },
                    (cell + COLUMNS).takeIf { cell.row < ROWS - 1 },
                )
            for (neighbour in beside) {
                if (this[neighbour]) {
                    this[neighbour] = false
                    taken += neighbour
                }
            }
        }
        return taken
    }

    private fun List<Int>.asHole(): WallHole? {
        val columns = map { it.column }.mostlyFilled()
        val rows = map { it.row }.mostlyFilled()
        val filled = count { it.column in columns && it.row in rows }
        val hole =
            WallHole(
                left = columns.first.toDouble() / COLUMNS,
                bottom = (1 - (rows.last + 1.0) / ROWS).takeIf { it > FLOOR_REACH } ?: 0.0,
                right = (columns.last + 1.0) / COLUMNS,
                top = 1 - rows.first.toDouble() / ROWS,
            )
        val wideEnough = hole.right - hole.left >= NARROWEST
        val tallEnough = hole.top - hole.bottom >= SHORTEST
        val rectangular = filled >= columns.count() * rows.count() * RECTANGULAR
        return hole.takeIf { wideEnough && tallEnough && rectangular }
    }

    private fun List<Int>.mostlyFilled(): IntRange {
        val counts = groupingBy { it }.eachCount()
        val filled = counts.filterValues { it * 2 >= counts.values.max() }.keys
        return filled.min()..filled.max()
    }

    private val Int.column: Int get() = this % COLUMNS
    private val Int.row: Int get() = this / COLUMNS

    private fun Int.middleOf(count: Int): Double = (this + 0.5) / count

    private companion object {
        const val COLUMNS = 400
        const val ROWS = 200
        const val FLOOR_REACH = 0.07
        const val NARROWEST = 0.04
        const val SHORTEST = 0.1
        const val RECTANGULAR = 0.8
    }
}
