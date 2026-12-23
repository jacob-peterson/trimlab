package io.github.jacobpeterson.trimlab.measure

data class WallCorners(
    val topLeft: Vec3,
    val topRight: Vec3,
    val bottomRight: Vec3,
    val bottomLeft: Vec3,
)

val WallPoints.corners: WallCorners
    get() {
        val axes = WallAxes(wallNormal)
        val across = axes.across * ((right - left) dot axes.across)
        val (toBottom, toTop) = listOf(floor, ceiling).map { (it - left) dot axes.up }.sorted().map { axes.up * it }
        return WallCorners(
            topLeft = left + toTop,
            topRight = left + across + toTop,
            bottomRight = left + across + toBottom,
            bottomLeft = left + toBottom,
        )
    }
