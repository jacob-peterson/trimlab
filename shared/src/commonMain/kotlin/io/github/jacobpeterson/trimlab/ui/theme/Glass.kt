package io.github.jacobpeterson.trimlab.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

internal class Backdrop(
    val picture: GraphicsLayer,
) {
    var origin by mutableStateOf(Offset.Zero)
}

@Composable
internal fun rememberBackdrop(): Backdrop {
    val picture = rememberGraphicsLayer()
    return remember(picture) { Backdrop(picture) }
}

internal fun Modifier.behindGlass(backdrop: Backdrop): Modifier =
    onGloballyPositioned { backdrop.origin = it.positionInRoot() }
        .drawWithContent {
            backdrop.picture.record { this@drawWithContent.drawContent() }
            drawLayer(backdrop.picture)
        }

@Composable
internal fun GlassSurface(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    content: @Composable () -> Unit,
) {
    val frost = rememberGraphicsLayer()
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier
            .onGloballyPositioned { origin = it.positionInRoot() }
            .clip(shape)
            .drawWithContent {
                val shift = backdrop.origin - origin
                val blur = BlurRadius.toPx()
                frost.renderEffect = if (CanBlur) BlurEffect(blur, blur, TileMode.Clamp) else null
                frost.record { translate(shift.x, shift.y) { drawLayer(backdrop.picture) } }
                drawLayer(frost)
                drawContent()
            }.glassPane(shape, if (CanBlur) FROSTED_ALPHA else UNFROSTED_ALPHA),
    ) { content() }
}

@Composable
internal fun Modifier.glassPane(
    shape: Shape,
    alpha: Float = UNFROSTED_ALPHA,
): Modifier =
    clip(shape)
        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = alpha))
        .border(1.dp, Rim, shape)

private val CanBlur = BlurEffect(1f, 1f).isSupported()
private val BlurRadius = 16.dp
private val Rim = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.1f)))
private const val FROSTED_ALPHA = 0.55f
private const val UNFROSTED_ALPHA = 0.94f

@Preview(widthDp = 240)
@Composable
private fun GlassSurfacePreview() =
    TrimLabPreview {
        val backdrop = rememberBackdrop()
        Box(contentAlignment = Alignment.Center) {
            Text("Baseboard and chair rail", Modifier.behindGlass(backdrop).padding(24.dp))
            GlassSurface(backdrop) { Text("Glass", Modifier.padding(16.dp)) }
        }
    }
