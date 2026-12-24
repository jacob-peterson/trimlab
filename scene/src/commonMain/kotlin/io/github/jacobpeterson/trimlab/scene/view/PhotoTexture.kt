package io.github.jacobpeterson.trimlab.scene.view

import kotlin.math.abs

fun grainOf(
    photo: PhotoPixels,
    evened: PhotoPixels,
): Cover =
    Cover(
        photo.width,
        photo.height,
        FloatArray(photo.width * photo.height) {
            val x = it % photo.width
            val y = it / photo.width
            val usual = evened.brightnessAt(x, y)
            val change = (photo.brightnessAt(x, y) - usual) / usual.coerceAtLeast(DARKEST)
            val kept = 1 - ((abs(change) - FINE) / (COARSE - FINE)).coerceIn(0f, 1f)
            (FINE - change * kept).coerceIn(0f, 2 * FINE)
        },
    )

fun edgeWidth(rows: List<FloatArray>): Float {
    val widths = rows.flatMap { it.edgeWidths() }.sorted()
    return if (widths.size < ENOUGH_EDGES) 1f else widths[widths.size / SHARPEST_SHARE]
}

private fun FloatArray.edgeWidths(): List<Float> {
    val widths = mutableListOf<Float>()
    var start = 0
    var steepest = 0f
    for (x in 1 until size) {
        val step = this[x] - this[x - 1]
        val run = this[x - 1] - this[start]
        if (step * run < 0 || step == 0f) {
            if (abs(run) >= CLEAR_EDGE) widths += abs(run) / steepest
            start = if (step == 0f) x else x - 1
            steepest = 0f
        }
        steepest = maxOf(steepest, abs(step))
    }
    val run = last() - this[start]
    if (abs(run) >= CLEAR_EDGE) widths += abs(run) / steepest
    return widths
}

private const val FINE = 0.025f
private const val COARSE = 0.06f
private const val DARKEST = 0.2f
private const val CLEAR_EDGE = 0.25f
private const val SHARPEST_SHARE = 4
private const val ENOUGH_EDGES = 8
