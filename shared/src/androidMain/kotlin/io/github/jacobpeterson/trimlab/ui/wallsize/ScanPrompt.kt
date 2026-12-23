package io.github.jacobpeterson.trimlab.ui.wallsize

import com.google.ar.core.TrackingFailureReason
import io.github.jacobpeterson.trimlab.measure.OpeningTap
import io.github.jacobpeterson.trimlab.measure.ScanTap
import io.github.jacobpeterson.trimlab.measure.WallTap

internal enum class WallSight {
    NOT_TRACKING,
    LOST_PLACE,
    NO_WALL,
    READY,
}

internal fun scanPrompt(
    sight: WallSight,
    trouble: TrackingFailureReason,
    missed: Boolean,
    next: ScanTap?,
): String =
    when (sight) {
        WallSight.NOT_TRACKING -> trouble.prompt
        WallSight.LOST_PLACE -> "Point at the part of the wall you tapped before"
        WallSight.NO_WALL -> "Step slowly from side to side, facing the wall, until dots cover it"
        WallSight.READY -> if (missed) "That tap missed the wall. Try again" else next.prompt
    }

private val ScanTap?.prompt: String
    get() =
        when (this) {
            WallTap.LEFT -> "Tap the wall's left edge"
            WallTap.RIGHT -> "Tap the wall's right edge"
            WallTap.FLOOR -> "Tap where the wall meets the floor"
            WallTap.CEILING -> "Tap where the wall meets the ceiling"
            OpeningTap.TOP_LEFT -> "Tap the opening's top left corner"
            OpeningTap.TOP_RIGHT -> "Tap its top right corner"
            OpeningTap.BOTTOM_RIGHT -> "Tap its bottom right corner"
            OpeningTap.BOTTOM_LEFT -> "Tap its bottom left corner"
            null -> "Add doors and windows, or tap Done"
        }

private val TrackingFailureReason.prompt: String
    get() =
        when (this) {
            TrackingFailureReason.INSUFFICIENT_LIGHT -> "Turn on a light so the camera can see the wall"
            TrackingFailureReason.EXCESSIVE_MOTION -> "Move your phone more slowly"
            TrackingFailureReason.INSUFFICIENT_FEATURES -> "Point at a part of the wall with some detail"
            TrackingFailureReason.CAMERA_UNAVAILABLE -> "Another app is using the camera"
            TrackingFailureReason.NONE, TrackingFailureReason.BAD_STATE -> "Finding its place. Move your phone slowly"
        }
