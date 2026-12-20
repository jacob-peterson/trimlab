package io.github.jacobpeterson.trimlab.measure

import kotlin.math.sqrt

data class Vec3(
    val x: Double,
    val y: Double,
    val z: Double,
) {
    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)

    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)

    operator fun times(scale: Double) = Vec3(x * scale, y * scale, z * scale)

    infix fun dot(other: Vec3): Double = x * other.x + y * other.y + z * other.z

    infix fun cross(other: Vec3) = Vec3(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x)

    val length: Double get() = sqrt(this dot this)

    fun normalized(): Vec3 = this * (1 / length)

    companion object {
        val Up = Vec3(0.0, 1.0, 0.0)
    }
}
