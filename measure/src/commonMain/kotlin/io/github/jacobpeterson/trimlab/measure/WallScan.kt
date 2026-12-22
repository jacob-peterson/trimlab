package io.github.jacobpeterson.trimlab.measure

sealed interface ScanTap

enum class WallTap(
    val onWall: Boolean,
) : ScanTap {
    LEFT(onWall = true),
    RIGHT(onWall = true),
    FLOOR(onWall = false),
    CEILING(onWall = true),
}

enum class OpeningTap : ScanTap {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_RIGHT,
    BOTTOM_LEFT,
}

data class WallScan(
    val taps: List<Vec3> = emptyList(),
    val wallNormal: Vec3? = null,
    private val openingStarted: Boolean = false,
) {
    private val wallTaps = taps.take(WallTap.entries.size)
    private val openingTaps = taps.drop(WallTap.entries.size).chunked(OpeningTap.entries.size)
    private val unfinished = openingTaps.lastOrNull()?.takeIf { it.size < OpeningTap.entries.size }.orEmpty()
    private val finishedOpenings = openingTaps.filter { it.size == OpeningTap.entries.size }

    val next: ScanTap? =
        when {
            wallTaps.size < WallTap.entries.size -> WallTap.entries[wallTaps.size]
            openingStarted || unfinished.isNotEmpty() -> OpeningTap.entries[unfinished.size]
            else -> null
        }

    val canAddOpening: Boolean get() = next == null

    val canUndo: Boolean get() = openingStarted || taps.isNotEmpty()

    val points: WallPoints? =
        wallNormal?.takeIf { next == null }?.let { normal ->
            WallPoints(
                left = wallTaps[WallTap.LEFT.ordinal],
                right = wallTaps[WallTap.RIGHT.ordinal],
                floor = wallTaps[WallTap.FLOOR.ordinal],
                ceiling = wallTaps[WallTap.CEILING.ordinal],
                wallNormal = normal,
                openings = finishedOpenings.map(::OpeningPoints),
            )
        }

    val lines: List<Pair<Vec3, Vec3>> =
        wallTaps.chunked(2).flatMap { it.zipWithNext() } +
            finishedOpenings.flatMap { (it + it.first()).zipWithNext() } +
            unfinished.zipWithNext()

    fun startWall(
        point: Vec3,
        normal: Vec3,
    ): WallScan = if (next == WallTap.LEFT) WallScan(listOf(point), normal) else this

    fun tap(point: Vec3): WallScan =
        if (next == null || next == WallTap.LEFT) this else copy(taps = taps + point, openingStarted = false)

    fun addOpening(): WallScan = if (canAddOpening) copy(openingStarted = true) else this

    fun undo(): WallScan =
        when {
            openingStarted -> copy(openingStarted = false)
            else -> copy(taps = taps.dropLast(1), openingStarted = unfinished.size == 1)
        }

    fun onWall(
        rayOrigin: Vec3,
        rayDirection: Vec3,
    ): Vec3? {
        val normal = wallNormal ?: return null
        val onPlane = taps.firstOrNull() ?: return null
        val approach = rayDirection.normalized() dot normal
        if (approach in -MIN_APPROACH..MIN_APPROACH) return null
        val distance = ((onPlane - rayOrigin) dot normal) / approach
        return (rayOrigin + rayDirection.normalized() * distance).takeIf { distance > 0 }
    }

    private companion object {
        const val MIN_APPROACH = 0.05
    }
}
