package io.github.jacobpeterson.trimlab.model.trim

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class Profile(
    val crossSection: List<SectionPoint>,
) {
    FLAT(section(0.0 to 0.25, 1.0 to 0.25)),
    BEVELED(section(0.0 to 0.0, 0.25 to 0.25, 0.75 to 0.25, 1.0 to 0.0)),
    ROUNDED(List(9) { SectionPoint(it / 8.0, 0.1 + 0.3 * sin(PI * it / 8.0)) }),
    COLONIAL(
        listOf(SectionPoint(0.0, 0.17)) +
            curve(SectionPoint(0.0, 0.17), SectionPoint(0.36, 0.2), bulge = 0.16, steps = 10) +
            section(0.37 to 0.13, 0.43 to 0.13) +
            curve(SectionPoint(0.43, 0.13), SectionPoint(0.66, 0.24), bulge = -0.06, steps = 6) +
            curve(SectionPoint(0.66, 0.24), SectionPoint(0.9, 0.12), bulge = 0.05, steps = 7) +
            section(0.91 to 0.07, 1.0 to 0.07),
    ),
}

data class SectionPoint(
    val across: Double,
    val depth: Double,
)

private fun section(vararg points: Pair<Double, Double>): List<SectionPoint> =
    points.map { (across, depth) -> SectionPoint(across, depth) }

private fun curve(
    from: SectionPoint,
    to: SectionPoint,
    bulge: Double,
    steps: Int,
): List<SectionPoint> =
    (1..steps).map { step ->
        val turn = PI * step / steps
        val share = (1 - cos(turn)) / 2
        SectionPoint(
            from.across + (to.across - from.across) * share,
            from.depth + (to.depth - from.depth) * share + bulge * sin(turn),
        )
    }
