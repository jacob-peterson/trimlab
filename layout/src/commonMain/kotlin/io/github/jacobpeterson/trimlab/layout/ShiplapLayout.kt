package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.Balance
import io.github.jacobpeterson.trimlab.model.trim.Shiplap

internal fun Shiplap.rowsIn(region: Rect): List<Rect> {
    if (boardFace <= Length.Zero || gap < Length.Zero || region.isEmpty) return emptyList()
    val (below, faces) = facesUp(region.height)
    val bottoms = faces.runningFold(region.bottom + below) { bottom, face -> bottom + face + gap }
    return faces.mapIndexed { i, face -> region.copy(bottom = bottoms[i], top = bottoms[i] + face) }
}

private fun Shiplap.facesUp(height: Length): Pair<Length, List<Length>> {
    val pitch = (boardFace + gap).ticks
    val full = ((height + gap).ticks / pitch).toInt()
    val left = Length((height + gap).ticks % pitch)
    val ripped = left - gap
    if (full == 0) return Length.Zero to listOf(height)
    if (left == Length.Zero) return Length.Zero to List(full) { boardFace }
    if (ripped <= Length.Zero) {
        val below =
            when (balance) {
                Balance.TOP -> Length.Zero
                Balance.BOTTOM -> left
                Balance.SPLIT -> left / 2
            }
        return below to List(full) { boardFace }
    }
    val (lower, upper) = (boardFace + ripped).splitFromCentre(2)
    val faces =
        when {
            balance == Balance.SPLIT -> {
                listOf(lower) + List(full - 1) { boardFace } + upper
            }

            ripped * 2 >= boardFace -> {
                when (balance) {
                    Balance.TOP -> List(full) { boardFace } + ripped
                    else -> listOf(ripped) + List(full) { boardFace }
                }
            }

            balance == Balance.TOP -> {
                List(full - 1) { boardFace } + lower + upper
            }

            else -> {
                listOf(lower, upper) + List(full - 1) { boardFace }
            }
        }
    return Length.Zero to faces
}
