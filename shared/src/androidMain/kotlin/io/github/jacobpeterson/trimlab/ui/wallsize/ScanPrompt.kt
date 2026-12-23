package io.github.jacobpeterson.trimlab.ui.wallsize

import com.google.ar.core.TrackingFailureReason
import io.github.jacobpeterson.trimlab.measure.OpeningTap
import io.github.jacobpeterson.trimlab.measure.ScanTap
import io.github.jacobpeterson.trimlab.measure.WallTap

internal enum class WallSight {
    NOT_TRACKING,
    UNRELIABLE,
    NO_WALL,
    ON_WALL,
    ON_FLOOR,
    ;

    val canTap: Boolean get() = this == ON_WALL || this == ON_FLOOR
}

internal fun scanPrompt(
    sight: WallSight,
    trouble: TrackingFailureReason,
    missed: Boolean,
    next: ScanTap?,
): String =
    when (sight) {
        WallSight.NOT_TRACKING -> trouble.prompt
        WallSight.UNRELIABLE -> "This scan may be off. Start over, or cancel and type the size in"
        WallSight.NO_WALL -> "Step slowly from side to side, with the wall and the floor in view"
        WallSight.ON_WALL -> if (missed) MISSED else next.prompt
        WallSight.ON_FLOOR -> if (missed) MISSED else next.promptFromFloor
    }

internal fun photoPrompt(
    sight: WallSight,
    inView: Boolean,
): String =
    when {
        !sight.canTap -> "Lost sight of the wall. Skip the photo, or go back to scan again"
        inView -> "Take a photo to see your trim in the room"
        else -> "For a photo of the wall, step back until all four corners are in view"
    }

private const val MISSED = "That tap missed. Try again"

private val ScanTap?.promptFromFloor: String
    get() =
        when (this) {
            WallTap.LEFT -> "Tap the wall's bottom left corner, on the floor"
            WallTap.RIGHT -> "Tap the wall's bottom right corner, on the floor"
            else -> prompt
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
