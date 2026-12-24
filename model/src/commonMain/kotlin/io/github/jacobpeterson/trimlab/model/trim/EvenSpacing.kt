package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import kotlin.math.abs

internal data class EvenSpacing(
    val piece: Length,
    val target: Length,
) {
    fun countIn(room: Length): Int {
        if (piece <= Length.Zero) return 0
        val most = room.ticks / piece.ticks
        if (most < 2) return 0
        val guess = (room + target).ticks / (piece + target).ticks.coerceAtLeast(1)
        return listOf(guess, guess + 1)
            .map { it.coerceIn(2, most) }
            .distinct()
            .minWith(compareBy<Long> { missFor(it, room) }.thenBy { it })
            .toInt()
    }

    private fun missFor(
        count: Long,
        room: Length,
    ): Double {
        val spacing = (room.ticks - count * piece.ticks).toDouble() / (count - 1)
        return abs(spacing - target.ticks)
    }
}
