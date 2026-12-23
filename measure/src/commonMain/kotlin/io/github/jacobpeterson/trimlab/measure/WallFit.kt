package io.github.jacobpeterson.trimlab.measure

import kotlin.math.abs
import kotlin.math.hypot

data class Sightline(
    val origin: Vec3,
    val direction: Vec3,
)

data class WallPatch(
    val center: Vec3,
    val normal: Vec3,
    val across: Vec3,
    val width: Double,
    val height: Double,
) {
    internal fun pointsAlong(sightlines: List<Sightline>): List<Vec3>? {
        val wall = WallScan().startWall(center, normal)
        return sightlines
            .mapNotNull { wall.onWall(it.origin, it.direction) }
            .takeIf { it.size == sightlines.size }
    }

    internal fun overshoot(point: Vec3): Double {
        val offset = point - center
        val beside = abs(offset dot across.normalized()) - width / 2
        val beyond = abs(offset dot (normal cross across).normalized()) - height / 2
        return hypot(beside.coerceAtLeast(0.0), beyond.coerceAtLeast(0.0))
    }
}

fun WallScan.fittedTo(
    patches: List<WallPatch>,
    sightlines: List<Sightline>,
): WallScan? =
    patches
        .bestFor(sightlines)
        ?.let { patch -> patch.pointsAlong(sightlines)?.let { copy(taps = it, wallNormal = patch.normal) } }

fun List<WallPatch>.bestFor(sightlines: List<Sightline>): WallPatch? =
    mapNotNull { patch -> patch.pointsAlong(sightlines)?.let { patch to it } }
        .minByOrNull { (patch, points) -> points.take(WallTap.entries.size).sumOf(patch::overshoot) }
        ?.first
