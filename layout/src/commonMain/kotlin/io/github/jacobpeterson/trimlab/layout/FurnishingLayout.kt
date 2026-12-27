package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.HungSpec
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.Vase

internal fun FurnishingSpec.parts(): List<Pair<Rect, Part>> =
    when (this) {
        is Television -> {
            listOf(Rect(left, bottom, right, top) to Part.TELEVISION)
        }

        is Speakers -> {
            val part = if (isPair) Part.SPEAKER else Part.SOUNDBAR
            lefts.map { Rect(it, bottom, it + speakerWidth, top) to part }
        }

        is HungSpec -> {
            frames().map { it to Part.ART }
        }

        is Sconces -> {
            lefts.map { Rect(it, bottom, it + fixtureWidth, top) to Part.SCONCE }
        }

        is Vase -> {
            listOf(Rect(left, bottom, right, top) to Part.VASE)
        }
    }

private fun HungSpec.frames(): List<Rect> =
    List(arrangement.rows) { row ->
        List(arrangement.columns) { column ->
            val x = left + (frameWidth + gap) * column
            val y = top - (frameHeight + gap) * row
            Rect(x, y - frameHeight, x + frameWidth, y)
        }
    }.flatten()
