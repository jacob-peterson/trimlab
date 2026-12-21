package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.SceneElement.Floor
import io.github.jacobpeterson.trimlab.scene.view.Viewport
import io.github.jacobpeterson.trimlab.ui.color.toColor

internal data class FloorShape(
    val backLeft: Offset,
    val backRight: Offset,
    val frontLeft: Offset,
    val frontRight: Offset,
    val seams: List<Pair<Offset, Offset>>,
)

internal fun Floor.onScreen(
    viewport: Viewport,
    vanishingX: Float,
    depth: Float,
): FloorShape {
    fun back(x: Length) = viewport.toScreen(Point(x, level)).let { Offset(it.x, it.y) }

    fun front(back: Offset) = Offset(vanishingX + (back.x - vanishingX) * (1 + FLOOR_SPREAD), back.y + depth)
    val backLeft = back(left)
    val backRight = back(right)
    return FloorShape(
        backLeft,
        backRight,
        front(backLeft),
        front(backRight),
        seams.map { back(it).let { seam -> seam to front(seam) } },
    )
}

internal fun DrawScope.drawFloor(
    viewport: Viewport,
    floor: Floor,
) {
    val shape = floor.onScreen(viewport, size.width / 2, FloorDepth.toPx())
    val outline =
        Path().apply {
            moveTo(shape.backLeft.x, shape.backLeft.y)
            lineTo(shape.backRight.x, shape.backRight.y)
            lineTo(shape.frontRight.x, shape.frontRight.y)
            lineTo(shape.frontLeft.x, shape.frontLeft.y)
            close()
        }
    val backY = shape.backLeft.y
    drawPath(
        outline,
        Brush.verticalGradient(listOf(floor.back.toColor(), floor.front.toColor()), backY, shape.frontLeft.y),
    )
    val seamStroke = SeamStroke.toPx()
    shape.seams.forEach { (back, front) -> drawLine(floor.seam.toColor(), back, front, seamStroke) }
    drawPath(
        outline,
        Brush.verticalGradient(
            listOf(Color.Black.copy(alpha = CONTACT_SHADOW_OPACITY), Color.Transparent),
            backY,
            backY + ContactShadow.toPx(),
        ),
    )
}

internal val FloorDepth = 12.dp
private val ContactShadow = 4.dp
private val SeamStroke = 0.75.dp
private const val FLOOR_SPREAD = 0.05f
private const val CONTACT_SHADOW_OPACITY = 0.3f
