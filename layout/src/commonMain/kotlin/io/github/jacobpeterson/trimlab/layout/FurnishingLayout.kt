package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television

internal fun FurnishingSpec.parts(): List<Pair<Rect, Part>> =
    when (this) {
        is Television -> {
            listOf(Rect(left, bottom, right, top) to Part.TELEVISION)
        }

        is Speakers -> {
            val part = if (isPair) Part.SPEAKER else Part.SOUNDBAR
            lefts.map { Rect(it, bottom, it + speakerWidth, top) to part }
        }
    }
