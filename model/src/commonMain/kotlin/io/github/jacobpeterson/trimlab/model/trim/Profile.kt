package io.github.jacobpeterson.trimlab.model.trim

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class Profile(
    val crossSection: List<SectionPoint>,
    val baseboardSection: List<SectionPoint>,
) {
    FLAT(
        section(0.0 to 0.25, 1.0 to 0.25),
        section(0.0 to BASEBOARD_FACE, 1.0 to BASEBOARD_FACE),
    ),
    BEVELED(
        section(0.0 to 0.0, 0.25 to 0.25, 0.75 to 0.25, 1.0 to 0.0),
        section(0.0 to 0.05, 0.1 to BASEBOARD_FACE, 1.0 to BASEBOARD_FACE),
    ),
    ROUNDED(
        List(9) { SectionPoint(it / 8.0, 0.1 + 0.3 * sin(PI * it / 8.0)) },
        List(7) {
            val turn = PI / 2 * it / 6
            SectionPoint(0.12 * (1 - cos(turn)), 0.03 + 0.12 * sin(turn))
        } + section(1.0 to BASEBOARD_FACE),
    ),
    COLONIAL(
        listOf(SectionPoint(0.0, 0.17)) +
            curve(SectionPoint(0.0, 0.17), SectionPoint(0.36, 0.2), bulge = 0.16, steps = 10) +
            section(0.37 to 0.13, 0.43 to 0.13) +
            curve(SectionPoint(0.43, 0.13), SectionPoint(0.66, 0.24), bulge = -0.06, steps = 6) +
            curve(SectionPoint(0.66, 0.24), SectionPoint(0.9, 0.12), bulge = 0.05, steps = 7) +
            section(0.91 to 0.07, 1.0 to 0.07),
        listOf(SectionPoint(0.0, 0.1)) +
            curve(SectionPoint(0.0, 0.1), SectionPoint(0.12, 0.13), bulge = 0.06, steps = 8) +
            section(0.13 to 0.1, 0.16 to 0.1) +
            curve(SectionPoint(0.16, 0.1), SectionPoint(0.32, BASEBOARD_FACE), bulge = -0.025, steps = 6) +
            section(1.0 to BASEBOARD_FACE),
    ),
}

private const val BASEBOARD_FACE = 0.15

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
