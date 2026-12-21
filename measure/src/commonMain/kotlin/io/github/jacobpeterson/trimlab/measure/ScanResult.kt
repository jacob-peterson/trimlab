package io.github.jacobpeterson.trimlab.measure

data class WallPoints(
    val left: Vec3,
    val right: Vec3,
    val floor: Vec3,
    val ceiling: Vec3,
    val wallNormal: Vec3,
)

enum class ScanFailure {
    CAMERA_DENIED,
    CAMERA_BLOCKED,
    AR_UNAVAILABLE,
    NO_WALL,
}

sealed interface ScanResult {
    data class Measured(
        val points: WallPoints,
    ) : ScanResult

    data object Cancelled : ScanResult

    data class Failed(
        val reason: ScanFailure,
    ) : ScanResult
}
