package io.github.jacobpeterson.trimlab.model.trim

import kotlin.math.PI
import kotlin.math.sin

enum class Profile(
    val crossSection: List<SectionPoint>,
) {
    FLAT(section(0.0 to 0.25, 1.0 to 0.25)),
    BEVELED(section(0.0 to 0.0, 0.25 to 0.25, 0.75 to 0.25, 1.0 to 0.0)),
    ROUNDED(List(9) { SectionPoint(it / 8.0, 0.1 + 0.3 * sin(PI * it / 8.0)) }),
    COLONIAL(
        section(
            0.0 to 0.05,
            0.08 to 0.15,
            0.16 to 0.15,
            0.26 to 0.25,
            0.36 to 0.3,
            0.5 to 0.3,
            0.62 to 0.26,
            0.72 to 0.18,
            0.82 to 0.15,
            0.9 to 0.15,
            1.0 to 0.05,
        ),
    ),
}

data class SectionPoint(
    val across: Double,
    val depth: Double,
)

private fun section(vararg points: Pair<Double, Double>): List<SectionPoint> =
    points.map { (across, depth) -> SectionPoint(across, depth) }
