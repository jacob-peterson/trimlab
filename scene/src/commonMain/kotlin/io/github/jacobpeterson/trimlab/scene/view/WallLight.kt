package io.github.jacobpeterson.trimlab.scene.view

data class WallLight(
    val columns: Int,
    val rows: Int,
    private val levels: List<Float>,
) {
    fun at(
        column: Int,
        row: Int,
    ): Float = levels[row * columns + column]

    companion object {
        private const val COLUMNS = 8
        private const val ROWS = 6
        private const val SAMPLES = 5
        private const val ENOUGH_SAMPLES = 5
        private const val PALE_WALL_IN_FULL_LIGHT = 0.9f
        private val Overall = 0.55f..1f
        private val AcrossTheWall = 0.6f..1.25f

        fun on(
            corners: ScreenQuad,
            brightnessAt: (ScreenPoint) -> Float?,
        ): WallLight? {
            val flat = ScreenRect(0f, 0f, COLUMNS.toFloat(), ROWS.toFloat())
            val warp = Homography.between(flat, corners) ?: return null

            fun brightnessOf(
                column: Int,
                row: Int,
            ): Float? =
                List(SAMPLES * SAMPLES) {
                    val across = column + (it % SAMPLES + 0.5f) / SAMPLES
                    val down = row + (it / SAMPLES + 0.5f) / SAMPLES
                    brightnessAt(warp.map(ScreenPoint(across, down)))
                }.filterNotNull().takeIf { it.size >= ENOUGH_SAMPLES }?.median()

            val cells = List(COLUMNS * ROWS) { brightnessOf(it % COLUMNS, it / COLUMNS) }
            val seen = cells.indices.filter { cells[it] != null }
            if (seen.isEmpty()) return null

            fun nearestSeen(index: Int): Float =
                seen
                    .minBy {
                        val across = it % COLUMNS - index % COLUMNS
                        val down = it / COLUMNS - index / COLUMNS
                        across * across + down * down
                    }.let { cells[it]!! }

            val usual = cells.filterNotNull().median().coerceAtLeast(1f / 0xFF)
            val overall = (usual / PALE_WALL_IN_FULL_LIGHT).coerceIn(Overall)
            val levels =
                cells.indices.map {
                    (
                        overall *
                            (
                                nearestSeen(
                                    it,
                                ) / usual
                            ).coerceIn(AcrossTheWall)
                    ).coerceAtMost(1f)
                }
            return WallLight(COLUMNS, ROWS, levels).smoothed()
        }
    }

    private fun smoothed() =
        copy(
            levels =
                List(levels.size) { index ->
                    val column = index % columns
                    val row = index / columns
                    val around =
                        (row - 1..row + 1).filter { it in 0 until rows }.flatMap { nearRow ->
                            (column - 1..column + 1).filter { it in 0 until columns }.map { at(it, nearRow) }
                        }
                    around.average().toFloat()
                },
        )
}

private fun List<Float>.median(): Float = sorted()[size / 2]
