package io.github.jacobpeterson.trimlab.model

data class PhotoPoint(
    val across: Double,
    val down: Double,
)

data class PhotoCorners(
    val topLeft: PhotoPoint,
    val topRight: PhotoPoint,
    val bottomRight: PhotoPoint,
    val bottomLeft: PhotoPoint,
)
