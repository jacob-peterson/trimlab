package io.github.jacobpeterson.trimlab.scene.view

internal class LightGrid(
    val columns: Int,
    val rows: Int,
    val usual: Float,
    private val values: List<Float>,
) {
    fun at(
        column: Int,
        row: Int,
    ): Float = values[row * columns + column]

    fun map(change: (Float) -> Float) = LightGrid(columns, rows, change(usual), values.map(change))

    fun smoothed() =
        LightGrid(
            columns,
            rows,
            usual,
            List(values.size) { index ->
                val column = index % columns
                val row = index / columns
                (row - 1..row + 1)
                    .filter { it in 0 until rows }
                    .flatMap { nearRow ->
                        (column - 1..column + 1).filter { it in 0 until columns }.map { at(it, nearRow) }
                    }.average()
                    .toFloat()
            },
        )

    companion object {
        private const val COLUMNS = 8
        private const val ROWS = 6
        private const val SAMPLES = 5
        private const val ENOUGH_SAMPLES = 5

        fun on(
            corners: ScreenQuad,
            valueAt: (ScreenPoint) -> Float?,
        ): LightGrid? {
            val flat = ScreenRect(0f, 0f, COLUMNS.toFloat(), ROWS.toFloat())
            val warp = Homography.between(flat, corners) ?: return null

            fun valueOf(
                column: Int,
                row: Int,
            ): Float? =
                List(SAMPLES * SAMPLES) {
                    val across = column + (it % SAMPLES + 0.5f) / SAMPLES
                    val down = row + (it / SAMPLES + 0.5f) / SAMPLES
                    valueAt(warp.map(ScreenPoint(across, down)))
                }.filterNotNull().takeIf { it.size >= ENOUGH_SAMPLES }?.median()

            val cells = List(COLUMNS * ROWS) { valueOf(it % COLUMNS, it / COLUMNS) }
            val seen = cells.indices.filter { cells[it] != null }
            if (seen.isEmpty()) return null

            fun nearestSeen(index: Int): Float =
                seen
                    .minBy {
                        val across = it % COLUMNS - index % COLUMNS
                        val down = it / COLUMNS - index / COLUMNS
                        across * across + down * down
                    }.let { cells[it]!! }

            return LightGrid(COLUMNS, ROWS, cells.filterNotNull().median(), cells.indices.map(::nearestSeen))
        }
    }
}

private fun List<Float>.median(): Float = sorted()[size / 2]
