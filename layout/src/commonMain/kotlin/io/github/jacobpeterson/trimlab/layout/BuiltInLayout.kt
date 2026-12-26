package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents
import kotlin.math.roundToInt

internal val BuiltIn.outline: Rect get() = Rect(left, Length.Zero, right, top)

internal fun BuiltIn.parts(): List<Pair<Rect, Part>> {
    val cases = cases()
    val parts =
        cases.flatMap { it.carcass() } + cases.flatMap { it.faceFrame() } +
            cases.filter { it.hasDoors }.flatMap { case ->
                case.openings().flatMapIndexed { bay, opening -> doorsIn(opening, bay) }
            } +
            cubbies().filter { contents != ShelfContents.EMPTY }.map { it to Part.SHELF_CONTENTS } +
            listOfNotNull(countertop.takeIf { hasCabinets }?.let { it to Part.COUNTERTOP })
    return parts.filterNot { (rect, _) -> rect.isEmpty }
}

fun BuiltIn.openingBehind(back: Rect): Rect? =
    cases().firstOrNull { it.box.bottom == back.bottom }?.openingIn(back)?.takeUnless { it.isEmpty }

fun BuiltIn.placeOf(cubby: Rect): Int {
    val bay = (cubby.left - left).ticks * bays / width.ticks.coerceAtLeast(1)
    val row = (cubby.bottom - shelvesBottom).ticks.toDouble() / (cubby.height + ShelfThickness).ticks
    return bay.toInt() * (shelves + 1) + row.roundToInt()
}

private fun BuiltIn.cubbies(): List<Rect> = cases().filterNot { it.hasDoors }.flatMap { it.cubbies() }

private val BuiltIn.countertop: Rect
    get() = Rect(left, cabinetHeight - CountertopThickness, right, cabinetHeight)

private fun BuiltIn.cases(): List<Case> =
    listOfNotNull(
        Case(
            box = Rect(left, Length.Zero, right, countertop.bottom),
            bays = bays,
            shelves = 0,
            toe = ToeRail,
            head = FrameWidth,
            hasDoors = true,
        ).takeIf { hasCabinets },
        Case(
            box = Rect(left, shelvesBottom, right, height),
            bays = bays,
            shelves = shelves,
            toe = if (hasCabinets) Length.Zero else ToeRail,
            head = HeadRail,
            hasDoors = false,
        ).takeIf { hasShelves },
    )

private data class Case(
    val box: Rect,
    val bays: Int,
    val shelves: Int,
    val toe: Length,
    val head: Length,
    val hasDoors: Boolean,
) {
    private val uprights: List<Length> =
        List(bays + 1) { box.left + FrameWidth / 2 + (box.width - FrameWidth) * it / bays }

    private val backs: List<Rect> = uprights.zipWithNext { from, to -> box.copy(left = from, right = to) }

    fun openings(): List<Rect> = backs.map { openingIn(it) }.filterNot { it.isEmpty }

    fun openingIn(back: Rect): Rect =
        Rect(back.left + FrameWidth / 2, back.bottom + toe, back.right - FrameWidth / 2, back.top - head)

    fun carcass(): List<Pair<Rect, Part>> =
        backs.map { it to Part.CABINET_BACK } +
            uprights.map {
                box.copy(left = it - PanelThickness / 2, right = it + PanelThickness / 2) to
                    Part.CABINET_SIDE
            } +
            backs.flatMap { back ->
                val inside = back.copy(left = back.left + PanelThickness / 2, right = back.right - PanelThickness / 2)
                boardTops().map { inside.copy(bottom = it - ShelfThickness, top = it) to Part.CABINET_SHELF }
            }

    fun faceFrame(): List<Pair<Rect, Part>> =
        uprights.map { box.copy(left = it - FrameWidth / 2, right = it + FrameWidth / 2) to Part.CABINET_STILE } +
            backs.map { openingIn(it) }.flatMap {
                listOf(
                    it.copy(bottom = it.top, top = box.top) to Part.CABINET_RAIL,
                    it.copy(bottom = box.bottom, top = it.bottom) to Part.CABINET_RAIL,
                )
            }

    fun cubbies(): List<Rect> =
        openings().flatMap { opening ->
            List(shelves + 1) { row ->
                val bottom = floor + (gap + ShelfThickness) * row
                opening.copy(bottom = bottom, top = bottom + gap)
            }
        }

    private val floor: Length get() = box.bottom + toe

    private val ceiling: Length get() = box.top - head

    private val gap: Length get() = (ceiling - floor - ShelfThickness * shelves) / (shelves + 1)

    private fun boardTops(): List<Length> {
        val between = List(shelves) { floor + (gap + ShelfThickness) * (it + 1) }
        return listOf(ceiling + ShelfThickness) + between.reversed() + listOf(floor).filter { toe > Length.Zero }
    }
}

private fun doorsIn(
    opening: Rect,
    bay: Int,
): List<Pair<Rect, Part>> {
    val inset =
        Rect(
            opening.left + DoorGap,
            opening.bottom + DoorGap,
            opening.right - DoorGap,
            opening.top - DoorGap,
        )
    if (opening.width <= WidestDoor) return door(inset, hingedLeft = bay % 2 == 0)
    val width = (inset.width - DoorGap) / 2
    return door(inset.copy(right = inset.left + width), hingedLeft = true) +
        door(inset.copy(left = inset.right - width), hingedLeft = false)
}

private fun door(
    door: Rect,
    hingedLeft: Boolean,
): List<Pair<Rect, Part>> {
    val leftStile = door.copy(right = door.left + DoorFrame)
    val rightStile = door.copy(left = door.right - DoorFrame)
    val between = door.copy(left = leftStile.right, right = rightStile.left)
    val panel = between.copy(bottom = door.bottom + DoorFrame, top = door.top - DoorFrame)
    if (panel.isEmpty) return listOf(door to Part.DOOR_PANEL)
    val opens = if (hingedLeft) rightStile else leftStile
    val middle = opens.left + opens.width / 2
    val pullTop = panel.top
    return listOf(
        panel to Part.DOOR_PANEL,
        leftStile to Part.DOOR_STILE,
        rightStile to Part.DOOR_STILE,
        between.copy(bottom = panel.top) to Part.DOOR_RAIL,
        between.copy(top = panel.bottom) to Part.DOOR_RAIL,
        Rect(
            middle - PullWidth / 2,
            maxOf(door.bottom, pullTop - PullLength),
            middle + PullWidth / 2,
            pullTop,
        ) to Part.DOOR_PULL,
    )
}

private val FrameWidth = Length.inches(1, 1, 2)
private val ToeRail = Length.inches(4)
private val HeadRail = Length.inches(3)
private val PanelThickness = Length.inches(0, 3, 4)
private val ShelfThickness = Length.inches(1)
private val CountertopThickness = Length.inches(1, 1, 4)
private val DoorGap = Length.inches(0, 1, 8)
private val DoorFrame = Length.inches(2, 1, 4)
private val WidestDoor = Length.inches(21)
private val PullWidth = Length.inches(0, 1, 2)
private val PullLength = Length.inches(5)
