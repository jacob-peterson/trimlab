package io.github.jacobpeterson.trimlab.scene.view

import kotlin.math.exp

internal class EdgeSharpener(
    private val cover: Cover,
    private val photo: PhotoPixels,
) {
    private val cells = cover.width * cover.height
    private val isEdge = BooleanArray(cells) { isEdge(it % cover.width, it / cover.width) }
    private val colors =
        IntArray(cells) {
            photo.colorAt(
                x = (it % cover.width * 2 + 1) * photo.width / (cover.width * 2),
                y = (it / cover.width * 2 + 1) * photo.height / (cover.height * 2),
            )
        }

    fun sharpened(): Cover =
        Cover(
            photo.width,
            photo.height,
            FloatArray(photo.width * photo.height) { levelAt(it % photo.width, it / photo.width) },
        )

    private fun levelAt(
        x: Int,
        y: Int,
    ): Float {
        val column = x * cover.width / photo.width
        val row = y * cover.height / photo.height
        if (!isEdge[row * cover.width + column]) return cover.at(column, row)
        val level = levelOfLookalikes(x, y, column, row)
        return ((level - STILL_WALL) / (SURELY_FRONT - STILL_WALL)).coerceIn(0f, 1f)
    }

    private fun levelOfLookalikes(
        x: Int,
        y: Int,
        column: Int,
        row: Int,
    ): Float {
        val across = (x + HALF) * cover.width / photo.width - HALF
        val down = (y + HALF) * cover.height / photo.height - HALF
        val color = photo.colorAt(x, y)
        var total = 0f
        var weights = 0f
        around(column, row, LOOK_AROUND) { cellX, cellY ->
            val cell = cellY * cover.width + cellX
            val apart = (cellX - across) * (cellX - across) + (cellY - down) * (cellY - down)
            val trust = if (isEdge[cell]) UNSURE else 1f
            val weight = trust * exp(-apart / NEARBY - unlikeness(color, colors[cell]) / ALIKE)
            total += weight * cover.at(cellX, cellY)
            weights += weight
        }
        return if (weights > 0) total / weights else cover.at(column, row)
    }

    private fun isEdge(
        column: Int,
        row: Int,
    ): Boolean {
        var least = 1f
        var most = 0f
        around(column, row, EDGE_REACH) { x, y ->
            least = minOf(least, cover.at(x, y))
            most = maxOf(most, cover.at(x, y))
        }
        return most - least > HALF
    }

    private inline fun around(
        column: Int,
        row: Int,
        reach: Int,
        visit: (x: Int, y: Int) -> Unit,
    ) {
        for (y in maxOf(row - reach, 0)..minOf(row + reach, cover.height - 1)) {
            for (x in maxOf(column - reach, 0)..minOf(column + reach, cover.width - 1)) visit(x, y)
        }
    }

    private fun unlikeness(
        one: Int,
        other: Int,
    ): Float {
        val red = (one shr RED and CHANNEL) - (other shr RED and CHANNEL)
        val green = (one shr GREEN and CHANNEL) - (other shr GREEN and CHANNEL)
        val blue = (one and CHANNEL) - (other and CHANNEL)
        return (red * red + green * green + blue * blue).toFloat()
    }

    private companion object {
        const val RED = 16
        const val GREEN = 8
        const val CHANNEL = 0xFF
        const val HALF = 0.5f
        const val EDGE_REACH = 2
        const val LOOK_AROUND = 5
        const val UNSURE = 0.15f
        const val NEARBY = 12f
        const val ALIKE = 800f
        const val STILL_WALL = 0.3f
        const val SURELY_FRONT = 0.7f
    }
}
