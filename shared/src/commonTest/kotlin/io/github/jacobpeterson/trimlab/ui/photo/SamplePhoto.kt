package io.github.jacobpeterson.trimlab.ui.photo

import io.github.jacobpeterson.trimlab.measure.PhotoCorners
import io.github.jacobpeterson.trimlab.measure.PhotoPoint
import io.github.jacobpeterson.trimlab.measure.WallPhoto
import kotlin.io.encoding.Base64

internal object SamplePhoto {
    val corners =
        PhotoCorners(PhotoPoint(0.1, 0.1), PhotoPoint(0.9, 0.2), PhotoPoint(0.9, 0.8), PhotoPoint(0.1, 0.9))

    val photo =
        WallPhoto(
            Base64.decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==",
            ),
            corners,
        )
}
