package io.github.jacobpeterson.trimlab.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

internal enum class ModalStyle(
    val closeLabel: String,
) {
    FULL("Back"),
    CARD("Close"),
}

internal expect val PlatformModalStyle: ModalStyle

@Composable
internal fun ModalScreen(
    open: MutableTransitionState<Boolean>,
    modifier: Modifier = Modifier,
    style: ModalStyle = PlatformModalStyle,
    content: @Composable () -> Unit,
) = AnimatedVisibility(open, modifier, enter = EnterTransition.None, exit = ExitTransition.None) {
    val sliding =
        Modifier
            .animateEnterExit(slideInVertically { it }, slideOutVertically { it })
            .then(if (open.targetState) Modifier else Modifier.untouchable())
    when (style) {
        ModalStyle.FULL -> {
            Surface(sliding.fillMaxSize()) {
                Box(Modifier.windowInsetsPadding(topAndSideInsets).padding(top = 8.dp)) { content() }
            }
        }

        ModalStyle.CARD -> {
            Box(
                Modifier
                    .animateEnterExit(fadeIn(), fadeOut())
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface.behindCard()),
            )
            Surface(
                sliding.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)).fillMaxSize(),
                shape = CardShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Box(Modifier.windowInsetsPadding(topAndSideInsets).padding(top = 16.dp)) { content() }
            }
        }
    }
}

internal fun Modifier.beneath(modal: MutableTransitionState<Boolean>): Modifier =
    then(if (modal.targetState) Modifier.clearAndSetSemantics {} else Modifier)
        .drawWithContent { if (!modal.isIdle || !modal.currentState) drawContent() }

internal val topAndSideInsets: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

private fun Modifier.untouchable() =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }

private fun Color.behindCard() = if (luminance() < HALF) Color.Black else lerp(this, Color.Black, CARD_DIMMING)

private val CardShape = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp)
private const val HALF = 0.5f
private const val CARD_DIMMING = 0.2f

@Preview(widthDp = 400, heightDp = 600)
@Composable
private fun ModalCardPreview() = ModalPreview(ModalStyle.CARD)

@Preview(widthDp = 400, heightDp = 600)
@Composable
private fun FullModalPreview() = ModalPreview(ModalStyle.FULL)

@Composable
private fun ModalPreview(style: ModalStyle) =
    TrimLabPreview {
        ModalScreen(MutableTransitionState(true), style = style) {
            ScreenHeader("Cut list", onClose = {}, Modifier.padding(PaddingValues(horizontal = 16.dp)), style)
        }
    }
