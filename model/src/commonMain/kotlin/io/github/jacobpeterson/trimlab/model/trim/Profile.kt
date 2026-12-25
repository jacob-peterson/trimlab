package io.github.jacobpeterson.trimlab.model.trim

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class Profile(
    val crossSection: List<SectionPoint>,
    val baseboardSection: List<SectionPoint>,
    val crownSection: List<SectionPoint> = crossSection,
    val casingSection: List<SectionPoint> = crossSection,
) {
    COLONIAL(
        crossSection =
            bead(0.0 to 0.48, 0.28 to 0.48, bulge = 0.14) +
                section(0.29 to 0.375, 0.36 to 0.375) +
                ogee(0.36 to 0.375, 0.81 to 0.17) +
                section(0.87 to 0.17, 0.88 to 0.23, 1.0 to 0.23),
        baseboardSection =
            bead(0.0 to 0.07, 0.12 to 0.06, bulge = 0.05) +
                section(0.16 to 0.06) +
                ogee(0.16 to 0.06, 0.32 to BASEBOARD_FACE) +
                section(1.0 to BASEBOARD_FACE),
        crownSection =
            section(0.0 to 0.03, 0.07 to 0.1, 0.13 to 0.045, 0.17 to 0.08) +
                arc(0.17 to 0.08, 0.5 to 0.08, bulge = -0.07) +
                arc(0.5 to 0.08, 0.84 to 0.08, bulge = 0.07) +
                section(0.89 to 0.13, 0.95 to 0.07, 1.0 to 0.12),
        casingSection =
            bead(0.0 to 0.47, 0.22 to 0.47, bulge = 0.11) +
                section(0.23 to 0.42, 0.29 to 0.42) +
                ogee(0.29 to 0.42, 0.71 to 0.21) +
                alongThenOut(0.87 to 0.21, 1.0 to 0.08),
    ),
    CRAFTSMAN(
        crossSection = section(0.0 to 0.55, 0.26 to 0.55, 0.28 to 0.33, 1.0 to 0.33),
        baseboardSection = section(0.0 to 0.21, 0.13 to 0.21, 0.145 to BASEBOARD_FACE, 1.0 to BASEBOARD_FACE),
        casingSection = section(0.0 to 0.5, 0.22 to 0.5, 0.24 to 0.33, 1.0 to 0.33),
    ),
    FLAT(
        crossSection = section(0.0 to 0.25, 1.0 to 0.25),
        baseboardSection = section(0.0 to BASEBOARD_FACE, 1.0 to BASEBOARD_FACE),
    ),
    ROUNDED(
        crossSection = List(9) { SectionPoint(it / 8.0, 0.1 + 0.3 * sin(PI * it / 8.0)) },
        baseboardSection = outThenAlong(0.0 to 0.03, 0.12 to BASEBOARD_FACE) + section(1.0 to BASEBOARD_FACE),
    ),
    BEVELED(
        crossSection = section(0.0 to 0.0, 0.25 to 0.25, 0.75 to 0.25, 1.0 to 0.0),
        baseboardSection = section(0.0 to 0.05, 0.1 to BASEBOARD_FACE, 1.0 to BASEBOARD_FACE),
    ),
    COVE(
        crossSection =
            section(0.0 to 0.6) + outThenAlong(0.17 to 0.6, 0.6 to 0.17) + section(1.0 to 0.17),
        baseboardSection =
            section(0.0 to 0.04) + alongThenOut(0.05 to 0.04, 0.27 to BASEBOARD_FACE) + section(1.0 to BASEBOARD_FACE),
        crownSection =
            section(0.0 to 0.045, 0.07 to 0.12, 0.1 to 0.09) +
                arc(0.1 to 0.09, 0.94 to 0.09, bulge = -0.08) +
                section(1.0 to 0.15),
        casingSection =
            section(0.0 to 0.53) + outThenAlong(0.17 to 0.53, 0.56 to 0.19) + section(1.0 to 0.19),
    ),
}

private const val BASEBOARD_FACE = 0.15
private const val CURVE_STEPS = 8

data class SectionPoint(
    val across: Double,
    val depth: Double,
)

private fun section(vararg points: Pair<Double, Double>): List<SectionPoint> =
    points.map { (across, depth) -> SectionPoint(across, depth) }

private fun outThenAlong(
    from: Pair<Double, Double>,
    to: Pair<Double, Double>,
): List<SectionPoint> = section(from) + curve(from, to, across = { 1 - cos(it / 2) }, depth = { sin(it / 2) })

private fun alongThenOut(
    from: Pair<Double, Double>,
    to: Pair<Double, Double>,
): List<SectionPoint> = section(from) + curve(from, to, across = { sin(it / 2) }, depth = { 1 - cos(it / 2) })

private fun bead(
    from: Pair<Double, Double>,
    to: Pair<Double, Double>,
    bulge: Double,
): List<SectionPoint> = section(from) + curve(from, to, across = { (1 - cos(it)) / 2 }, depth = { it / PI }, bulge)

private fun arc(
    from: Pair<Double, Double>,
    to: Pair<Double, Double>,
    bulge: Double,
): List<SectionPoint> = curve(from, to, across = { it / PI }, depth = { it / PI }, bulge)

private fun ogee(
    from: Pair<Double, Double>,
    to: Pair<Double, Double>,
): List<SectionPoint> = curve(from, to, across = { it / PI }, depth = { (1 - cos(it)) / 2 })

private fun curve(
    from: Pair<Double, Double>,
    to: Pair<Double, Double>,
    across: (Double) -> Double,
    depth: (Double) -> Double,
    bulge: Double = 0.0,
): List<SectionPoint> =
    (1..CURVE_STEPS).map { step ->
        val turn = PI * step / CURVE_STEPS
        SectionPoint(
            from.first + (to.first - from.first) * across(turn),
            from.second + (to.second - from.second) * depth(turn) + bulge * sin(turn),
        )
    }
