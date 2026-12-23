package io.github.jacobpeterson.trimlab.measure

private const val MIN_WALL_METRES = 0.1
private const val MIN_DESCENT = 0.02

fun wallStandingOn(
    floor: Vec3,
    sightlines: List<Sightline>,
): WallPatch? {
    val corners = sightlines.take(2).map { it.meetsFloorAt(floor) ?: return null }
    val left = corners.firstOrNull() ?: return null
    val right = corners.getOrNull(1)
    val across = if (right == null) sightlines.first().direction cross Vec3.Up else right - left
    if (across.length < MIN_WALL_METRES) return null
    return WallPatch(
        center = if (right == null) left else (left + right) * 0.5,
        normal = (across cross Vec3.Up).normalized(),
        across = across.normalized(),
        width = if (right == null) 0.0 else across.length,
        height = 0.0,
    )
}

private fun Sightline.meetsFloorAt(floor: Vec3): Vec3? {
    val ahead = direction.normalized()
    if (ahead.y > -MIN_DESCENT) return null
    val distance = (floor.y - origin.y) / ahead.y
    return (origin + ahead * distance).takeIf { distance > 0 }
}
