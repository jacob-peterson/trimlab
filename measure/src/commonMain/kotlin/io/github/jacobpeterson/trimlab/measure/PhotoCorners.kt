package io.github.jacobpeterson.trimlab.measure

data class PhotoPoint(
    val across: Double,
    val down: Double,
) {
    internal val isInView: Boolean get() = across in InView && down in InView

    private companion object {
        val InView = 0.01..0.99
    }
}

data class PhotoCorners(
    val topLeft: PhotoPoint,
    val topRight: PhotoPoint,
    val bottomRight: PhotoPoint,
    val bottomLeft: PhotoPoint,
) {
    val areInView: Boolean get() = listOf(topLeft, topRight, bottomRight, bottomLeft).all { it.isInView }
}
