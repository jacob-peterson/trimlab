package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.ui.theme.OnWallColors
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun HandleGrip(
    axes: Set<Axis>,
    dragged: Boolean,
    description: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val active = dragged || highlighted
    val fill = if (active) OnWallColors.accent else OnWallColors.surface
    val arrows = if (active) OnWallColors.onAccent else OnWallColors.accent
    Canvas(
        modifier
            .size(axes.gripSize)
            .scale(
                if (highlighted &&
                    !dragged
                ) {
                    HIGHLIGHT_SCALE
                } else {
                    1f
                },
            ).testTag(GRIP)
            .semantics { selected = active },
        contentDescription = description,
    ) {
        val corner = CornerRadius(minOf(size.width, size.height) / 2)
        drawRoundRect(fill, cornerRadius = corner)
        drawRoundRect(OnWallColors.accent, cornerRadius = corner, style = Stroke(1.dp.toPx()))
        val reach = maxOf(size.width, size.height) * ARROW_REACH
        for (axis in axes) {
            val along =
                when (axis) {
                    Axis.HORIZONTAL -> Offset(1f, 0f)
                    Axis.VERTICAL -> Offset(0f, 1f)
                }
            drawArrow(center + along * reach, along, arrows)
            drawArrow(center - along * reach, -along, arrows)
        }
    }
}

private fun DrawScope.drawArrow(
    tip: Offset,
    pointing: Offset,
    color: Color,
) {
    val length = ArrowLength.toPx()
    val across = Offset(-pointing.y, pointing.x) * (length * ARROW_SPREAD)
    val base = tip - pointing * length
    val path =
        Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(base.x + across.x, base.y + across.y)
            lineTo(base.x - across.x, base.y - across.y)
            close()
        }
    drawPath(path, color)
}

internal val Set<Axis>.gripSize: DpSize
    get() =
        DpSize(
            width = if (Axis.HORIZONTAL in this) GripLong else GripShort,
            height = if (Axis.VERTICAL in this) GripLong else GripShort,
        )

internal const val GRIP = "grip"

private val GripLong = 28.dp
private val GripShort = 16.dp
private val ArrowLength = 5.dp
private const val ARROW_REACH = 0.36f
private const val ARROW_SPREAD = 0.8f
private const val HIGHLIGHT_SCALE = 1.3f

@Preview
@Composable
private fun HandleGripPreview() =
    TrimLabPreview {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            HandleGrip(setOf(Axis.HORIZONTAL), dragged = false, description = "Side margin")
            HandleGrip(setOf(Axis.HORIZONTAL), dragged = true, description = "Side margin")
            HandleGrip(setOf(Axis.VERTICAL), dragged = false, description = "Chair rail height")
            HandleGrip(setOf(Axis.VERTICAL), dragged = true, description = "Chair rail height")
            HandleGrip(setOf(Axis.HORIZONTAL), dragged = false, description = "Box gap", highlighted = true)
            HandleGrip(emptySet(), dragged = false, description = "Top left corner")
            HandleGrip(Axis.entries.toSet(), dragged = false, description = "Opening position")
            HandleGrip(Axis.entries.toSet(), dragged = true, description = "Opening position")
        }
    }
